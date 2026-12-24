package com.mom.manufacturing.persistence.bom;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Statement;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.*;

@EnabledIfEnvironmentVariable(named = "MYSQL_TEST_URL", matches = ".+")
class JdbcBomRevisionMySqlTest {
    private DataSource dataSource;
    private JdbcTemplate jdbc;
    private JdbcBomRevisionService service;
    private AtomicLong ids;

    @BeforeEach
    void setUp() throws Exception {
        DriverManagerDataSource mysql = new DriverManagerDataSource();
        mysql.setDriverClassName("com.mysql.cj.jdbc.Driver");
        mysql.setUrl(System.getenv("MYSQL_TEST_URL"));
        mysql.setUsername(System.getenv("MYSQL_TEST_USER"));
        mysql.setPassword(System.getenv("MYSQL_TEST_PASSWORD"));
        dataSource = mysql;
        jdbc = new JdbcTemplate(dataSource);
        try (Connection connection = dataSource.getConnection(); Statement sql = connection.createStatement()) {
            sql.execute("DROP TABLE IF EXISTS mom_bom_line");
            sql.execute("DROP TABLE IF EXISTS mom_bom");
            sql.execute("DROP TABLE IF EXISTS mom_material");
            sql.execute("""
                    CREATE TABLE mom_material (
                      id BIGINT NOT NULL PRIMARY KEY, tenant_id BIGINT NOT NULL,
                      material_code VARCHAR(64) NOT NULL, deleted TINYINT NOT NULL DEFAULT 0,
                      UNIQUE KEY uk_material (tenant_id, material_code)
                    ) ENGINE=InnoDB
                    """);
            sql.execute("""
                    CREATE TABLE mom_bom (
                      id BIGINT NOT NULL PRIMARY KEY, tenant_id BIGINT NOT NULL,
                      bom_code VARCHAR(64) NOT NULL, parent_material_code VARCHAR(64) NOT NULL,
                      revision_no INT NOT NULL, bom_status VARCHAR(20) NOT NULL,
                      effective_from DATE NOT NULL, effective_to DATE NULL,
                      change_reason VARCHAR(500), released_by BIGINT NULL, released_at DATETIME NULL,
                      deleted TINYINT NOT NULL DEFAULT 0,
                      UNIQUE KEY uk_revision (tenant_id, bom_code, revision_no),
                      KEY idx_material_status (tenant_id, parent_material_code, bom_status)
                    ) ENGINE=InnoDB
                    """);
            sql.execute("""
                    CREATE TABLE mom_bom_line (
                      id BIGINT NOT NULL PRIMARY KEY, tenant_id BIGINT NOT NULL,
                      bom_id BIGINT NOT NULL, line_no INT NOT NULL,
                      component_material_code VARCHAR(64) NOT NULL,
                      required_quantity DECIMAL(20,6) NOT NULL, unit_code VARCHAR(16) NOT NULL,
                      scrap_rate DECIMAL(9,6) NOT NULL, issue_policy VARCHAR(20) NOT NULL,
                      UNIQUE KEY uk_bom_line (tenant_id, bom_id, line_no)
                    ) ENGINE=InnoDB
                    """);
            sql.execute("INSERT INTO mom_material(id,tenant_id,material_code) VALUES (1,77,'FG-LOCK'),(2,77,'RM-LOCK')");
        }
        ids = new AtomicLong(1000);
        service = new JdbcBomRevisionService(dataSource, ids::incrementAndGet,
                Clock.fixed(Instant.parse("2026-12-24T00:00:00Z"), ZoneOffset.UTC));
    }

    @Test
    void concurrentOverlappingReleasesForSameParentMaterialAreSerialized() throws Exception {
        var first = createDraft("BOM-RACE-A");
        var second = createDraft("BOM-RACE-B");
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            Future<Boolean> firstResult = pool.submit(() -> attemptRelease(start, first.bomId()));
            Future<Boolean> secondResult = pool.submit(() -> attemptRelease(start, second.bomId()));
            start.countDown();

            boolean firstReleased = firstResult.get();
            boolean secondReleased = secondResult.get();
            assertNotEquals(firstReleased, secondReleased,
                    "exactly one overlapping revision may be released for a tenant/material");
            assertEquals(1, jdbc.queryForObject("""
                    SELECT COUNT(*) FROM mom_bom
                     WHERE tenant_id=77 AND parent_material_code='FG-LOCK' AND bom_status='RELEASED'
                    """, Integer.class));
            assertEquals(1, jdbc.queryForObject("""
                    SELECT COUNT(*) FROM mom_bom
                     WHERE tenant_id=77 AND parent_material_code='FG-LOCK' AND bom_status='DRAFT'
                    """, Integer.class));
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void effectiveRevisionLookupUsesInclusiveDateBoundsAndTenantIsolation() {
        var first = createDraft("BOM-EFFECTIVE-A");
        service.release(77, first.bomId(), 9001);
        var otherTenant = service.createDraft(new BomRevisionDraftCommand(78, "BOM-EFFECTIVE-B",
                "FG-LOCK", 1, LocalDate.of(2026, 1, 1), null, "other tenant",
                List.of(new BomLineCommand(1, "RM-LOCK", new BigDecimal("1.0"),
                        "PCS", BigDecimal.ZERO, "PICK"))));
        // The other tenant's materials are intentionally absent; a cross-tenant draft must fail closed.
        assertThrows(IllegalArgumentException.class, () -> service.release(78, otherTenant.bomId(), 9002));

        var onEndDate = service.findEffective(77, "FG-LOCK", LocalDate.of(2026, 12, 31));
        assertEquals(1, onEndDate.size());
        assertEquals(first.bomId(), onEndDate.get(0).bomId());
        assertTrue(service.findEffective(77, "FG-LOCK", LocalDate.of(2027, 1, 1)).isEmpty());
        assertTrue(service.findEffective(78, "FG-LOCK", LocalDate.of(2026, 12, 31)).isEmpty());
    }

    private BomRevisionReceipt createDraft(String code) {
        return service.createDraft(new BomRevisionDraftCommand(77, code, "FG-LOCK", 1,
                LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31), "concurrency test",
                List.of(new BomLineCommand(1, "RM-LOCK", new BigDecimal("1.0"),
                        "PCS", BigDecimal.ZERO, "PICK"))));
    }

    private boolean attemptRelease(CountDownLatch start, long bomId) throws Exception {
        start.await();
        try {
            service.release(77, bomId, 9001);
            return true;
        } catch (IllegalStateException expected) {
            return false;
        }
    }
}
