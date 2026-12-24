package com.mom.manufacturing.persistence.purchasing;

import com.mom.manufacturing.persistence.inventory.InventoryMovementCommand;
import com.mom.manufacturing.persistence.inventory.InventoryMovementReceipt;
import com.mom.manufacturing.persistence.inventory.JdbcInventoryMovementService;
import com.mom.manufacturing.persistence.material.MasterPage;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.function.LongSupplier;

/** Atomic purchase receiving: order quantities, receipt evidence and accepted stock post together. */
public final class JdbcPurchaseReceiptService {
    private final JdbcTemplate jdbc;
    private final TransactionTemplate transaction;
    private final LongSupplier idSupplier;
    private final Clock clock;
    private final JdbcInventoryMovementService inventory;

    public JdbcPurchaseReceiptService(DataSource dataSource,LongSupplier idSupplier,Clock clock,
            JdbcInventoryMovementService inventory) {
        Objects.requireNonNull(dataSource,"dataSource");
        jdbc=new JdbcTemplate(dataSource);
        transaction=new TransactionTemplate(new DataSourceTransactionManager(dataSource));
        this.idSupplier=Objects.requireNonNull(idSupplier,"idSupplier");
        this.clock=Objects.requireNonNull(clock,"clock");
        this.inventory=Objects.requireNonNull(inventory,"inventory");
    }

