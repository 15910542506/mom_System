package com.mom.manufacturing.persistence.inventory;

import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** Tenant-scoped inventory balance and append-only movement ledger queries. */
public final class JdbcInventoryQueryService {
    private final JdbcTemplate jdbc;

    public JdbcInventoryQueryService(DataSource dataSource) {
        jdbc = new JdbcTemplate(Objects.requireNonNull(dataSource, "dataSource"));
    }

    public InventoryBalanceReceipt findBalance(long tenantId, String materialCode, String warehouseCode) {
        requireTenant(tenantId);
        requireText(materialCode, 64, "materialCode");
        requireText(warehouseCode, 64, "warehouseCode");
        try {
            return jdbc.queryForObject("""
                    SELECT tenant_id, material_code, warehouse_code, on_hand_quantity,
                           reserved_quantity, safety_stock_quantity, row_version
                      FROM mom_inventory_balance
                     WHERE tenant_id=? AND material_code=? AND warehouse_code=?
                    """, (rs, rowNum) -> {
                BigDecimal onHand = rs.getBigDecimal("on_hand_quantity");
                BigDecimal reserved = rs.getBigDecimal("reserved_quantity");
                BigDecimal safety = rs.getBigDecimal("safety_stock_quantity");
                BigDecimal available = onHand.subtract(reserved).subtract(safety).max(BigDecimal.ZERO);
                return new InventoryBalanceReceipt(rs.getLong("tenant_id"), rs.getString("material_code"),
                        rs.getString("warehouse_code"), onHand, reserved, safety, available,
                        rs.getLong("row_version"));
            }, tenantId, materialCode, warehouseCode);
        } catch (EmptyResultDataAccessException ex) {
            return null;
        }
    }

    public List<InventoryTransactionReceipt> findTransactions(long tenantId, String materialCode,
            String warehouseCode, LocalDateTime from, LocalDateTime to, int limit) {
        requireTenant(tenantId);
        optionalText(materialCode, 64, "materialCode");
        optionalText(warehouseCode, 64, "warehouseCode");
        if (from != null && to != null && from.isAfter(to))
            throw new IllegalArgumentException("from must not be after to");
        if (limit < 1 || limit > 200) throw new IllegalArgumentException("limit must be between 1 and 200");

        StringBuilder sql = new StringBuilder("""
                SELECT id, tenant_id, transaction_no, idempotency_key, material_code, warehouse_code,
                       transaction_type, quantity_delta, source_document_type, source_document_no,
                       occurred_at, actor_user_id, remark
                  FROM mom_inventory_transaction
                 WHERE tenant_id=?
                """);
        List<Object> args = new ArrayList<>();
        args.add(tenantId);
        if (materialCode != null && !materialCode.isBlank()) {
            sql.append(" AND material_code=?");
            args.add(materialCode);
        }
        if (warehouseCode != null && !warehouseCode.isBlank()) {
            sql.append(" AND warehouse_code=?");
            args.add(warehouseCode);
        }
        if (from != null) {
            sql.append(" AND occurred_at>=?");
            args.add(Timestamp.valueOf(from));
        }
        if (to != null) {
            sql.append(" AND occurred_at<=?");
            args.add(Timestamp.valueOf(to));
        }
        sql.append(" ORDER BY occurred_at DESC, id DESC LIMIT ?");
        args.add(limit);
        return jdbc.query(sql.toString(), (rs, rowNum) -> {
            long actor = rs.getLong("actor_user_id");
            Long actorUserId = rs.wasNull() ? null : actor;
            Timestamp occurredAt = rs.getTimestamp("occurred_at");
            return new InventoryTransactionReceipt(rs.getLong("id"), rs.getLong("tenant_id"),
                    rs.getString("transaction_no"), rs.getString("idempotency_key"),
                    rs.getString("material_code"), rs.getString("warehouse_code"),
                    rs.getString("transaction_type"), rs.getBigDecimal("quantity_delta"),
                    rs.getString("source_document_type"), rs.getString("source_document_no"),
                    occurredAt == null ? null : occurredAt.toLocalDateTime(), actorUserId, rs.getString("remark"));
        }, args.toArray());
    }

    private static void requireTenant(long tenantId) {
        if (tenantId <= 0) throw new IllegalArgumentException("tenantId must be positive");
    }
    private static void requireText(String value, int max, String field) {
        if (value == null || value.isBlank() || value.length() > max)
            throw new IllegalArgumentException(field + " is required and must not exceed " + max + " characters");
    }
    private static void optionalText(String value, int max, String field) {
        if (value != null && value.length() > max)
            throw new IllegalArgumentException(field + " exceeds " + max + " characters");
    }
}
