package com.mom.manufacturing.persistence.inventory;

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

/**
 * Atomic work-order material requests. The request, lot balance, aggregate balance and
 * append-only inventory ledger are committed in one database transaction.
 */
public final class JdbcWorkOrderMaterialService {
    private final JdbcTemplate jdbc;
    private final TransactionTemplate tx;
    private final LongSupplier ids;
    private final Clock clock;

    public JdbcWorkOrderMaterialService(DataSource ds, LongSupplier ids, Clock clock) {
        this.jdbc = new JdbcTemplate(Objects.requireNonNull(ds));
        this.tx = new TransactionTemplate(new DataSourceTransactionManager(ds));
        this.ids = Objects.requireNonNull(ids);
        this.clock = Objects.requireNonNull(clock);
    }

    public RequestReceipt createDraft(WorkOrderMaterialRequestCommand c) {
        Objects.requireNonNull(c);
        return tx.execute(status -> {
            WorkOrder work = lockWork(c.tenantId(), c.workOrderNo());
            if (!"RELEASED".equals(work.status) && !"IN_PROGRESS".equals(work.status))
                throw new InventoryReservationException("Work order must be released before material movement");
            long operationId = jdbc.queryForObject("""
                SELECT id FROM mom_work_order_operation
                 WHERE tenant_id=? AND work_order_id=? AND operation_no=?
                """, Long.class, c.tenantId(), work.id, c.operationNo());
            String state = c.requestType() == WorkOrderMaterialRequestCommand.RequestType.SUPPLEMENT
                    ? "PENDING_APPROVAL" : "DRAFT";
            jdbc.update("""
                INSERT INTO mom_work_order_material_request
                  (id,tenant_id,request_no,request_type,request_status,work_order_id,
                   work_order_operation_id,requested_by,remark)
                VALUES (?,?,?,?,?,?,?,?,?)
                """, nextId(), c.tenantId(), c.requestNo(), c.requestType().name(), state,
                    work.id, operationId, c.requestedBy(), c.remark());
            for (var line : c.lines()) {
                validateEnabledMaterialAndWarehouse(c.tenantId(),line.materialCode(),line.warehouseCode());
                jdbc.update("""
                    INSERT INTO mom_work_order_material_request_line
                      (id,tenant_id,request_id,line_no,material_code,warehouse_code,lot_no,
                       requested_quantity,posted_quantity,remark)
                    VALUES (?,?,?,?,?,?,?,?,0,?)
                    """, nextId(), c.tenantId(), requestId(c.tenantId(), c.requestNo()),
                    line.lineNo(), line.materialCode(), line.warehouseCode(), line.lotNo(),
                    line.quantity(), line.remark());
            }
            return receipt(c.tenantId(), c.requestNo(), state);
        });
    }

    public RequestReceipt approveSupplement(long tenantId, String requestNo, long approverId, String reason) {
        requireTenant(tenantId);
        if (approverId <= 0 || reason == null || reason.isBlank() || reason.length() > 500)
            throw new IllegalArgumentException("approver and non-empty approval reason are required");
        return tx.execute(status -> {
            RequestHeader h = lockRequest(tenantId, requestNo);
            if (!"SUPPLEMENT".equals(h.type) || !"PENDING_APPROVAL".equals(h.status))
                throw new InventoryReservationException("Only pending supplement requests can be approved");
            jdbc.update("""
                UPDATE mom_work_order_material_request
                   SET request_status='APPROVED',approved_by=?,approved_at=?,approval_reason=?
                 WHERE tenant_id=? AND id=? AND request_status='PENDING_APPROVAL'
                """, approverId, Timestamp.from(clock.instant()), reason, tenantId, h.id);
            return receipt(tenantId, requestNo, "APPROVED");
        });
    }

