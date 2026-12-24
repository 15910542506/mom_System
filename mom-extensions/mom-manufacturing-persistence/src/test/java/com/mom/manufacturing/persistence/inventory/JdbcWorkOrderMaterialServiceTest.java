package com.mom.manufacturing.persistence.inventory;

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

class JdbcWorkOrderMaterialServiceTest {
    private JdbcTemplate jdbc;
    private JdbcWorkOrderMaterialService service;
    private AtomicLong ids;

    @BeforeEach void setUp() {
        JdbcDataSource ds=new JdbcDataSource();
        ds.setURL("jdbc:h2:mem:material_"+System.nanoTime()+";MODE=MySQL;DB_CLOSE_DELAY=-1");
        jdbc=new JdbcTemplate(ds);
        jdbc.execute("CREATE TABLE mom_work_order(id BIGINT,tenant_id BIGINT,production_order_id BIGINT,work_order_no VARCHAR(64),work_order_status VARCHAR(24),planned_quantity DECIMAL(20,6),deleted TINYINT,PRIMARY KEY(id),UNIQUE(tenant_id,work_order_no))");
        jdbc.execute("CREATE TABLE mom_work_order_operation(id BIGINT,tenant_id BIGINT,work_order_id BIGINT,operation_no INT,PRIMARY KEY(id),UNIQUE(tenant_id,work_order_id,operation_no))");
        jdbc.execute("CREATE TABLE mom_production_order(id BIGINT,tenant_id BIGINT,bom_id BIGINT,PRIMARY KEY(id))");
        jdbc.execute("CREATE TABLE mom_material(id BIGINT,tenant_id BIGINT,material_code VARCHAR(64),material_status VARCHAR(20),deleted TINYINT)");
        jdbc.execute("CREATE TABLE mom_warehouse(id BIGINT,tenant_id BIGINT,warehouse_code VARCHAR(64),warehouse_status VARCHAR(20),deleted TINYINT)");
        jdbc.execute("CREATE TABLE mom_bom_line(id BIGINT,tenant_id BIGINT,bom_id BIGINT,component_material_code VARCHAR(64),required_quantity DECIMAL(20,6),scrap_rate DECIMAL(9,6))");
        jdbc.execute("CREATE TABLE mom_inventory_balance(id BIGINT PRIMARY KEY,tenant_id BIGINT,material_code VARCHAR(64),warehouse_code VARCHAR(64),on_hand_quantity DECIMAL(20,6),reserved_quantity DECIMAL(20,6),safety_stock_quantity DECIMAL(20,6),row_version BIGINT,UNIQUE(tenant_id,material_code,warehouse_code))");
        jdbc.execute("CREATE TABLE mom_inventory_lot_balance(id BIGINT PRIMARY KEY,tenant_id BIGINT,material_code VARCHAR(64),warehouse_code VARCHAR(64),lot_no VARCHAR(64),on_hand_quantity DECIMAL(20,6),row_version BIGINT,UNIQUE(tenant_id,material_code,warehouse_code,lot_no))");
        jdbc.execute("CREATE TABLE mom_inventory_idempotency_lock(id BIGINT PRIMARY KEY,tenant_id BIGINT,idempotency_key VARCHAR(128),UNIQUE(tenant_id,idempotency_key))");
        jdbc.execute("CREATE TABLE mom_inventory_transaction(id BIGINT PRIMARY KEY,tenant_id BIGINT,transaction_no VARCHAR(96),idempotency_key VARCHAR(128),material_code VARCHAR(64),warehouse_code VARCHAR(64),lot_no VARCHAR(64),transaction_type VARCHAR(24),quantity_delta DECIMAL(20,6),source_document_type VARCHAR(32),source_document_no VARCHAR(96),work_order_no VARCHAR(64),operation_no INT,occurred_at TIMESTAMP,actor_user_id BIGINT,remark VARCHAR(500),UNIQUE(tenant_id,transaction_no),UNIQUE(tenant_id,idempotency_key))");
        jdbc.execute("CREATE TABLE mom_work_order_material_request(id BIGINT PRIMARY KEY,tenant_id BIGINT,request_no VARCHAR(64),request_type VARCHAR(16),request_status VARCHAR(24),work_order_id BIGINT,work_order_operation_id BIGINT,requested_by BIGINT,approved_by BIGINT,approved_at TIMESTAMP,approval_reason VARCHAR(500),posted_at TIMESTAMP,remark VARCHAR(500),UNIQUE(tenant_id,request_no))");
        jdbc.execute("CREATE TABLE mom_work_order_material_request_line(id BIGINT PRIMARY KEY,tenant_id BIGINT,request_id BIGINT,line_no INT,material_code VARCHAR(64),warehouse_code VARCHAR(64),lot_no VARCHAR(64),requested_quantity DECIMAL(20,6),posted_quantity DECIMAL(20,6),inventory_transaction_id BIGINT,remark VARCHAR(500),UNIQUE(tenant_id,request_id,line_no))");
        jdbc.update("INSERT INTO mom_work_order VALUES(1,77,2,'WO-1','IN_PROGRESS',10,0)");
        jdbc.update("INSERT INTO mom_work_order_operation VALUES(3,77,1,10)");
        jdbc.update("INSERT INTO mom_production_order VALUES(2,77,4)");
        jdbc.update("INSERT INTO mom_material VALUES(8,77,'FRAME','ENABLED',0)");
        jdbc.update("INSERT INTO mom_warehouse VALUES(9,77,'WH1','ENABLED',0)");
        jdbc.update("INSERT INTO mom_bom_line VALUES(5,77,4,'FRAME',2,0.1)");
        jdbc.update("INSERT INTO mom_inventory_balance VALUES(6,77,'FRAME','WH1',100,10,5,0)");
        jdbc.update("INSERT INTO mom_inventory_lot_balance VALUES(7,77,'FRAME','WH1','LOT-A',100,0)");
        ids=new AtomicLong(100);
        service=new JdbcWorkOrderMaterialService(ds,ids::incrementAndGet,
            Clock.fixed(Instant.parse("2026-12-24T08:00:00Z"), ZoneOffset.UTC));
    }

