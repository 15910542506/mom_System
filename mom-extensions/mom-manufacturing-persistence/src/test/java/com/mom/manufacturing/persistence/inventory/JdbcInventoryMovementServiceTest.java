package com.mom.manufacturing.persistence.inventory;

import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.*;

class JdbcInventoryMovementServiceTest {
    private JdbcTemplate jdbc;
    private JdbcInventoryMovementService service;

    @BeforeEach void setUp() {
        JdbcDataSource ds = new JdbcDataSource();
        ds.setURL("jdbc:h2:mem:movement;MODE=MySQL;DB_CLOSE_DELAY=-1");
        jdbc = new JdbcTemplate(ds);
        jdbc.execute("""
                CREATE TABLE IF NOT EXISTS mom_inventory_balance (
                  id BIGINT PRIMARY KEY, tenant_id BIGINT NOT NULL, material_code VARCHAR(64) NOT NULL,
                  warehouse_code VARCHAR(64) NOT NULL, on_hand_quantity DECIMAL(20,6) NOT NULL,
                  reserved_quantity DECIMAL(20,6) NOT NULL, safety_stock_quantity DECIMAL(20,6) NOT NULL,
                  row_version BIGINT NOT NULL, UNIQUE(tenant_id,material_code,warehouse_code))
                """);
        jdbc.execute("""
                CREATE TABLE IF NOT EXISTS mom_inventory_lot_balance (
                  id BIGINT PRIMARY KEY, tenant_id BIGINT NOT NULL, material_code VARCHAR(64) NOT NULL,
                  warehouse_code VARCHAR(64) NOT NULL, lot_no VARCHAR(64) NOT NULL,
                  on_hand_quantity DECIMAL(20,6) NOT NULL, row_version BIGINT NOT NULL,
                  UNIQUE(tenant_id,material_code,warehouse_code,lot_no))
                """);
        jdbc.execute("""
                CREATE TABLE IF NOT EXISTS mom_inventory_idempotency_lock (
                  id BIGINT PRIMARY KEY, tenant_id BIGINT NOT NULL, idempotency_key VARCHAR(128) NOT NULL,
                  UNIQUE(tenant_id,idempotency_key))
                """);
        jdbc.execute("""
                CREATE TABLE IF NOT EXISTS mom_inventory_transaction (
                  id BIGINT PRIMARY KEY, tenant_id BIGINT NOT NULL, transaction_no VARCHAR(96) NOT NULL,
                  idempotency_key VARCHAR(128) NOT NULL, material_code VARCHAR(64) NOT NULL,
                  warehouse_code VARCHAR(64) NOT NULL, lot_no VARCHAR(64), transaction_type VARCHAR(24) NOT NULL,
                  quantity_delta DECIMAL(20,6) NOT NULL, source_document_type VARCHAR(32),
                  source_document_no VARCHAR(96), occurred_at TIMESTAMP NOT NULL, actor_user_id BIGINT,
                  remark VARCHAR(500), UNIQUE(tenant_id,transaction_no), UNIQUE(tenant_id,idempotency_key))
                """);
        jdbc.update("DELETE FROM mom_inventory_transaction");
        jdbc.update("DELETE FROM mom_inventory_lot_balance");
        jdbc.update("DELETE FROM mom_inventory_idempotency_lock");
        jdbc.update("DELETE FROM mom_inventory_balance");
        jdbc.update("""
                INSERT INTO mom_inventory_balance(id,tenant_id,material_code,warehouse_code,on_hand_quantity,
                  reserved_quantity,safety_stock_quantity,row_version) VALUES (1,77,'FRAME','WH1',100,20,10,0)
                """);
        AtomicLong ids = new AtomicLong(10);
        service = new JdbcInventoryMovementService(ds, ids::incrementAndGet,
                Clock.fixed(Instant.parse("2026-12-24T08:00:00Z"), ZoneOffset.UTC));
    }

    private InventoryMovementCommand command(String no, String key, InventoryMovementCommand.Type type, String delta) {
        return new InventoryMovementCommand(77, no, key, "FRAME", "WH1", type, new BigDecimal(delta),
                "MANUAL", no, 9001L, "test");
    }