    public RequestReceipt post(long tenantId, String requestNo, long actorUserId) {
        requireTenant(tenantId);
        if (actorUserId <= 0) throw new IllegalArgumentException("actorUserId must be positive");
        return tx.execute(status -> {
            RequestHeader h = lockRequest(tenantId, requestNo);
            if ("POSTED".equals(h.status)) return receipt(tenantId, requestNo, "POSTED");
            boolean supplement = "SUPPLEMENT".equals(h.type);
            if (supplement && !"APPROVED".equals(h.status))
                throw new InventoryReservationException("Supplement must be approved before posting");
            if (!supplement && !"DRAFT".equals(h.status))
                throw new InventoryReservationException("Only draft issue/return requests can be posted");

            WorkOrder work = lockWorkById(tenantId, h.workOrderId);
            List<RequestLine> lines = jdbc.query("""
                SELECT id,line_no,material_code,warehouse_code,lot_no,requested_quantity
                  FROM mom_work_order_material_request_line
                 WHERE tenant_id=? AND request_id=? ORDER BY line_no FOR UPDATE
                """, (rs,n) -> new RequestLine(rs.getLong(1),rs.getInt(2),rs.getString(3),
                    rs.getString(4),rs.getString(5),rs.getBigDecimal(6)), tenantId, h.id);
            for (RequestLine line : lines) {
                BigDecimal qty = line.quantity;
                if ("RETURN".equals(h.type)) {
                    BigDecimal netIssued = netIssued(tenantId, work.no, line.material, line.warehouse, line.lot);
                    if (qty.compareTo(netIssued) > 0)
                        throw new InventoryReservationException("Return quantity exceeds net issued quantity for lot " + line.lot);
                } else if (!supplement) {
                    BigDecimal allowed = allowedBomQuantity(tenantId, work.id, work.productionOrderId, work.planned, line.material);
                    BigDecimal alreadyIssued = netIssuedForWorkOrderMaterial(tenantId, work.no, line.material);
                    if (alreadyIssued.add(qty).compareTo(allowed) > 0)
                        throw new InventoryReservationException("Issue exceeds released BOM allowance; use approved supplement flow");
                }
                postLine(tenantId, h, work, line, actorUserId);
            }
            jdbc.update("""
                UPDATE mom_work_order_material_request
                   SET request_status='POSTED',posted_at=?
                 WHERE tenant_id=? AND id=?
                """, Timestamp.from(clock.instant()), tenantId, h.id);
            return receipt(tenantId, requestNo, "POSTED");
        });
    }

    private void postLine(long tenant, RequestHeader h, WorkOrder work, RequestLine line, long actor) {
        String key = h.no + ":" + line.lineNo;
        String txnNo = h.no + "-" + line.lineNo;
        jdbc.update("""
            INSERT INTO mom_inventory_idempotency_lock(id,tenant_id,idempotency_key)
            VALUES(?,?,?) ON DUPLICATE KEY UPDATE id=id
            """, nextId(), tenant, key);
        ExistingMovement prior = null;
        try {
            prior = jdbc.queryForObject("""
                SELECT id,transaction_no,material_code,warehouse_code,lot_no,transaction_type,quantity_delta,
                       source_document_type,source_document_no,work_order_no,operation_no
                  FROM mom_inventory_transaction WHERE tenant_id=? AND idempotency_key=? FOR UPDATE
                """,(rs,n)->new ExistingMovement(rs.getLong(1),rs.getString(2),rs.getString(3),rs.getString(4),
                    rs.getString(5),rs.getString(6),rs.getBigDecimal(7),rs.getString(8),rs.getString(9),
                    rs.getString(10),rs.getInt(11)),tenant,key);
        } catch (EmptyResultDataAccessException ignored) { }
        if (prior != null) {
            BigDecimal expectedDelta="RETURN".equals(h.type)?line.quantity:line.quantity.negate();
            String expectedType="RETURN".equals(h.type)?"RETURN":"ISSUE";
            if (!prior.transactionNo.equals(txnNo) || !prior.material.equals(line.material)
                    || !prior.warehouse.equals(line.warehouse) || !Objects.equals(prior.lot,line.lot)
                    || !prior.type.equals(expectedType) || prior.delta.compareTo(expectedDelta)!=0
                    || !"WORK_ORDER_MATERIAL".equals(prior.sourceType) || !h.no.equals(prior.sourceNo)
                    || !work.no.equals(prior.workOrderNo) || prior.operationNo!=h.operationNo)
                throw new InventoryReservationException("Inventory idempotency key is already bound to a different material movement");
            jdbc.update("""
                UPDATE mom_work_order_material_request_line
                   SET posted_quantity=requested_quantity,inventory_transaction_id=?
                 WHERE tenant_id=? AND id=?
                """,prior.id,tenant,line.id);
            return;
        }
        jdbc.update("""
            INSERT INTO mom_inventory_balance(id,tenant_id,material_code,warehouse_code,
                on_hand_quantity,reserved_quantity,safety_stock_quantity,row_version)
            VALUES(?,?,?, ?,0,0,0,0) ON DUPLICATE KEY UPDATE id=id
            """, nextId(), tenant, line.material, line.warehouse);
        Balance aggregate = jdbc.queryForObject("""
            SELECT on_hand_quantity,reserved_quantity,safety_stock_quantity,row_version
              FROM mom_inventory_balance WHERE tenant_id=? AND material_code=? AND warehouse_code=? FOR UPDATE
            """, (rs,n)->new Balance(rs.getBigDecimal(1),rs.getBigDecimal(2),rs.getBigDecimal(3),rs.getLong(4)),
            tenant,line.material,line.warehouse);
        LotBalance lot = jdbc.queryForObject("""
            SELECT on_hand_quantity,row_version FROM mom_inventory_lot_balance
             WHERE tenant_id=? AND material_code=? AND warehouse_code=? AND lot_no=? FOR UPDATE
            """, (rs,n)->new LotBalance(rs.getBigDecimal(1),rs.getLong(2)),
            tenant,line.material,line.warehouse,line.lot);
        boolean returning = "RETURN".equals(h.type);
        BigDecimal delta = returning ? line.quantity : line.quantity.negate();
        BigDecimal newAggregate = aggregate.onHand.add(delta);
        BigDecimal newLot = lot.onHand.add(delta);
        if (newLot.signum() < 0 || newAggregate.signum() < 0 || newAggregate.compareTo(aggregate.reserved) < 0)
            throw new InventoryReservationException("Insufficient lot/available stock for material " + line.material);
        if (!returning) {
            BigDecimal available = aggregate.onHand.subtract(aggregate.reserved).subtract(aggregate.safety).max(BigDecimal.ZERO);
            if (line.quantity.compareTo(available) > 0)
                throw new InventoryReservationException("Issue exceeds available stock after reservations and safety stock");
        }
        jdbc.update("""
            UPDATE mom_inventory_balance SET on_hand_quantity=?,row_version=row_version+1
             WHERE tenant_id=? AND material_code=? AND warehouse_code=? AND row_version=?
            """,newAggregate,tenant,line.material,line.warehouse,aggregate.version);
        jdbc.update("""
            UPDATE mom_inventory_lot_balance SET on_hand_quantity=?,row_version=row_version+1
             WHERE tenant_id=? AND material_code=? AND warehouse_code=? AND lot_no=? AND row_version=?
            """,newLot,tenant,line.material,line.warehouse,line.lot,lot.version);
        jdbc.update("""
            INSERT INTO mom_inventory_transaction
              (id,tenant_id,transaction_no,idempotency_key,material_code,warehouse_code,lot_no,
               transaction_type,quantity_delta,source_document_type,source_document_no,work_order_no,
               operation_no,occurred_at,actor_user_id,remark)
            VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)
            """,nextId(),tenant,txnNo,key,line.material,line.warehouse,line.lot,
                returning?"RETURN":"ISSUE",delta,"WORK_ORDER_MATERIAL",h.no,work.no,h.operationNo,
                Timestamp.from(clock.instant()),actor,"Request "+h.no);
        jdbc.update("""
            UPDATE mom_work_order_material_request_line SET posted_quantity=requested_quantity,
              inventory_transaction_id=(SELECT id FROM mom_inventory_transaction WHERE tenant_id=? AND idempotency_key=?)
             WHERE tenant_id=? AND id=?
            """,tenant,key,tenant,line.id);
    }

