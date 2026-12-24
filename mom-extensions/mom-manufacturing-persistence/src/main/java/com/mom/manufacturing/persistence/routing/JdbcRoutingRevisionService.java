package com.mom.manufacturing.persistence.routing;

import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import javax.sql.DataSource;
import java.sql.Date;
import java.util.List;
import java.util.Objects;
import java.util.function.LongSupplier;

/**
 * Tenant-scoped routing revision persistence. Parent material is the mutex
 * shared by all revisions of that material during release.
 */
public final class JdbcRoutingRevisionService {
    private static final RowMapper<RoutingOperationReceipt> OPERATION_MAPPER = (rs, n) ->
            new RoutingOperationReceipt(rs.getLong("id"), rs.getInt("operation_no"),
                    rs.getString("operation_code"), rs.getString("operation_name"),
                    rs.getString("work_center_code"), rs.getBigDecimal("standard_setup_minutes"),
                    rs.getBigDecimal("standard_run_minutes"), rs.getBoolean("outsource_flag"));

    private final JdbcTemplate jdbc;
    private final TransactionTemplate transaction;
    private final LongSupplier idSupplier;

    public JdbcRoutingRevisionService(DataSource dataSource, LongSupplier idSupplier) {
        Objects.requireNonNull(dataSource, "dataSource");
        jdbc = new JdbcTemplate(dataSource);
        transaction = new TransactionTemplate(new DataSourceTransactionManager(dataSource));
        this.idSupplier = Objects.requireNonNull(idSupplier, "idSupplier");
    }

    public RoutingRevisionReceipt createDraft(RoutingRevisionDraftCommand command) {
        Objects.requireNonNull(command, "command");
        return transaction.execute(status -> {
            requireMaterial(command.tenantId(), command.parentMaterialCode());
            long routingId = nextId();
            jdbc.update("""
                    INSERT INTO mom_routing
                      (id, tenant_id, routing_code, parent_material_code, revision_no,
                       routing_status, effective_from, effective_to)
                    VALUES (?, ?, ?, ?, ?, 'DRAFT', ?, ?)
                    """, routingId, command.tenantId(), command.routingCode(), command.parentMaterialCode(),
                    command.revisionNo(), Date.valueOf(command.effectiveFrom()),
                    command.effectiveTo() == null ? null : Date.valueOf(command.effectiveTo()));

            for (RoutingOperationCommand operation : command.operations()) {
                jdbc.update("""
                        INSERT INTO mom_routing_operation
                          (id, tenant_id, routing_id, operation_no, operation_code, operation_name,
                           work_center_code, standard_setup_minutes, standard_run_minutes, outsource_flag)
                        VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                        """, nextId(), command.tenantId(), routingId, operation.operationNo(),
                        operation.operationCode(), operation.operationName(), operation.workCenterCode(),
                        operation.standardSetupMinutes(), operation.standardRunMinutes(), operation.outsource());
            }
            return receipt(command.tenantId(), routingId);
        });
    }

    public RoutingRevisionReceipt release(long tenantId, long routingId) {
        if (tenantId <= 0 || routingId <= 0)
            throw new IllegalArgumentException("tenantId and routingId must be positive");
        return transaction.execute(status -> {
            String parent;
            try {
                // Read the immutable parent key first, then lock parent before revision.
                parent = jdbc.queryForObject("""
                        SELECT parent_material_code FROM mom_routing
                         WHERE tenant_id=? AND id=?
                        """, String.class, tenantId, routingId);
            } catch (EmptyResultDataAccessException ex) {
                throw new IllegalArgumentException("Routing revision not found in tenant", ex);
            }
            try {
                jdbc.queryForObject("""
                        SELECT id FROM mom_material
                         WHERE tenant_id=? AND material_code=? AND deleted=0 FOR UPDATE
                        """, Long.class, tenantId, parent);
            } catch (EmptyResultDataAccessException ex) {
                throw new IllegalStateException("Routing parent material no longer exists in tenant", ex);
            }
            String lockedParent;
            try {
                lockedParent = jdbc.queryForObject("""
                        SELECT parent_material_code FROM mom_routing
                         WHERE tenant_id=? AND id=? FOR UPDATE
                        """, String.class, tenantId, routingId);
            } catch (EmptyResultDataAccessException ex) {
                throw new IllegalArgumentException("Routing revision not found in tenant", ex);
            }
            if (!parent.equals(lockedParent))
                throw new IllegalStateException("Routing parent material changed concurrently");

            RoutingRevisionReceipt current = receipt(tenantId, routingId);
            if (!"DRAFT".equals(current.status()))
                throw new IllegalStateException("Only DRAFT routing revisions can be released");
            Integer operationCount = jdbc.queryForObject(
                    "SELECT COUNT(*) FROM mom_routing_operation WHERE tenant_id=? AND routing_id=?",
                    Integer.class, tenantId, routingId);
            if (operationCount == null || operationCount == 0)
                throw new IllegalStateException("A routing revision must contain at least one operation");

            List<Integer> conflicts = jdbc.query("""
                    SELECT id FROM mom_routing
                     WHERE tenant_id=? AND parent_material_code=? AND routing_status='RELEASED'
                       AND id<>? AND (effective_to IS NULL OR effective_to>=?)
                       AND (? IS NULL OR effective_from<=?)
                     FOR UPDATE
                    """, (rs, n) -> rs.getInt(1), tenantId, parent, routingId,
                    Date.valueOf(current.effectiveFrom()),
                    current.effectiveTo() == null ? null : Date.valueOf(current.effectiveTo()),
                    current.effectiveTo() == null ? null : Date.valueOf(current.effectiveTo()));
            if (!conflicts.isEmpty())
                throw new IllegalStateException("Released routing effective periods overlap for material " + parent);

            int updated = jdbc.update("""
                    UPDATE mom_routing SET routing_status='RELEASED'
                     WHERE tenant_id=? AND id=? AND routing_status='DRAFT'
                    """, tenantId, routingId);
            if (updated != 1) throw new IllegalStateException("Routing revision changed concurrently");
            return receipt(tenantId, routingId);
        });
    }

