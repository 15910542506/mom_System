package com.mom.manufacturing.persistence.production;

import com.mom.manufacturing.persistence.inventory.InventoryMovementCommand;
import com.mom.manufacturing.persistence.inventory.InventoryMovementReceipt;
import com.mom.manufacturing.persistence.inventory.JdbcInventoryMovementService;
import com.mom.manufacturing.persistence.inventory.InventoryReservationException;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import javax.sql.DataSource;
import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Clock;
import java.util.List;
import java.util.Objects;
import java.util.function.LongSupplier;

/** Posts accepted finished goods from a completed, finally-inspected work order into lot-aware stock. */
public final class JdbcFinishedGoodsReceiptService {
    private final JdbcTemplate jdbc;
    private final TransactionTemplate tx;
    private final LongSupplier ids;
    private final Clock clock;
    private final JdbcInventoryMovementService movements;

    public JdbcFinishedGoodsReceiptService(DataSource ds,LongSupplier ids,Clock clock,JdbcInventoryMovementService movements) {
        jdbc=new JdbcTemplate(Objects.requireNonNull(ds));
        tx=new TransactionTemplate(new DataSourceTransactionManager(ds));
        this.ids=Objects.requireNonNull(ids); this.clock=Objects.requireNonNull(clock);
        this.movements=Objects.requireNonNull(movements);
    }

    public FinishedGoodsReceiptReceipt post(FinishedGoodsReceiptCommand c) {
        Objects.requireNonNull(c);
        return tx.execute(status -> {
            FinishedGoodsReceiptReceipt replay=findByKeyCurrent(c);
            if(replay!=null) return verifyReplay(c,replay);
            WorkOrder w=lockWorkOrder(c.tenantId(),c.workOrderNo());
            // Recheck after acquiring the serialized work-order lock. A concurrent retry may
            // have committed while this transaction waited; the initial snapshot read is stale.
            replay=findByKey(c);
            if(replay!=null) return verifyReplay(c,replay);
            if(!"COMPLETED".equals(w.status)) throw new InventoryReservationException("Finished goods can only be received from a completed work order");
            if(w.lotNo==null||!w.lotNo.equals(c.lotNo())) throw new InventoryReservationException("Finished goods lot must match the work order lot");
            Integer warehouse=jdbc.queryForObject("""
                SELECT COUNT(*) FROM mom_warehouse WHERE tenant_id=? AND warehouse_code=?
                  AND warehouse_status='ENABLED' AND deleted=0
                """,Integer.class,c.tenantId(),c.warehouseCode());
            if(warehouse==null||warehouse!=1) throw new InventoryReservationException("Finished goods warehouse is missing or disabled");
            Operation op=jdbc.queryForObject("""
                SELECT id,operation_no FROM mom_work_order_operation
                 WHERE tenant_id=? AND work_order_id=? ORDER BY operation_no DESC LIMIT 1 FOR UPDATE
                """,(rs,n)->new Operation(rs.getLong(1),rs.getInt(2)),c.tenantId(),w.id);
            List<BigDecimal> passedLots=jdbc.query("""
                SELECT passed_quantity FROM mom_inspection_lot
                 WHERE tenant_id=? AND source_document_type='WORK_ORDER_OPERATION'
                   AND source_document_no=? AND source_document_line_id=?
                   AND inspection_type='FINAL' AND lot_status='PASSED' AND batch_no=?
                 FOR UPDATE
                """,(rs,n)->rs.getBigDecimal(1),c.tenantId(),w.no,op.id,c.lotNo());
            BigDecimal qualified=passedLots.stream().reduce(BigDecimal.ZERO,BigDecimal::add);
            if(qualified.signum()<=0) throw new InventoryReservationException("A PASSED final inspection lot with qualified quantity is required before finished goods receipt");
            // A plain aggregate SELECT would use the transaction's earlier REPEATABLE READ
            // snapshot (findByKey runs before the work-order lock). Use a locking/current read
            // so a second concurrent receipt sees the first transaction after it acquires the WO lock.
            List<BigDecimal> priorReceipts=jdbc.query("""
                SELECT receipt_quantity FROM mom_finished_goods_receipt
                 WHERE tenant_id=? AND work_order_id=? AND receipt_status='POSTED'
                 FOR UPDATE
                """,(rs,n)->rs.getBigDecimal(1),c.tenantId(),w.id);
            BigDecimal alreadyReceived=priorReceipts.stream().reduce(BigDecimal.ZERO,BigDecimal::add);
            BigDecimal remaining=w.completed.subtract(alreadyReceived);
            if(c.quantity().compareTo(remaining)>0) throw new InventoryReservationException("Finished goods receipt exceeds unreceived good production quantity");
            BigDecimal remainingQualified=qualified.subtract(alreadyReceived);
            if(c.quantity().compareTo(remainingQualified)>0) throw new InventoryReservationException("Finished goods receipt exceeds final inspection qualified quantity");

            String movementNo="FG-"+c.receiptNo();
            String movementKey="FG:"+c.receiptNo();
            InventoryMovementReceipt movement=movements.post(new InventoryMovementCommand(c.tenantId(),
                movementNo,movementKey,w.material,c.warehouseCode(),InventoryMovementCommand.Type.RECEIPT,
                c.quantity(),"WORK_ORDER_COMPLETION",w.no,c.actorUserId(),c.remark(),c.lotNo()));
            Long transactionId=jdbc.queryForObject("""
                SELECT id FROM mom_inventory_transaction WHERE tenant_id=? AND transaction_no=?
                """,Long.class,c.tenantId(),movement.transactionNo());
            jdbc.update("""
                UPDATE mom_inventory_transaction SET work_order_no=?,operation_no=?
                 WHERE tenant_id=? AND id=?
                """,w.no,op.operationNo,c.tenantId(),transactionId);
            jdbc.update("""
                INSERT INTO mom_finished_goods_receipt
                  (id,tenant_id,receipt_no,idempotency_key,work_order_id,work_order_operation_id,
                   material_code,warehouse_code,lot_no,receipt_quantity,receipt_status,
                   inventory_transaction_id,received_by,received_at,remark)
                VALUES(?,?,?,?,?,?,?,?,?,?,'POSTED',?,?,?,?)
                """,nextId(),c.tenantId(),c.receiptNo(),c.idempotencyKey(),w.id,op.id,w.material,
                    c.warehouseCode(),c.lotNo(),c.quantity(),transactionId,c.actorUserId(),
                    Timestamp.from(c.receivedAt()),c.remark());
            return new FinishedGoodsReceiptReceipt(c.receiptNo(),"POSTED",w.no,w.material,c.warehouseCode(),
                c.lotNo(),c.quantity(),movement.transactionNo(),false);
        });
    }

