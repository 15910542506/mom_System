package com.mom.manufacturing.persistence.sales;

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
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.LongSupplier;

/** Atomic customer shipment posting: order quantities, batch stock and inventory ledger commit together. */
public final class JdbcSalesShipmentService {
    private final JdbcTemplate jdbc;
    private final TransactionTemplate tx;
    private final LongSupplier ids;
    private final Clock clock;
    private final JdbcInventoryMovementService movements;

    public JdbcSalesShipmentService(DataSource ds,LongSupplier ids,Clock clock,JdbcInventoryMovementService movements) {
        jdbc=new JdbcTemplate(Objects.requireNonNull(ds));
        tx=new TransactionTemplate(new DataSourceTransactionManager(ds));
        this.ids=Objects.requireNonNull(ids); this.clock=Objects.requireNonNull(clock);
        this.movements=Objects.requireNonNull(movements);
    }

    public SalesShipmentReceipt post(SalesShipmentCommand c) {
        Objects.requireNonNull(c);
        return tx.execute(status -> {
            SalesShipmentReceipt replay=findReplayCurrent(c);
            if(replay!=null) return replay;
            SalesOrder order=lockOrder(c.tenantId(),c.salesOrderNo());
            // Serialize on the sales order, then re-read the idempotency record using a
            // current read so concurrent retries return the committed shipment receipt.
            replay=findReplay(c);
            if(replay!=null) return replay;
            if(!"RELEASED".equals(order.status)&&!"PARTIAL_SHIPPED".equals(order.status))
                throw new InventoryReservationException("Sales order must be RELEASED or PARTIAL_SHIPPED before shipment");
            long shipmentId=nextId();
            jdbc.update("""
                INSERT INTO mom_sales_shipment
                  (id,tenant_id,shipment_no,idempotency_key,sales_order_id,shipment_status,
                   shipped_at,shipped_by,remark,posted_at)
                VALUES(?,?,?,?,?,'POSTED',?,?,?,?)
                """,shipmentId,c.tenantId(),c.shipmentNo(),c.idempotencyKey(),order.id,
                    Timestamp.from(c.shippedAt()),c.shippedBy(),c.remark(),Timestamp.from(clock.instant()));
            BigDecimal total=BigDecimal.ZERO;
            List<ShipmentLineReceipt> posted=new ArrayList<>();
            for(SalesShipmentCommand.Line line:c.lines()) {
                SalesOrderLine orderLine=lockOrderLine(c.tenantId(),order.id,line.salesOrderLineId());
                BigDecimal remaining=orderLine.ordered.subtract(orderLine.shipped);
                if(line.quantity().compareTo(remaining)>0)
                    throw new InventoryReservationException("Shipment exceeds remaining sales order line quantity");
                Integer material=jdbc.queryForObject("""
                    SELECT COUNT(*) FROM mom_material WHERE tenant_id=? AND material_code=?
                      AND material_status='ENABLED' AND deleted=0
                    """,Integer.class,c.tenantId(),orderLine.material);
                Integer warehouse=jdbc.queryForObject("""
                    SELECT COUNT(*) FROM mom_warehouse WHERE tenant_id=? AND warehouse_code=?
                      AND warehouse_status='ENABLED' AND deleted=0
                    """,Integer.class,c.tenantId(),line.warehouseCode());
                if(material==null||material!=1) throw new InventoryReservationException("Shipment material is missing or disabled");
                if(warehouse==null||warehouse!=1) throw new InventoryReservationException("Shipment warehouse is missing or disabled");
                String txnNo=c.shipmentNo()+"-"+line.lineNo();
                String key=c.shipmentNo()+":"+line.lineNo();
                InventoryMovementReceipt movement=movements.post(new InventoryMovementCommand(c.tenantId(),txnNo,key,
                    orderLine.material,line.warehouseCode(),InventoryMovementCommand.Type.ISSUE,line.quantity().negate(),
                    "SALES_SHIPMENT",c.shipmentNo(),c.shippedBy(),line.remark(),line.lotNo()));
                Long txnId=jdbc.queryForObject("SELECT id FROM mom_inventory_transaction WHERE tenant_id=? AND transaction_no=?",
                    Long.class,c.tenantId(),movement.transactionNo());
                BigDecimal shipped=orderLine.shipped.add(line.quantity());
                jdbc.update("""
                    UPDATE mom_sales_order_line SET shipped_quantity=?,line_status=?
                     WHERE tenant_id=? AND sales_order_id=? AND id=?
                    """,shipped,shipped.compareTo(orderLine.ordered)==0?"SHIPPED":"PARTIAL_SHIPPED",
                    c.tenantId(),order.id,line.salesOrderLineId());
                jdbc.update("""
                    INSERT INTO mom_sales_shipment_line
                      (id,tenant_id,shipment_id,sales_order_id,sales_order_line_id,line_no,
                       material_code,warehouse_code,lot_no,shipped_quantity,inventory_transaction_id,remark)
                    VALUES(?,?,?,?,?,?,?,?,?,?,?,?)
                    """,nextId(),c.tenantId(),shipmentId,order.id,line.salesOrderLineId(),line.lineNo(),
                        orderLine.material,line.warehouseCode(),line.lotNo(),line.quantity(),txnId,line.remark());
                total=total.add(line.quantity());
                posted.add(new ShipmentLineReceipt(line.lineNo(),line.salesOrderLineId(),orderLine.material,line.warehouseCode(),
                    line.lotNo(),line.quantity(),movement.transactionNo()));
            }
            Integer openLines=jdbc.queryForObject("""
                SELECT COUNT(*) FROM mom_sales_order_line
                 WHERE tenant_id=? AND sales_order_id=? AND line_status NOT IN ('SHIPPED','CLOSED')
                """,Integer.class,c.tenantId(),order.id);
            jdbc.update("""
                UPDATE mom_sales_order SET order_status=?
                 WHERE tenant_id=? AND id=?
                """,openLines==null||openLines==0?"SHIPPED":"PARTIAL_SHIPPED",c.tenantId(),order.id);
            return new SalesShipmentReceipt(c.shipmentNo(),c.salesOrderNo(),"POSTED",posted.size(),posted,false);
        });
    }

