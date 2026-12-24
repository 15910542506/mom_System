package com.mom.manufacturing.persistence.routing;

import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.*;

class JdbcRoutingRevisionServiceTest {
    private DataSource dataSource;
    private JdbcRoutingRevisionService service;

    @BeforeEach
    void setUp() throws Exception {
        JdbcDataSource h2 = new JdbcDataSource();
        h2.setURL("jdbc:h2:mem:mom_routing_" + System.nanoTime()
                + ";MODE=MySQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE");
        dataSource = h2;
        try (Connection c = h2.getConnection(); Statement s = c.createStatement()) {
            s.execute("CREATE TABLE mom_material (id BIGINT PRIMARY KEY, tenant_id BIGINT NOT NULL, material_code VARCHAR(64) NOT NULL, deleted TINYINT DEFAULT 0, UNIQUE(tenant_id,material_code))");
            s.execute("""
                    CREATE TABLE mom_routing (
                      id BIGINT PRIMARY KEY, tenant_id BIGINT NOT NULL, routing_code VARCHAR(64) NOT NULL,
                      parent_material_code VARCHAR(64) NOT NULL, revision_no INT NOT NULL,
                      routing_status VARCHAR(20) NOT NULL, effective_from DATE NOT NULL, effective_to DATE,
                      UNIQUE(tenant_id,routing_code,revision_no)
                    )
                    """);
            s.execute("""
                    CREATE TABLE mom_routing_operation (
                      id BIGINT PRIMARY KEY, tenant_id BIGINT NOT NULL, routing_id BIGINT NOT NULL,
                      operation_no INT NOT NULL, operation_code VARCHAR(64) NOT NULL,
                      operation_name VARCHAR(160) NOT NULL, work_center_code VARCHAR(64),
                      standard_setup_minutes DECIMAL(12,3) NOT NULL,
                      standard_run_minutes DECIMAL(12,3) NOT NULL, outsource_flag TINYINT NOT NULL,
                      UNIQUE(tenant_id,routing_id,operation_no), UNIQUE(tenant_id,routing_id,operation_code)
                    )
                    """);
            s.execute("INSERT INTO mom_material VALUES (1,7,'FG-1',0),(2,8,'FG-1',0)");
        }
        AtomicLong ids = new AtomicLong(100);
        service = new JdbcRoutingRevisionService(dataSource, ids::incrementAndGet);
    }

    @Test
    void createsReleasesAndReturnsOrderedOperations() {
        var draft = service.createDraft(command(7, "RT-1", 1,
                LocalDate.of(2026, 1, 1), null));
        assertEquals("DRAFT", draft.status());
        assertEquals(List.of("CUT", "WELD"), draft.operations().stream()
                .map(RoutingOperationReceipt::operationCode).toList());
        var released = service.release(7, draft.routingId());
        assertEquals("RELEASED", released.status());
        assertEquals(1, service.findEffective(7, "FG-1", LocalDate.of(2026, 12, 24)).size());
        assertTrue(service.findEffective(8, "FG-1", LocalDate.of(2026, 12, 24)).isEmpty());
    }

    @Test
    void rejectsInclusiveOverlapAndKeepsConflictingDraft() {
        var first = service.createDraft(command(7, "RT-A", 1,
                LocalDate.of(2026, 1, 1), LocalDate.of(2026, 6, 30)));
        service.release(7, first.routingId());
        var conflict = service.createDraft(command(7, "RT-B", 1,
                LocalDate.of(2026, 6, 30), null));
        assertThrows(IllegalStateException.class, () -> service.release(7, conflict.routingId()));
        assertEquals("DRAFT", new JdbcTemplate(dataSource).queryForObject(
                "SELECT routing_status FROM mom_routing WHERE tenant_id=7 AND id=?",
                String.class, conflict.routingId()));
    }

    @Test
    void rejectsCrossTenantMaterialAndDuplicateOperations() {
        assertThrows(IllegalArgumentException.class, () -> service.createDraft(command(9, "RT-X", 1,
                LocalDate.of(2026, 1, 1), null)));
        assertThrows(IllegalArgumentException.class, () -> new RoutingRevisionDraftCommand(7, "RT-X",
                "FG-1", 1, LocalDate.of(2026, 1, 1), null,
                List.of(operation(10, "CUT"), operation(10, "WELD"))));
    }

    private RoutingRevisionDraftCommand command(long tenant, String code, int revision,
                                                 LocalDate from, LocalDate to) {
        return new RoutingRevisionDraftCommand(tenant, code, "FG-1", revision, from, to,
                List.of(operation(10, "CUT"), operation(20, "WELD")));
    }

    private RoutingOperationCommand operation(int no, String code) {
        return new RoutingOperationCommand(no, code, code + " operation", "WC-01",
                new BigDecimal("2.000"), new BigDecimal("5.500"), false);
    }
}
