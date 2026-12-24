package com.mom.manufacturing.persistence.material;

import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;

import javax.sql.DataSource;
import java.util.Objects;

/** Read-only tenant-scoped material master queries. */
public final class JdbcMaterialMasterService {
    private final JdbcTemplate jdbc;

    public JdbcMaterialMasterService(DataSource dataSource) {
        this.jdbc = new JdbcTemplate(Objects.requireNonNull(dataSource, "dataSource"));
    }

    public MaterialReceipt findByCode(long tenantId, String materialCode) {
        if (tenantId <= 0) throw new IllegalArgumentException("tenantId must be positive");
        if (materialCode == null || materialCode.isBlank() || materialCode.length() > 64)
            throw new IllegalArgumentException("materialCode must contain 1..64 characters");
        try {
            return jdbc.queryForObject("""
                    SELECT id, tenant_id, material_code, material_name, material_type,
                           base_unit, material_status, specification
                      FROM mom_material
                     WHERE tenant_id = ? AND material_code = ? AND deleted = 0
                    """,
                    (rs, rowNum) -> new MaterialReceipt(rs.getLong("id"), rs.getLong("tenant_id"),
                            rs.getString("material_code"), rs.getString("material_name"),
                            rs.getString("material_type"), rs.getString("base_unit"),
                            rs.getString("material_status"), rs.getString("specification")),
                    tenantId, materialCode);
        } catch (EmptyResultDataAccessException ex) {
            return null;
        }
    }
}
