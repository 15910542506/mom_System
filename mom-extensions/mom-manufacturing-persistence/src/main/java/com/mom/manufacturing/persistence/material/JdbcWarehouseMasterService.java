package com.mom.manufacturing.persistence.material;

import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;

import javax.sql.DataSource;
import java.util.Objects;
import java.util.Set;
import java.util.function.LongSupplier;

/** Tenant-scoped warehouse master CRUD operations. */
public final class JdbcWarehouseMasterService {
    private static final Set<String> STATUSES=Set.of("ENABLED","DISABLED");
    private final JdbcTemplate jdbc;
    private final LongSupplier idSupplier;

    public JdbcWarehouseMasterService(DataSource dataSource) { this(dataSource,null); }
    public JdbcWarehouseMasterService(DataSource dataSource,LongSupplier idSupplier) {
        this.jdbc=new JdbcTemplate(Objects.requireNonNull(dataSource,"dataSource")); this.idSupplier=idSupplier;
    }

    public WarehouseReceipt findByCode(long tenantId,String code) {
        requireTenant(tenantId); requireText(code,64,"warehouseCode");
        try {
            return jdbc.queryForObject("""
                    SELECT id,tenant_id,warehouse_code,warehouse_name,warehouse_status,org_id
                      FROM mom_warehouse WHERE tenant_id=? AND warehouse_code=? AND deleted=0
                    """,(rs,rowNum)->{
                long orgId=rs.getLong("org_id"); Long organizationId=rs.wasNull()?null:orgId;
                return new WarehouseReceipt(rs.getLong("id"),rs.getLong("tenant_id"),rs.getString("warehouse_code"),
                        rs.getString("warehouse_name"),rs.getString("warehouse_status"),organizationId);
            },tenantId,code);
        } catch(EmptyResultDataAccessException ex) { return null; }
    }

    public WarehouseReceipt create(long tenantId,String code,String name,Long organizationId) {
        requireTenant(tenantId); validate(code,name,organizationId);
        jdbc.update("""
                INSERT INTO mom_warehouse (id,tenant_id,warehouse_code,warehouse_name,warehouse_status,org_id,deleted)
                VALUES (?,?,?,?,'ENABLED',?,0)
                """,nextId(),tenantId,code,name,organizationId);
        return findByCode(tenantId,code);
    }

    public WarehouseReceipt update(long tenantId,String code,String name,Long organizationId) {
        requireTenant(tenantId); validate(code,name,organizationId);
        jdbc.update("""
                UPDATE mom_warehouse SET warehouse_name=?,org_id=?
                 WHERE tenant_id=? AND warehouse_code=? AND deleted=0
                """,name,organizationId,tenantId,code);
        WarehouseReceipt result=findByCode(tenantId,code);
        if(result==null) throw new IllegalArgumentException("Warehouse does not exist in the authenticated tenant");
        return result;
    }

    public WarehouseReceipt setStatus(long tenantId,String code,String status) {
        requireTenant(tenantId); requireText(code,64,"warehouseCode");
        if(!STATUSES.contains(status)) throw new IllegalArgumentException("Unsupported warehouse status");
        jdbc.update("UPDATE mom_warehouse SET warehouse_status=? WHERE tenant_id=? AND warehouse_code=? AND deleted=0",
                status,tenantId,code);
        WarehouseReceipt result=findByCode(tenantId,code);
        if(result==null) throw new IllegalArgumentException("Warehouse does not exist in the authenticated tenant");
        return result;
    }

    private long nextId() {
        if(idSupplier==null) throw new IllegalStateException("A durable ID supplier is required for warehouse mutations");
        long id=idSupplier.getAsLong(); if(id<=0) throw new IllegalStateException("ID supplier must return a positive ID"); return id;
    }
    private static void validate(String code,String name,Long orgId) {
        requireText(code,64,"warehouseCode"); requireText(name,160,"warehouseName");
        if(orgId!=null&&orgId<=0) throw new IllegalArgumentException("organizationId must be positive");
    }
    private static void requireTenant(long id) { if(id<=0) throw new IllegalArgumentException("tenantId must be positive"); }
    private static void requireText(String value,int max,String field) {
        if(value==null||value.isBlank()||value.length()>max) throw new IllegalArgumentException(field+" is required and must not exceed "+max+" characters");
    }
}
