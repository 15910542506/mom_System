package com.mom.manufacturing.persistence.bom;

import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.sql.Date;
import java.util.List;
import java.util.Objects;
import java.util.function.LongSupplier;

/**
 * Tenant-scoped BOM substitute rules. The BOM line is the serialization mutex
 * for releases sharing a component line and priority.
 */
public final class JdbcBomSubstituteService {
    private static final RowMapper<BomSubstituteReceipt> MAPPER = (rs, n) -> new BomSubstituteReceipt(
            rs.getLong("id"), rs.getLong("tenant_id"), rs.getLong("bom_line_id"),
            rs.getString("parent_material_code"), rs.getString("component_material_code"),
            rs.getString("substitute_material_code"), rs.getInt("priority_no"),
            rs.getBigDecimal("conversion_ratio"), rs.getString("substitute_status"),
            rs.getDate("effective_from").toLocalDate(),
            rs.getDate("effective_to") == null ? null : rs.getDate("effective_to").toLocalDate());

    private final JdbcTemplate jdbc;
    private final TransactionTemplate transaction;
    private final LongSupplier idSupplier;

    public JdbcBomSubstituteService(DataSource dataSource, LongSupplier idSupplier) {
        Objects.requireNonNull(dataSource, "dataSource");
        this.jdbc = new JdbcTemplate(dataSource);
        this.transaction = new TransactionTemplate(new DataSourceTransactionManager(dataSource));
        this.idSupplier = Objects.requireNonNull(idSupplier, "idSupplier");
    }

    public BomSubstituteReceipt createDraft(BomSubstituteCommand command) {
        Objects.requireNonNull(command, "command");
        return transaction.execute(status -> {
            BomLineOwner owner = requireLine(command.tenantId(), command.bomLineId(), false);
            if (owner.componentMaterialCode.equals(command.substituteMaterialCode()))
                throw new IllegalArgumentException("A component cannot substitute itself");
            requireMaterial(command.tenantId(), command.substituteMaterialCode());
            long id = nextId();
            jdbc.update("""
                    INSERT INTO mom_bom_substitute
                      (id, tenant_id, bom_line_id, substitute_material_code, priority_no,
                       conversion_ratio, substitute_status, effective_from, effective_to)
                    VALUES (?, ?, ?, ?, ?, ?, 'DRAFT', ?, ?)
                    """, id, command.tenantId(), command.bomLineId(), command.substituteMaterialCode(),
                    command.priorityNo(), command.conversionRatio(), Date.valueOf(command.effectiveFrom()),
                    command.effectiveTo() == null ? null : Date.valueOf(command.effectiveTo()));
            return receipt(command.tenantId(), id);
        });
    }

    public BomSubstituteReceipt release(long tenantId, long substituteId) {
        if (tenantId <= 0 || substituteId <= 0)
            throw new IllegalArgumentException("tenantId and substituteId must be positive");
        return transaction.execute(status -> {
            BomSubstituteReceipt candidate = receipt(tenantId, substituteId);
            // Serialize all releases for this BOM line before locking the candidate/range.
            requireLine(tenantId, candidate.bomLineId(), true);
            BomSubstituteReceipt locked = lockSubstitute(tenantId, substituteId);
            if (!"DRAFT".equals(locked.status()))
                throw new IllegalStateException("Only DRAFT substitute rules can be released");

            List<BomSubstituteReceipt> conflicts = jdbc.query("""
                    SELECT s.id, s.tenant_id, s.bom_line_id, b.parent_material_code,
                           l.component_material_code, s.substitute_material_code, s.priority_no,
                           s.conversion_ratio, s.substitute_status, s.effective_from, s.effective_to
                      FROM mom_bom_substitute s
                      JOIN mom_bom_line l ON l.tenant_id=s.tenant_id AND l.id=s.bom_line_id
                      JOIN mom_bom b ON b.tenant_id=l.tenant_id AND b.id=l.bom_id
                     WHERE s.tenant_id=? AND s.bom_line_id=? AND s.priority_no=?
                       AND s.substitute_status='RELEASED' AND s.id<>?
                       AND (s.effective_to IS NULL OR s.effective_to>=?)
                       AND (? IS NULL OR s.effective_from<=?)
                     FOR UPDATE
                    """, MAPPER, tenantId, locked.bomLineId(), locked.priorityNo(), substituteId,
                    Date.valueOf(locked.effectiveFrom()),
                    locked.effectiveTo() == null ? null : Date.valueOf(locked.effectiveTo()),
                    locked.effectiveTo() == null ? null : Date.valueOf(locked.effectiveTo()));
            if (!conflicts.isEmpty())
                throw new IllegalStateException("Released substitute rules overlap at priority "
                        + locked.priorityNo() + " for BOM line " + locked.bomLineId());

            jdbc.update("""
                    UPDATE mom_bom_substitute SET substitute_status='RELEASED'
                     WHERE tenant_id=? AND id=? AND substitute_status='DRAFT'
                    """, tenantId, substituteId);
            return receipt(tenantId, substituteId);
        });
    }

