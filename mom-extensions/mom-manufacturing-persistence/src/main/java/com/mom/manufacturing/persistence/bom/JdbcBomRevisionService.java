package com.mom.manufacturing.persistence.bom;

import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import javax.sql.DataSource;
import java.sql.Date;
import java.sql.Timestamp;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.function.LongSupplier;

/**
 * Tenant-scoped BOM draft persistence and serialized revision release.
 * The parent material row is the serialization mutex for releases of all BOM
 * revisions for that tenant/material, including the empty-existing-revisions case.
 */
public final class JdbcBomRevisionService {
    private static final RowMapper<BomRow> BOM_MAPPER = (rs, rowNum) -> new BomRow(
            rs.getLong("id"), rs.getString("bom_code"), rs.getString("parent_material_code"),
            rs.getInt("revision_no"), rs.getString("bom_status"),
            rs.getDate("effective_from").toLocalDate(),
            rs.getDate("effective_to") == null ? null : rs.getDate("effective_to").toLocalDate());
    private static final RowMapper<DateRange> RANGE_MAPPER = (rs, rowNum) -> new DateRange(
            rs.getDate("effective_from").toLocalDate(),
            rs.getDate("effective_to") == null ? null : rs.getDate("effective_to").toLocalDate());

    private final JdbcTemplate jdbc;
    private final TransactionTemplate transaction;
    private final LongSupplier idSupplier;
    private final Clock clock;