    private SalesShipmentReceipt findReplay(SalesShipmentCommand c) {
        try {
            ShipmentHeader h=jdbc.queryForObject("""
                SELECT s.id,s.shipment_no,o.sales_order_no,s.shipment_status
                  FROM mom_sales_shipment s JOIN mom_sales_order o
                    ON o.tenant_id=s.tenant_id AND o.id=s.sales_order_id
                 WHERE s.tenant_id=? AND s.idempotency_key=?
                """,(rs,n)->new ShipmentHeader(rs.getLong(1),rs.getString(2),rs.getString(3),rs.getString(4)),
                c.tenantId(),c.idempotencyKey());
            if(!h.shipmentNo.equals(c.shipmentNo())||!h.salesOrderNo.equals(c.salesOrderNo()))
                throw new InventoryReservationException("Sales shipment idempotency key was reused with a different order");
            List<ShipmentLineReceipt> lines=jdbc.query("""
                SELECT l.line_no,l.sales_order_line_id,l.material_code,l.warehouse_code,l.lot_no,l.shipped_quantity,t.transaction_no
                  FROM mom_sales_shipment_line l JOIN mom_inventory_transaction t
                    ON t.tenant_id=l.tenant_id AND t.id=l.inventory_transaction_id
                 WHERE l.tenant_id=? AND l.shipment_id=? ORDER BY l.line_no
                """,(rs,n)->new ShipmentLineReceipt(rs.getInt(1),rs.getLong(2),rs.getString(3),rs.getString(4),
                    rs.getString(5),rs.getBigDecimal(6),rs.getString(7)),c.tenantId(),h.id);
            if(lines.size()!=c.lines().size()) throw new InventoryReservationException("Sales shipment idempotency payload line count differs");
            BigDecimal total=BigDecimal.ZERO;
            for(int i=0;i<lines.size();i++) {
                ShipmentLineReceipt old=lines.get(i);
                SalesShipmentCommand.Line requested=c.lines().stream().filter(x->x.lineNo()==old.lineNo()).findFirst()
                    .orElseThrow(()->new InventoryReservationException("Sales shipment idempotency payload differs"));
                if(old.salesOrderLineId()!=requested.salesOrderLineId()
                    ||!old.warehouseCode().equals(requested.warehouseCode())||!old.lotNo().equals(requested.lotNo())
                    ||old.quantity().compareTo(requested.quantity())!=0)
                    throw new InventoryReservationException("Sales shipment idempotency key was reused with different lines");
                total=total.add(old.quantity());
            }
            return new SalesShipmentReceipt(h.shipmentNo,h.salesOrderNo,h.status,lines.size(),lines,true);
        } catch(EmptyResultDataAccessException ex) { return null; }
    }

