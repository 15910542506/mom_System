package com.mom.manufacturing.persistence.production;

import com.mom.manufacturing.persistence.inventory.JdbcInventoryMovementService;
import com.mom.manufacturing.persistence.inventory.InventoryReservationException;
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

class JdbcFinishedGoodsReceiptServiceTest {
    private JdbcTemplate jdbc;
    private JdbcFinishedGoodsReceiptService service;
    @BeforeEach void setUp() {
        JdbcDataSource ds=new JdbcDataSource(); ds.setURL("jdbc:h2:mem:fg_"+System.nanoTime()+";MODE=MySQL;DB_CLOSE_DELAY=-1");
        jdbc=new JdbcTemplate(ds);
        jdbc.execute("CREATE TABLE mom_work_order(id BIGINT,tenant_id BIGINT,work_order_no VARCHAR(64),product_material_code VARCHAR(64),lot_no VARCHAR(64),work_order_status VARCHAR(24),completed_quantity DECIMAL(20,6),deleted TINYINT,PRIMARY KEY(id))");
        jdbc.execute("CREATE TABLE mom_work_order_operation(id BIGINT,tenant_id BIGINT,work_order_id BIGINT,operation_no INT,PRIMARY KEY(id))");
        jdbc.execute("CREATE TABLE mom_inspection_lot(id BIGINT,tenant_id BIGINT,source_document_type VARCHAR(32),source_document_no VARCHAR(64),source_document_line_id BIGINT,inspection_type VARCHAR(24),lot_status VARCHAR(24),batch_no VARCHAR(64),passed_quantity DECIMAL(20,6))");
        jdbc.execute("CREATE TABLE mom_warehouse(id BIGINT,tenant_id BIGINT,warehouse_code VARCHAR(64),warehouse_status VARCHAR(20),deleted TINYINT)");
        jdbc.execute("CREATE TABLE mom_inventory_balance(id BIGINT PRIMARY KEY,tenant_id BIGINT,material_code VARCHAR(64),warehouse_code VARCHAR(64),on_hand_quantity DECIMAL(20,6),reserved_quantity DECIMAL(20,6),safety_stock_quantity DECIMAL(20,6),row_version BIGINT,UNIQUE(tenant_id,material_code,warehouse_code))");
        jdbc.execute("CREATE TABLE mom_inventory_lot_balance(id BIGINT PRIMARY KEY,tenant_id BIGINT,material_code VARCHAR(64),warehouse_code VARCHAR(64),lot_no VARCHAR(64),on_hand_quantity DECIMAL(20,6),row_version BIGINT,UNIQUE(tenant_id,material_code,warehouse_code,lot_no))");
        jdbc.execute("CREATE TABLE mom_inventory_idempotency_lock(id BIGINT PRIMARY KEY,tenant_id BIGINT,idempotency_key VARCHAR(128),UNIQUE(tenant_id,idempotency_key))");
        jdbc.execute("CREATE TABLE mom_inventory_transaction(id BIGINT PRIMARY KEY,tenant_id BIGINT,transaction_no VARCHAR(96),idempotency_key VARCHAR(128),material_code VARCHAR(64),warehouse_code VARCHAR(64),lot_no VARCHAR(64),transaction_type VARCHAR(24),quantity_delta DECIMAL(20,6),source_document_type VARCHAR(32),source_document_no VARCHAR(96),work_order_no VARCHAR(64),operation_no INT,occurred_at TIMESTAMP,actor_user_id BIGINT,remark VARCHAR(500),UNIQUE(tenant_id,transaction_no),UNIQUE(tenant_id,idempotency_key))");
        jdbc.execute("CREATE TABLE mom_finished_goods_receipt(id BIGINT PRIMARY KEY,tenant_id BIGINT,receipt_no VARCHAR(64),idempotency_key VARCHAR(128),work_order_id BIGINT,work_order_operation_id BIGINT,material_code VARCHAR(64),warehouse_code VARCHAR(64),lot_no VARCHAR(64),receipt_quantity DECIMAL(20,6),receipt_status VARCHAR(16),inventory_transaction_id BIGINT,received_by BIGINT,received_at TIMESTAMP,remark VARCHAR(500),UNIQUE(tenant_id,receipt_no),UNIQUE(tenant_id,idempotency_key))");
        jdbc.update("INSERT INTO mom_work_order VALUES(1,77,'WO-1','FG-1','LOT-1','COMPLETED',10,0)");
        jdbc.update("INSERT INTO mom_work_order_operation VALUES(2,77,1,20)");
        jdbc.update("INSERT INTO mom_inspection_lot VALUES(3,77,'WORK_ORDER_OPERATION','WO-1',2,'FINAL','PASSED','LOT-1',10)");
        jdbc.update("INSERT INTO mom_warehouse VALUES(4,77,'WH-FG','ENABLED',0)");
        jdbc.update("INSERT INTO mom_inventory_balance VALUES(5,77,'FG-1','WH-FG',0,0,0,0)");
        AtomicLong ids=new AtomicLong(100); Clock clock=Clock.fixed(Instant.parse("2026-12-24T08:00:00Z"),ZoneOffset.UTC);
        JdbcInventoryMovementService movements=new JdbcInventoryMovementService(ds,ids::incrementAndGet,clock);
        service=new JdbcFinishedGoodsReceiptService(ds,ids::incrementAndGet,clock,movements);
    }
    private FinishedGoodsReceiptCommand command(String no,String key,String qty) {
        return new FinishedGoodsReceiptCommand(77,no,key,"WO-1","WH-FG","LOT-1",new BigDecimal(qty),9001,
            Instant.parse("2026-12-24T08:00:00Z"),"test");
    }
    @Test void receivesOnlyCompletedAndFinallyInspectedQuantityIntoLotStock() {
        var first=service.post(command("FG-R-1","FG-IDEM-1","6"));
        assertFalse(first.replayed());
        assertTrue(service.post(command("FG-R-1","FG-IDEM-1","6")).replayed());
        assertEquals(0,new BigDecimal("6").compareTo(jdbc.queryForObject("SELECT on_hand_quantity FROM mom_inventory_balance WHERE tenant_id=77",BigDecimal.class)));
        assertEquals(0,new BigDecimal("6").compareTo(jdbc.queryForObject("SELECT on_hand_quantity FROM mom_inventory_lot_balance WHERE tenant_id=77",BigDecimal.class)));
        assertEquals("WO-1",jdbc.queryForObject("SELECT work_order_no FROM mom_inventory_transaction WHERE tenant_id=77",String.class));
        assertEquals(20,jdbc.queryForObject("SELECT operation_no FROM mom_inventory_transaction WHERE tenant_id=77",Integer.class));
        assertThrows(InventoryReservationException.class,()->service.post(command("FG-R-2","FG-IDEM-2","5")));
    }
    @Test void blocksReceiptWithoutPassedFinalInspectionAndRollsBackStock() {
        jdbc.update("UPDATE mom_inspection_lot SET lot_status='FAILED' WHERE tenant_id=77");
        assertThrows(InventoryReservationException.class,()->service.post(command("FG-R-3","FG-IDEM-3","1")));
        assertEquals(0,jdbc.queryForObject("SELECT COUNT(*) FROM mom_inventory_transaction",Integer.class));
        assertEquals(0,jdbc.queryForObject("SELECT COUNT(*) FROM mom_finished_goods_receipt",Integer.class));
    }

