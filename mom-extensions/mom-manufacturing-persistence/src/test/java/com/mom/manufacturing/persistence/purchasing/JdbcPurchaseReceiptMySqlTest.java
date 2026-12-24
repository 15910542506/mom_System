package com.mom.manufacturing.persistence.purchasing;

import com.mom.manufacturing.persistence.inventory.JdbcInventoryMovementService;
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
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.*;

@EnabledIfEnvironmentVariable(named="MYSQL_TEST_URL",matches=".+")
class JdbcPurchaseReceiptMySqlTest {
    private JdbcTemplate jdbc;
    private JdbcPurchaseReceiptService receipts;
    private final Clock clock=Clock.fixed(Instant.parse("2026-12-24T08:00:00Z"),ZoneOffset.UTC);

    @BeforeEach void setUp() throws Exception {
        DriverManagerDataSource ds=new DriverManagerDataSource();
        ds.setDriverClassName("com.mysql.cj.jdbc.Driver");
        ds.setUrl(System.getenv("MYSQL_TEST_URL"));
        ds.setUsername(System.getenv("MYSQL_TEST_USER"));
        ds.setPassword(System.getenv("MYSQL_TEST_PASSWORD"));
        DataSource dataSource=ds;
        jdbc=new JdbcTemplate(dataSource);
        try(Connection connection=dataSource.getConnection(); Statement sql=connection.createStatement()) {
            sql.execute("DROP TABLE IF EXISTS mom_purchase_receipt_line");
            sql.execute("DROP TABLE IF EXISTS mom_purchase_receipt");
            sql.execute("DROP TABLE IF EXISTS mom_purchase_order_line");
            sql.execute("DROP TABLE IF EXISTS mom_purchase_order");
            sql.execute("DROP TABLE IF EXISTS mom_inventory_transaction");
            sql.execute("DROP TABLE IF EXISTS mom_inventory_idempotency_lock");
            sql.execute("DROP TABLE IF EXISTS mom_inventory_balance");
            sql.execute("""
                    CREATE TABLE mom_purchase_order(
                      id BIGINT NOT NULL PRIMARY KEY,tenant_id BIGINT NOT NULL,purchase_order_no VARCHAR(64) NOT NULL,
                      supplier_code VARCHAR(64) NOT NULL,order_date DATE NOT NULL,expected_date DATE,
                      order_status VARCHAR(24) NOT NULL,currency_code CHAR(3) NOT NULL,exchange_rate DECIMAL(18,8) NOT NULL,
                      total_amount DECIMAL(20,4) NOT NULL,buyer_user_id BIGINT,approved_by BIGINT,approved_at DATETIME,
                      remark VARCHAR(500),deleted TINYINT NOT NULL DEFAULT 0,UNIQUE KEY uk_po(tenant_id,purchase_order_no)
                    ) ENGINE=InnoDB
                    """);
            sql.execute("""
                    CREATE TABLE mom_purchase_order_line(
                      id BIGINT NOT NULL PRIMARY KEY,tenant_id BIGINT NOT NULL,purchase_order_id BIGINT NOT NULL,
                      line_no INT NOT NULL,material_code VARCHAR(64) NOT NULL,warehouse_code VARCHAR(64) NOT NULL,
                      ordered_quantity DECIMAL(20,6) NOT NULL,received_quantity DECIMAL(20,6) NOT NULL,
                      rejected_quantity DECIMAL(20,6) NOT NULL,unit_code VARCHAR(16) NOT NULL,
                      unit_price DECIMAL(20,6) NOT NULL,line_amount DECIMAL(20,4) NOT NULL,expected_date DATE,
                      line_status VARCHAR(20) NOT NULL,remark VARCHAR(500),UNIQUE KEY uk_po_line(tenant_id,purchase_order_id,line_no)
                    ) ENGINE=InnoDB
                    """);
            sql.execute("""
                    CREATE TABLE mom_purchase_receipt(
                      id BIGINT NOT NULL PRIMARY KEY,tenant_id BIGINT NOT NULL,receipt_no VARCHAR(64) NOT NULL,
                      purchase_order_id BIGINT NOT NULL,receipt_status VARCHAR(20) NOT NULL,received_at DATETIME NOT NULL,
                      received_by BIGINT,idempotency_key VARCHAR(128) NOT NULL,remark VARCHAR(500),posted_at DATETIME,
                      UNIQUE KEY uk_receipt_no(tenant_id,receipt_no),UNIQUE KEY uk_receipt_key(tenant_id,idempotency_key)
                    ) ENGINE=InnoDB
                    """);
            sql.execute("""
                    CREATE TABLE mom_purchase_receipt_line(
                      id BIGINT NOT NULL PRIMARY KEY,tenant_id BIGINT NOT NULL,receipt_id BIGINT NOT NULL,line_no INT NOT NULL,
                      purchase_order_line_id BIGINT NOT NULL,received_quantity DECIMAL(20,6) NOT NULL,
                      accepted_quantity DECIMAL(20,6) NOT NULL,rejected_quantity DECIMAL(20,6) NOT NULL,
                      inventory_transaction_id BIGINT,remark VARCHAR(500),UNIQUE KEY uk_receipt_line(tenant_id,receipt_id,line_no)
                    ) ENGINE=InnoDB
                    """);
            sql.execute("""
                    CREATE TABLE mom_inventory_balance(
                      id BIGINT NOT NULL PRIMARY KEY,tenant_id BIGINT NOT NULL,material_code VARCHAR(64) NOT NULL,
                      warehouse_code VARCHAR(64) NOT NULL,on_hand_quantity DECIMAL(20,6) NOT NULL,
                      reserved_quantity DECIMAL(20,6) NOT NULL,safety_stock_quantity DECIMAL(20,6) NOT NULL,
                      row_version BIGINT NOT NULL,UNIQUE KEY uk_balance(tenant_id,material_code,warehouse_code)
                    ) ENGINE=InnoDB
                    """);
            sql.execute("""
                    CREATE TABLE mom_inventory_idempotency_lock(
                      id BIGINT NOT NULL PRIMARY KEY,tenant_id BIGINT NOT NULL,idempotency_key VARCHAR(128) NOT NULL,
                      UNIQUE KEY uk_inventory_lock(tenant_id,idempotency_key)
                    ) ENGINE=InnoDB
                    """);
            sql.execute("""
                    CREATE TABLE mom_inventory_transaction(
                      id BIGINT NOT NULL PRIMARY KEY,tenant_id BIGINT NOT NULL,transaction_no VARCHAR(96) NOT NULL,
                      idempotency_key VARCHAR(128) NOT NULL,material_code VARCHAR(64) NOT NULL,warehouse_code VARCHAR(64) NOT NULL,lot_no VARCHAR(64),
                      transaction_type VARCHAR(24) NOT NULL,quantity_delta DECIMAL(20,6) NOT NULL,
                      source_document_type VARCHAR(32),source_document_no VARCHAR(96),occurred_at DATETIME NOT NULL,
                      actor_user_id BIGINT,remark VARCHAR(500),UNIQUE KEY uk_txn_no(tenant_id,transaction_no),
                      UNIQUE KEY uk_txn_key(tenant_id,idempotency_key)
                    ) ENGINE=InnoDB
                    """);
            sql.execute("""
                    INSERT INTO mom_purchase_order(id,tenant_id,purchase_order_no,supplier_code,order_date,order_status,
                      currency_code,exchange_rate,total_amount,deleted)
                    VALUES(1,77,'PO-MYSQL','SUP-1','2026-12-24','RELEASED','CNY',1,100,0)
                    """);
            sql.execute("""
                    INSERT INTO mom_purchase_order_line(id,tenant_id,purchase_order_id,line_no,material_code,warehouse_code,
                      ordered_quantity,received_quantity,rejected_quantity,unit_code,unit_price,line_amount,line_status)
                    VALUES(11,77,1,10,'FRAME','WH1',10,0,0,'EA',10,100,'OPEN')
                    """);
        }
        AtomicLong ids=new AtomicLong(100);
        JdbcInventoryMovementService movement=new JdbcInventoryMovementService(dataSource,ids::incrementAndGet,clock);
        receipts=new JdbcPurchaseReceiptService(dataSource,ids::incrementAndGet,clock,movement);
    }

