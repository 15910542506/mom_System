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
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

@EnabledIfEnvironmentVariable(named = "MYSQL_TEST_URL", matches = ".+")
class JdbcInventoryQueryServiceMySqlTest {
    private JdbcTemplate jdbc;
    private JdbcInventoryQueryService service;

    @BeforeEach void setUp() throws Exception {
        DriverManagerDataSource ds = new DriverManagerDataSource();
        ds.setDriverClassName("com.mysql.cj.jdbc.Driver");
        ds.setUrl(System.getenv("MYSQL_TEST_URL"));
        ds.setUsername(System.getenv("MYSQL_TEST_USER"));
        ds.setPassword(System.getenv("MYSQL_TEST_PASSWORD"));
        DataSource dataSource = ds;
        jdbc = new JdbcTemplate(dataSource);
        try (Connection connection = dataSource.getConnection(); Statement sql = connection.createStatement()) {
            sql.execute("DROP TABLE IF EXISTS mom_inventory_transaction");
            sql.execute("DROP TABLE IF EXISTS mom_inventory_balance");
            sql.execute("""
                    CREATE TABLE mom_inventory_balance (
                      id BIGINT NOT NULL PRIMARY KEY, tenant_id BIGINT NOT NULL,
                      material_code VARCHAR(64) NOT NULL, warehouse_code VARCHAR(64) NOT NULL,
                      on_hand_quantity DECIMAL(20,6) NOT NULL, reserved_quantity DECIMAL(20,6) NOT NULL,
                      safety_stock_quantity DECIMAL(20,6) NOT NULL, row_version BIGINT NOT NULL,
                      UNIQUE KEY uk_balance (tenant_id,material_code,warehouse_code)
                    ) ENGINE=InnoDB
                    """);
            sql.execute("""
                    CREATE TABLE mom_inventory_transaction (
                      id BIGINT NOT NULL PRIMARY KEY, tenant_id BIGINT NOT NULL,
                      transaction_no VARCHAR(96) NOT NULL, idempotency_key VARCHAR(128) NOT NULL,
                      material_code VARCHAR(64) NOT NULL, warehouse_code VARCHAR(64) NOT NULL,
                      transaction_type VARCHAR(24) NOT NULL, quantity_delta DECIMAL(20,6) NOT NULL,
                      source_document_type VARCHAR(32), source_document_no VARCHAR(96),
                      occurred_at DATETIME NOT NULL, actor_user_id BIGINT, remark VARCHAR(500),
                      UNIQUE KEY uk_txn_no (tenant_id,transaction_no),
                      UNIQUE KEY uk_txn_idempotency (tenant_id,idempotency_key)
                    ) ENGINE=InnoDB
                    """);
            sql.execute("""
                    INSERT INTO mom_inventory_balance
                      (id,tenant_id,material_code,warehouse_code,on_hand_quantity,reserved_quantity,safety_stock_quantity,row_version)
                    VALUES (1,77,'FRAME','WH1',100,20,10,4),(2,78,'FRAME','WH1',500,0,0,1)
                    """);
            sql.execute("""
                    INSERT INTO mom_inventory_transaction
                      (id,tenant_id,transaction_no,idempotency_key,material_code,warehouse_code,transaction_type,
                       quantity_delta,occurred_at,actor_user_id)
                    VALUES (1,77,'TX-A','K-A','FRAME','WH1','RECEIPT',50,'2026-12-01 08:00:00',9001),
                           (2,77,'TX-B','K-B','FRAME','WH1','ISSUE',-10,'2026-12-02 08:00:00',9002),
                           (3,78,'TX-C','K-C','FRAME','WH1','RECEIPT',100,'2026-12-03 08:00:00',9003)
                    """);
        }
        service = new JdbcInventoryQueryService(dataSource);
    }

    @Test void balanceAndLedgerQueriesAreTenantScopedOnMySql() {
        InventoryBalanceReceipt balance = service.findBalance(77, "FRAME", "WH1");
        assertEquals(0, new BigDecimal("70").compareTo(balance.availableQuantity()));
        assertEquals(4, balance.rowVersion());
        assertNull(service.findBalance(79, "FRAME", "WH1"));

        var transactions = service.findTransactions(77, "FRAME", "WH1",
                LocalDateTime.parse("2026-12-01T00:00:00"),
                LocalDateTime.parse("2026-12-02T08:00:00"), 20);
        assertEquals(2, transactions.size());
        assertEquals("TX-B", transactions.get(0).transactionNo());
        assertEquals(9002L, transactions.get(0).actorUserId());
        assertEquals("TX-A", transactions.get(1).transactionNo());
    }
}
