package com.mom.manufacturing.persistence.supplier;

import com.mom.manufacturing.persistence.material.MasterPage;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import javax.sql.DataSource;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.LongSupplier;

/** Tenant-scoped supplier master CRUD and paginated search. */
public final class JdbcSupplierMasterService {
    private static final Set<String> STATUSES = Set.of("ENABLED", "DISABLED");
    private final JdbcTemplate jdbc;
    private final LongSupplier idSupplier;

    public JdbcSupplierMasterService(DataSource dataSource, LongSupplier idSupplier) {
        jdbc = new JdbcTemplate(Objects.requireNonNull(dataSource, "dataSource"));
        this.idSupplier = Objects.requireNonNull(idSupplier, "idSupplier");
    }

    public SupplierReceipt findByCode(long tenantId, String supplierCode) {
        requireTenant(tenantId);
        requireText(supplierCode, 64, "supplierCode");
        try {
            return jdbc.queryForObject("""
                    SELECT id,tenant_id,supplier_code,supplier_name,supplier_status,contact_name,
                           contact_phone,email,address,payment_terms_days,currency_code,remark
                      FROM mom_supplier WHERE tenant_id=? AND supplier_code=? AND deleted=0
                    """, (rs, rowNum) -> map(rs), tenantId, supplierCode);
        } catch (EmptyResultDataAccessException ex) { return null; }
    }

    public MasterPage<SupplierReceipt> search(long tenantId, String keyword, String status, int pageNum, int pageSize) {
        requireTenant(tenantId);
        if (keyword != null && keyword.length() > 128) throw new IllegalArgumentException("keyword exceeds 128 characters");
        if (status != null && !status.isBlank() && !STATUSES.contains(status)) throw new IllegalArgumentException("Unsupported supplier status");
        validatePage(pageNum, pageSize);
        StringBuilder where = new StringBuilder(" WHERE tenant_id=? AND deleted=0");
        List<Object> args = new ArrayList<>(); args.add(tenantId);
        if (keyword != null && !keyword.isBlank()) {
            String pattern = "%" + keyword.replace("!", "!!").replace("%", "!%").replace("_", "!_") + "%";
            where.append(" AND (supplier_code LIKE ? ESCAPE '!' OR supplier_name LIKE ? ESCAPE '!')");
            args.add(pattern); args.add(pattern);
        }
        if (status != null && !status.isBlank()) { where.append(" AND supplier_status=?"); args.add(status); }
        Long total = jdbc.queryForObject("SELECT COUNT(*) FROM mom_supplier" + where, Long.class, args.toArray());
        List<Object> pageArgs = new ArrayList<>(args); pageArgs.add(pageSize);
        pageArgs.add(Math.multiplyExact((long) pageNum - 1, pageSize));
        List<SupplierReceipt> records = jdbc.query("""
                SELECT id,tenant_id,supplier_code,supplier_name,supplier_status,contact_name,
                       contact_phone,email,address,payment_terms_days,currency_code,remark
                  FROM mom_supplier
                """ + where + " ORDER BY supplier_code ASC,id ASC LIMIT ? OFFSET ?",
                (rs, rowNum) -> map(rs), pageArgs.toArray());
        return new MasterPage<>(records, total == null ? 0 : total, pageNum, pageSize);
    }

    public SupplierReceipt create(long tenantId, String code, String name, String contactName, String contactPhone,
            String email, String address, int paymentTermsDays, String currencyCode, String remark) {
        requireTenant(tenantId);
        validate(code,name,contactName,contactPhone,email,address,paymentTermsDays,currencyCode,remark);
        jdbc.update("""
                INSERT INTO mom_supplier
                  (id,tenant_id,supplier_code,supplier_name,supplier_status,contact_name,contact_phone,
                   email,address,payment_terms_days,currency_code,remark,deleted)
                VALUES (?,?,?,?,'ENABLED',?,?,?,?,?,?,?,0)
                """, nextId(),tenantId,code,name,contactName,contactPhone,email,address,paymentTermsDays,currencyCode,remark);
        return findByCode(tenantId,code);
    }

    public SupplierReceipt update(long tenantId, String code, String name, String contactName, String contactPhone,
            String email, String address, int paymentTermsDays, String currencyCode, String remark) {
        requireTenant(tenantId);
        validate(code,name,contactName,contactPhone,email,address,paymentTermsDays,currencyCode,remark);
        jdbc.update("""
                UPDATE mom_supplier SET supplier_name=?,contact_name=?,contact_phone=?,email=?,address=?,
                       payment_terms_days=?,currency_code=?,remark=?
                 WHERE tenant_id=? AND supplier_code=? AND deleted=0
                """,name,contactName,contactPhone,email,address,paymentTermsDays,currencyCode,remark,tenantId,code);
        SupplierReceipt result=findByCode(tenantId,code);
        if(result==null) throw new IllegalArgumentException("Supplier does not exist in the authenticated tenant");
        return result;
    }

    public SupplierReceipt setStatus(long tenantId,String code,String status) {
        requireTenant(tenantId); requireText(code,64,"supplierCode");
        if(!STATUSES.contains(status)) throw new IllegalArgumentException("Unsupported supplier status");
        jdbc.update("UPDATE mom_supplier SET supplier_status=? WHERE tenant_id=? AND supplier_code=? AND deleted=0",status,tenantId,code);
        SupplierReceipt result=findByCode(tenantId,code);
        if(result==null) throw new IllegalArgumentException("Supplier does not exist in the authenticated tenant");
        return result;
    }

    private long nextId() {
        long id=idSupplier.getAsLong();
        if(id<=0) throw new IllegalStateException("ID supplier must return a positive ID");
        return id;
    }
    private static SupplierReceipt map(java.sql.ResultSet rs) throws java.sql.SQLException {
        return new SupplierReceipt(rs.getLong("id"),rs.getLong("tenant_id"),rs.getString("supplier_code"),
                rs.getString("supplier_name"),rs.getString("supplier_status"),rs.getString("contact_name"),
                rs.getString("contact_phone"),rs.getString("email"),rs.getString("address"),
                rs.getInt("payment_terms_days"),rs.getString("currency_code"),rs.getString("remark"));
    }
    private static void validate(String code,String name,String contactName,String phone,String email,String address,
            int paymentDays,String currency,String remark) {
        requireText(code,64,"supplierCode"); requireText(name,160,"supplierName");
        optionalText(contactName,80,"contactName"); optionalText(phone,40,"contactPhone");
        optionalText(email,160,"email"); optionalText(address,500,"address"); optionalText(remark,500,"remark");
        if(email!=null&&!email.isBlank()&&!email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) throw new IllegalArgumentException("email is invalid");
        if(paymentDays<0) throw new IllegalArgumentException("paymentTermsDays must not be negative");
        if(currency==null||!currency.matches("[A-Z]{3}")) throw new IllegalArgumentException("currencyCode must be a three-letter uppercase code");
    }
    private static void requireTenant(long id) { if(id<=0) throw new IllegalArgumentException("tenantId must be positive"); }
    private static void requireText(String value,int max,String field) {
        if(value==null||value.isBlank()||value.length()>max) throw new IllegalArgumentException(field+" is required and must not exceed "+max+" characters");
    }
    private static void optionalText(String value,int max,String field) {
        if(value!=null&&value.length()>max) throw new IllegalArgumentException(field+" exceeds "+max+" characters");
    }
    private static void validatePage(int pageNum,int pageSize) {
        if(pageNum<1) throw new IllegalArgumentException("pageNum must be positive");
        if(pageSize<1||pageSize>200) throw new IllegalArgumentException("pageSize must be between 1 and 200");
    }
}
