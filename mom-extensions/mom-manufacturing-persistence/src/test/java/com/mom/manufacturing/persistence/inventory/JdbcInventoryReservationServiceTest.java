package com.mom.manufacturing.persistence.inventory;

import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Statement;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.*;

class JdbcInventoryReservationServiceTest {
    private JdbcDataSource dataSource;
    private JdbcInventoryReservationService service;
    private AtomicLong ids;

    @BeforeEach
    void setUp() throws Exception {
        dataSource = new JdbcDataSource();
        dataSource.setURL("jdbc:h2:mem:mom_inventory_" + System.nanoTime()
                + ";MODE=MySQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE");
        try (Connection connection = dataSource.getConnection(); Statement sql = connection.createStatement()) {
            sql.execute("""
                    CREATE TABLE mom_inventory_balance (
                      id BIGINT PRIMARY KEY, tenant_id BIGINT NOT NULL, material_code VARCHAR(64) NOT NULL,
                      warehouse_code VARCHAR(64) NOT NULL, on_hand_quantity DECIMAL(20,6) NOT NULL,
                      reserved_quantity DECIMAL(20,6) NOT NULL, safety_stock_quantity DECIMAL(20,6) NOT NULL,
                      row_version BIGINT NOT NULL,
                      UNIQUE (tenant_id, material_code, warehouse_code),
                      CHECK (on_hand_quantity >= 0 AND reserved_quantity >= 0 AND safety_stock_quantity >= 0),
                      CHECK (reserved_quantity <= on_hand_quantity)
                    )
                    """);
            sql.execute("""
                    CREATE TABLE mom_inventory_reservation (
                      id BIGINT PRIMARY KEY, tenant_id BIGINT NOT NULL, reservation_no VARCHAR(96) NOT NULL,
                      reservation_line_no INT NOT NULL, source_document_type VARCHAR(32) NOT NULL,
                      source_document_no VARCHAR(96) NOT NULL, material_code VARCHAR(64) NOT NULL,
                      warehouse_code VARCHAR(64) NOT NULL, requested_quantity DECIMAL(20,6) NOT NULL,
                      reserved_quantity DECIMAL(20,6) NOT NULL, reservation_status VARCHAR(20) NOT NULL,
                      row_version BIGINT NOT NULL, UNIQUE (tenant_id, reservation_no, reservation_line_no),
                      CHECK (requested_quantity > 0 AND reserved_quantity >= 0 AND reserved_quantity <= requested_quantity)
                    )
                    """);
            sql.execute("""
                    CREATE TABLE mom_inventory_transaction (
                      id BIGINT PRIMARY KEY, tenant_id BIGINT NOT NULL, transaction_no VARCHAR(96) NOT NULL,
                      idempotency_key VARCHAR(128) NOT NULL, material_code VARCHAR(64) NOT NULL,
                      warehouse_code VARCHAR(64) NOT NULL, transaction_type VARCHAR(24) NOT NULL,
                      quantity_delta DECIMAL(20,6) NOT NULL, source_document_type VARCHAR(32),
                      source_document_no VARCHAR(96), occurred_at TIMESTAMP NOT NULL, actor_user_id BIGINT,
                      remark VARCHAR(500), UNIQUE (tenant_id, transaction_no), UNIQUE (tenant_id, idempotency_key)
                    )
                    """);
            sql.execute("""
                    INSERT INTO mom_inventory_balance
                      (id, tenant_id, material_code, warehouse_code, on_hand_quantity,
                       reserved_quantity, safety_stock_quantity, row_version)
                    VALUES (1, 7, 'MAT-1', 'WH-1', 100, 0, 10, 0)
                    """);
            sql.execute("""
                    INSERT INTO mom_inventory_balance
                      (id, tenant_id, material_code, warehouse_code, on_hand_quantity,
                       reserved_quantity, safety_stock_quantity, row_version)
                    VALUES (2, 8, 'MAT-1', 'WH-1', 50, 0, 0, 0)
                    """);
        }
        ids = new AtomicLong(100);
        service = new JdbcInventoryReservationService(dataSource, ids::incrementAndGet,
                Clock.fixed(Instant.parse("2026-12-24T00:00:00Z"), ZoneOffset.UTC));
    }