    public List<RoutingRevisionReceipt> findEffective(long tenantId, String parentMaterialCode,
                                                       java.time.LocalDate productionDate) {
        if (tenantId <= 0) throw new IllegalArgumentException("tenantId must be positive");
        if (parentMaterialCode == null || parentMaterialCode.isBlank())
            throw new IllegalArgumentException("parentMaterialCode is required");
        Objects.requireNonNull(productionDate, "productionDate");
        List<Long> ids = jdbc.query("""
                SELECT id FROM mom_routing
                 WHERE tenant_id=? AND parent_material_code=? AND routing_status='RELEASED'
                   AND effective_from<=? AND (effective_to IS NULL OR effective_to>=?)
                 ORDER BY revision_no DESC, id
                """, (rs, n) -> rs.getLong(1), tenantId, parentMaterialCode.trim(),
                Date.valueOf(productionDate), Date.valueOf(productionDate));
        return ids.stream().map(id -> receipt(tenantId, id)).toList();
    }

    private RoutingRevisionReceipt receipt(long tenantId, long routingId) {
        try {
            RoutingRevisionHeader header = jdbc.queryForObject("""
                    SELECT id, tenant_id, routing_code, parent_material_code, revision_no,
                           routing_status, effective_from, effective_to
                      FROM mom_routing WHERE tenant_id=? AND id=?
                    """, (rs, n) -> new RoutingRevisionHeader(rs.getLong("id"), rs.getLong("tenant_id"),
                    rs.getString("routing_code"), rs.getString("parent_material_code"),
                    rs.getInt("revision_no"), rs.getString("routing_status"),
                    rs.getDate("effective_from").toLocalDate(),
                    rs.getDate("effective_to") == null ? null : rs.getDate("effective_to").toLocalDate()),
                    tenantId, routingId);
            List<RoutingOperationReceipt> operations = jdbc.query("""
                    SELECT id, operation_no, operation_code, operation_name, work_center_code,
                           standard_setup_minutes, standard_run_minutes, outsource_flag
                      FROM mom_routing_operation
                     WHERE tenant_id=? AND routing_id=? ORDER BY operation_no, id
                    """, OPERATION_MAPPER, tenantId, routingId);
            return new RoutingRevisionReceipt(header.id(), header.tenantId(), header.routingCode(),
                    header.parentMaterialCode(), header.revisionNo(), header.status(),
                    header.effectiveFrom(), header.effectiveTo(), operations);
        } catch (EmptyResultDataAccessException ex) {
            throw new IllegalArgumentException("Routing revision not found in tenant", ex);
        }
    }

    private record RoutingRevisionHeader(long id, long tenantId, String routingCode,
                                         String parentMaterialCode, int revisionNo, String status,
                                         java.time.LocalDate effectiveFrom, java.time.LocalDate effectiveTo) { }

    private void requireMaterial(long tenantId, String code) {
        Integer count = jdbc.queryForObject("""
                SELECT COUNT(*) FROM mom_material
                 WHERE tenant_id=? AND material_code=? AND deleted=0
                """, Integer.class, tenantId, code);
        if (count == null || count != 1)
            throw new IllegalArgumentException("Routing parent material not found in tenant: " + code);
    }

    private long nextId() {
        long id = idSupplier.getAsLong();
        if (id <= 0) throw new IllegalStateException("ID supplier must return a positive ID");
        return id;
    }
}
