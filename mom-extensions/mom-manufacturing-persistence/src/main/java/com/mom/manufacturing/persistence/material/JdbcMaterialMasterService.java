package com.mom.manufacturing.persistence.material;

import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;

import javax.sql.DataSource;
import java.util.Objects;
import java.util.Set;
import java.util.function.LongSupplier;

/** Tenant-scoped material master CRUD operations. */
public final class JdbcMaterialMasterService {
    private static final Set<String> TYPES = Set.of("RAW", "SEMI_FINISHED", "FINISHED", "AUXILIARY");
    private static final Set<String> STATUSES = Set.of("ENABLED", "DISABLED");
    private final JdbcTemplate jdbc;
    private final LongSupplier idSupplier;

    public JdbcMaterialMasterService(DataSource dataSource) { this(dataSource, null); }
    public JdbcMaterialMasterService(DataSource dataSource, LongSupplier idSupplier) {
        this.jdbc = new JdbcTemplate(Objects.requireNonNull(dataSource, "dataSource"));
        this.idSupplier = idSupplier;
    }

    public MaterialReceipt findByCode(long tenantId, String materialCode) {
        requireTenant(tenantId); requireText(materialCode, 64, "materialCode");
        try {
            return jdbc.queryForObject("""
                    SELECT id, tenant_id, material_code, material_name, material_type,
                           base_unit, material_status, specification
                      FROM mom_material WHERE tenant_id=? AND material_code=? AND deleted=0
                    """, (rs, rowNum) -> new MaterialReceipt(rs.getLong("id"), rs.getLong("tenant_id"),
                    rs.getString("material_code"), rs.getString("material_name"), rs.getString("material_type"),
                    rs.getString("base_unit"), rs.getString("material_status"), rs.getString("specification")),
                    tenantId, materialCode);
        } catch (EmptyResultDataAccessException ex) { return null; }
    }

    public MaterialReceipt create(long tenantId, String code, String name, String type, String unit, String specification) {
        requireTenant(tenantId); validate(code, name, type, unit, specification);
        jdbc.update("""
                INSERT INTO mom_material
                  (id,tenant_id,material_code,material_name,material_type,base_unit,material_status,specification,deleted)
                VALUES (?,?,?,?,?,?,'ENABLED',?,0)
                """, nextId(), tenantId, code, name, type, unit, specification);
        return findByCode(tenantId, code);
    }

    public MaterialReceipt update(long tenantId, String code, String name, String type, String unit, String specification) {
        requireTenant(tenantId); validate(code, name, type, unit, specification);
        jdbc.update("""
                UPDATE mom_material SET material_name=?,material_type=?,base_unit=?,specification=?
                 WHERE tenant_id=? AND material_code=? AND deleted=0
                """, name, type, unit, specification, tenantId, code);
        MaterialReceipt result = findByCode(tenantId, code);
        if (result == null) throw new IllegalArgumentException("Material does not exist in the authenticated tenant");
        return result;
    }

    public MaterialReceipt setStatus(long tenantId, String code, String status) {
        requireTenant(tenantId); requireText(code, 64, "materialCode");
        if (!STATUSES.contains(status)) throw new IllegalArgumentException("Unsupported material status");
        jdbc.update("UPDATE mom_material SET material_status=? WHERE tenant_id=? AND material_code=? AND deleted=0",
                status, tenantId, code);
        MaterialReceipt result = findByCode(tenantId, code);
        if (result == null) throw new IllegalArgumentException("Material does not exist in the authenticated tenant");
        return result;
    }

    private long nextId() {
        if (idSupplier == null) throw new IllegalStateException("A durable ID supplier is required for material mutations");
        long id=idSupplier.getAsLong(); if(id<=0) throw new IllegalStateException("ID supplier must return a positive ID"); return id;
    }
    private static void validate(String code,String name,String type,String unit,String spec) {
        requireText(code,64,"materialCode"); requireText(name,160,"materialName");
        if(!TYPES.contains(type)) throw new IllegalArgumentException("Unsupported material type");
        requireText(unit,16,"baseUnit"); if(spec!=null&&spec.length()>500) throw new IllegalArgumentException("specification exceeds 500 characters");
    }
    private static void requireTenant(long id) { if(id<=0) throw new IllegalArgumentException("tenantId must be positive"); }
    private static void requireText(String value,int max,String field) {
        if(value==null||value.isBlank()||value.length()>max) throw new IllegalArgumentException(field+" is required and must not exceed "+max+" characters");
    }
}
