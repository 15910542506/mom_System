package com.mom.manufacturing.persistence.purchasing;

import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import com.mom.manufacturing.persistence.material.MasterPage;
import java.util.ArrayList;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Timestamp;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.function.LongSupplier;

/** Transactional tenant-scoped purchase order draft, release and retrieval. */
public final class JdbcPurchaseOrderService {
    private final JdbcTemplate jdbc;
    private final TransactionTemplate transaction;
    private final LongSupplier idSupplier;
    private final Clock clock;

    public JdbcPurchaseOrderService(DataSource dataSource,LongSupplier idSupplier,Clock clock) {
        Objects.requireNonNull(dataSource,"dataSource");
        jdbc=new JdbcTemplate(dataSource);
        transaction=new TransactionTemplate(new DataSourceTransactionManager(dataSource));
        this.idSupplier=Objects.requireNonNull(idSupplier,"idSupplier");
        this.clock=Objects.requireNonNull(clock,"clock");
    }

    public PurchaseOrderReceipt createDraft(PurchaseOrderDraftCommand command) {
        Objects.requireNonNull(command,"command");
        return transaction.execute(status -> {
            assertSupplierEnabled(command.tenantId(),command.supplierCode());
            BigDecimal total=BigDecimal.ZERO.setScale(4);
            for(PurchaseOrderDraftCommand.Line line:command.lines()) {
                assertMaterialEnabled(command.tenantId(),line.materialCode(),line.unitCode());
                assertWarehouseEnabled(command.tenantId(),line.warehouseCode());
                BigDecimal lineAmount=line.quantity().multiply(line.unitPrice()).setScale(4,RoundingMode.HALF_UP);
                if(lineAmount.precision()>20) throw new IllegalArgumentException("Purchase order line amount exceeds DECIMAL(20,4)");
                total=total.add(lineAmount);
                if(total.precision()>20) throw new IllegalArgumentException("Purchase order total exceeds DECIMAL(20,4)");
            }
            jdbc.update("""
                    INSERT INTO mom_purchase_order
                      (id,tenant_id,purchase_order_no,supplier_code,order_date,expected_date,order_status,
                       currency_code,exchange_rate,total_amount,buyer_user_id,remark,deleted)
                    VALUES (?,?,?,?,?,?,'DRAFT',?,?,?,?,?,0)
                    """,nextId(),command.tenantId(),command.purchaseOrderNo(),command.supplierCode(),
                    command.orderDate(),command.expectedDate(),command.currencyCode(),command.exchangeRate(),
                    total,command.buyerUserId(),command.remark());
            int lineNo=10;
            for(PurchaseOrderDraftCommand.Line line:command.lines()) {
                BigDecimal amount=line.quantity().multiply(line.unitPrice()).setScale(4,RoundingMode.HALF_UP);
                jdbc.update("""
                        INSERT INTO mom_purchase_order_line
                          (id,tenant_id,purchase_order_id,line_no,material_code,warehouse_code,ordered_quantity,
                           received_quantity,rejected_quantity,unit_code,unit_price,line_amount,expected_date,line_status,remark)
                        VALUES (?,?,?,?,?,?,?,0,0,?,?,?,?,'OPEN',?)
                        """,nextId(),command.tenantId(),findOrderId(command.tenantId(),command.purchaseOrderNo()),
                        lineNo,line.materialCode(),line.warehouseCode(),line.quantity(),line.unitCode(),
                        line.unitPrice(),amount,line.expectedDate()==null?command.expectedDate():line.expectedDate(),line.remark());
                lineNo+=10;
            }
            return find(command.tenantId(),command.purchaseOrderNo());
        });
    }

    public PurchaseOrderReceipt release(long tenantId,String purchaseOrderNo,long approverUserId) {
        requireTenant(tenantId); requireText(purchaseOrderNo,64,"purchaseOrderNo");
        if(approverUserId<=0) throw new IllegalArgumentException("approverUserId must be positive");
        return transaction.execute(status -> {
            OrderHeader header=lockHeader(tenantId,purchaseOrderNo);
            if(!"DRAFT".equals(header.status)) throw new IllegalStateException("Only DRAFT purchase orders can be released");
            Integer count=jdbc.queryForObject("""
                    SELECT COUNT(*) FROM mom_purchase_order_line
                     WHERE tenant_id=? AND purchase_order_id=?
                    """,Integer.class,tenantId,header.id);
            if(count==null||count==0) throw new IllegalStateException("Purchase order must contain at least one line");
            assertSupplierEnabled(tenantId,header.supplierCode);
            jdbc.query("""
                    SELECT material_code,warehouse_code,unit_code FROM mom_purchase_order_line
                     WHERE tenant_id=? AND purchase_order_id=? ORDER BY line_no FOR UPDATE
                    """,rs -> {
                assertMaterialEnabled(tenantId,rs.getString("material_code"),rs.getString("unit_code"));
                assertWarehouseEnabled(tenantId,rs.getString("warehouse_code"));
            },tenantId,header.id);
            int changed=jdbc.update("""
                    UPDATE mom_purchase_order
                       SET order_status='RELEASED',approved_by=?,approved_at=?
                     WHERE tenant_id=? AND id=? AND order_status='DRAFT' AND deleted=0
                    """,approverUserId,Timestamp.from(clock.instant()),tenantId,header.id);
            if(changed!=1) throw new IllegalStateException("Purchase order state changed concurrently");
            return find(tenantId,purchaseOrderNo);
        });
    }