    public JdbcBomRevisionService(DataSource dataSource, LongSupplier idSupplier, Clock clock) {
        Objects.requireNonNull(dataSource, "dataSource");
        this.jdbc = new JdbcTemplate(dataSource);
        this.transaction = new TransactionTemplate(new DataSourceTransactionManager(dataSource));
        this.idSupplier = Objects.requireNonNull(idSupplier, "idSupplier");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public BomRevisionReceipt createDraft(BomRevisionDraftCommand command) {
        Objects.requireNonNull(command, "command");
        return transaction.execute(status -> {
            requireMaterial(command.tenantId(), command.parentMaterialCode());
            for (BomLineCommand line : command.lines()) {
                if (command.parentMaterialCode().equals(line.componentMaterialCode()))
                    throw new IllegalArgumentException("A BOM cannot directly contain its parent material");
                requireMaterial(command.tenantId(), line.componentMaterialCode());
            }

            long bomId = nextId();
            jdbc.update("""
                    INSERT INTO mom_bom
                      (id, tenant_id, bom_code, parent_material_code, revision_no, bom_status,
                       effective_from, effective_to, change_reason)
                    VALUES (?, ?, ?, ?, ?, 'DRAFT', ?, ?, ?)
                    """,
                    bomId, command.tenantId(), command.bomCode(), command.parentMaterialCode(),
                    command.revisionNo(), Date.valueOf(command.effectiveFrom()),
                    command.effectiveTo() == null ? null : Date.valueOf(command.effectiveTo()),
                    command.changeReason());

            for (BomLineCommand line : command.lines()) {
                jdbc.update("""
                        INSERT INTO mom_bom_line
                          (id, tenant_id, bom_id, line_no, component_material_code,
                           required_quantity, unit_code, scrap_rate, issue_policy)
                        VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                        """,
                        nextId(), command.tenantId(), bomId, line.lineNo(), line.componentMaterialCode(),
                        line.requiredQuantity(), line.unitCode(), line.scrapRate(), line.issuePolicy());
            }
            return new BomRevisionReceipt(bomId, command.tenantId(), command.bomCode(),
                    command.parentMaterialCode(), command.revisionNo(), "DRAFT",
                    command.effectiveFrom(), command.effectiveTo(), command.lines().size());
        });
    }

    public List<BomRevisionReceipt> findEffective(long tenantId, String parentMaterialCode, LocalDate productionDate) {
        if (tenantId <= 0) throw new IllegalArgumentException("tenantId must be positive");
        Objects.requireNonNull(parentMaterialCode, "parentMaterialCode");
        Objects.requireNonNull(productionDate, "productionDate");
        return jdbc.query("""
                SELECT b.id, b.tenant_id, b.bom_code, b.parent_material_code, b.revision_no,
                       b.bom_status, b.effective_from, b.effective_to,
                       (SELECT COUNT(*) FROM mom_bom_line bl
                         WHERE bl.tenant_id = b.tenant_id AND bl.bom_id = b.id) AS line_count
                  FROM mom_bom b
                 WHERE b.tenant_id = ? AND b.parent_material_code = ?
                   AND b.bom_status = 'RELEASED' AND b.deleted = 0
                   AND b.effective_from <= ?
                   AND (b.effective_to IS NULL OR b.effective_to >= ?)
                 ORDER BY b.revision_no DESC, b.id DESC
                """,
                (rs, rowNum) -> new BomRevisionReceipt(
                        rs.getLong("id"), rs.getLong("tenant_id"), rs.getString("bom_code"),
                        rs.getString("parent_material_code"), rs.getInt("revision_no"),
                        rs.getString("bom_status"), rs.getDate("effective_from").toLocalDate(),
                        rs.getDate("effective_to") == null ? null : rs.getDate("effective_to").toLocalDate(),
                        rs.getInt("line_count")),
                tenantId, parentMaterialCode, Date.valueOf(productionDate), Date.valueOf(productionDate));
    }

    public BomRevisionReceipt release(long tenantId, long bomId, long actorUserId) {
        if (tenantId <= 0 || bomId <= 0 || actorUserId <= 0)
            throw new IllegalArgumentException("tenantId, bomId and actorUserId must be positive");
        return transaction.execute(status -> {
            // Always acquire the shared parent-material mutex before locking an individual BOM row.
            // Locking each BOM first can deadlock when two drafts are released concurrently: each
            // transaction owns its draft row while the range scan encounters the other draft.
            String parentMaterialCode;
            try {
                parentMaterialCode = jdbc.queryForObject("""
                        SELECT parent_material_code FROM mom_bom
                         WHERE tenant_id = ? AND id = ? AND deleted = 0
                        """, String.class, tenantId, bomId);
            } catch (EmptyResultDataAccessException ex) {
                throw new IllegalArgumentException("BOM revision not found in tenant", ex);
            }

            try {
                jdbc.queryForObject("""
                        SELECT id FROM mom_material
                         WHERE tenant_id = ? AND material_code = ? AND deleted = 0
                         FOR UPDATE
                        """, Long.class, tenantId, parentMaterialCode);
            } catch (EmptyResultDataAccessException ex) {
                throw new IllegalStateException("BOM parent material no longer exists in tenant", ex);
            }

            BomRow bom = lockBom(tenantId, bomId);
            if (!"DRAFT".equals(bom.status))
                throw new IllegalStateException("Only DRAFT BOM revisions can be released");

            // Use a current/locking read: under MySQL REPEATABLE READ, a plain SELECT
            // may reuse a snapshot established before waiting for the parent-material mutex.
            // The parent mutex is acquired first, so this range lock cannot deadlock with
            // another release following the same lock order.
            List<DateRange> releasedRanges = jdbc.query("""
                    SELECT effective_from, effective_to
                      FROM mom_bom
                     WHERE tenant_id = ? AND parent_material_code = ? AND bom_status = 'RELEASED'
                       AND deleted = 0 AND id <> ?
                     FOR UPDATE
                    """, RANGE_MAPPER, tenantId, bom.parentMaterialCode, bom.id);
            for (DateRange range : releasedRanges) {
                if (overlaps(bom.effectiveFrom, bom.effectiveTo, range.from, range.to))
                    throw new IllegalStateException("Released BOM effective periods overlap for material "
                            + bom.parentMaterialCode);
            }

            int updated = jdbc.update("""
                    UPDATE mom_bom
                       SET bom_status = 'RELEASED', released_by = ?, released_at = ?
                     WHERE tenant_id = ? AND id = ? AND bom_status = 'DRAFT'
                    """, actorUserId, Timestamp.from(clock.instant()), tenantId, bomId);
            if (updated != 1) throw new IllegalStateException("BOM revision changed concurrently");
            return new BomRevisionReceipt(bom.id, tenantId, bom.bomCode, bom.parentMaterialCode,
                    bom.revisionNo, "RELEASED", bom.effectiveFrom, bom.effectiveTo,
                    jdbc.queryForObject("SELECT COUNT(*) FROM mom_bom_line WHERE tenant_id=? AND bom_id=?",
                            Integer.class, tenantId, bomId));
        });
    }

    private BomRow lockBom(long tenantId, long bomId) {
        try {
            return jdbc.queryForObject("""
                    SELECT id, bom_code, parent_material_code, revision_no, bom_status, effective_from, effective_to
                      FROM mom_bom
                     WHERE tenant_id = ? AND id = ? AND deleted = 0
                     FOR UPDATE
                    """, BOM_MAPPER, tenantId, bomId);
        } catch (EmptyResultDataAccessException ex) {
            throw new IllegalArgumentException("BOM revision not found in tenant", ex);
        }
    }

    private void requireMaterial(long tenantId, String materialCode) {
        Integer count = jdbc.queryForObject("""
                SELECT COUNT(*) FROM mom_material
                 WHERE tenant_id = ? AND material_code = ? AND deleted = 0
                """, Integer.class, tenantId, materialCode);
        if (count == null || count != 1)
            throw new IllegalArgumentException("Material " + materialCode + " not found in tenant");
    }

    private long nextId() {
        long id = idSupplier.getAsLong();
        if (id <= 0) throw new IllegalStateException("ID supplier must return a positive ID");
        return id;
    }

    private static boolean overlaps(LocalDate aFrom, LocalDate aTo, LocalDate bFrom, LocalDate bTo) {
        LocalDate aEnd = aTo == null ? LocalDate.MAX : aTo;
        LocalDate bEnd = bTo == null ? LocalDate.MAX : bTo;
        return !aEnd.isBefore(bFrom) && !bEnd.isBefore(aFrom);
    }

    private record BomRow(long id, String bomCode, String parentMaterialCode, int revisionNo,
                          String status, LocalDate effectiveFrom, LocalDate effectiveTo) { }
    private record DateRange(LocalDate from, LocalDate to) { }
}
