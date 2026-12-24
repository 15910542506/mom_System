package com.mom.manufacturing.persistence.sales;

import com.mom.manufacturing.persistence.material.MasterPage;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import javax.sql.DataSource;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Timestamp;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.LongSupplier;

/** Tenant-scoped transactional sales order lifecycle. */
public final class JdbcSalesOrderService {
    private static final Set<String> STATUSES=Set.of("DRAFT","CONFIRMED","RELEASED","PARTIAL_SHIPPED","SHIPPED","CANCELLED");
    private final JdbcTemplate jdbc;
    private final TransactionTemplate tx;
    private final LongSupplier ids;
    private final Clock clock;

    public JdbcSalesOrderService(DataSource ds,LongSupplier ids,Clock clock) {
        jdbc=new JdbcTemplate(Objects.requireNonNull(ds,"dataSource"));
        tx=new TransactionTemplate(new DataSourceTransactionManager(ds));
        this.ids=Objects.requireNonNull(ids,"idSupplier");
        this.clock=Objects.requireNonNull(clock,"clock");
    }

    public SalesOrderReceipt createDraft(SalesOrderDraftCommand c) {
        Objects.requireNonNull(c,"command");
        return tx.execute(status -> {
            assertCustomerEnabled(c.tenantId(),c.customerCode());
            BigDecimal total=BigDecimal.ZERO.setScale(4);
            for(var line:c.lines()) {
                assertMaterialEnabled(c.tenantId(),line.materialCode(),line.unitCode());
                BigDecimal amount=line.quantity().multiply(line.unitPrice()).setScale(4,RoundingMode.HALF_UP);
                if(amount.precision()>20) throw new IllegalArgumentException("line amount exceeds DECIMAL(20,4)");
                total=total.add(amount);
                if(total.precision()>20) throw new IllegalArgumentException("order total exceeds DECIMAL(20,4)");
                if(line.requestedDeliveryDate()!=null&&line.requestedDeliveryDate().isBefore(c.orderDate()))
                    throw new IllegalArgumentException("line requestedDeliveryDate must not be before orderDate");
            }
            long orderId=nextId();
            jdbc.update("""
                INSERT INTO mom_sales_order(id,tenant_id,sales_order_no,customer_code,order_date,
                  requested_delivery_date,order_status,currency_code,total_amount,remark,deleted)
                VALUES (?,?,?,?,?,?,'DRAFT',?,?,?,0)
                """,orderId,c.tenantId(),c.salesOrderNo(),c.customerCode(),c.orderDate(),
                    c.requestedDeliveryDate(),c.currencyCode(),total,c.remark());
            int lineNo=10;
            for(var line:c.lines()) {
                BigDecimal amount=line.quantity().multiply(line.unitPrice()).setScale(4,RoundingMode.HALF_UP);
                jdbc.update("""
                    INSERT INTO mom_sales_order_line(id,tenant_id,sales_order_id,line_no,material_code,
                      ordered_quantity,shipped_quantity,unit_code,unit_price,line_amount,requested_delivery_date,line_status,remark)
                    VALUES (?,?,?,?,?,?,0,?,?,?,?, 'OPEN',?)
                    """,nextId(),c.tenantId(),orderId,lineNo,line.materialCode(),line.quantity(),line.unitCode(),
                    line.unitPrice(),amount,line.requestedDeliveryDate()==null?c.requestedDeliveryDate():line.requestedDeliveryDate(),
                    line.remark());
                lineNo+=10;
            }
            return find(c.tenantId(),c.salesOrderNo());
        });
    }

