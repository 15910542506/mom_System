package com.mom.manufacturing.persistence.production;

import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.concurrent.atomic.AtomicLong;
import static org.junit.jupiter.api.Assertions.*;

class JdbcProductionExecutionServiceTest {
    private JdbcTemplate jdbc;
    private JdbcProductionExecutionService service;
    private JdbcWipTransferService wipService;
    private AtomicLong ids;

    @BeforeEach void setUp() {
        JdbcDataSource ds=new JdbcDataSource(); ds.setURL("jdbc:h2:mem:production_"+System.nanoTime()+";MODE=MySQL;DB_CLOSE_DELAY=-1");
        jdbc=new JdbcTemplate(ds);
        jdbc.execute("CREATE TABLE mom_customer(id BIGINT,tenant_id BIGINT,customer_code VARCHAR(64))");
        jdbc.execute("CREATE TABLE mom_sales_order(id BIGINT,tenant_id BIGINT,order_status VARCHAR(24),deleted TINYINT)");
        jdbc.execute("CREATE TABLE mom_sales_order_line(id BIGINT,tenant_id BIGINT,sales_order_id BIGINT,material_code VARCHAR(64),ordered_quantity DECIMAL(20,6),shipped_quantity DECIMAL(20,6))");
        jdbc.execute("CREATE TABLE mom_material(id BIGINT,tenant_id BIGINT,material_code VARCHAR(64),material_status VARCHAR(20),deleted TINYINT)");
        jdbc.execute("CREATE TABLE mom_bom(id BIGINT,tenant_id BIGINT,parent_material_code VARCHAR(64),bom_status VARCHAR(20),effective_from DATE,effective_to DATE,deleted TINYINT)");
        jdbc.execute("CREATE TABLE mom_routing(id BIGINT,tenant_id BIGINT,parent_material_code VARCHAR(64),routing_status VARCHAR(20),effective_from DATE,effective_to DATE,deleted TINYINT)");
        jdbc.execute("CREATE TABLE mom_routing_operation(id BIGINT,tenant_id BIGINT,routing_id BIGINT,operation_no INT,operation_code VARCHAR(64),operation_name VARCHAR(160),work_center_code VARCHAR(64),standard_setup_minutes DECIMAL(12,3),standard_run_minutes DECIMAL(12,3))");
        jdbc.execute("""
          CREATE TABLE mom_production_order(id BIGINT,tenant_id BIGINT,production_order_no VARCHAR(64),source_sales_order_id BIGINT,
          source_sales_order_line_id BIGINT,product_material_code VARCHAR(64),planned_quantity DECIMAL(20,6),completed_quantity DECIMAL(20,6),
          scrapped_quantity DECIMAL(20,6),production_status VARCHAR(24),planned_start_date DATE,due_date DATE,bom_id BIGINT,routing_id BIGINT,
          lot_no VARCHAR(64),priority_no INT,remark VARCHAR(500),released_by BIGINT,released_at TIMESTAMP,started_at TIMESTAMP,completed_at TIMESTAMP,
          deleted TINYINT,PRIMARY KEY(id),UNIQUE(tenant_id,production_order_no))
          """);
        jdbc.execute("""
          CREATE TABLE mom_work_order(id BIGINT,tenant_id BIGINT,work_order_no VARCHAR(64),production_order_id BIGINT,product_material_code VARCHAR(64),
          planned_quantity DECIMAL(20,6),completed_quantity DECIMAL(20,6),scrapped_quantity DECIMAL(20,6),work_order_status VARCHAR(24),
          lot_no VARCHAR(64),planned_start_at TIMESTAMP,planned_end_at TIMESTAMP,started_at TIMESTAMP,completed_at TIMESTAMP,
          assigned_team_code VARCHAR(64),remark VARCHAR(500),deleted TINYINT,PRIMARY KEY(id),UNIQUE(tenant_id,work_order_no))
          """);
        jdbc.execute("""
          CREATE TABLE mom_work_order_operation(id BIGINT,tenant_id BIGINT,work_order_id BIGINT,routing_operation_id BIGINT,
          operation_no INT,operation_code VARCHAR(64),operation_name VARCHAR(160),work_center_code VARCHAR(64),
          standard_setup_minutes DECIMAL(12,3),standard_run_minutes DECIMAL(12,3),planned_quantity DECIMAL(20,6),
          completed_quantity DECIMAL(20,6),scrapped_quantity DECIMAL(20,6),operation_status VARCHAR(24),started_at TIMESTAMP,completed_at TIMESTAMP,
          PRIMARY KEY(id),UNIQUE(tenant_id,work_order_id,operation_no))
          """);
        jdbc.execute("CREATE TABLE mom_production_trace_event(id BIGINT,tenant_id BIGINT,event_no VARCHAR(64),event_type VARCHAR(32),work_order_id BIGINT,work_order_operation_id BIGINT,work_report_id BIGINT,actor_user_id BIGINT,event_at TIMESTAMP,event_summary VARCHAR(500))");
        jdbc.execute("CREATE TABLE mom_work_order_wip_transfer(id BIGINT PRIMARY KEY,tenant_id BIGINT,transfer_no VARCHAR(64),idempotency_key VARCHAR(128),work_order_id BIGINT,from_operation_id BIGINT,to_operation_id BIGINT,transfer_quantity DECIMAL(20,6),transfer_status VARCHAR(16),actor_user_id BIGINT,transferred_at TIMESTAMP,remark VARCHAR(500),UNIQUE(tenant_id,transfer_no),UNIQUE(tenant_id,idempotency_key))");
        jdbc.execute("""
          CREATE TABLE mom_work_report(id BIGINT,tenant_id BIGINT,report_no VARCHAR(64),work_order_id BIGINT,work_order_operation_id BIGINT,
          good_quantity DECIMAL(20,6),scrap_quantity DECIMAL(20,6),operator_user_id BIGINT,shift_code VARCHAR(24),reported_at TIMESTAMP,
          idempotency_key VARCHAR(128),remark VARCHAR(500),PRIMARY KEY(id),UNIQUE(tenant_id,idempotency_key),UNIQUE(tenant_id,report_no))
          """);
        jdbc.update("INSERT INTO mom_sales_order VALUES(10,77,'RELEASED',0)");
        jdbc.update("INSERT INTO mom_sales_order_line VALUES(11,77,10,'FG-001',10,0)");
        jdbc.update("INSERT INTO mom_material VALUES(12,77,'FG-001','ENABLED',0)");
        jdbc.update("INSERT INTO mom_bom VALUES(13,77,'FG-001','RELEASED','2026-01-01',NULL,0)");
        jdbc.update("INSERT INTO mom_routing VALUES(14,77,'FG-001','RELEASED','2026-01-01',NULL,0)");
        jdbc.update("INSERT INTO mom_routing_operation VALUES(15,77,14,10,'CUT','切管','WC-01',1,2),(16,77,14,20,'ASSEMBLE','组装','WC-02',1,3)");
        ids=new AtomicLong(100);
        var clock=Clock.fixed(Instant.parse("2026-12-24T08:00:00Z"),ZoneOffset.UTC);
        service=new JdbcProductionExecutionService(ds,ids::incrementAndGet,clock);
        wipService=new JdbcWipTransferService(ds,ids::incrementAndGet,clock);
    }