    public MasterPage<PurchaseOrderReceipt> search(long tenantId,String keyword,String status,
            LocalDate from,LocalDate to,int pageNum,int pageSize) {
        requireTenant(tenantId);
        if(keyword!=null&&keyword.length()>128) throw new IllegalArgumentException("keyword exceeds 128 characters");
        if(status!=null&&!status.isBlank()&&!java.util.Set.of("DRAFT","RELEASED","PARTIAL_RECEIVED","RECEIVED","CANCELLED").contains(status))
            throw new IllegalArgumentException("Unsupported purchase order status");
        if(from!=null&&to!=null&&to.isBefore(from)) throw new IllegalArgumentException("to must not be before from");
        if(pageNum<1) throw new IllegalArgumentException("pageNum must be positive");
        if(pageSize<1||pageSize>200) throw new IllegalArgumentException("pageSize must be between 1 and 200");
        StringBuilder where=new StringBuilder(" WHERE tenant_id=? AND deleted=0");
        List<Object> args=new java.util.ArrayList<>(); args.add(tenantId);
        if(keyword!=null&&!keyword.isBlank()) {
            String pattern="%"+keyword.replace("!","!!").replace("%","!%").replace("_","!_")+"%";
            where.append(" AND (purchase_order_no LIKE ? ESCAPE '!' OR supplier_code LIKE ? ESCAPE '!')");
            args.add(pattern); args.add(pattern);
        }
        if(status!=null&&!status.isBlank()) { where.append(" AND order_status=?"); args.add(status); }
        if(from!=null) { where.append(" AND order_date>=?"); args.add(from); }
        if(to!=null) { where.append(" AND order_date<=?"); args.add(to); }
        Long total=jdbc.queryForObject("SELECT COUNT(*) FROM mom_purchase_order"+where,Long.class,args.toArray());
        List<Object> pageArgs=new java.util.ArrayList<>(args);
        pageArgs.add(pageSize); pageArgs.add(Math.multiplyExact((long)pageNum-1,pageSize));
        List<String> numbers=jdbc.query("SELECT purchase_order_no FROM mom_purchase_order"+where+
                " ORDER BY order_date DESC,purchase_order_no DESC,id DESC LIMIT ? OFFSET ?",
                (rs,n)->rs.getString(1),pageArgs.toArray());
        List<PurchaseOrderReceipt> records=numbers.stream().map(no->find(tenantId,no)).filter(Objects::nonNull).toList();
        return new MasterPage<>(records,total==null?0:total,pageNum,pageSize);
    }

    public PurchaseOrderReceipt find(long tenantId,String purchaseOrderNo) {
        requireTenant(tenantId); requireText(purchaseOrderNo,64,"purchaseOrderNo");
        try {
            PurchaseOrderReceipt header=jdbc.queryForObject("""
                    SELECT id,tenant_id,purchase_order_no,supplier_code,order_date,expected_date,order_status,
                           currency_code,exchange_rate,total_amount,buyer_user_id,approved_by,approved_at,remark
                      FROM mom_purchase_order WHERE tenant_id=? AND purchase_order_no=? AND deleted=0
                    """,(rs,n)->new PurchaseOrderReceipt(rs.getLong("id"),rs.getLong("tenant_id"),
                    rs.getString("purchase_order_no"),rs.getString("supplier_code"),rs.getDate("order_date").toLocalDate(),
                    rs.getDate("expected_date")==null?null:rs.getDate("expected_date").toLocalDate(),
                    rs.getString("order_status"),rs.getString("currency_code"),rs.getBigDecimal("exchange_rate"),
                    rs.getBigDecimal("total_amount"),nullableLong(rs,"buyer_user_id"),nullableLong(rs,"approved_by"),
                    rs.getTimestamp("approved_at")==null?null:rs.getTimestamp("approved_at").toInstant(),rs.getString("remark"),
                    List.of()),tenantId,purchaseOrderNo);
            List<PurchaseOrderLineReceipt> lines=jdbc.query("""
                    SELECT id,line_no,material_code,warehouse_code,ordered_quantity,received_quantity,rejected_quantity,
                           unit_code,unit_price,line_amount,expected_date,line_status,remark
                      FROM mom_purchase_order_line WHERE tenant_id=? AND purchase_order_id=? ORDER BY line_no
                    """,(rs,n)->new PurchaseOrderLineReceipt(rs.getLong("id"),rs.getInt("line_no"),
                    rs.getString("material_code"),rs.getString("warehouse_code"),rs.getBigDecimal("ordered_quantity"),
                    rs.getBigDecimal("received_quantity"),rs.getBigDecimal("rejected_quantity"),rs.getString("unit_code"),
                    rs.getBigDecimal("unit_price"),rs.getBigDecimal("line_amount"),
                    rs.getDate("expected_date")==null?null:rs.getDate("expected_date").toLocalDate(),
                    rs.getString("line_status"),rs.getString("remark")),tenantId,header.id());
            return new PurchaseOrderReceipt(header.id(),header.tenantId(),header.purchaseOrderNo(),header.supplierCode(),
                    header.orderDate(),header.expectedDate(),header.orderStatus(),header.currencyCode(),header.exchangeRate(),
                    header.totalAmount(),header.buyerUserId(),header.approvedBy(),header.approvedAt(),header.remark(),lines);
        } catch(EmptyResultDataAccessException ex) { return null; }
    }

