package com.mom.manufacturing.persistence.inventory;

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
import java.time.ZoneOffset;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.*;

@EnabledIfEnvironmentVariable(named = "MYSQL_TEST_URL", matches = ".+")
class JdbcInventoryReservationMySqlTest {
    private DataSource dataSource;
    private JdbcTemplate jdbc;
    private JdbcInventoryReservationService service;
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
            sql.execute("DROP TABLE IF EXISTS mom_inventory_transaction");
            sql.execute("DROP TABLE IF EXISTS mom_inventory_idempotency_lock");
            sql.execute("DROP TABLE IF EXISTS mom_inventory_reservation");
            sql.execute("DROP TABLE IF EXISTS mom_inventory_balance");
            sql.execute("""
                    CREATE TABLE mom_inventory_balance (
                      id BIGINT NOT NULL PRIMARY KEY, tenant_id BIGINT NOT NULL,
                      material_code VARCHAR(64) NOT NULL, warehouse_code VARCHAR(64) NOT NULL,
                      on_hand_quantity DECIMAL(20,6) NOT NULL, reserved_quantity DECIMAL(20,6) NOT NULL,
                      safety_stock_quantity DECIMAL(20,6) NOT NULL, row_version BIGINT NOT NULL,
                      UNIQUE KEY uk_balance (tenant_id, material_code, warehouse_code),
                      CHECK (on_hand_quantity >= 0 AND reserved_quantity >= 0 AND safety_stock_quantity >= 0),
                      CHECK (reserved_quantity <= on_hand_quantity)
                    ) ENGINE=InnoDB
                    """);
            sql.execute("""
                    CREATE TABLE mom_inventory_reservation (
                      id BIGINT NOT NULL PRIMARY KEY, tenant_id BIGINT NOT NULL,
                      reservation_no VARCHAR(96) NOT NULL, reservation_line_no INT NOT NULL,
                      source_document_type VARCHAR(32) NOT NULL, source_document_no VARCHAR(96) NOT NULL,
                      material_code VARCHAR(64) NOT NULL, warehouse_code VARCHAR(64) NOT NULL,
                      requested_quantity DECIMAL(20,6) NOT NULL, reserved_quantity DECIMAL(20,6) NOT NULL,
                      reservation_status VARCHAR(20) NOT NULL, row_version BIGINT NOT NULL,
                      UNIQUE KEY uk_reservation (tenant_id, reservation_no, reservation_line_no),
                      CHECK (requested_quantity > 0 AND reserved_quantity >= 0 AND reserved_quantity <= requested_quantity)
                    ) ENGINE=InnoDB
                    """);
            sql.execute("""
                    CREATE TABLE mom_inventory_idempotency_lock (
                      id BIGINT NOT NULL PRIMARY KEY, tenant_id BIGINT NOT NULL,
                      idempotency_key VARCHAR(128) NOT NULL,
                      UNIQUE KEY uk_inventory_idempotency_lock (tenant_id, idempotency_key)
                    ) ENGINE=InnoDB
                    """);
            sql.execute("""
                    CREATE TABLE mom_inventory_transaction (
                      id BIGINT NOT NULL PRIMARY KEY, tenant_id BIGINT NOT NULL,
                      transaction_no VARCHAR(96) NOT NULL, idempotency_key VARCHAR(128) NOT NULL,
                      material_code VARCHAR(64) NOT NULL, warehouse_code VARCHAR(64) NOT NULL, lot_no VARCHAR(64),
                      transaction_type VARCHAR(24) NOT NULL, quantity_delta DECIMAL(20,6) NOT NULL,
                      source_document_type VARCHAR(32), source_document_no VARCHAR(96),
                      occurred_at DATETIME NOT NULL, actor_user_id BIGINT, remark VARCHAR(500),
                      UNIQUE KEY uk_txn_no (tenant_id, transaction_no),
                      UNIQUE KEY uk_txn_idempotency (tenant_id, idempotency_key)
                    ) ENGINE=InnoDB
                    """);
            sql.execute("""
                    INSERT INTO mom_inventory_balance
                      (id, tenant_id, material_code, warehouse_code, on_hand_quantity,
                       reserved_quantity, safety_stock_quantity, row_version)
                    VALUES (1, 77, 'MAT-LOCK', 'WH-LOCK', 100, 0, 10, 0)
                    """);
        }
        ids = new AtomicLong(500);
        service = new JdbcInventoryReservationService(dataSource, ids::incrementAndGet,
                Clock.fixed(Instant.parse("2026-12-24T00:00:00Z"), ZoneOffset.UTC));
    }

    @Test
    void concurrentReservationsCannotOversubscribeAvailableStock() throws Exception {
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            Future<Boolean> first = pool.submit(() -> attemptReservation(start, "MYSQL-RES-A"));
            Future<Boolean> second = pool.submit(() -> attemptReservation(start, "MYSQL-RES-B"));
            start.countDown();
            boolean firstSucceeded = first.get();
            boolean secondSucceeded = second.get();

            assertNotEquals(firstSucceeded, secondSucceeded, "exactly one reservation should succeed");
            assertEquals(0, new BigDecimal("60").compareTo(jdbc.queryForObject(
                    "SELECT reserved_quantity FROM mom_inventory_balance WHERE tenant_id=77",
                    BigDecimal.class)));
            assertEquals(1, jdbc.queryForObject(
                    "SELECT COUNT(*) FROM mom_inventory_reservation WHERE tenant_id=77",
                    Integer.class));
            assertEquals(1L, jdbc.queryForObject(
                    "SELECT row_version FROM mom_inventory_balance WHERE tenant_id=77", Long.class));
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void mysqlMovementReceiptIsIdempotentAndIssueRespectsSafetyStock() {
        JdbcInventoryMovementService movements = new JdbcInventoryMovementService(dataSource,
                ids::incrementAndGet, Clock.fixed(Instant.parse("2026-12-24T00:00:00Z"), ZoneOffset.UTC));
        InventoryMovementCommand receipt = new InventoryMovementCommand(77, "MYSQL-RCV-1", "MYSQL-IDEMP-1",
                "MAT-LOCK", "WH-LOCK", InventoryMovementCommand.Type.RECEIPT, new BigDecimal("25"),
                "PURCHASE_RECEIPT", "PR-MYSQL-1", 9001L, "mysql integration");
        var first = movements.post(receipt);
        var replay = movements.post(receipt);
        assertFalse(first.replayed());
        assertTrue(replay.replayed());
        assertEquals(0, new BigDecimal("125").compareTo(jdbc.queryForObject(
                "SELECT on_hand_quantity FROM mom_inventory_balance WHERE tenant_id=77", BigDecimal.class)));
        assertEquals(1, jdbc.queryForObject(
                "SELECT COUNT(*) FROM mom_inventory_transaction WHERE tenant_id=77", Integer.class));

        InventoryMovementCommand excessiveIssue = new InventoryMovementCommand(77, "MYSQL-ISS-1", "MYSQL-IDEMP-2",
                "MAT-LOCK", "WH-LOCK", InventoryMovementCommand.Type.ISSUE, new BigDecimal("-116"),
                "WORK_ORDER", "WO-MYSQL-1", 9001L, "must preserve safety stock");
        assertThrows(InventoryReservationException.class, () -> movements.post(excessiveIssue));
        assertEquals(0, new BigDecimal("125").compareTo(jdbc.queryForObject(
                "SELECT on_hand_quantity FROM mom_inventory_balance WHERE tenant_id=77", BigDecimal.class)));
        assertEquals(1, jdbc.queryForObject(
                "SELECT COUNT(*) FROM mom_inventory_transaction WHERE tenant_id=77", Integer.class));
    }

    private boolean attemptReservation(CountDownLatch start, String reservationNo) throws Exception {
        start.await();
        try {
            service.reserve(new InventoryReservationCommand(77, reservationNo, 1, "WORK_ORDER",
                    "WO-" + reservationNo, "MAT-LOCK", "WH-LOCK", new BigDecimal("60")));
            return true;
        } catch (InventoryReservationException expected) {
            return false;
        }
    }
}