    @Test void blocksReceiptAboveFinalInspectionQualifiedQuantity() {
        jdbc.update("UPDATE mom_inspection_lot SET passed_quantity=3 WHERE tenant_id=77");
        assertThrows(InventoryReservationException.class,()->service.post(command("FG-R-4","FG-IDEM-4","4")));
        assertEquals(0,jdbc.queryForObject("SELECT COUNT(*) FROM mom_inventory_transaction",Integer.class));
        assertEquals(0,jdbc.queryForObject("SELECT COUNT(*) FROM mom_finished_goods_receipt",Integer.class));
        assertEquals(0,new BigDecimal("0").compareTo(jdbc.queryForObject(
            "SELECT on_hand_quantity FROM mom_inventory_balance WHERE tenant_id=77",BigDecimal.class)));
    }

    @Test void rejectsChangedPayloadOnReceiptIdempotencyReplay() {
        service.post(command("FG-R-5","FG-IDEM-5","2"));
        assertThrows(InventoryReservationException.class,()->service.post(command("FG-R-5","FG-IDEM-5","3")));
        assertEquals(1,jdbc.queryForObject("SELECT COUNT(*) FROM mom_inventory_transaction",Integer.class));
        assertEquals(0,new BigDecimal("2").compareTo(jdbc.queryForObject(
            "SELECT on_hand_quantity FROM mom_inventory_balance WHERE tenant_id=77",BigDecimal.class)));
    }

}
