package com.mom.manufacturing.persistence.material;

import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;

import javax.sql.DataSource;
import java.util.Objects;

/** Read-only tenant-scoped warehouse master queries. */
public final class JdbcWarehouseMasterService {
    private final JdbcTemplate jdbc;

    public JdbcWarehouseMasterService(DataSource dataSource) {
        this.jdbc = new JdbcTemplate(Objects.requireNonNull(dataSource, "dataSource"));
    }

    public WarehouseReceipt findByCode(long tenantId, String warehouseCode) {
        if (tenantId <= 0) throw new IllegalArgumentException("tenantId must be positive");
        if (warehouseCode == null || warehouseCode.isBlank() || warehouseCode.length() > 64)
            throw new IllegalArgumentException("warehouseCode must contain 1..64 characters");
        try {
            return jdbc.queryForObject("""
                    SELECT id, tenant_id, warehouse_code, warehouse_name, warehouse_status, org_id
                      FROM mom_warehouse
                     WHERE tenant_id = ? AND warehouse_code = ? AND deleted = 0
                    """,
                    (rs, rowNum) -> {
                        long orgId = rs.getLong("org_id");
                        Long organizationId = rs.wasNull() ? null : orgId;
                        return new WarehouseReceipt(rs.getLong("id"), rs.getLong("tenant_id"),
                                rs.getString("warehouse_code"), rs.getString("warehouse_name"),
                                rs.getString("warehouse_status"), organizationId);
                    }, tenantId, warehouseCode);
        } catch (EmptyResultDataAccessException ex) {
            return null;
        }
    }
}
