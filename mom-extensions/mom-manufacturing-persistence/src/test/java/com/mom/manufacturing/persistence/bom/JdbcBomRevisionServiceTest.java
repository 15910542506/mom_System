package com.mom.manufacturing.persistence.bom;

import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Statement;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.*;

class JdbcBomRevisionServiceTest {
    private DataSource dataSource;
    private JdbcBomRevisionService service;
    private AtomicLong ids;

    @BeforeEach
    void setUp() throws Exception {
        JdbcDataSource h2 = new JdbcDataSource();
        h2.setURL("jdbc:h2:mem:mom_bom_" + System.nanoTime()
                + ";MODE=MySQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE");
        dataSource = h2;
        try (Connection connection = h2.getConnection(); Statement sql = connection.createStatement()) {
            sql.execute("""
                    CREATE TABLE mom_material (
                      id BIGINT NOT NULL, tenant_id BIGINT NOT NULL, material_code VARCHAR(64) NOT NULL,
                      deleted TINYINT NOT NULL DEFAULT 0, PRIMARY KEY(id), UNIQUE(tenant_id, material_code)
                    )
                    """);
            sql.execute("""
                    CREATE TABLE mom_bom (
                      id BIGINT NOT NULL, tenant_id BIGINT NOT NULL, bom_code VARCHAR(64) NOT NULL,
                      parent_material_code VARCHAR(64) NOT NULL, revision_no INT NOT NULL,
                      bom_status VARCHAR(20) NOT NULL, effective_from DATE NOT NULL, effective_to DATE,
                      change_reason VARCHAR(500), released_by BIGINT, released_at TIMESTAMP,
                      deleted TINYINT NOT NULL DEFAULT 0, PRIMARY KEY(id),
                      UNIQUE(tenant_id, bom_code, revision_no)
                    )
                    """);
            sql.execute("""
                    CREATE TABLE mom_bom_line (
                      id BIGINT NOT NULL, tenant_id BIGINT NOT NULL, bom_id BIGINT NOT NULL,
                      line_no INT NOT NULL, component_material_code VARCHAR(64) NOT NULL,
                      required_quantity DECIMAL(20,6) NOT NULL, unit_code VARCHAR(16) NOT NULL,
                      scrap_rate DECIMAL(9,6) NOT NULL, issue_policy VARCHAR(20) NOT NULL,
                      PRIMARY KEY(id), UNIQUE(tenant_id, bom_id, line_no)
                    )
                    """);
            sql.execute("INSERT INTO mom_material(id,tenant_id,material_code) VALUES (1,7,'FG-1'),(2,7,'RM-1'),(3,8,'FG-1'),(4,8,'RM-1')");
        }
        ids = new AtomicLong(100);
        service = new JdbcBomRevisionService(dataSource, ids::incrementAndGet,
                Clock.fixed(Instant.parse("2026-12-24T00:00:00Z"), ZoneOffset.UTC));
    }

    @Test
    void createsDraftAndReleasesItWithTenantScopedMaterialOwnership() {
        var draft = service.createDraft(command(7, "BOM-1", 1,
                LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31)));
        assertEquals("DRAFT", draft.status());
        assertEquals(1, draft.lineCount());

