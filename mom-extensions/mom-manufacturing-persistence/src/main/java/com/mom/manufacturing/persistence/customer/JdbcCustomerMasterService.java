package com.mom.manufacturing.persistence.customer;

import com.mom.manufacturing.persistence.material.MasterPage;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import javax.sql.DataSource;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.LongSupplier;

/** Tenant-scoped customer master CRUD and paginated search. */
public final class JdbcCustomerMasterService {
    private static final Set<String> STATUSES=Set.of("ENABLED","DISABLED");
    private final JdbcTemplate jdbc;
    private final LongSupplier idSupplier;

    public JdbcCustomerMasterService(DataSource dataSource,LongSupplier idSupplier) {
        jdbc=new JdbcTemplate(Objects.requireNonNull(dataSource,"dataSource"));
        this.idSupplier=Objects.requireNonNull(idSupplier,"idSupplier");
    }

    public CustomerReceipt findByCode(long tenantId,String code) {
        requireTenant(tenantId); requireText(code,64,"customerCode");
        try {
            return jdbc.queryForObject("""
                    SELECT id,tenant_id,customer_code,customer_name,customer_status,region,credit_days,
                           contact_name,contact_phone,email,address,remark
                      FROM mom_customer WHERE tenant_id=? AND customer_code=? AND deleted=0
                    """,(rs,n)->map(rs),tenantId,code);
        } catch(EmptyResultDataAccessException ex) { return null; }
    }

    public MasterPage<CustomerReceipt> search(long tenantId,String keyword,String status,int pageNum,int pageSize) {
        requireTenant(tenantId);
        if(keyword!=null&&keyword.length()>128) throw new IllegalArgumentException("keyword exceeds 128 characters");
        if(status!=null&&!status.isBlank()&&!STATUSES.contains(status)) throw new IllegalArgumentException("Unsupported customer status");
        validatePage(pageNum,pageSize);
        StringBuilder where=new StringBuilder(" WHERE tenant_id=? AND deleted=0");
        List<Object> args=new ArrayList<>(); args.add(tenantId);
        if(keyword!=null&&!keyword.isBlank()) {
            String pattern="%"+keyword.replace("!","!!").replace("%","!%").replace("_","!_")+"%";
            where.append(" AND (customer_code LIKE ? ESCAPE '!' OR customer_name LIKE ? ESCAPE '!' OR region LIKE ? ESCAPE '!')");
            args.add(pattern); args.add(pattern); args.add(pattern);
        }
        if(status!=null&&!status.isBlank()) { where.append(" AND customer_status=?"); args.add(status); }
        Long total=jdbc.queryForObject("SELECT COUNT(*) FROM mom_customer"+where,Long.class,args.toArray());
        List<Object> pageArgs=new ArrayList<>(args); pageArgs.add(pageSize);
        pageArgs.add(Math.multiplyExact((long)pageNum-1,pageSize));
        List<CustomerReceipt> records=jdbc.query("""
                SELECT id,tenant_id,customer_code,customer_name,customer_status,region,credit_days,
                       contact_name,contact_phone,email,address,remark FROM mom_customer
                """+where+" ORDER BY customer_code ASC,id ASC LIMIT ? OFFSET ?",
                (rs,n)->map(rs),pageArgs.toArray());
        return new MasterPage<>(records,total==null?0:total,pageNum,pageSize);
    }

    public CustomerReceipt create(long tenantId,String code,String name,String region,int creditDays,
            String contactName,String contactPhone,String email,String address,String remark) {
        requireTenant(tenantId);
        validate(code,name,region,creditDays,contactName,contactPhone,email,address,remark);
        jdbc.update("""
                INSERT INTO mom_customer(id,tenant_id,customer_code,customer_name,customer_status,region,credit_days,
                  contact_name,contact_phone,email,address,remark,deleted)
                VALUES (?,?,?,?,'ENABLED',?,?,?,?,?,?,?,0)
                """,nextId(),tenantId,code,name,region,creditDays,contactName,contactPhone,email,address,remark);
        return findByCode(tenantId,code);
    }

    public CustomerReceipt update(long tenantId,String code,String name,String region,int creditDays,
            String contactName,String contactPhone,String email,String address,String remark) {
        requireTenant(tenantId);
        validate(code,name,region,creditDays,contactName,contactPhone,email,address,remark);
        jdbc.update("""
                UPDATE mom_customer SET customer_name=?,region=?,credit_days=?,contact_name=?,contact_phone=?,
                       email=?,address=?,remark=? WHERE tenant_id=? AND customer_code=? AND deleted=0
                """,name,region,creditDays,contactName,contactPhone,email,address,remark,tenantId,code);
        CustomerReceipt result=findByCode(tenantId,code);
        if(result==null) throw new IllegalArgumentException("Customer does not exist in the authenticated tenant");
        return result;
    }

    public CustomerReceipt setStatus(long tenantId,String code,String status) {
        requireTenant(tenantId); requireText(code,64,"customerCode");
        if(!STATUSES.contains(status)) throw new IllegalArgumentException("Unsupported customer status");
        jdbc.update("UPDATE mom_customer SET customer_status=? WHERE tenant_id=? AND customer_code=? AND deleted=0",
                status,tenantId,code);
        CustomerReceipt result=findByCode(tenantId,code);
        if(result==null) throw new IllegalArgumentException("Customer does not exist in the authenticated tenant");
        return result;
    }

    private long nextId() {
        long id=idSupplier.getAsLong();
        if(id<=0) throw new IllegalStateException("ID supplier must return a positive ID");
        return id;
    }
    private static CustomerReceipt map(java.sql.ResultSet rs)throws java.sql.SQLException {
        return new CustomerReceipt(rs.getLong("id"),rs.getLong("tenant_id"),rs.getString("customer_code"),
                rs.getString("customer_name"),rs.getString("customer_status"),rs.getString("region"),
                rs.getInt("credit_days"),rs.getString("contact_name"),rs.getString("contact_phone"),
                rs.getString("email"),rs.getString("address"),rs.getString("remark"));
    }
    private static void validate(String code,String name,String region,int creditDays,String contactName,
            String phone,String email,String address,String remark) {
        requireText(code,64,"customerCode"); requireText(name,160,"customerName");
        optionalText(region,64,"region"); optionalText(contactName,80,"contactName");
        optionalText(phone,40,"contactPhone"); optionalText(email,160,"email");
        optionalText(address,500,"address"); optionalText(remark,500,"remark");
        if(email!=null&&!email.isBlank()&&!email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$"))
            throw new IllegalArgumentException("email is invalid");
        if(creditDays<0) throw new IllegalArgumentException("creditDays must not be negative");
    }
    private static void requireTenant(long id) { if(id<=0) throw new IllegalArgumentException("tenantId must be positive"); }
    private static void requireText(String value,int max,String field) {
        if(value==null||value.isBlank()||value.length()>max)
            throw new IllegalArgumentException(field+" is required and must not exceed "+max+" characters");
    }
    private static void optionalText(String value,int max,String field) {
        if(value!=null&&value.length()>max) throw new IllegalArgumentException(field+" exceeds "+max+" characters");
    }
    private static void validatePage(int pageNum,int pageSize) {
        if(pageNum<1) throw new IllegalArgumentException("pageNum must be positive");
        if(pageSize<1||pageSize>200) throw new IllegalArgumentException("pageSize must be between 1 and 200");
    }
}