    private BigDecimal allowedBomQuantity(long tenant,long workId,long productionId,BigDecimal workQty,String material) {
        BigDecimal perUnit = jdbc.queryForObject("""
            SELECT SUM(bl.required_quantity * (1 + bl.scrap_rate))
              FROM mom_production_order po JOIN mom_bom_line bl
                ON bl.tenant_id=po.tenant_id AND bl.bom_id=po.bom_id
             WHERE po.tenant_id=? AND po.id=? AND bl.component_material_code=?
            """,BigDecimal.class,tenant,productionId,material);
        if (perUnit == null) throw new InventoryReservationException("Material is not in the released production BOM");
        return perUnit.multiply(workQty);
    }

    private void validateEnabledMaterialAndWarehouse(long tenant,String material,String warehouse) {
        Integer materialCount=jdbc.queryForObject("""
            SELECT COUNT(*) FROM mom_material
             WHERE tenant_id=? AND material_code=? AND material_status='ENABLED' AND deleted=0
            """,Integer.class,tenant,material);
        Integer warehouseCount=jdbc.queryForObject("""
            SELECT COUNT(*) FROM mom_warehouse
             WHERE tenant_id=? AND warehouse_code=? AND warehouse_status='ENABLED' AND deleted=0
            """,Integer.class,tenant,warehouse);
        if(materialCount==null||materialCount!=1) throw new InventoryReservationException("Material is not enabled in this tenant: "+material);
        if(warehouseCount==null||warehouseCount!=1) throw new InventoryReservationException("Warehouse is not enabled in this tenant: "+warehouse);
    }