    /** Returns released, effective rules in priority order for a BOM line and production date. */
    public List<BomSubstituteReceipt> findEffective(long tenantId, long bomLineId, java.time.LocalDate productionDate) {
        if (tenantId <= 0 || bomLineId <= 0) throw new IllegalArgumentException("tenantId and bomLineId must be positive");
        Objects.requireNonNull(productionDate, "productionDate");
        return jdbc.query("""
                SELECT s.id, s.tenant_id, s.bom_line_id, b.parent_material_code,
                       l.component_material_code, s.substitute_material_code, s.priority_no,
                       s.conversion_ratio, s.substitute_status, s.effective_from, s.effective_to
                  FROM mom_bom_substitute s
                  JOIN mom_bom_line l ON l.tenant_id=s.tenant_id AND l.id=s.bom_line_id
                  JOIN mom_bom b ON b.tenant_id=l.tenant_id AND b.id=l.bom_id
                 WHERE s.tenant_id=? AND s.bom_line_id=? AND s.substitute_status='RELEASED'
                   AND s.effective_from<=? AND (s.effective_to IS NULL OR s.effective_to>=?)
                 ORDER BY s.priority_no, s.id
                """, MAPPER, tenantId, bomLineId, Date.valueOf(productionDate), Date.valueOf(productionDate));
    }

    private BomLineOwner requireLine(long tenantId, long lineId, boolean lock) {
        String sql = """
                SELECT l.component_material_code, b.parent_material_code
                  FROM mom_bom_line l
                  JOIN mom_bom b ON b.tenant_id=l.tenant_id AND b.id=l.bom_id
                 WHERE l.tenant_id=? AND l.id=?
                """ + (lock ? " FOR UPDATE" : "");
        try {
            return jdbc.queryForObject(sql, (rs, n) -> new BomLineOwner(
                    rs.getString("component_material_code"), rs.getString("parent_material_code")),
                    tenantId, lineId);
        } catch (EmptyResultDataAccessException ex) {
            throw new IllegalArgumentException("BOM line not found in tenant", ex);
        }
    }

    private void requireMaterial(long tenantId, String materialCode) {
        Integer count = jdbc.queryForObject("""
                SELECT COUNT(*) FROM mom_material
                 WHERE tenant_id=? AND material_code=? AND deleted=0
                """, Integer.class, tenantId, materialCode);
        if (count == null || count != 1)
            throw new IllegalArgumentException("Substitute material not found in tenant: " + materialCode);
    }

    private BomSubstituteReceipt lockSubstitute(long tenantId, long id) {
        try {
            return jdbc.queryForObject("""
                    SELECT s.id, s.tenant_id, s.bom_line_id, b.parent_material_code,
                           l.component_material_code, s.substitute_material_code, s.priority_no,
                           s.conversion_ratio, s.substitute_status, s.effective_from, s.effective_to
                      FROM mom_bom_substitute s
                      JOIN mom_bom_line l ON l.tenant_id=s.tenant_id AND l.id=s.bom_line_id
                      JOIN mom_bom b ON b.tenant_id=l.tenant_id AND b.id=l.bom_id
                     WHERE s.tenant_id=? AND s.id=? FOR UPDATE
                    """, MAPPER, tenantId, id);
        } catch (EmptyResultDataAccessException ex) {
            throw new IllegalArgumentException("BOM substitute rule not found in tenant", ex);
        }
    }

    private BomSubstituteReceipt receipt(long tenantId, long id) {
        try {
            return jdbc.queryForObject("""
                    SELECT s.id, s.tenant_id, s.bom_line_id, b.parent_material_code,
                           l.component_material_code, s.substitute_material_code, s.priority_no,
                           s.conversion_ratio, s.substitute_status, s.effective_from, s.effective_to
                      FROM mom_bom_substitute s
                      JOIN mom_bom_line l ON l.tenant_id=s.tenant_id AND l.id=s.bom_line_id
                      JOIN mom_bom b ON b.tenant_id=l.tenant_id AND b.id=l.bom_id
                     WHERE s.tenant_id=? AND s.id=?
                    """, MAPPER, tenantId, id);
        } catch (EmptyResultDataAccessException ex) {
            throw new IllegalArgumentException("BOM substitute rule not found in tenant", ex);
        }
    }

    private long nextId() {
        long id = idSupplier.getAsLong();
        if (id <= 0) throw new IllegalStateException("ID supplier must return a positive ID");
        return id;
    }

    private record BomLineOwner(String componentMaterialCode, String parentMaterialCode) { }
}
