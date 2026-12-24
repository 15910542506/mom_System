package com.mom.manufacturing.persistence.inventory;

import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class JdbcInventoryQueryServiceTest {
    private JdbcTemplate jdbc;
    private JdbcInventoryQueryService service;

    @BeforeEach void setUp() {
        JdbcDataSource ds = new JdbcDataSource();
        ds.setURL("jdbc:h2:mem:inventory-query;MODE=MySQL;DB_CLOSE_DELAY=-1");
        jdbc = new JdbcTemplate(ds);
        jdbc.execute("""
                CREATE TABLE IF NOT EXISTS mom_inventory_balance (
                  id BIGINT PRIMARY KEY, tenant_id BIGINT NOT NULL, material_code VARCHAR(64) NOT NULL,
                  warehouse_code VARCHAR(64) NOT NULL, on_hand_quantity DECIMAL(20,6) NOT NULL,
                  reserved_quantity DECIMAL(20,6) NOT NULL, safety_stock_quantity DECIMAL(20,6) NOT NULL,
                  row_version BIGINT NOT NULL, UNIQUE(tenant_id,material_code,warehouse_code))
                """);
        jdbc.execute("""
                CREATE TABLE IF NOT EXISTS mom_inventory_transaction (
                  id BIGINT PRIMARY KEY, tenant_id BIGINT NOT NULL, transaction_no VARCHAR(96) NOT NULL,
                  idempotency_key VARCHAR(128) NOT NULL, material_code VARCHAR(64) NOT NULL,
                  warehouse_code VARCHAR(64) NOT NULL, transaction_type VARCHAR(24) NOT NULL,
                  quantity_delta DECIMAL(20,6) NOT NULL, source_document_type VARCHAR(32),
                  source_document_no VARCHAR(96), occurred_at TIMESTAMP NOT NULL, actor_user_id BIGINT,
                  remark VARCHAR(500))
                """);
        jdbc.update("DELETE FROM mom_inventory_transaction");
        jdbc.update("DELETE FROM mom_inventory_balance");
        jdbc.update("""
                INSERT INTO mom_inventory_balance(id,tenant_id,material_code,warehouse_code,on_hand_quantity,
                  reserved_quantity,safety_stock_quantity,row_version)
                VALUES (1,77,'FRAME','WH1',100,20,10,3),(2,78,'FRAME','WH1',500,0,0,1)
                """);
        jdbc.update("""
                INSERT INTO mom_inventory_transaction(id,tenant_id,transaction_no,idempotency_key,material_code,
                  warehouse_code,transaction_type,quantity_delta,source_document_type,source_document_no,
                  occurred_at,actor_user_id,remark)
                VALUES (1,77,'TX-1','K-1','FRAME','WH1','RECEIPT',50,'PO','PO-1','2026-12-01 08:00:00',9001,'first'),
                       (2,77,'TX-2','K-2','FRAME','WH1','ISSUE',-10,'MO','MO-1','2026-12-02 08:00:00',9002,'second'),
                       (3,77,'TX-3','K-3','WHEEL','WH2','RECEIPT',20,'PO','PO-2','2026-12-03 08:00:00',NULL,'third'),
                       (4,78,'TX-4','K-4','FRAME','WH1','RECEIPT',100,'PO','PO-3','2026-12-04 08:00:00',9003,'other tenant')
                """);
        service = new JdbcInventoryQueryService(ds);
    }

    @Test void balanceQueryDerivesAvailableAndEnforcesTenantBoundary() {
        InventoryBalanceReceipt result = service.findBalance(77, "FRAME", "WH1");
        assertNotNull(result);
        assertEquals(0, new BigDecimal("70").compareTo(result.availableQuantity()));
        assertEquals(3, result.rowVersion());
        assertNull(service.findBalance(79, "FRAME", "WH1"));
        assertEquals(0, new BigDecimal("500").compareTo(service.findBalance(78, "FRAME", "WH1").onHandQuantity()));
    }

    @Test void transactionQueryFiltersTenantMaterialWarehouseAndTimeInDescendingOrder() {
        var result = service.findTransactions(77, "FRAME", "WH1",
                LocalDateTime.parse("2026-12-01T00:00:00"),
                LocalDateTime.parse("2026-12-03T00:00:00"), 10);
        assertEquals(2, result.size());
        assertEquals("TX-2", result.get(0).transactionNo());
        assertEquals("TX-1", result.get(1).transactionNo());
        assertEquals(9002L, result.get(0).actorUserId());
        var all = service.findTransactions(77, null, null, null, null, 2);
        assertEquals(2, all.size());
        assertEquals("TX-3", all.get(0).transactionNo());
    }

    @Test void queryValidatesTenantDateRangeAndPageLimit() {
        assertThrows(IllegalArgumentException.class, () -> service.findBalance(0, "FRAME", "WH1"));
        assertThrows(IllegalArgumentException.class,
                () -> service.findTransactions(77, null, null,
                        LocalDateTime.parse("2026-12-04T00:00:00"),
                        LocalDateTime.parse("2026-12-03T00:00:00"), 10));
        assertThrows(IllegalArgumentException.class, () -> service.findTransactions(77, null, null, null, null, 201));
    }
}
