package com.mom.manufacturing.persistence.production;

import com.mom.manufacturing.persistence.inventory.JdbcInventoryMovementService;
import com.mom.manufacturing.persistence.sales.JdbcSalesShipmentService;
import com.mom.manufacturing.persistence.sales.SalesShipmentCommand;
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
class JdbcFinishedGoodsAndShipmentMySqlTest {
    private JdbcTemplate jdbc;
    private JdbcFinishedGoodsReceiptService finishedGoods;
    private JdbcSalesShipmentService shipments;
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
            for(String table:List.of("mom_sales_shipment_line","mom_sales_shipment","mom_finished_goods_receipt",
                    "mom_inspection_lot","mom_work_order_operation","mom_work_order","mom_sales_order_line",
                    "mom_sales_order","mom_material","mom_warehouse","mom_inventory_transaction",
                    "mom_inventory_idempotency_lock","mom_inventory_lot_balance","mom_inventory_balance")) {
                sql.execute("DROP TABLE IF EXISTS "+table);
            }
            sql.execute("""
                CREATE TABLE mom_inventory_balance(id BIGINT PRIMARY KEY,tenant_id BIGINT NOT NULL,
                  material_code VARCHAR(64) NOT NULL,warehouse_code VARCHAR(64) NOT NULL,
                  on_hand_quantity DECIMAL(20,6) NOT NULL,reserved_quantity DECIMAL(20,6) NOT NULL,
                  safety_stock_quantity DECIMAL(20,6) NOT NULL,row_version BIGINT NOT NULL,
                  UNIQUE KEY uk_balance(tenant_id,material_code,warehouse_code)) ENGINE=InnoDB
                """);
            sql.execute("""
                CREATE TABLE mom_inventory_lot_balance(id BIGINT PRIMARY KEY,tenant_id BIGINT NOT NULL,
                  material_code VARCHAR(64) NOT NULL,warehouse_code VARCHAR(64) NOT NULL,lot_no VARCHAR(64) NOT NULL,
                  on_hand_quantity DECIMAL(20,6) NOT NULL,row_version BIGINT NOT NULL,
                  UNIQUE KEY uk_lot(tenant_id,material_code,warehouse_code,lot_no)) ENGINE=InnoDB
                """);
            sql.execute("""
                CREATE TABLE mom_inventory_idempotency_lock(id BIGINT PRIMARY KEY,tenant_id BIGINT NOT NULL,
                  idempotency_key VARCHAR(128) NOT NULL,UNIQUE KEY uk_lock(tenant_id,idempotency_key)) ENGINE=InnoDB
                """);
            sql.execute("""
                CREATE TABLE mom_inventory_transaction(id BIGINT PRIMARY KEY,tenant_id BIGINT NOT NULL,
                  transaction_no VARCHAR(96) NOT NULL,idempotency_key VARCHAR(128) NOT NULL,
                  material_code VARCHAR(64) NOT NULL,warehouse_code VARCHAR(64) NOT NULL,lot_no VARCHAR(64),
                  transaction_type VARCHAR(24) NOT NULL,quantity_delta DECIMAL(20,6) NOT NULL,
                  source_document_type VARCHAR(32),source_document_no VARCHAR(96),work_order_no VARCHAR(64),
                  operation_no INT,occurred_at DATETIME NOT NULL,actor_user_id BIGINT,remark VARCHAR(500),
                  UNIQUE KEY uk_txn_no(tenant_id,transaction_no),UNIQUE KEY uk_txn_key(tenant_id,idempotency_key)) ENGINE=InnoDB
                """);
            sql.execute("""
                CREATE TABLE mom_work_order(id BIGINT PRIMARY KEY,tenant_id BIGINT NOT NULL,work_order_no VARCHAR(64) NOT NULL,
                  product_material_code VARCHAR(64) NOT NULL,lot_no VARCHAR(64),work_order_status VARCHAR(24) NOT NULL,
                  completed_quantity DECIMAL(20,6) NOT NULL,deleted TINYINT NOT NULL DEFAULT 0,
                  UNIQUE KEY uk_work(tenant_id,work_order_no)) ENGINE=InnoDB
                """);
            sql.execute("""
                CREATE TABLE mom_work_order_operation(id BIGINT PRIMARY KEY,tenant_id BIGINT NOT NULL,
                  work_order_id BIGINT NOT NULL,operation_no INT NOT NULL) ENGINE=InnoDB
                """);
            sql.execute("""
                CREATE TABLE mom_inspection_lot(id BIGINT PRIMARY KEY,tenant_id BIGINT NOT NULL,
                  source_document_type VARCHAR(32) NOT NULL,source_document_no VARCHAR(64) NOT NULL,
                  source_document_line_id BIGINT,inspection_type VARCHAR(24) NOT NULL,lot_status VARCHAR(24) NOT NULL,
                  batch_no VARCHAR(64),passed_quantity DECIMAL(20,6) NOT NULL) ENGINE=InnoDB
                """);
            sql.execute("""
                CREATE TABLE mom_warehouse(id BIGINT PRIMARY KEY,tenant_id BIGINT NOT NULL,warehouse_code VARCHAR(64) NOT NULL,
                  warehouse_status VARCHAR(20) NOT NULL,deleted TINYINT NOT NULL) ENGINE=InnoDB
                """);
            sql.execute("""
                CREATE TABLE mom_finished_goods_receipt(id BIGINT PRIMARY KEY,tenant_id BIGINT NOT NULL,
                  receipt_no VARCHAR(64) NOT NULL,idempotency_key VARCHAR(128) NOT NULL,work_order_id BIGINT NOT NULL,
                  work_order_operation_id BIGINT NOT NULL,material_code VARCHAR(64) NOT NULL,warehouse_code VARCHAR(64) NOT NULL,
                  lot_no VARCHAR(64) NOT NULL,receipt_quantity DECIMAL(20,6) NOT NULL,receipt_status VARCHAR(16) NOT NULL,
                  inventory_transaction_id BIGINT NOT NULL,received_by BIGINT NOT NULL,received_at DATETIME NOT NULL,
                  remark VARCHAR(500),UNIQUE KEY uk_fg_no(tenant_id,receipt_no),UNIQUE KEY uk_fg_key(tenant_id,idempotency_key)) ENGINE=InnoDB
                """);
            sql.execute("""
                CREATE TABLE mom_sales_order(id BIGINT PRIMARY KEY,tenant_id BIGINT NOT NULL,sales_order_no VARCHAR(64) NOT NULL,
                  order_status VARCHAR(24) NOT NULL,deleted TINYINT NOT NULL,
                  UNIQUE KEY uk_so(tenant_id,sales_order_no)) ENGINE=InnoDB
                """);
            sql.execute("""
                CREATE TABLE mom_sales_order_line(id BIGINT PRIMARY KEY,tenant_id BIGINT NOT NULL,sales_order_id BIGINT NOT NULL,
                  material_code VARCHAR(64) NOT NULL,ordered_quantity DECIMAL(20,6) NOT NULL,
                  shipped_quantity DECIMAL(20,6) NOT NULL,line_status VARCHAR(20) NOT NULL) ENGINE=InnoDB
                """);
            sql.execute("""
                CREATE TABLE mom_material(id BIGINT PRIMARY KEY,tenant_id BIGINT NOT NULL,material_code VARCHAR(64) NOT NULL,
                  material_status VARCHAR(20) NOT NULL,deleted TINYINT NOT NULL) ENGINE=InnoDB
                """);
            sql.execute("""
                CREATE TABLE mom_sales_shipment(id BIGINT PRIMARY KEY,tenant_id BIGINT NOT NULL,shipment_no VARCHAR(64) NOT NULL,
                  idempotency_key VARCHAR(128) NOT NULL,sales_order_id BIGINT NOT NULL,shipment_status VARCHAR(16) NOT NULL,
                  shipped_at DATETIME NOT NULL,shipped_by BIGINT NOT NULL,remark VARCHAR(500),posted_at DATETIME NOT NULL,
                  UNIQUE KEY uk_shipment_no(tenant_id,shipment_no),UNIQUE KEY uk_shipment_key(tenant_id,idempotency_key)) ENGINE=InnoDB
                """);
            sql.execute("""
                CREATE TABLE mom_sales_shipment_line(id BIGINT PRIMARY KEY,tenant_id BIGINT NOT NULL,shipment_id BIGINT NOT NULL,
                  sales_order_id BIGINT NOT NULL,sales_order_line_id BIGINT NOT NULL,line_no INT NOT NULL,
                  material_code VARCHAR(64) NOT NULL,warehouse_code VARCHAR(64) NOT NULL,lot_no VARCHAR(64) NOT NULL,
                  shipped_quantity DECIMAL(20,6) NOT NULL,inventory_transaction_id BIGINT NOT NULL,remark VARCHAR(500),
                  UNIQUE KEY uk_shipment_line(tenant_id,shipment_id,line_no)) ENGINE=InnoDB
                """);
            sql.execute("INSERT INTO mom_inventory_balance VALUES(5,77,'FG-1','WH-FG',0,0,0,0)");
            sql.execute("INSERT INTO mom_inventory_lot_balance VALUES(6,77,'FG-1','WH-FG','LOT-1',0,0)");
            sql.execute("INSERT INTO mom_work_order VALUES(1,77,'WO-1','FG-1','LOT-1','COMPLETED',10,0)");
            sql.execute("INSERT INTO mom_work_order_operation VALUES(2,77,1,20)");
            sql.execute("INSERT INTO mom_inspection_lot VALUES(3,77,'WORK_ORDER_OPERATION','WO-1',2,'FINAL','PASSED','LOT-1',10)");
            sql.execute("INSERT INTO mom_warehouse VALUES(4,77,'WH-FG','ENABLED',0)");
            sql.execute("INSERT INTO mom_sales_order VALUES(10,77,'SO-1','RELEASED',0)");
            sql.execute("INSERT INTO mom_sales_order_line VALUES(11,77,10,'FG-1',10,0,'OPEN')");
            sql.execute("INSERT INTO mom_material VALUES(12,77,'FG-1','ENABLED',0)");
        }
        AtomicLong ids=new AtomicLong(100);
        JdbcInventoryMovementService movements=new JdbcInventoryMovementService(dataSource,ids::incrementAndGet,clock);
        finishedGoods=new JdbcFinishedGoodsReceiptService(dataSource,ids::incrementAndGet,clock,movements);
        shipments=new JdbcSalesShipmentService(dataSource,ids::incrementAndGet,clock,movements);
    }

    @Test void concurrentFinishedGoodsReceiptsCannotExceedCompletedAndQualifiedQuantity() throws Exception {
        CountDownLatch start=new CountDownLatch(1);
        ExecutorService pool=Executors.newFixedThreadPool(2);
        try {
            Future<Boolean> a=pool.submit(()->receiveAfter(start,"FG-MYSQL-A","FG-MYSQL-KEY-A"));
            Future<Boolean> b=pool.submit(()->receiveAfter(start,"FG-MYSQL-B","FG-MYSQL-KEY-B"));
            start.countDown();
            assertNotEquals(a.get(),b.get(),"only one 7-unit receipt fits a completed and inspected quantity of 10");
            assertEquals(1,jdbc.queryForObject("SELECT COUNT(*) FROM mom_finished_goods_receipt",Integer.class));
            assertEquals(1,jdbc.queryForObject("SELECT COUNT(*) FROM mom_inventory_transaction",Integer.class));
            assertEquals(0,new BigDecimal("7").compareTo(jdbc.queryForObject(
                "SELECT on_hand_quantity FROM mom_inventory_balance WHERE tenant_id=77",BigDecimal.class)));
            assertEquals(0,new BigDecimal("7").compareTo(jdbc.queryForObject(
                "SELECT on_hand_quantity FROM mom_inventory_lot_balance WHERE tenant_id=77",BigDecimal.class)));
        } finally { pool.shutdownNow(); }
    }

    @Test void concurrentFinishedGoodsRetryWithSameKeyReturnsOneCommittedReceipt() throws Exception {
        CountDownLatch start=new CountDownLatch(1);
        ExecutorService pool=Executors.newFixedThreadPool(2);
        try {
            Future<Boolean> a=pool.submit(()->receiveSameKeyAfter(start));
            Future<Boolean> b=pool.submit(()->receiveSameKeyAfter(start));
            start.countDown();
            assertTrue(a.get());
            assertTrue(b.get());
            assertEquals(1,jdbc.queryForObject("SELECT COUNT(*) FROM mom_finished_goods_receipt",Integer.class));
            assertEquals(1,jdbc.queryForObject("SELECT COUNT(*) FROM mom_inventory_transaction",Integer.class));
            assertEquals(0,new BigDecimal("7").compareTo(jdbc.queryForObject(
                "SELECT on_hand_quantity FROM mom_inventory_balance WHERE tenant_id=77",BigDecimal.class)));
        } finally { pool.shutdownNow(); }
    }

    @Test void concurrentShipmentRetryWithSameKeyReturnsOneCommittedShipment() throws Exception {
        jdbc.update("UPDATE mom_inventory_balance SET on_hand_quantity=10 WHERE tenant_id=77");
        jdbc.update("UPDATE mom_inventory_lot_balance SET on_hand_quantity=10 WHERE tenant_id=77");
        CountDownLatch start=new CountDownLatch(1);
        ExecutorService pool=Executors.newFixedThreadPool(2);
        try {
            Future<Boolean> a=pool.submit(()->shipSameKeyAfter(start));
            Future<Boolean> b=pool.submit(()->shipSameKeyAfter(start));
            start.countDown();
            assertTrue(a.get());
            assertTrue(b.get());
            assertEquals(1,jdbc.queryForObject("SELECT COUNT(*) FROM mom_sales_shipment",Integer.class));
            assertEquals(1,jdbc.queryForObject("SELECT COUNT(*) FROM mom_sales_shipment_line",Integer.class));
            assertEquals(1,jdbc.queryForObject("SELECT COUNT(*) FROM mom_inventory_transaction",Integer.class));
            assertEquals(0,new BigDecimal("7").compareTo(jdbc.queryForObject(
                "SELECT shipped_quantity FROM mom_sales_order_line WHERE tenant_id=77",BigDecimal.class)));
        } finally { pool.shutdownNow(); }
    }

    @Test void concurrentSalesShipmentsCannotOverShipOrderLineOrDoubleDeductStock() throws Exception {
        jdbc.update("UPDATE mom_inventory_balance SET on_hand_quantity=10 WHERE tenant_id=77");
        jdbc.update("UPDATE mom_inventory_lot_balance SET on_hand_quantity=10 WHERE tenant_id=77");
        CountDownLatch start=new CountDownLatch(1);
        ExecutorService pool=Executors.newFixedThreadPool(2);
        try {
            Future<Boolean> a=pool.submit(()->shipAfter(start,"SH-MYSQL-A","SH-MYSQL-KEY-A"));
            Future<Boolean> b=pool.submit(()->shipAfter(start,"SH-MYSQL-B","SH-MYSQL-KEY-B"));
            start.countDown();
            assertNotEquals(a.get(),b.get(),"only one 7-unit shipment fits a released order line of 10");
            assertEquals(1,jdbc.queryForObject("SELECT COUNT(*) FROM mom_sales_shipment",Integer.class));
            assertEquals(1,jdbc.queryForObject("SELECT COUNT(*) FROM mom_sales_shipment_line",Integer.class));
            assertEquals(1,jdbc.queryForObject("SELECT COUNT(*) FROM mom_inventory_transaction",Integer.class));
            assertEquals(0,new BigDecimal("7").compareTo(jdbc.queryForObject(
                "SELECT shipped_quantity FROM mom_sales_order_line WHERE tenant_id=77",BigDecimal.class)));
            assertEquals(0,new BigDecimal("3").compareTo(jdbc.queryForObject(
                "SELECT on_hand_quantity FROM mom_inventory_balance WHERE tenant_id=77",BigDecimal.class)));
            assertEquals("PARTIAL_SHIPPED",jdbc.queryForObject(
                "SELECT order_status FROM mom_sales_order WHERE tenant_id=77",String.class));
        } finally { pool.shutdownNow(); }
    }

    @Test void concurrentRetryOfSameFinishedGoodsReceiptIsIdempotent() throws Exception {
        CountDownLatch start=new CountDownLatch(1);
        ExecutorService pool=Executors.newFixedThreadPool(2);
        try {
            Future<Boolean> a=pool.submit(()->receiveAfter(start,"FG-MYSQL-REPLAY","FG-MYSQL-REPLAY-KEY"));
            Future<Boolean> b=pool.submit(()->receiveAfter(start,"FG-MYSQL-REPLAY","FG-MYSQL-REPLAY-KEY"));
            start.countDown();
            assertTrue(a.get());
            assertTrue(b.get(),"the concurrent retry should return the committed receipt");
            assertEquals(1,jdbc.queryForObject("SELECT COUNT(*) FROM mom_finished_goods_receipt",Integer.class));
            assertEquals(1,jdbc.queryForObject("SELECT COUNT(*) FROM mom_inventory_transaction",Integer.class));
            assertEquals(0,new BigDecimal("7").compareTo(jdbc.queryForObject(
                "SELECT on_hand_quantity FROM mom_inventory_balance WHERE tenant_id=77",BigDecimal.class)));
        } finally { pool.shutdownNow(); }
    }

    @Test void concurrentRetryOfSameSalesShipmentIsIdempotent() throws Exception {
        jdbc.update("UPDATE mom_inventory_balance SET on_hand_quantity=10 WHERE tenant_id=77");
        jdbc.update("UPDATE mom_inventory_lot_balance SET on_hand_quantity=10 WHERE tenant_id=77");
        CountDownLatch start=new CountDownLatch(1);
        ExecutorService pool=Executors.newFixedThreadPool(2);
        try {
            Future<Boolean> a=pool.submit(()->shipAfter(start,"SH-MYSQL-REPLAY","SH-MYSQL-REPLAY-KEY"));
            Future<Boolean> b=pool.submit(()->shipAfter(start,"SH-MYSQL-REPLAY","SH-MYSQL-REPLAY-KEY"));
            start.countDown();
            assertTrue(a.get());
            assertTrue(b.get(),"the concurrent retry should return the committed shipment");
            assertEquals(1,jdbc.queryForObject("SELECT COUNT(*) FROM mom_sales_shipment",Integer.class));
            assertEquals(1,jdbc.queryForObject("SELECT COUNT(*) FROM mom_sales_shipment_line",Integer.class));
            assertEquals(1,jdbc.queryForObject("SELECT COUNT(*) FROM mom_inventory_transaction",Integer.class));
            assertEquals(0,new BigDecimal("7").compareTo(jdbc.queryForObject(
                "SELECT shipped_quantity FROM mom_sales_order_line WHERE tenant_id=77",BigDecimal.class)));
            assertEquals(0,new BigDecimal("3").compareTo(jdbc.queryForObject(
                "SELECT on_hand_quantity FROM mom_inventory_balance WHERE tenant_id=77",BigDecimal.class)));
        } finally { pool.shutdownNow(); }
    }

    private boolean receiveSameKeyAfter(CountDownLatch start) throws Exception {
        start.await();
        try {
            finishedGoods.post(new FinishedGoodsReceiptCommand(77,"FG-SAME-KEY","FG-SAME-KEY-IDEM","WO-1","WH-FG","LOT-1",
                new BigDecimal("7"),9001,clock.instant(),null));
            return true;
        } catch(RuntimeException failure) { return false; }
    }

    private boolean shipSameKeyAfter(CountDownLatch start) throws Exception {
        start.await();
        try {
            shipments.post(new SalesShipmentCommand(77,"SH-SAME-KEY","SH-SAME-KEY-IDEM","SO-1",clock.instant(),9001,null,
                List.of(new SalesShipmentCommand.Line(10,11,"WH-FG","LOT-1",new BigDecimal("7"),null))));
            return true;
        } catch(RuntimeException failure) { return false; }
    }

    private boolean receiveAfter(CountDownLatch start,String no,String key) throws Exception {
        start.await();
        try {
            finishedGoods.post(new FinishedGoodsReceiptCommand(77,no,key,"WO-1","WH-FG","LOT-1",
                new BigDecimal("7"),9001,clock.instant(),null));
            return true;
        } catch(RuntimeException expected) { return false; }
    }

    private boolean shipAfter(CountDownLatch start,String no,String key) throws Exception {
        start.await();
        try {
            shipments.post(new SalesShipmentCommand(77,no,key,"SO-1",clock.instant(),9001,null,
                List.of(new SalesShipmentCommand.Line(10,11,"WH-FG","LOT-1",new BigDecimal("7"),null))));
            return true;
        } catch(RuntimeException expected) { return false; }
    }
}