    private ProductionOrderCommand command() {
        return new ProductionOrderCommand(77,"MO-001",10,11,"FG-001",new BigDecimal("10"),
            LocalDate.parse("2026-12-24"),LocalDate.parse("2027-01-10"),13,14,"LOT-001",2,"test");
    }

    @Test void createsReleasesAndSnapshotsWorkOrderThenCompletesFromFinalOperationReports() {
        var po=service.createProductionOrder(command());
        assertEquals("DRAFT",po.productionStatus());
        assertEquals("RELEASED",service.releaseProductionOrder(77,"MO-001",900).productionStatus());
        var wo=service.createWorkOrder(77,"MO-001","WO-001",new BigDecimal("10"),"LOT-001","TEAM-A","test");
        assertEquals(2,wo.operationCount());
        assertEquals("RELEASED",service.releaseWorkOrder(77,"WO-001").workOrderStatus());
        service.dispatchOperation(77,"WO-001",10,900);
        var first=service.report(new WorkReportCommand(77,"WR-001","idem-1","WO-001",10,
            new BigDecimal("10"),BigDecimal.ZERO,901,"DAY",LocalDateTime.parse("2026-12-24T09:00:00"),null));
        assertFalse(first.replayed());
        assertTrue(service.report(new WorkReportCommand(77,"WR-001","idem-1","WO-001",10,
            new BigDecimal("10"),BigDecimal.ZERO,901,"DAY",LocalDateTime.parse("2026-12-24T09:00:00"),null)).replayed());
        wipService.post(new WipTransferCommand(77,"WIP-001","WIP-IDEM-001","WO-001",10,20,
            new BigDecimal("10"),900,"handoff to assembly"));
        service.dispatchOperation(77,"WO-001",20,900);
        service.report(new WorkReportCommand(77,"WR-002","idem-2","WO-001",20,
            new BigDecimal("8"),new BigDecimal("2"),902,"DAY",LocalDateTime.parse("2026-12-24T10:00:00"),null));
        assertEquals("COMPLETED",service.findWorkOrder(77,"WO-001").workOrderStatus());
        var reports=service.findWorkReports(77,"WO-001",null,20);
        assertEquals(2,reports.size());
        assertEquals("WR-002",reports.get(0).reportNo());
        assertEquals(1,service.findWorkReports(77,"WO-001",10,20).size());
        assertThrows(IllegalArgumentException.class,()->service.findWorkReports(78,"WO-001",null,20));
        var progress=service.findWorkOrderProgress(77,"WO-001");
        assertEquals("COMPLETED",progress.workOrderStatus());
        assertEquals(2,progress.operations().size());
        assertEquals(1,progress.operations().get(1).reportCount());
        var trace=service.findProductionTrace(77,"WO-001",20);
        assertEquals(4,trace.size());
        assertEquals("WORK_REPORTED",trace.get(0).eventType());
        assertEquals("WR-002",trace.get(0).reportNo());
        assertEquals(902,trace.get(0).actorUserId());
        assertThrows(IllegalArgumentException.class,()->service.findProductionTrace(78,"WO-001",20));
        assertEquals("COMPLETED",service.findProductionOrder(77,"MO-001").productionStatus());
        assertEquals(new BigDecimal("8.000000"),service.findProductionOrder(77,"MO-001").completedQuantity());
        assertEquals(new BigDecimal("2.000000"),service.findProductionOrder(77,"MO-001").scrappedQuantity());
    }