    @Test void postsReceiptAndIssueWithLedgerAndBalanceUpdates() {
        var receipt = service.post(command("RCV-1", "KEY-1", InventoryMovementCommand.Type.RECEIPT, "50"));
        assertEquals(0, new BigDecimal("150").compareTo(receipt.onHandQuantity()));
        assertEquals(1, receipt.rowVersion());
        var issue = service.post(command("ISS-1", "KEY-2", InventoryMovementCommand.Type.ISSUE, "-30"));
        assertEquals(0, new BigDecimal("120").compareTo(issue.onHandQuantity()));
        assertEquals(2, issue.rowVersion());
        assertEquals(2, jdbc.queryForObject("SELECT COUNT(*) FROM mom_inventory_transaction", Integer.class));
    }

    @Test void returnAndAdjustmentAreRecordedAsSignedMovements() {
        var returned = service.post(command("RET-1", "KEY-3", InventoryMovementCommand.Type.RETURN, "5"));
        assertEquals(0, new BigDecimal("105").compareTo(returned.onHandQuantity()));
        var adjusted = service.post(command("ADJ-1", "KEY-4", InventoryMovementCommand.Type.ADJUSTMENT, "-5"));
        assertEquals(0, new BigDecimal("100").compareTo(adjusted.onHandQuantity()));
    }

    @Test void rejectsIssueThatConsumesReservedOrSafetyStock() {
        assertThrows(InventoryReservationException.class,
                () -> service.post(command("ISS-2", "KEY-5", InventoryMovementCommand.Type.ISSUE, "-71")));
        assertEquals(0, new BigDecimal("100").compareTo(jdbc.queryForObject(
                "SELECT on_hand_quantity FROM mom_inventory_balance WHERE tenant_id=77", BigDecimal.class)));
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM mom_inventory_transaction", Integer.class));
    }

    @Test void idempotentReplayDoesNotDoublePostAndRejectsKeyReuse() {
        var first = service.post(command("RCV-2", "KEY-6", InventoryMovementCommand.Type.RECEIPT, "10"));
        var replay = service.post(command("RCV-2", "KEY-6", InventoryMovementCommand.Type.RECEIPT, "10"));
        assertFalse(first.replayed());
        assertTrue(replay.replayed());
        assertEquals(0, new BigDecimal("110").compareTo(replay.onHandQuantity()));
        assertThrows(InventoryReservationException.class,
                () -> service.post(command("RCV-OTHER", "KEY-6", InventoryMovementCommand.Type.RECEIPT, "10")));
        assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM mom_inventory_transaction", Integer.class));
    }

    @Test void lotAwareReceiptAndIssueUpdateTheSameBatchBalance() {
        var receipt=new InventoryMovementCommand(77,"LOT-RCV","LOT-KEY-1","FRAME","WH1",
            InventoryMovementCommand.Type.RECEIPT,new BigDecimal("5"),"PURCHASE_RECEIPT","PR-LOT",
            9001L,"lot receipt","LOT-A");
        service.post(receipt);
        var issue=new InventoryMovementCommand(77,"LOT-ISS","LOT-KEY-2","FRAME","WH1",
            InventoryMovementCommand.Type.ISSUE,new BigDecimal("-2"),"WORK_ORDER_MATERIAL","MR-LOT",
            9001L,"lot issue","LOT-A");
        service.post(issue);
        assertEquals(0,new BigDecimal("3").compareTo(jdbc.queryForObject(
            "SELECT on_hand_quantity FROM mom_inventory_lot_balance WHERE tenant_id=77 AND lot_no='LOT-A'",BigDecimal.class)));
        assertEquals(0,new BigDecimal("103").compareTo(jdbc.queryForObject(
            "SELECT on_hand_quantity FROM mom_inventory_balance WHERE tenant_id=77",BigDecimal.class)));
    }

    @Test void validatesMovementDirectionAndTenant() {
        assertThrows(IllegalArgumentException.class, () -> command("BAD", "K", InventoryMovementCommand.Type.RECEIPT, "-1"));
        assertThrows(IllegalArgumentException.class, () -> new InventoryMovementCommand(0, "N", "K", "M", "W",
                InventoryMovementCommand.Type.RECEIPT, BigDecimal.ONE, null, null, null, null));
    }
}