    public SalesOrderReceipt confirm(long tenantId,String no) {
        return transition(tenantId,no,"DRAFT","CONFIRMED");
    }
    public SalesOrderReceipt release(long tenantId,String no) {
        return transition(tenantId,no,"CONFIRMED","RELEASED");
    }
    public SalesOrderReceipt cancel(long tenantId,String no) {
        requireTenant(tenantId); requireText(no,64,"salesOrderNo");
        return tx.execute(status -> {
            Header h=lock(tenantId,no);
            if(!Set.of("DRAFT","CONFIRMED").contains(h.status))
                throw new IllegalStateException("Only DRAFT or CONFIRMED sales orders can be cancelled");
            jdbc.update("UPDATE mom_sales_order SET order_status='CANCELLED' WHERE tenant_id=? AND id=? AND deleted=0",tenantId,h.id);
            return find(tenantId,no);
        });
    }
    private SalesOrderReceipt transition(long tenantId,String no,String from,String to) {
        requireTenant(tenantId); requireText(no,64,"salesOrderNo");
        return tx.execute(status -> {
            Header h=lock(tenantId,no);
            if(!from.equals(h.status)) throw new IllegalStateException("Only "+from+" sales orders can transition to "+to);
            Integer count=jdbc.queryForObject("SELECT COUNT(*) FROM mom_sales_order_line WHERE tenant_id=? AND sales_order_id=?",
                    Integer.class,tenantId,h.id);
            if(count==null||count==0) throw new IllegalStateException("Sales order must contain at least one line");
            assertCustomerEnabled(tenantId,h.customerCode);
            jdbc.query("""
                SELECT material_code,unit_code FROM mom_sales_order_line
                 WHERE tenant_id=? AND sales_order_id=? ORDER BY line_no FOR UPDATE
                """,(org.springframework.jdbc.core.RowCallbackHandler) rs ->
                    assertMaterialEnabled(tenantId,rs.getString("material_code"),rs.getString("unit_code")),
                tenantId,h.id);
            jdbc.update("UPDATE mom_sales_order SET order_status=? WHERE tenant_id=? AND id=? AND order_status=? AND deleted=0",
                    to,tenantId,h.id,from);
            return find(tenantId,no);
        });
    }

    public SalesOrderReceipt find(long tenantId,String no) {
        requireTenant(tenantId); requireText(no,64,"salesOrderNo");
        List<SalesOrderReceipt> rows=jdbc.query("""
            SELECT id,tenant_id,sales_order_no,customer_code,order_date,requested_delivery_date,order_status,
                   currency_code,total_amount,remark FROM mom_sales_order
             WHERE tenant_id=? AND sales_order_no=? AND deleted=0
            """,(rs,n)->new SalesOrderReceipt(rs.getLong("id"),rs.getLong("tenant_id"),rs.getString("sales_order_no"),
                rs.getString("customer_code"),rs.getDate("order_date").toLocalDate(),
                rs.getDate("requested_delivery_date")==null?null:rs.getDate("requested_delivery_date").toLocalDate(),
                rs.getString("order_status"),rs.getString("currency_code"),rs.getBigDecimal("total_amount"),
                rs.getString("remark"),List.of()),tenantId,no);
        if(rows.isEmpty()) return null;
        SalesOrderReceipt h=rows.get(0);
        List<SalesOrderLineReceipt> lines=jdbc.query("""
            SELECT id,line_no,material_code,ordered_quantity,shipped_quantity,unit_code,unit_price,line_amount,
                   requested_delivery_date,line_status,remark FROM mom_sales_order_line
             WHERE tenant_id=? AND sales_order_id=? ORDER BY line_no,id
            """,(rs,n)->new SalesOrderLineReceipt(rs.getLong("id"),rs.getInt("line_no"),rs.getString("material_code"),
                rs.getBigDecimal("ordered_quantity"),rs.getBigDecimal("shipped_quantity"),rs.getString("unit_code"),
                rs.getBigDecimal("unit_price"),rs.getBigDecimal("line_amount"),
                rs.getDate("requested_delivery_date")==null?null:rs.getDate("requested_delivery_date").toLocalDate(),
                rs.getString("line_status"),rs.getString("remark")),tenantId,h.id());
        return new SalesOrderReceipt(h.id(),h.tenantId(),h.salesOrderNo(),h.customerCode(),h.orderDate(),
                h.requestedDeliveryDate(),h.orderStatus(),h.currencyCode(),h.totalAmount(),h.remark(),lines);
    }