    @Test void concurrentReceiptsCannotOverReceiveTheSameOrderLine() throws Exception {
        CountDownLatch start=new CountDownLatch(1);
        ExecutorService pool=Executors.newFixedThreadPool(2);
        try {
            Future<Boolean> a=pool.submit(()->postAfter(start,"PR-MYSQL-A","key-mysql-a"));
            Future<Boolean> b=pool.submit(()->postAfter(start,"PR-MYSQL-B","key-mysql-b"));
            start.countDown();
            assertNotEquals(a.get(),b.get(),"only one 7-unit receipt can fit an order line of 10");
            assertEquals(1,jdbc.queryForObject("SELECT COUNT(*) FROM mom_purchase_receipt",Integer.class));
            assertEquals(1,jdbc.queryForObject("SELECT COUNT(*) FROM mom_inventory_transaction",Integer.class));
            assertEquals(0,new BigDecimal("7").compareTo(jdbc.queryForObject(
                    "SELECT on_hand_quantity FROM mom_inventory_balance WHERE tenant_id=77 AND material_code='FRAME'",BigDecimal.class)));
            assertEquals(0,new BigDecimal("7").compareTo(jdbc.queryForObject(
                    "SELECT received_quantity FROM mom_purchase_order_line WHERE tenant_id=77 AND id=11",BigDecimal.class)));
            assertEquals("PARTIAL_RECEIVED",jdbc.queryForObject(
                    "SELECT order_status FROM mom_purchase_order WHERE tenant_id=77 AND id=1",String.class));
        } finally { pool.shutdownNow(); }
    }

    private boolean postAfter(CountDownLatch start,String receiptNo,String key) throws Exception {
        start.await();
        try {
            receipts.post(new PurchaseReceiptPostCommand(77,receiptNo,key,"PO-MYSQL",clock.instant(),9001L,null,
                    List.of(new PurchaseReceiptPostCommand.Line(11,new BigDecimal("7"),new BigDecimal("7"),BigDecimal.ZERO,null))));
            return true;
        } catch(IllegalArgumentException expected) { return false; }
    }
}