        var released = service.release(7, draft.bomId(), 9001);
        assertEquals("RELEASED", released.status());
        assertEquals(1, released.lineCount());
        assertEquals(1, new org.springframework.jdbc.core.JdbcTemplate(dataSource).queryForObject(
                "SELECT COUNT(*) FROM mom_bom WHERE tenant_id=7 AND id=? AND bom_status='RELEASED'",
                Integer.class, draft.bomId()));
        assertThrows(IllegalStateException.class, () -> service.release(7, draft.bomId(), 9001));
        assertThrows(IllegalArgumentException.class, () -> service.release(8, draft.bomId(), 9001));
    }

    @Test
    void rejectsInclusiveOverlapAndKeepsConflictingRevisionDraft() {
        var first = service.createDraft(command(7, "BOM-A", 1,
                LocalDate.of(2026, 1, 1), LocalDate.of(2026, 6, 30)));
        service.release(7, first.bomId(), 9001);

        var overlap = service.createDraft(command(7, "BOM-B", 1,
                LocalDate.of(2026, 6, 30), LocalDate.of(2026, 12, 31)));
        assertThrows(IllegalStateException.class, () -> service.release(7, overlap.bomId(), 9001));
        assertEquals("DRAFT", new org.springframework.jdbc.core.JdbcTemplate(dataSource).queryForObject(
                "SELECT bom_status FROM mom_bom WHERE tenant_id=7 AND id=?", String.class, overlap.bomId()));
    }

    @Test
    void allowsAdjacentNonOverlappingAndDifferentTenantRevisions() {
        var first = service.createDraft(command(7, "BOM-A", 1,
                LocalDate.of(2026, 1, 1), LocalDate.of(2026, 6, 30)));
        service.release(7, first.bomId(), 9001);
        var next = service.createDraft(command(7, "BOM-B", 1,
                LocalDate.of(2026, 7, 1), null));
        assertEquals("RELEASED", service.release(7, next.bomId(), 9001).status());

        var otherTenant = service.createDraft(command(8, "BOM-A", 1,
                LocalDate.of(2026, 1, 1), null, "FG-1"));
        assertEquals("RELEASED", service.release(8, otherTenant.bomId(), 9002).status());
    }

    @Test
    void invalidLinesAndMissingTenantMaterialAreRejectedBeforePersistence() {
        assertThrows(IllegalArgumentException.class, () -> new BomLineCommand(1, "RM-1",
                BigDecimal.ZERO, "PCS", BigDecimal.ZERO, "PICK"));
        assertThrows(IllegalArgumentException.class, () -> new BomLineCommand(1, "RM-1",
                BigDecimal.ONE, "PCS", BigDecimal.ONE, "PICK"));
        assertThrows(IllegalArgumentException.class, () -> service.createDraft(
                command(8, "BOM-INVALID", 1, LocalDate.of(2026, 1, 1), null, "MISSING")));
        var selfLine = new BomRevisionDraftCommand(7, "BOM-SELF", "FG-1", 1,
                LocalDate.of(2026, 1, 1), null, null,
                List.of(new BomLineCommand(10, "FG-1", BigDecimal.ONE, "PCS", BigDecimal.ZERO, "PICK")));
        assertThrows(IllegalArgumentException.class, () -> service.createDraft(selfLine));
    }

    @Test
    void findsOnlyReleasedTenantScopedRevisionEffectiveOnProductionDate() {
        var released = service.createDraft(command(7, "BOM-EFFECTIVE", 3,
                LocalDate.of(2026, 4, 1), LocalDate.of(2026, 9, 30)));
        service.release(7, released.bomId(), 9001);
        var future = service.createDraft(command(7, "BOM-FUTURE", 4,
                LocalDate.of(2026, 10, 1), null));
        // Deliberately leave the future revision in DRAFT state.
        var otherTenant = service.createDraft(command(8, "BOM-OTHER", 3,
                LocalDate.of(2026, 4, 1), null, "FG-1"));
        service.release(8, otherTenant.bomId(), 9002);

        var effective = service.findEffective(7, "FG-1", LocalDate.of(2026, 9, 30));
        assertEquals(1, effective.size());
        assertEquals(released.bomId(), effective.get(0).bomId());
        assertEquals("RELEASED", effective.get(0).status());
        assertEquals(1, effective.get(0).lineCount());

        assertTrue(service.findEffective(7, "FG-1", LocalDate.of(2026, 10, 1)).isEmpty());
        assertTrue(service.findEffective(7, "FG-1", LocalDate.of(2026, 3, 31)).isEmpty());
        assertTrue(service.findEffective(8, "FG-1", LocalDate.of(2026, 9, 30)).stream()
                .anyMatch(row -> row.bomId() == otherTenant.bomId()));
        assertEquals("DRAFT", new org.springframework.jdbc.core.JdbcTemplate(dataSource)
                .queryForObject("SELECT bom_status FROM mom_bom WHERE id=?", String.class, future.bomId()));
    }

    private BomRevisionDraftCommand command(long tenant, String code, int revision,
                                             LocalDate from, LocalDate to) {
        return command(tenant, code, revision, from, to, "FG-1");
    }

    private BomRevisionDraftCommand command(long tenant, String code, int revision,
                                             LocalDate from, LocalDate to, String parent) {
        return new BomRevisionDraftCommand(tenant, code, parent, revision, from, to, "CI draft",
                List.of(new BomLineCommand(10, "RM-1", new BigDecimal("2.5"), "PCS",
                        new BigDecimal("0.02"), "PICK")));
    }
}
