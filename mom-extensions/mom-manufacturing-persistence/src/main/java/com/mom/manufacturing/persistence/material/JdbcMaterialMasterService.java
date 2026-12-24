package com.mom.manufacturing.persistence.material;

import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;

import javax.sql.DataSource;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.LongSupplier;

/** Tenant-scoped material master CRUD and paginated query operations. */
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
                    """, (rs, rowNum) -> mapMaterial(rs), tenantId, materialCode);
        } catch (EmptyResultDataAccessException ex) { return null; }
    }

    public MasterPage<MaterialReceipt> search(long tenantId, String keyword, String type, String status,
            int pageNum, int pageSize) {
        requireTenant(tenantId);
        optionalText(keyword, 128, "keyword");
        if (type != null && !type.isBlank() && !TYPES.contains(type)) throw new IllegalArgumentException("Unsupported material type");
        if (status != null && !status.isBlank() && !STATUSES.contains(status)) throw new IllegalArgumentException("Unsupported material status");
        validatePage(pageNum, pageSize);

        StringBuilder where = new StringBuilder(" WHERE tenant_id=? AND deleted=0");
        List<Object> args = new ArrayList<>();
        args.add(tenantId);
        if (keyword != null && !keyword.isBlank()) {
            String pattern = "%" + keyword.replace("!", "!!").replace("%", "!%").replace("_", "!_") + "%";
            where.append(" AND (material_code LIKE ? ESCAPE '!' OR material_name LIKE ? ESCAPE '!')");
            args.add(pattern); args.add(pattern);
        }
        if (type != null && !type.isBlank()) { where.append(" AND material_type=?"); args.add(type); }
        if (status != null && !status.isBlank()) { where.append(" AND material_status=?"); args.add(status); }

        Long total = jdbc.queryForObject("SELECT COUNT(*) FROM mom_material" + where, Long.class, args.toArray());
        List<Object> pageArgs = new ArrayList<>(args);
        pageArgs.add(pageSize);
        pageArgs.add(Math.multiplyExact((long) pageNum - 1, pageSize));
        List<MaterialReceipt> records = jdbc.query("""
                SELECT id, tenant_id, material_code, material_name, material_type,
                       base_unit, material_status, specification
                  FROM mom_material
                """ + where + " ORDER BY material_code ASC, id ASC LIMIT ? OFFSET ?",
                (rs, rowNum) -> mapMaterial(rs), pageArgs.toArray());
        return new MasterPage<>(records, total == null ? 0 : total, pageNum, pageSize);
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

    private static MaterialReceipt mapMaterial(java.sql.ResultSet rs) throws java.sql.SQLException {
        return new MaterialReceipt(rs.getLong("id"), rs.getLong("tenant_id"), rs.getString("material_code"),
                rs.getString("material_name"), rs.getString("material_type"), rs.getString("base_unit"),
                rs.getString("material_status"), rs.getString("specification"));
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
    private static void validatePage(int pageNum,int pageSize) {
        if(pageNum<1) throw new IllegalArgumentException("pageNum must be positive");
        if(pageSize<1||pageSize>200) throw new IllegalArgumentException("pageSize must be between 1 and 200");
    }
    private static void requireText(String value,int max,String field) {
        if(value==null||value.isBlank()||value.length()>max) throw new IllegalArgumentException(field+" is required and must not exceed "+max+" characters");
    }
    private static void optionalText(String value,int max,String field) {
        if(value!=null&&value.length()>max) throw new IllegalArgumentException(field+" exceeds "+max+" characters");
    }
}
