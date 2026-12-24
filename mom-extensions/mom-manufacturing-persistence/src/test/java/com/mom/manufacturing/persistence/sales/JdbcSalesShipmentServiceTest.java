package com.mom.manufacturing.persistence.sales;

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
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import static org.junit.jupiter.api.Assertions.*;

class JdbcSalesShipmentServiceTest {
    private JdbcTemplate jdbc;
    private JdbcSalesShipmentService service;
    @BeforeEach void setUp() {
        JdbcDataSource ds=new JdbcDataSource(); ds.setURL("jdbc:h2:mem:shipment_"+System.nanoTime()+";MODE=MySQL;DB_CLOSE_DELAY=-1");
        jdbc=new JdbcTemplate(ds);
        jdbc.execute("CREATE TABLE mom_sales_order(id BIGINT,tenant_id BIGINT,sales_order_no VARCHAR(64),order_status VARCHAR(24),deleted TINYINT,PRIMARY KEY(id))");
        jdbc.execute("CREATE TABLE mom_sales_order_line(id BIGINT,tenant_id BIGINT,sales_order_id BIGINT,material_code VARCHAR(64),ordered_quantity DECIMAL(20,6),shipped_quantity DECIMAL(20,6),line_status VARCHAR(20),PRIMARY KEY(id))");
        jdbc.execute("CREATE TABLE mom_material(id BIGINT,tenant_id BIGINT,material_code VARCHAR(64),material_status VARCHAR(20),deleted TINYINT)");
        jdbc.execute("CREATE TABLE mom_warehouse(id BIGINT,tenant_id BIGINT,warehouse_code VARCHAR(64),warehouse_status VARCHAR(20),deleted TINYINT)");
        jdbc.execute("CREATE TABLE mom_inventory_balance(id BIGINT PRIMARY KEY,tenant_id BIGINT,material_code VARCHAR(64),warehouse_code VARCHAR(64),on_hand_quantity DECIMAL(20,6),reserved_quantity DECIMAL(20,6),safety_stock_quantity DECIMAL(20,6),row_version BIGINT,UNIQUE(tenant_id,material_code,warehouse_code))");
        jdbc.execute("CREATE TABLE mom_inventory_lot_balance(id BIGINT PRIMARY KEY,tenant_id BIGINT,material_code VARCHAR(64),warehouse_code VARCHAR(64),lot_no VARCHAR(64),on_hand_quantity DECIMAL(20,6),row_version BIGINT,UNIQUE(tenant_id,material_code,warehouse_code,lot_no))");
        jdbc.execute("CREATE TABLE mom_inventory_idempotency_lock(id BIGINT PRIMARY KEY,tenant_id BIGINT,idempotency_key VARCHAR(128),UNIQUE(tenant_id,idempotency_key))");
        jdbc.execute("CREATE TABLE mom_inventory_transaction(id BIGINT PRIMARY KEY,tenant_id BIGINT,transaction_no VARCHAR(96),idempotency_key VARCHAR(128),material_code VARCHAR(64),warehouse_code VARCHAR(64),lot_no VARCHAR(64),transaction_type VARCHAR(24),quantity_delta DECIMAL(20,6),source_document_type VARCHAR(32),source_document_no VARCHAR(96),work_order_no VARCHAR(64),operation_no INT,occurred_at TIMESTAMP,actor_user_id BIGINT,remark VARCHAR(500),UNIQUE(tenant_id,transaction_no),UNIQUE(tenant_id,idempotency_key))");
        jdbc.execute("CREATE TABLE mom_sales_shipment(id BIGINT PRIMARY KEY,tenant_id BIGINT,shipment_no VARCHAR(64),idempotency_key VARCHAR(128),sales_order_id BIGINT,shipment_status VARCHAR(16),shipped_at TIMESTAMP,shipped_by BIGINT,remark VARCHAR(500),posted_at TIMESTAMP,UNIQUE(tenant_id,shipment_no),UNIQUE(tenant_id,idempotency_key))");
        jdbc.execute("CREATE TABLE mom_sales_shipment_line(id BIGINT PRIMARY KEY,tenant_id BIGINT,shipment_id BIGINT,sales_order_id BIGINT,sales_order_line_id BIGINT,line_no INT,material_code VARCHAR(64),warehouse_code VARCHAR(64),lot_no VARCHAR(64),shipped_quantity DECIMAL(20,6),inventory_transaction_id BIGINT,remark VARCHAR(500),UNIQUE(tenant_id,shipment_id,line_no))");
        jdbc.update("INSERT INTO mom_sales_order VALUES(1,77,'SO-1','RELEASED',0)");
        jdbc.update("INSERT INTO mom_sales_order_line VALUES(2,77,1,'FG-1',10,0,'OPEN')");
        jdbc.update("INSERT INTO mom_material VALUES(3,77,'FG-1','ENABLED',0)");
        jdbc.update("INSERT INTO mom_warehouse VALUES(4,77,'WH-FG','ENABLED',0)");
        jdbc.update("INSERT INTO mom_inventory_balance VALUES(5,77,'FG-1','WH-FG',20,0,0,0)");
        jdbc.update("INSERT INTO mom_inventory_lot_balance VALUES(6,77,'FG-1','WH-FG','LOT-1',20,0)");
        AtomicLong ids=new AtomicLong(100); Clock clock=Clock.fixed(Instant.parse("2026-12-24T08:00:00Z"),ZoneOffset.UTC);
        service=new JdbcSalesShipmentService(ds,ids::incrementAndGet,clock,
            new JdbcInventoryMovementService(ds,ids::incrementAndGet,clock));
    }
    private SalesShipmentCommand command(String no,String key,String qty) {
        return new SalesShipmentCommand(77,no,key,"SO-1",Instant.parse("2026-12-24T08:00:00Z"),9001,"test",
            List.of(new SalesShipmentCommand.Line(10,2,"WH-FG","LOT-1",new BigDecimal(qty),null)));
    }
    @Test void shipmentDeductsLotStockUpdatesSalesFulfilmentAndReplaysIdempotently() {
        var first=service.post(command("SH-1","SH-IDEM-1","6"));
        assertFalse(first.replayed());
        assertTrue(service.post(command("SH-1","SH-IDEM-1","6")).replayed());
        assertEquals("PARTIAL_SHIPPED",jdbc.queryForObject("SELECT order_status FROM mom_sales_order WHERE id=1",String.class));
        assertEquals(0,new BigDecimal("6").compareTo(jdbc.queryForObject("SELECT shipped_quantity FROM mom_sales_order_line WHERE id=2",BigDecimal.class)));
        assertEquals(0,new BigDecimal("14").compareTo(jdbc.queryForObject("SELECT on_hand_quantity FROM mom_inventory_balance WHERE tenant_id=77",BigDecimal.class)));
        service.post(command("SH-2","SH-IDEM-2","4"));
        assertEquals("SHIPPED",jdbc.queryForObject("SELECT order_status FROM mom_sales_order WHERE id=1",String.class));
        assertEquals(0,new BigDecimal("10").compareTo(jdbc.queryForObject("SELECT shipped_quantity FROM mom_sales_order_line WHERE id=2",BigDecimal.class)));
        assertEquals(0,new BigDecimal("10").compareTo(jdbc.queryForObject("SELECT on_hand_quantity FROM mom_inventory_lot_balance WHERE tenant_id=77",BigDecimal.class)));
        assertEquals(2,jdbc.queryForObject("SELECT COUNT(*) FROM mom_inventory_transaction",Integer.class));
    }
    @Test void overShipmentRollsBackShipmentAndInventory() {
        assertThrows(InventoryReservationException.class,()->service.post(command("SH-OVER","SH-IDEM-OVER","11")));
        assertEquals(0,jdbc.queryForObject("SELECT COUNT(*) FROM mom_sales_shipment",Integer.class));
        assertEquals(0,jdbc.queryForObject("SELECT COUNT(*) FROM mom_inventory_transaction",Integer.class));
        assertEquals(0,new BigDecimal("20").compareTo(jdbc.queryForObject("SELECT on_hand_quantity FROM mom_inventory_balance WHERE tenant_id=77",BigDecimal.class)));
    }
}