    public PurchaseReceiptReceipt post(PurchaseReceiptPostCommand command) {
        Objects.requireNonNull(command,"command");
        try {
            return transaction.execute(status -> {
                PurchaseReceiptReceipt replay=findByIdempotency(command.tenantId(),command.idempotencyKey());
                if(replay!=null) return replay(command,replay);
                OrderHeader order=lockOrder(command.tenantId(),command.purchaseOrderNo());
                if(!"RELEASED".equals(order.status)&&!"PARTIAL_RECEIVED".equals(order.status))
                    throw new IllegalStateException("Only RELEASED or PARTIAL_RECEIVED purchase orders can receive goods");
                List<PurchaseReceiptPostCommand.Line> lines=command.lines().stream()
                        .sorted(Comparator.comparingLong(PurchaseReceiptPostCommand.Line::purchaseOrderLineId)).toList();
                List<LockedLine> locked=new ArrayList<>();
                for(PurchaseReceiptPostCommand.Line line:lines) {
                    LockedLine poLine=lockOrderLine(command.tenantId(),order.id,line.purchaseOrderLineId());
                    BigDecimal remaining=poLine.ordered.subtract(poLine.received).subtract(poLine.rejected);
                    if(line.receivedQuantity().compareTo(remaining)>0)
                        throw new IllegalArgumentException("Receipt quantity exceeds remaining purchase order quantity for line "+poLine.lineNo);
                    locked.add(poLine);
                }
                long receiptId=nextId();
                jdbc.update("""
                        INSERT INTO mom_purchase_receipt
                          (id,tenant_id,receipt_no,purchase_order_id,receipt_status,received_at,received_by,
                           idempotency_key,remark,posted_at)
                        VALUES (?,?,?,?,'DRAFT',?,?,?, ?,NULL)
                        """,receiptId,command.tenantId(),command.receiptNo(),order.id,
                        Timestamp.from(command.receivedAt()),command.receivedBy(),command.idempotencyKey(),command.remark());

                int receiptLineNo=10;
                for(int i=0;i<lines.size();i++) {
                    PurchaseReceiptPostCommand.Line line=lines.get(i);
                    LockedLine poLine=locked.get(i);
                    Long inventoryTransactionId=null;
                    if(line.acceptedQuantity().signum()>0) {
                        String key=movementKey(command.receiptNo(),receiptLineNo);
                        String transactionNo=transactionNo(command.receiptNo(),receiptLineNo);
                        InventoryMovementReceipt movement=inventory.post(new InventoryMovementCommand(
                                command.tenantId(),transactionNo,key,poLine.materialCode,poLine.warehouseCode,
                                InventoryMovementCommand.Type.RECEIPT,line.acceptedQuantity(),
                                "PURCHASE_RECEIPT",command.receiptNo(),command.receivedBy(),line.remark()));
                        inventoryTransactionId=jdbc.queryForObject("""
                                SELECT id FROM mom_inventory_transaction
                                 WHERE tenant_id=? AND idempotency_key=?
                                """,Long.class,command.tenantId(),key);
                    }
                    long receiptLineId=nextId();
                    jdbc.update("""
                            INSERT INTO mom_purchase_receipt_line
                              (id,tenant_id,receipt_id,line_no,purchase_order_line_id,received_quantity,
                               accepted_quantity,rejected_quantity,inventory_transaction_id,remark)
                            VALUES (?,?,?,?,?,?,?,?,?,?)
                            """,receiptLineId,command.tenantId(),receiptId,receiptLineNo,poLine.id,
                            line.receivedQuantity(),line.acceptedQuantity(),line.rejectedQuantity(),inventoryTransactionId,line.remark());
                    BigDecimal received=poLine.received.add(line.acceptedQuantity());
                    BigDecimal rejected=poLine.rejected.add(line.rejectedQuantity());
                    String lineStatus=received.add(rejected).compareTo(poLine.ordered)>=0?"RECEIVED":"PARTIAL";
                    jdbc.update("""
                            UPDATE mom_purchase_order_line SET received_quantity=?,rejected_quantity=?,line_status=?
                             WHERE tenant_id=? AND id=?
                            """,received,rejected,lineStatus,command.tenantId(),poLine.id);
                    receiptLineNo+=10;
                }
                Integer open=jdbc.queryForObject("""
                        SELECT COUNT(*) FROM mom_purchase_order_line
                         WHERE tenant_id=? AND purchase_order_id=? AND received_quantity+rejected_quantity<ordered_quantity
                        """,Integer.class,command.tenantId(),order.id);
                String orderStatus=open!=null&&open==0?"RECEIVED":"PARTIAL_RECEIVED";
                jdbc.update("UPDATE mom_purchase_order SET order_status=? WHERE tenant_id=? AND id=?",
                        orderStatus,command.tenantId(),order.id);
                jdbc.update("UPDATE mom_purchase_receipt SET receipt_status='POSTED',posted_at=? WHERE tenant_id=? AND id=?",
                        Timestamp.from(clock.instant()),command.tenantId(),receiptId);
                return findByIdempotency(command.tenantId(),command.idempotencyKey());
            });
        } catch(DuplicateKeyException collision) {
            PurchaseReceiptReceipt prior=findByIdempotency(command.tenantId(),command.idempotencyKey());
            if(prior==null) throw collision;
            return replay(command,prior);
        }
    }