    public MasterPage<SalesOrderReceipt> search(long tenantId,String keyword,String status,LocalDate from,LocalDate to,
            int pageNum,int pageSize) {
        requireTenant(tenantId);
        if(keyword!=null&&keyword.length()>128) throw new IllegalArgumentException("keyword exceeds 128 characters");
        if(status!=null&&!status.isBlank()&&!STATUSES.contains(status)) throw new IllegalArgumentException("Unsupported sales order status");
        if(from!=null&&to!=null&&to.isBefore(from)) throw new IllegalArgumentException("to must not be before from");
        if(pageNum<1) throw new IllegalArgumentException("pageNum must be positive");
        if(pageSize<1||pageSize>200) throw new IllegalArgumentException("pageSize must be between 1 and 200");
        StringBuilder where=new StringBuilder(" WHERE tenant_id=? AND deleted=0");
        List<Object> args=new ArrayList<>(); args.add(tenantId);
        if(keyword!=null&&!keyword.isBlank()) {
            String pattern="%"+keyword.replace("!","!!").replace("%","!%").replace("_","!_")+"%";
            where.append(" AND (sales_order_no LIKE ? ESCAPE '!' OR customer_code LIKE ? ESCAPE '!')");
            args.add(pattern);args.add(pattern);
        }
        if(status!=null&&!status.isBlank()) {where.append(" AND order_status=?");args.add(status);}
        if(from!=null){where.append(" AND order_date>=?");args.add(from);}
        if(to!=null){where.append(" AND order_date<=?");args.add(to);}
        Long total=jdbc.queryForObject("SELECT COUNT(*) FROM mom_sales_order"+where,Long.class,args.toArray());
        List<Object> pageArgs=new ArrayList<>(args);pageArgs.add(pageSize);pageArgs.add(Math.multiplyExact((long)pageNum-1,pageSize));
        List<String> numbers=jdbc.query("SELECT sales_order_no FROM mom_sales_order"+where+
                " ORDER BY order_date DESC,sales_order_no DESC,id DESC LIMIT ? OFFSET ?",
                (rs,n)->rs.getString(1),pageArgs.toArray());
        List<SalesOrderReceipt> rows=numbers.stream().map(no->find(tenantId,no)).toList();
        return new MasterPage<>(rows,total==null?0:total,pageNum,pageSize);
    }

    private Header lock(long tenantId,String no) {
        try{return jdbc.queryForObject("""
            SELECT id,customer_code,order_status FROM mom_sales_order
             WHERE tenant_id=? AND sales_order_no=? AND deleted=0 FOR UPDATE
            """,(rs,n)->new Header(rs.getLong(1),rs.getString(2),rs.getString(3)),tenantId,no);}
        catch(EmptyResultDataAccessException ex){throw new IllegalArgumentException("Sales order does not exist in authenticated tenant");}
    }
    private void assertCustomerEnabled(long tenantId,String code) {
        Integer n=jdbc.queryForObject("SELECT COUNT(*) FROM mom_customer WHERE tenant_id=? AND customer_code=? AND customer_status='ENABLED' AND deleted=0",
                Integer.class,tenantId,code);
        if(n==null||n!=1) throw new IllegalArgumentException("Customer is missing or disabled in authenticated tenant");
    }
    private void assertMaterialEnabled(long tenantId,String code,String unit) {
        List<String> rows=jdbc.query("SELECT base_unit FROM mom_material WHERE tenant_id=? AND material_code=? AND material_status='ENABLED' AND deleted=0",
                (rs,n)->rs.getString(1),tenantId,code);
        if(rows.size()!=1) throw new IllegalArgumentException("Material is missing or disabled in authenticated tenant");
        if(!unit.equals(rows.get(0))) throw new IllegalArgumentException("Sales order unit must match material base unit");
    }
    private long nextId(){long id=ids.getAsLong();if(id<=0)throw new IllegalStateException("ID supplier must return positive ID");return id;}
    private static void requireTenant(long id){if(id<=0)throw new IllegalArgumentException("tenantId must be positive");}
    private static void requireText(String v,int max,String f){if(v==null||v.isBlank()||v.length()>max)throw new IllegalArgumentException(f+" is required and must not exceed "+max+" characters");}
    private record Header(long id,String customerCode,String status){}
}
