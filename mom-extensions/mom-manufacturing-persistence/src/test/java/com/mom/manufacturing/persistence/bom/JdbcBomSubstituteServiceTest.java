package com.mom.manufacturing.persistence.bom;

import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.*;

class JdbcBomSubstituteServiceTest {
    private DataSource dataSource;
    private JdbcBomSubstituteService service;

    @BeforeEach
    void setUp() throws Exception {
        JdbcDataSource h2 = new JdbcDataSource();
        h2.setURL("jdbc:h2:mem:mom_substitute_" + System.nanoTime()
                + ";MODE=MySQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE");
        dataSource = h2;
        try (Connection connection = h2.getConnection(); Statement sql = connection.createStatement()) {
            sql.execute("CREATE TABLE mom_material (id BIGINT PRIMARY KEY, tenant_id BIGINT NOT NULL, material_code VARCHAR(64) NOT NULL, deleted TINYINT DEFAULT 0, UNIQUE(tenant_id, material_code))");
            sql.execute("CREATE TABLE mom_bom (id BIGINT PRIMARY KEY, tenant_id BIGINT NOT NULL, parent_material_code VARCHAR(64) NOT NULL)");
            sql.execute("CREATE TABLE mom_bom_line (id BIGINT PRIMARY KEY, tenant_id BIGINT NOT NULL, bom_id BIGINT NOT NULL, component_material_code VARCHAR(64) NOT NULL)");
            sql.execute("""
                    CREATE TABLE mom_bom_substitute (
                      id BIGINT PRIMARY KEY, tenant_id BIGINT NOT NULL, bom_line_id BIGINT NOT NULL,
                      substitute_material_code VARCHAR(64) NOT NULL, priority_no INT NOT NULL,
                      conversion_ratio DECIMAL(20,8) NOT NULL, substitute_status VARCHAR(20) NOT NULL,
                      effective_from DATE NOT NULL, effective_to DATE
                    )
                    """);
            sql.execute("INSERT INTO mom_material VALUES (1,7,'FG',0),(2,7,'COMP',0),(3,7,'ALT-1',0),(4,7,'ALT-2',0),(5,8,'ALT-1',0)");
            sql.execute("INSERT INTO mom_bom VALUES (10,7,'FG')");
            sql.execute("INSERT INTO mom_bom_line VALUES (20,7,10,'COMP')");
        }
        AtomicLong ids = new AtomicLong(100);
        service = new JdbcBomSubstituteService(dataSource, ids::incrementAndGet);
    }

    @Test
    void createsReleasesAndSelectsEffectiveRulesByPriority() {
        var second = service.createDraft(command("ALT-2", 2, "1.5",
                LocalDate.of(2026, 1, 1), null));
        var first = service.createDraft(command("ALT-1", 1, "2.0",
                LocalDate.of(2026, 1, 1), null));
        assertEquals("RELEASED", service.release(7, first.id()).status());
        assertEquals("RELEASED", service.release(7, second.id()).status());

        var selected = service.findEffective(7, 20, LocalDate.of(2026, 12, 24));
        assertEquals(2, selected.size());
        assertEquals("ALT-1", selected.get(0).substituteMaterialCode());
        assertEquals(new BigDecimal("2.00000000"), selected.get(0).conversionRatio());
        assertTrue(service.findEffective(8, 20, LocalDate.of(2026, 12, 24)).isEmpty());
        assertTrue(service.findEffective(7, 20, LocalDate.of(2025, 12, 31)).isEmpty());
    }

    @Test
    void rejectsSamePriorityOverlappingReleaseAndPreservesDraft() {
        var first = service.createDraft(command("ALT-1", 1, "1",
                LocalDate.of(2026, 1, 1), LocalDate.of(2026, 6, 30)));
        service.release(7, first.id());
        var conflict = service.createDraft(command("ALT-2", 1, "1",
                LocalDate.of(2026, 6, 30), null));
        assertThrows(IllegalStateException.class, () -> service.release(7, conflict.id()));
        assertEquals("DRAFT", new org.springframework.jdbc.core.JdbcTemplate(dataSource)
                .queryForObject("SELECT substitute_status FROM mom_bom_substitute WHERE tenant_id=7 AND id=?",
                        String.class, conflict.id()));
    }

    @Test
    void rejectsCrossTenantMissingLineAndSelfSubstitution() {
        assertThrows(IllegalArgumentException.class, () -> service.createDraft(
                new BomSubstituteCommand(8, 20, "ALT-1", 1, BigDecimal.ONE,
                        LocalDate.of(2026, 1, 1), null)));
        assertThrows(IllegalArgumentException.class, () -> service.createDraft(
                new BomSubstituteCommand(7, 999, "ALT-1", 1, BigDecimal.ONE,
                        LocalDate.of(2026, 1, 1), null)));
        assertThrows(IllegalArgumentException.class, () -> service.createDraft(
                new BomSubstituteCommand(7, 20, "COMP", 1, BigDecimal.ONE,
                        LocalDate.of(2026, 1, 1), null)));
    }

    private BomSubstituteCommand command(String material, int priority, String ratio,
                                         LocalDate from, LocalDate to) {
        return new BomSubstituteCommand(7, 20, material, priority, new BigDecimal(ratio), from, to);
    }
}