    @Test
    void reserveReleaseAndConsumeAreAtomicAndUpdateLedger() {
        var command = command(7, "RES-1", "20");
        var reserved = service.reserve(command);
        assertEquals(InventoryReservationReceipt.Status.RESERVED, reserved.status());
        assertDecimal("20", balance("reserved_quantity", 7));
        assertDecimal("70", available(7));

        var released = service.release(7, "RES-1", 1);
        assertEquals(InventoryReservationReceipt.Status.RELEASED, released.status());
        assertDecimal("0", balance("reserved_quantity", 7));
        assertDecimal("90", available(7));

        service.reserve(command(7, "RES-2", "15"));
        var consumed = service.consume(7, "RES-2", 1, 9001L);
        assertEquals(InventoryReservationReceipt.Status.CONSUMED, consumed.status());
        assertDecimal("85", balance("on_hand_quantity", 7));
        assertDecimal("0", balance("reserved_quantity", 7));
        assertEquals(1, count("mom_inventory_transaction", 7));
        assertDecimal("-15", transactionQuantity(7));
        assertEquals(InventoryReservationReceipt.Status.CONSUMED, service.consume(7, "RES-2", 1, 9001L).status());
        assertEquals(1, count("mom_inventory_transaction", 7));
    }

    @Test
    void insufficientStockAndDuplicateReservationRollbackBalanceChanges() {
        assertThrows(InventoryReservationException.class, () -> service.reserve(command(7, "TOO-MUCH", "91")));
        assertDecimal("0", balance("reserved_quantity", 7));
        service.reserve(command(7, "DUPLICATE", "10"));
        assertThrows(RuntimeException.class, () -> service.reserve(command(7, "DUPLICATE", "10")));
        assertDecimal("10", balance("reserved_quantity", 7));
    }

    @Test
    void tenantBoundaryIsAppliedToBalanceAndReservationLookup() {
        service.reserve(command(7, "TENANT-7", "10"));
        assertDecimal("0", balance("reserved_quantity", 8));
        assertThrows(InventoryReservationException.class, () -> service.release(8, "TENANT-7", 1));
        assertDecimal("10", balance("reserved_quantity", 7));
    }

    @Test
    void validatesPositiveQuantitiesAndKeys() {
        assertThrows(IllegalArgumentException.class, () -> command(7, "BAD", "0"));
        assertThrows(IllegalArgumentException.class, () -> command(7, "BAD", "-1"));
        assertThrows(IllegalArgumentException.class, () -> new InventoryReservationCommand(
                0, "BAD", 1, "WORK_ORDER", "WO-1", "MAT-1", "WH-1", BigDecimal.ONE));
    }

    private InventoryReservationCommand command(long tenant, String reservation, String quantity) {
        return new InventoryReservationCommand(tenant, reservation, 1, "WORK_ORDER", "WO-" + reservation,
                "MAT-1", "WH-1", new BigDecimal(quantity));
    }
    private BigDecimal balance(String column, long tenant) {
        return new org.springframework.jdbc.core.JdbcTemplate(dataSource).queryForObject(
                "SELECT " + column + " FROM mom_inventory_balance WHERE tenant_id=?", BigDecimal.class, tenant);
    }
    private BigDecimal available(long tenant) {
        return new org.springframework.jdbc.core.JdbcTemplate(dataSource).queryForObject(
                "SELECT GREATEST(on_hand_quantity-reserved_quantity-safety_stock_quantity,0) "
                        + "FROM mom_inventory_balance WHERE tenant_id=?", BigDecimal.class, tenant);
    }
    private int count(String table, long tenant) {
        return new org.springframework.jdbc.core.JdbcTemplate(dataSource).queryForObject(
                "SELECT COUNT(*) FROM " + table + " WHERE tenant_id=?", Integer.class, tenant);
    }
    private BigDecimal transactionQuantity(long tenant) {
        return new org.springframework.jdbc.core.JdbcTemplate(dataSource).queryForObject(
                "SELECT quantity_delta FROM mom_inventory_transaction WHERE tenant_id=?", BigDecimal.class, tenant);
    }
    private static void assertDecimal(String expected, BigDecimal actual) {
        assertEquals(0, new BigDecimal(expected).compareTo(actual));
    }
}