    private SalesShipmentReceipt findReplayCurrent(SalesShipmentCommand c) {
        try {
            ShipmentHeader h=jdbc.queryForObject("""
                SELECT s.id,s.shipment_no,o.sales_order_no,s.shipment_status
                  FROM mom_sales_shipment s JOIN mom_sales_order o
                    ON o.tenant_id=s.tenant_id AND o.id=s.sales_order_id
                 WHERE s.tenant_id=? AND s.idempotency_key=? FOR UPDATE
                """,(rs,n)->new ShipmentHeader(rs.getLong(1),rs.getString(2),rs.getString(3),rs.getString(4)),
                c.tenantId(),c.idempotencyKey());
            if(!h.shipmentNo.equals(c.shipmentNo())||!h.salesOrderNo.equals(c.salesOrderNo()))
                throw new InventoryReservationException("Sales shipment idempotency key was reused with a different order");
            List<ShipmentLineReceipt> lines=jdbc.query("""
                SELECT l.line_no,l.sales_order_line_id,l.material_code,l.warehouse_code,l.lot_no,l.shipped_quantity,t.transaction_no
                  FROM mom_sales_shipment_line l JOIN mom_inventory_transaction t
                    ON t.tenant_id=l.tenant_id AND t.id=l.inventory_transaction_id
                 WHERE l.tenant_id=? AND l.shipment_id=? ORDER BY l.line_no FOR UPDATE
                """,(rs,n)->new ShipmentLineReceipt(rs.getInt(1),rs.getLong(2),rs.getString(3),rs.getString(4),
                    rs.getString(5),rs.getBigDecimal(6),rs.getString(7)),c.tenantId(),h.id);
            if(lines.size()!=c.lines().size()) throw new InventoryReservationException("Sales shipment idempotency payload line count differs");
            for(ShipmentLineReceipt old:lines) {
                SalesShipmentCommand.Line requested=c.lines().stream().filter(x->x.lineNo()==old.lineNo()).findFirst()
                    .orElseThrow(()->new InventoryReservationException("Sales shipment idempotency payload differs"));
                if(old.salesOrderLineId()!=requested.salesOrderLineId()
                    ||!old.warehouseCode().equals(requested.warehouseCode())||!old.lotNo().equals(requested.lotNo())
                    ||old.quantity().compareTo(requested.quantity())!=0)
                    throw new InventoryReservationException("Sales shipment idempotency key was reused with different lines");
            }
            return new SalesShipmentReceipt(h.shipmentNo,h.salesOrderNo,h.status,lines.size(),lines,true);
        } catch(EmptyResultDataAccessException ex) { return null; }
    }

    private SalesOrder lockOrder(long tenant,String no) {
        try{return jdbc.queryForObject("""
            SELECT id,order_status FROM mom_sales_order
             WHERE tenant_id=? AND sales_order_no=? AND deleted=0 FOR UPDATE
            """,(rs,n)->new SalesOrder(rs.getLong(1),rs.getString(2)),tenant,no);}
        catch(EmptyResultDataAccessException ex){throw new IllegalArgumentException("Sales order not found in tenant");}
    }
    private SalesOrderLine lockOrderLine(long tenant,long orderId,long lineId) {
        try{return jdbc.queryForObject("""
            SELECT id,material_code,ordered_quantity,shipped_quantity FROM mom_sales_order_line
             WHERE tenant_id=? AND sales_order_id=? AND id=? FOR UPDATE
            """,(rs,n)->new SalesOrderLine(rs.getLong(1),rs.getString(2),rs.getBigDecimal(3),rs.getBigDecimal(4)),
            tenant,orderId,lineId);}
        catch(EmptyResultDataAccessException ex){throw new IllegalArgumentException("Sales order line does not belong to the authenticated order");}
    }
    private long nextId(){long id=ids.getAsLong();if(id<=0)throw new IllegalStateException("ID supplier must return positive ID");return id;}
    private record SalesOrder(long id,String status){}
    private record SalesOrderLine(long id,String material,BigDecimal ordered,BigDecimal shipped){}
    private record ShipmentHeader(long id,String shipmentNo,String salesOrderNo,String status){}
    public record ShipmentLineReceipt(int lineNo,long salesOrderLineId,String materialCode,String warehouseCode,String lotNo,
        BigDecimal quantity,String transactionNo){}
    public record SalesShipmentReceipt(String shipmentNo,String salesOrderNo,String status,int lineCount,
        List<ShipmentLineReceipt> lines,boolean replayed){}
}
