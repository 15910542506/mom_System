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
class JdbcInventoryMovementMySqlTest {
    private JdbcTemplate jdbc;
    private JdbcInventoryMovementService service;

    @BeforeEach
    void setUp() throws Exception {
        DriverManagerDataSource ds = new DriverManagerDataSource();
        ds.setDriverClassName("com.mysql.cj.jdbc.Driver");
        ds.setUrl(System.getenv("MYSQL_TEST_URL"));
        ds.setUsername(System.getenv("MYSQL_TEST_USER"));
        ds.setPassword(System.getenv("MYSQL_TEST_PASSWORD"));
        DataSource dataSource = ds;
        jdbc = new JdbcTemplate(dataSource);
        try (Connection connection = dataSource.getConnection(); Statement sql = connection.createStatement()) {
            sql.execute("DROP TABLE IF EXISTS mom_inventory_transaction");
            sql.execute("DROP TABLE IF EXISTS mom_inventory_idempotency_lock");
            sql.execute("DROP TABLE IF EXISTS mom_inventory_balance");
            sql.execute("""
                    CREATE TABLE mom_inventory_balance (
                      id BIGINT NOT NULL PRIMARY KEY, tenant_id BIGINT NOT NULL,
                      material_code VARCHAR(64) NOT NULL, warehouse_code VARCHAR(64) NOT NULL,
                      on_hand_quantity DECIMAL(20,6) NOT NULL, reserved_quantity DECIMAL(20,6) NOT NULL,
                      safety_stock_quantity DECIMAL(20,6) NOT NULL, row_version BIGINT NOT NULL,
                      UNIQUE KEY uk_balance (tenant_id, material_code, warehouse_code)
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
                      (id,tenant_id,material_code,warehouse_code,on_hand_quantity,reserved_quantity,safety_stock_quantity,row_version)
                    VALUES (1,77,'FRAME','WH1',100,0,0,0),(2,77,'WHEEL','WH1',100,0,0,0)
                    """);
        }
        AtomicLong ids = new AtomicLong(100);
        service = new JdbcInventoryMovementService(dataSource, ids::incrementAndGet,
                Clock.fixed(Instant.parse("2026-12-24T08:00:00Z"), ZoneOffset.UTC));
    }

    @Test
    void concurrentSameKeySameLocationReturnsOneReplayWithoutDoublePosting() throws Exception {
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            Future<InventoryMovementReceipt> first = pool.submit(() -> postAfter(start, command("TX-1", "KEY-SAME", "FRAME")));
            Future<InventoryMovementReceipt> second = pool.submit(() -> postAfter(start, command("TX-1", "KEY-SAME", "FRAME")));
            start.countDown();
            InventoryMovementReceipt a = first.get();
            InventoryMovementReceipt b = second.get();
            assertNotEquals(a.replayed(), b.replayed(), "one call posts and the other replays");
            assertEquals(0, new BigDecimal("110").compareTo(jdbc.queryForObject(
                    "SELECT on_hand_quantity FROM mom_inventory_balance WHERE material_code='FRAME'", BigDecimal.class)));
            assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM mom_inventory_transaction", Integer.class));
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void concurrentKeyReuseAcrossLocationsRejectsLoserAndRollsBackItsBalance() throws Exception {
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            Future<Boolean> first = pool.submit(() -> attempt(start, command("TX-2A", "KEY-CROSS", "FRAME")));
            Future<Boolean> second = pool.submit(() -> attempt(start, command("TX-2B", "KEY-CROSS", "WHEEL")));
            start.countDown();
            assertNotEquals(first.get(), second.get(), "exactly one location may claim a tenant idempotency key");
            assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM mom_inventory_transaction", Integer.class));
            assertEquals(0, new BigDecimal("210").compareTo(jdbc.queryForObject(
                    "SELECT SUM(on_hand_quantity) FROM mom_inventory_balance", BigDecimal.class)));
        } finally {
            pool.shutdownNow();
        }
    }

    private InventoryMovementReceipt postAfter(CountDownLatch start, InventoryMovementCommand command) throws Exception {
        start.await();
        return service.post(command);
    }

    private boolean attempt(CountDownLatch start, InventoryMovementCommand command) throws Exception {
        start.await();
        try {
            service.post(command);
            return true;
        } catch (InventoryReservationException expected) {
            return false;
        }
    }

    private InventoryMovementCommand command(String no, String key, String material) {
        return new InventoryMovementCommand(77, no, key, material, "WH1", InventoryMovementCommand.Type.RECEIPT,
                new BigDecimal("10"), "MANUAL", no, 9001L, "concurrency");
    }
}