    private WorkOrderMaterialRequestCommand command(String no,WorkOrderMaterialRequestCommand.RequestType type,
            WorkOrderMaterialRequestCommand.Line... lines) {
        return new WorkOrderMaterialRequestCommand(77,no,type,"WO-1",10,9001,List.of(lines),"test");
    }
    private WorkOrderMaterialRequestCommand.Line line(int no,String material,String lot,String qty) {
        return new WorkOrderMaterialRequestCommand.Line(no,material,"WH1",lot,new BigDecimal(qty),null);
    }

    @Test void issueAndReturnUpdateLotAggregateAndLedgerAtomically() {
        service.createDraft(command("MR-ISS",WorkOrderMaterialRequestCommand.RequestType.ISSUE,line(1,"FRAME","LOT-A","10")));
        assertEquals("POSTED",service.post(77,"MR-ISS",9001).status());
        assertEquals(0,new BigDecimal("90").compareTo(jdbc.queryForObject("SELECT on_hand_quantity FROM mom_inventory_balance WHERE tenant_id=77",BigDecimal.class)));
        assertEquals(0,new BigDecimal("90").compareTo(jdbc.queryForObject("SELECT on_hand_quantity FROM mom_inventory_lot_balance WHERE tenant_id=77",BigDecimal.class)));
        assertEquals(0,new BigDecimal("-10").compareTo(jdbc.queryForObject("SELECT quantity_delta FROM mom_inventory_transaction WHERE tenant_id=77 AND transaction_type='ISSUE'",BigDecimal.class)));
        service.createDraft(command("MR-RET",WorkOrderMaterialRequestCommand.RequestType.RETURN,line(1,"FRAME","LOT-A","4")));
        service.post(77,"MR-RET",9001);
        assertEquals(0,new BigDecimal("94").compareTo(jdbc.queryForObject("SELECT on_hand_quantity FROM mom_inventory_balance WHERE tenant_id=77",BigDecimal.class)));
        assertEquals(2,jdbc.queryForObject("SELECT COUNT(*) FROM mom_inventory_transaction",Integer.class));
    }

    @Test void supplementRequiresApprovalAndExcessIssueRequiresSupplementFlow() {
        service.createDraft(command("MR-OVER",WorkOrderMaterialRequestCommand.RequestType.ISSUE,line(1,"FRAME","LOT-A","23")));
        assertThrows(InventoryReservationException.class,()->service.post(77,"MR-OVER",9001));
        assertEquals(0,jdbc.queryForObject("SELECT COUNT(*) FROM mom_inventory_transaction",Integer.class));
        service.createDraft(command("MR-SUP",WorkOrderMaterialRequestCommand.RequestType.SUPPLEMENT,line(1,"FRAME","LOT-A","23")));
        assertThrows(InventoryReservationException.class,()->service.post(77,"MR-SUP",9001));
        assertEquals("APPROVED",service.approveSupplement(77,"MR-SUP",9002,"生产异常损耗，批准补料").status());
        assertEquals("POSTED",service.post(77,"MR-SUP",9001).status());
        assertEquals(1,jdbc.queryForObject("SELECT COUNT(*) FROM mom_inventory_transaction",Integer.class));
    }

    @Test void returnCannotExceedNetIssuedAndMultiLineFailureRollsBackWholeRequest() {
        service.createDraft(command("MR-BAD-RET",WorkOrderMaterialRequestCommand.RequestType.RETURN,line(1,"FRAME","LOT-A","1")));
        assertThrows(InventoryReservationException.class,()->service.post(77,"MR-BAD-RET",9001));
        service.createDraft(command("MR-ROLLBACK",WorkOrderMaterialRequestCommand.RequestType.ISSUE,
            line(1,"FRAME","LOT-A","5"),line(2,"FRAME","MISSING-LOT","1")));
        assertThrows(Exception.class,()->service.post(77,"MR-ROLLBACK",9001));
        assertEquals(0,jdbc.queryForObject("SELECT COUNT(*) FROM mom_inventory_transaction",Integer.class));
        assertEquals(0,new BigDecimal("100").compareTo(jdbc.queryForObject("SELECT on_hand_quantity FROM mom_inventory_balance WHERE tenant_id=77",BigDecimal.class)));
    }

    @Test void postedRequestReplayDoesNotDoubleConsumeAndRejectsCrossTenantRead() {
        service.createDraft(command("MR-IDEM",WorkOrderMaterialRequestCommand.RequestType.ISSUE,line(1,"FRAME","LOT-A","3")));
        service.post(77,"MR-IDEM",9001);
        assertEquals("POSTED",service.post(77,"MR-IDEM",9001).status());
        assertEquals(1,jdbc.queryForObject("SELECT COUNT(*) FROM mom_inventory_transaction",Integer.class));
        assertThrows(IllegalArgumentException.class,()->service.post(78,"MR-IDEM",9001));
    }
}