    @Test void productionReleaseRevalidatesProductMaterialEnabledState() {
        service.createProductionOrder(command());
        jdbc.update("UPDATE mom_material SET material_status='DISABLED' WHERE tenant_id=77 AND material_code='FG-001'");
        assertThrows(IllegalArgumentException.class,()->service.releaseProductionOrder(77,"MO-001",900));
        assertEquals("DRAFT",service.findProductionOrder(77,"MO-001").productionStatus());
    }

    @Test void searchesWorkOrdersByTenantStatusAndProductionOrderWithStablePagination() {
        service.createProductionOrder(command());
        service.releaseProductionOrder(77,"MO-001",900);
        service.createWorkOrder(77,"MO-001","WO-001",new BigDecimal("4"),null,"TEAM-A",null);
        service.createWorkOrder(77,"MO-001","WO-002",new BigDecimal("6"),null,"TEAM-B",null);
        var result=service.searchWorkOrders(77,"WO-","CREATED","MO-001",1,1);
        assertEquals(2,result.total());
        assertEquals(1,result.records().size());
        assertEquals("WO-002",result.records().get(0).workOrderNo());
        assertEquals(0,service.searchWorkOrders(78,null,null,null,1,20).total());
        assertThrows(IllegalArgumentException.class,()->service.searchWorkOrders(77,null,"UNKNOWN",null,1,20));
        assertThrows(IllegalArgumentException.class,()->service.searchWorkOrders(77,null,null,null,1,201));
    }

    @Test void preventsOverproductionAndInvalidOperationOrderAndConflictingIdempotency() {
        assertThrows(IllegalArgumentException.class,()->service.createProductionOrder(
            new ProductionOrderCommand(77,"MO-OVER",10,11,"FG-001",new BigDecimal("11"),null,
              LocalDate.parse("2027-01-10"),13,14,null,5,null)));
        service.createProductionOrder(command()); service.releaseProductionOrder(77,"MO-001",900);
        service.createWorkOrder(77,"MO-001","WO-001",new BigDecimal("10"),null,null,null);
        service.releaseWorkOrder(77,"WO-001");
        assertThrows(IllegalStateException.class,()->service.dispatchOperation(77,"WO-001",20,900));
        service.dispatchOperation(77,"WO-001",10,900);
        service.report(new WorkReportCommand(77,"WR-001","idem-1","WO-001",10,BigDecimal.TEN,BigDecimal.ZERO,901,"DAY",LocalDateTime.parse("2026-12-24T09:00:00"),null));
        assertThrows(IllegalArgumentException.class,()->service.report(new WorkReportCommand(77,"WR-DIFF","idem-1","WO-001",10,new BigDecimal("9"),BigDecimal.ONE,901,"DAY",LocalDateTime.parse("2026-12-24T09:00:00"),null)));
    }
}