    private BigDecimal netIssuedForWorkOrderMaterial(long tenant,String workNo,String material) {
        BigDecimal qty=jdbc.queryForObject("""
            SELECT COALESCE(SUM(-quantity_delta),0) FROM mom_inventory_transaction
             WHERE tenant_id=? AND work_order_no=? AND material_code=?
               AND transaction_type IN ('ISSUE','RETURN')
            """,BigDecimal.class,tenant,workNo,material);
        return qty==null?BigDecimal.ZERO:qty;
    }

    private BigDecimal netIssued(long tenant,String workNo,String material,String warehouse,String lot) {
        BigDecimal qty=jdbc.queryForObject("""
            SELECT COALESCE(SUM(-quantity_delta),0) FROM mom_inventory_transaction
             WHERE tenant_id=? AND work_order_no=? AND material_code=? AND warehouse_code=? AND lot_no=?
               AND transaction_type IN ('ISSUE','RETURN')
            """,BigDecimal.class,tenant,workNo,material,warehouse,lot);
        return qty == null ? BigDecimal.ZERO : qty;
    }

    private RequestReceipt receipt(long tenant,String no,String state) {
        return new RequestReceipt(no,state,jdbc.queryForObject("""
            SELECT COUNT(*) FROM mom_work_order_material_request_line l
             JOIN mom_work_order_material_request h ON h.tenant_id=l.tenant_id AND h.id=l.request_id
             WHERE h.tenant_id=? AND h.request_no=?
            """,Integer.class,tenant,no));
    }
    private RequestHeader lockRequest(long tenant,String no) {
        try { return jdbc.queryForObject("""
            SELECT id,request_no,request_type,request_status,work_order_id,
                   (SELECT operation_no FROM mom_work_order_operation o
                     WHERE o.tenant_id=r.tenant_id AND o.work_order_id=r.work_order_id
                       AND o.id=r.work_order_operation_id) operation_no
              FROM mom_work_order_material_request r
             WHERE tenant_id=? AND request_no=? FOR UPDATE
            """,(rs,n)->new RequestHeader(rs.getLong(1),rs.getString(2),rs.getString(3),rs.getString(4),
                rs.getLong(5),rs.getInt(6)),tenant,no); }
        catch(EmptyResultDataAccessException ex){throw new IllegalArgumentException("Material request not found in tenant");}
    }
    private WorkOrder lockWork(long tenant,String no) {
        try{return jdbc.queryForObject("""
            SELECT id,production_order_id,work_order_no,work_order_status,planned_quantity
              FROM mom_work_order WHERE tenant_id=? AND work_order_no=? AND deleted=0 FOR UPDATE
            """,(rs,n)->new WorkOrder(rs.getLong(1),rs.getLong(2),rs.getString(3),rs.getString(4),rs.getBigDecimal(5)),tenant,no);}
        catch(EmptyResultDataAccessException ex){throw new IllegalArgumentException("Work order not found in tenant");}
    }
    private WorkOrder lockWorkById(long tenant,long id) {
        try{return jdbc.queryForObject("""
            SELECT id,production_order_id,work_order_no,work_order_status,planned_quantity
              FROM mom_work_order WHERE tenant_id=? AND id=? AND deleted=0 FOR UPDATE
            """,(rs,n)->new WorkOrder(rs.getLong(1),rs.getLong(2),rs.getString(3),rs.getString(4),rs.getBigDecimal(5)),tenant,id);}
        catch(EmptyResultDataAccessException ex){throw new IllegalArgumentException("Work order not found in tenant");}
    }
    private long requestId(long tenant,String no){return jdbc.queryForObject("SELECT id FROM mom_work_order_material_request WHERE tenant_id=? AND request_no=?",Long.class,tenant,no);}
    private long nextId(){long v=ids.getAsLong();if(v<=0)throw new IllegalStateException("ID supplier must return positive ID");return v;}
    private static void requireTenant(long t){if(t<=0)throw new IllegalArgumentException("tenantId must be positive");}
    private record WorkOrder(long id,long productionOrderId,String no,String status,BigDecimal planned){}
    private record RequestHeader(long id,String no,String type,String status,long workOrderId,int operationNo){}
    private record RequestLine(long id,int lineNo,String material,String warehouse,String lot,BigDecimal quantity){}
    private record Balance(BigDecimal onHand,BigDecimal reserved,BigDecimal safety,long version){}
    private record LotBalance(BigDecimal onHand,long version){}
    private record ExistingMovement(long id,String transactionNo,String material,String warehouse,String lot,
            String type,BigDecimal delta,String sourceType,String sourceNo,String workOrderNo,int operationNo){}
    public record RequestReceipt(String requestNo,String status,int lineCount){}
}