    public MasterPage<PurchaseReceiptReceipt> search(long tenantId,String purchaseOrderNo,String status,
            Instant from,Instant to,int pageNum,int pageSize) {
        if(tenantId<=0) throw new IllegalArgumentException("tenantId must be positive");
        if(purchaseOrderNo!=null&&purchaseOrderNo.length()>64) throw new IllegalArgumentException("purchaseOrderNo is too long");
        if(status!=null&&!status.isBlank()&&!java.util.Set.of("DRAFT","POSTED","CANCELLED").contains(status))
            throw new IllegalArgumentException("Unsupported purchase receipt status");
        if(from!=null&&to!=null&&to.isBefore(from)) throw new IllegalArgumentException("to must not be before from");
        if(pageNum<1) throw new IllegalArgumentException("pageNum must be positive");
        if(pageSize<1||pageSize>200) throw new IllegalArgumentException("pageSize must be between 1 and 200");
        StringBuilder where=new StringBuilder(" WHERE r.tenant_id=?");
        List<Object> args=new ArrayList<>(); args.add(tenantId);
        if(purchaseOrderNo!=null&&!purchaseOrderNo.isBlank()) { where.append(" AND p.purchase_order_no=?"); args.add(purchaseOrderNo); }
        if(status!=null&&!status.isBlank()) { where.append(" AND r.receipt_status=?"); args.add(status); }
        if(from!=null) { where.append(" AND r.received_at>=?"); args.add(Timestamp.from(from)); }
        if(to!=null) { where.append(" AND r.received_at<=?"); args.add(Timestamp.from(to)); }
        String fromSql=" FROM mom_purchase_receipt r JOIN mom_purchase_order p ON p.tenant_id=r.tenant_id AND p.id=r.purchase_order_id";
        Long total=jdbc.queryForObject("SELECT COUNT(*)"+fromSql+where,Long.class,args.toArray());
        List<Object> pageArgs=new ArrayList<>(args);
        pageArgs.add(pageSize); pageArgs.add(Math.multiplyExact((long)pageNum-1,pageSize));
        List<String> keys=jdbc.query("SELECT r.idempotency_key"+fromSql+where+
                " ORDER BY r.received_at DESC,r.receipt_no DESC,r.id DESC LIMIT ? OFFSET ?",
                (rs,n)->rs.getString(1),pageArgs.toArray());
        List<PurchaseReceiptReceipt> records=keys.stream().map(key->findByIdempotency(tenantId,key))
                .filter(Objects::nonNull).toList();
        return new MasterPage<>(records,total==null?0:total,pageNum,pageSize);
    }

    public PurchaseReceiptReceipt findByIdempotency(long tenantId,String key) {
        if(tenantId<=0) throw new IllegalArgumentException("tenantId must be positive");
        if(key==null||key.isBlank()||key.length()>128) throw new IllegalArgumentException("idempotencyKey is invalid");
        try {
            PurchaseReceiptReceipt header=jdbc.queryForObject("""
                    SELECT r.id,r.tenant_id,r.receipt_no,r.purchase_order_id,p.purchase_order_no,r.receipt_status,
                           r.received_at,r.received_by,r.idempotency_key,r.remark,r.posted_at
                      FROM mom_purchase_receipt r
                      JOIN mom_purchase_order p ON p.tenant_id=r.tenant_id AND p.id=r.purchase_order_id
                     WHERE r.tenant_id=? AND r.idempotency_key=?
                    """,(rs,n)->new PurchaseReceiptReceipt(rs.getLong("id"),rs.getLong("tenant_id"),
                    rs.getString("receipt_no"),rs.getLong("purchase_order_id"),rs.getString("purchase_order_no"),
                    rs.getString("receipt_status"),rs.getTimestamp("received_at").toInstant(),
                    nullableLong(rs,"received_by"),rs.getString("idempotency_key"),rs.getString("remark"),
                    rs.getTimestamp("posted_at")==null?null:rs.getTimestamp("posted_at").toInstant(),false,List.of()),
                    tenantId,key);
            List<PurchaseReceiptLineReceipt> lines=jdbc.query("""
                    SELECT id,line_no,purchase_order_line_id,received_quantity,accepted_quantity,rejected_quantity,
                           inventory_transaction_id,remark FROM mom_purchase_receipt_line
                     WHERE tenant_id=? AND receipt_id=? ORDER BY line_no
                    """,(rs,n)->new PurchaseReceiptLineReceipt(rs.getLong("id"),rs.getInt("line_no"),
                    rs.getLong("purchase_order_line_id"),rs.getBigDecimal("received_quantity"),
                    rs.getBigDecimal("accepted_quantity"),rs.getBigDecimal("rejected_quantity"),
                    nullableLong(rs,"inventory_transaction_id"),rs.getString("remark")),tenantId,header.id());
            return new PurchaseReceiptReceipt(header.id(),header.tenantId(),header.receiptNo(),header.purchaseOrderId(),
                    header.purchaseOrderNo(),header.receiptStatus(),header.receivedAt(),header.receivedBy(),
                    header.idempotencyKey(),header.remark(),header.postedAt(),false,lines);
        } catch(EmptyResultDataAccessException ex) { return null; }
    }