    private void assertSupplierEnabled(long tenantId,String code) {
        String state;
        try { state=jdbc.queryForObject("SELECT supplier_status FROM mom_supplier WHERE tenant_id=? AND supplier_code=? AND deleted=0 FOR UPDATE",String.class,tenantId,code); }
        catch(EmptyResultDataAccessException ex) { throw new IllegalArgumentException("Supplier does not exist in the authenticated tenant"); }
        if(!"ENABLED".equals(state)) throw new IllegalStateException("Supplier is disabled");
    }
    private void assertMaterialEnabled(long tenantId,String code,String unitCode) {
        String state;
        String baseUnit;
        try {
            var material=jdbc.queryForMap("SELECT material_status,base_unit FROM mom_material WHERE tenant_id=? AND material_code=? AND deleted=0",tenantId,code);
            state=(String)material.get("material_status");
            baseUnit=(String)material.get("base_unit");
        } catch(EmptyResultDataAccessException ex) { throw new IllegalArgumentException("Material does not exist in the authenticated tenant: "+code); }
        if(!"ENABLED".equals(state)) throw new IllegalStateException("Material is disabled: "+code);
        if(!Objects.equals(baseUnit,unitCode)) throw new IllegalArgumentException("Purchase order unit must match material base unit: "+code);
    }
    private void assertWarehouseEnabled(long tenantId,String code) {
        String state;
        try { state=jdbc.queryForObject("SELECT warehouse_status FROM mom_warehouse WHERE tenant_id=? AND warehouse_code=? AND deleted=0",String.class,tenantId,code); }
        catch(EmptyResultDataAccessException ex) { throw new IllegalArgumentException("Warehouse does not exist in the authenticated tenant: "+code); }
        if(!"ENABLED".equals(state)) throw new IllegalStateException("Warehouse is disabled: "+code);
    }
    private OrderHeader lockHeader(long tenantId,String no) {
        return jdbc.queryForObject("""
                SELECT id,supplier_code,order_status FROM mom_purchase_order
                 WHERE tenant_id=? AND purchase_order_no=? AND deleted=0 FOR UPDATE
                """,(rs,n)->new OrderHeader(rs.getLong("id"),rs.getString("supplier_code"),rs.getString("order_status")),
                tenantId,no);
    }
    private long findOrderId(long tenantId,String no) {
        Long id=jdbc.queryForObject("SELECT id FROM mom_purchase_order WHERE tenant_id=? AND purchase_order_no=? AND deleted=0",Long.class,tenantId,no);
        if(id==null) throw new IllegalStateException("Inserted purchase order could not be read");
        return id;
    }
    private long nextId() {
        long id=idSupplier.getAsLong();
        if(id<=0) throw new IllegalStateException("ID supplier must return a positive ID");
        return id;
    }
    private static Long nullableLong(java.sql.ResultSet rs,String col)throws java.sql.SQLException {
        long value=rs.getLong(col); return rs.wasNull()?null:value;
    }
    private static void requireTenant(long id) { if(id<=0) throw new IllegalArgumentException("tenantId must be positive"); }
    private static void requireText(String value,int max,String field) {
        if(value==null||value.isBlank()||value.length()>max) throw new IllegalArgumentException(field+" is required and must not exceed "+max+" characters");
    }
    private record OrderHeader(long id,String supplierCode,String status) { }
}