    private FinishedGoodsReceiptReceipt findByKey(FinishedGoodsReceiptCommand c) {
        try{return jdbc.queryForObject("""
            SELECT r.receipt_no,r.receipt_status,w.work_order_no,r.material_code,r.warehouse_code,r.lot_no,
                   r.receipt_quantity,t.transaction_no
              FROM mom_finished_goods_receipt r JOIN mom_work_order w
                ON w.tenant_id=r.tenant_id AND w.id=r.work_order_id
              JOIN mom_inventory_transaction t ON t.tenant_id=r.tenant_id AND t.id=r.inventory_transaction_id
             WHERE r.tenant_id=? AND r.idempotency_key=?
            """,(rs,n)->new FinishedGoodsReceiptReceipt(rs.getString(1),rs.getString(2),rs.getString(3),
                rs.getString(4),rs.getString(5),rs.getString(6),rs.getBigDecimal(7),rs.getString(8),false),
            c.tenantId(),c.idempotencyKey());}
        catch(EmptyResultDataAccessException ex){return null;}
    }
    private FinishedGoodsReceiptReceipt findByKeyCurrent(FinishedGoodsReceiptCommand c) {
        try{return jdbc.queryForObject("""
            SELECT r.receipt_no,r.receipt_status,w.work_order_no,r.material_code,r.warehouse_code,r.lot_no,
                   r.receipt_quantity,t.transaction_no
              FROM mom_finished_goods_receipt r JOIN mom_work_order w
                ON w.tenant_id=r.tenant_id AND w.id=r.work_order_id
              JOIN mom_inventory_transaction t ON t.tenant_id=r.tenant_id AND t.id=r.inventory_transaction_id
             WHERE r.tenant_id=? AND r.idempotency_key=? FOR UPDATE
            """,(rs,n)->new FinishedGoodsReceiptReceipt(rs.getString(1),rs.getString(2),rs.getString(3),
                rs.getString(4),rs.getString(5),rs.getString(6),rs.getBigDecimal(7),rs.getString(8),false),
            c.tenantId(),c.idempotencyKey());}
        catch(EmptyResultDataAccessException ex){return null;}
    }
    private FinishedGoodsReceiptReceipt verifyReplay(FinishedGoodsReceiptCommand c,FinishedGoodsReceiptReceipt r) {
        if(!r.receiptNo().equals(c.receiptNo())||!r.workOrderNo().equals(c.workOrderNo())
            ||!r.materialCode().equals(lockWorkOrder(c.tenantId(),c.workOrderNo()).material)
            ||!r.warehouseCode().equals(c.warehouseCode())||!r.lotNo().equals(c.lotNo())
            ||r.quantity().compareTo(c.quantity())!=0)
            throw new InventoryReservationException("Finished goods receipt idempotency key was reused with a different payload");
        return new FinishedGoodsReceiptReceipt(r.receiptNo(),r.status(),r.workOrderNo(),r.materialCode(),
            r.warehouseCode(),r.lotNo(),r.quantity(),r.transactionNo(),true);
    }
    private WorkOrder lockWorkOrder(long tenant,String no) {
        try{return jdbc.queryForObject("""
            SELECT id,work_order_no,product_material_code,lot_no,work_order_status,completed_quantity
             FROM mom_work_order WHERE tenant_id=? AND work_order_no=? AND deleted=0 FOR UPDATE
            """,(rs,n)->new WorkOrder(rs.getLong(1),rs.getString(2),rs.getString(3),rs.getString(4),
                rs.getString(5),rs.getBigDecimal(6)),tenant,no);}
        catch(EmptyResultDataAccessException ex){throw new IllegalArgumentException("Work order not found in tenant");}
    }
    private long nextId(){long id=ids.getAsLong();if(id<=0)throw new IllegalStateException("ID supplier must return positive ID");return id;}
    private record WorkOrder(long id,String no,String material,String lotNo,String status,BigDecimal completed){}
    private record Operation(long id,int operationNo){}
    public record FinishedGoodsReceiptReceipt(String receiptNo,String status,String workOrderNo,String materialCode,
        String warehouseCode,String lotNo,BigDecimal quantity,String transactionNo,boolean replayed){}
}