    private PurchaseReceiptReceipt replay(PurchaseReceiptPostCommand command,PurchaseReceiptReceipt prior) {
        if(!prior.receiptNo().equals(command.receiptNo())||!prior.purchaseOrderNo().equals(command.purchaseOrderNo())
                ||!prior.receivedAt().equals(command.receivedAt())||!Objects.equals(prior.receivedBy(),command.receivedBy())
                ||!Objects.equals(prior.remark(),command.remark())||prior.lines().size()!=command.lines().size())
            throw new IllegalArgumentException("Idempotency key was already used for a different receipt");
        for(PurchaseReceiptPostCommand.Line requested:command.lines()) {
            boolean match=prior.lines().stream().anyMatch(saved->saved.purchaseOrderLineId()==requested.purchaseOrderLineId()
                    &&saved.receivedQuantity().compareTo(requested.receivedQuantity())==0
                    &&saved.acceptedQuantity().compareTo(requested.acceptedQuantity())==0
                    &&saved.rejectedQuantity().compareTo(requested.rejectedQuantity())==0
                    &&Objects.equals(saved.remark(),requested.remark()));
            if(!match) throw new IllegalArgumentException("Idempotency key was already used for different receipt lines");
        }
        return new PurchaseReceiptReceipt(prior.id(),prior.tenantId(),prior.receiptNo(),prior.purchaseOrderId(),
                prior.purchaseOrderNo(),prior.receiptStatus(),prior.receivedAt(),prior.receivedBy(),
                prior.idempotencyKey(),prior.remark(),prior.postedAt(),true,prior.lines());
    }

    private OrderHeader lockOrder(long tenantId,String no) {
        return jdbc.queryForObject("""
                SELECT id,order_status FROM mom_purchase_order
                 WHERE tenant_id=? AND purchase_order_no=? AND deleted=0 FOR UPDATE
                """,(rs,n)->new OrderHeader(rs.getLong("id"),rs.getString("order_status")),tenantId,no);
    }
    private LockedLine lockOrderLine(long tenantId,long orderId,long lineId) {
        return jdbc.queryForObject("""
                SELECT id,line_no,material_code,warehouse_code,ordered_quantity,received_quantity,rejected_quantity
                  FROM mom_purchase_order_line
                 WHERE tenant_id=? AND purchase_order_id=? AND id=? FOR UPDATE
                """,(rs,n)->new LockedLine(rs.getLong("id"),rs.getInt("line_no"),rs.getString("material_code"),
                rs.getString("warehouse_code"),rs.getBigDecimal("ordered_quantity"),rs.getBigDecimal("received_quantity"),
                rs.getBigDecimal("rejected_quantity")),tenantId,orderId,lineId);
    }
    private static String movementKey(String receiptNo,int lineNo) {
        String key="PR:"+receiptNo+":"+lineNo;
        if(key.length()>128) throw new IllegalArgumentException("Receipt number is too long for movement idempotency key");
        return key;
    }
    private static String transactionNo(String receiptNo,int lineNo) {
        String no="PR-"+receiptNo+"-"+lineNo;
        if(no.length()>96) throw new IllegalArgumentException("Receipt number is too long for inventory transaction number");
        return no;
    }
    private long nextId() {
        long id=idSupplier.getAsLong();
        if(id<=0) throw new IllegalStateException("ID supplier must return a positive ID");
        return id;
    }
    private static Long nullableLong(java.sql.ResultSet rs,String col)throws java.sql.SQLException {
        long value=rs.getLong(col); return rs.wasNull()?null:value;
    }
    private record OrderHeader(long id,String status) { }
    private record LockedLine(long id,int lineNo,String materialCode,String warehouseCode,BigDecimal ordered,
            BigDecimal received,BigDecimal rejected) { }
}
