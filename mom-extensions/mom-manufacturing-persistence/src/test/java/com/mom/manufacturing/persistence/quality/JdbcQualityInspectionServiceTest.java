package com.mom.manufacturing.persistence.quality;

import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.concurrent.atomic.AtomicLong;
import static org.junit.jupiter.api.Assertions.*;

class JdbcQualityInspectionServiceTest {
    private JdbcTemplate jdbc;
    private JdbcQualityInspectionService service;
    private AtomicLong ids;

    @BeforeEach void setUp() {
        JdbcDataSource ds=new JdbcDataSource();ds.setURL("jdbc:h2:mem:quality_"+System.nanoTime()+";MODE=MySQL;DB_CLOSE_DELAY=-1");
        jdbc=new JdbcTemplate(ds);
        jdbc.execute("CREATE TABLE mom_material(id BIGINT,tenant_id BIGINT,material_code VARCHAR(64),material_status VARCHAR(20),deleted TINYINT)");
        jdbc.execute("CREATE TABLE mom_warehouse(tenant_id BIGINT,warehouse_code VARCHAR(64),warehouse_status VARCHAR(20),deleted TINYINT)");
        jdbc.execute("CREATE TABLE mom_quality_plan(id BIGINT,tenant_id BIGINT,plan_code VARCHAR(64),plan_name VARCHAR(160),material_code VARCHAR(64),inspection_type VARCHAR(24),revision_no INT,plan_status VARCHAR(20),effective_from DATE,effective_to DATE,sampling_method VARCHAR(32),remark VARCHAR(500),deleted TINYINT)");
        jdbc.execute("""
          CREATE TABLE mom_quality_plan_characteristic(id BIGINT,tenant_id BIGINT,quality_plan_id BIGINT,
          characteristic_code VARCHAR(64),characteristic_name VARCHAR(160),characteristic_type VARCHAR(20),unit_code VARCHAR(16),
          lower_spec DECIMAL(20,6),upper_spec DECIMAL(20,6),sample_size INT,acceptance_number INT,sequence_no INT,inspection_method VARCHAR(160),required_flag TINYINT,remark VARCHAR(500))
          """);
        jdbc.execute("CREATE TABLE mom_work_order(id BIGINT,tenant_id BIGINT,work_order_no VARCHAR(64),work_order_type VARCHAR(16),production_order_id BIGINT,parent_work_order_id BIGINT,rework_source_ncr_id BIGINT,product_material_code VARCHAR(64),planned_quantity DECIMAL(20,6),completed_quantity DECIMAL(20,6),scrapped_quantity DECIMAL(20,6),work_order_status VARCHAR(24),lot_no VARCHAR(64),planned_start_at TIMESTAMP,assigned_team_code VARCHAR(64),remark VARCHAR(500),deleted TINYINT)");
        jdbc.execute("CREATE TABLE mom_work_order_operation(id BIGINT,tenant_id BIGINT,work_order_id BIGINT,routing_operation_id BIGINT,operation_no INT,operation_code VARCHAR(64),operation_name VARCHAR(160),work_center_code VARCHAR(64),standard_setup_minutes DECIMAL(12,3),standard_run_minutes DECIMAL(12,3),planned_quantity DECIMAL(20,6),completed_quantity DECIMAL(20,6),scrapped_quantity DECIMAL(20,6),operation_status VARCHAR(24))");
        jdbc.execute("""
          CREATE TABLE mom_inspection_lot(id BIGINT,tenant_id BIGINT,lot_no VARCHAR(64),quality_plan_id BIGINT,
          inspection_type VARCHAR(24),source_document_type VARCHAR(32),source_document_no VARCHAR(64),source_document_line_id BIGINT,
          material_code VARCHAR(64),warehouse_code VARCHAR(64),batch_no VARCHAR(64),inspection_quantity DECIMAL(20,6),
          inspected_quantity INT,passed_quantity DECIMAL(20,6),failed_quantity DECIMAL(20,6),lot_status VARCHAR(24),
          opened_by BIGINT,opened_at TIMESTAMP,closed_by BIGINT,closed_at TIMESTAMP,remark VARCHAR(500),
          PRIMARY KEY(id),UNIQUE(tenant_id,lot_no))
          """);
        jdbc.execute("""
          CREATE TABLE mom_inspection_result(id BIGINT,tenant_id BIGINT,inspection_lot_id BIGINT,characteristic_id BIGINT,
          sample_no INT,measured_value DECIMAL(20,6),attribute_result VARCHAR(8),result_status VARCHAR(8),
          inspector_user_id BIGINT,inspected_at TIMESTAMP,remark VARCHAR(500),PRIMARY KEY(id),
          UNIQUE(tenant_id,inspection_lot_id,characteristic_id,sample_no))
          """);
        jdbc.execute("""
          CREATE TABLE mom_nonconformance(id BIGINT,tenant_id BIGINT,ncr_no VARCHAR(64),inspection_lot_id BIGINT,
          defect_code VARCHAR(64),severity VARCHAR(16),defect_quantity DECIMAL(20,6),disposition VARCHAR(24),
          ncr_status VARCHAR(20),opened_by BIGINT,opened_at TIMESTAMP,disposition_by BIGINT,disposition_at TIMESTAMP,
          closed_by BIGINT,closed_at TIMESTAMP,remark VARCHAR(500),PRIMARY KEY(id),UNIQUE(tenant_id,ncr_no))
          """);
        jdbc.execute("""
          CREATE TABLE mom_quality_disposition_history(id BIGINT,tenant_id BIGINT,nonconformance_id BIGINT,
          previous_disposition VARCHAR(24),new_disposition VARCHAR(24),actor_user_id BIGINT,action_at TIMESTAMP,reason VARCHAR(500))
          """);
        jdbc.execute("CREATE TABLE mom_production_trace_event(id BIGINT,tenant_id BIGINT,event_no VARCHAR(64),event_type VARCHAR(32),work_order_id BIGINT,work_order_operation_id BIGINT,work_report_id BIGINT,actor_user_id BIGINT,event_at TIMESTAMP,event_summary VARCHAR(500))");
        jdbc.update("INSERT INTO mom_material VALUES(1,77,'FG-001','ENABLED',0),(2,78,'FG-001','ENABLED',0)");
        jdbc.update("INSERT INTO mom_quality_plan VALUES(10,77,'QP-001','计划一','FG-001','FINAL',1,'RELEASED','2026-01-01',NULL,'FIXED_SAMPLE',NULL,0),(20,78,'QP-001','计划一','FG-001','FINAL',1,'RELEASED','2026-01-01',NULL,'FIXED_SAMPLE',NULL,0)");
        jdbc.update("""
          INSERT INTO mom_quality_plan_characteristic
          (id,tenant_id,quality_plan_id,characteristic_code,characteristic_name,characteristic_type,unit_code,
           lower_spec,upper_spec,sample_size,acceptance_number,sequence_no,inspection_method,required_flag,remark) VALUES
          (11,77,10,'WIDTH','宽度','VARIABLE','mm',10,20,2,0,10,'卡尺',1,NULL),
          (12,77,10,'LOCK','锁止','ATTRIBUTE',NULL,NULL,NULL,2,0,20,'目视',1,NULL),
          (21,78,20,'WIDTH','宽度','VARIABLE','mm',10,20,2,0,10,'卡尺',1,NULL)
          """);
        jdbc.update("""
          INSERT INTO mom_work_order(id,tenant_id,work_order_no,work_order_type,production_order_id,
            product_material_code,planned_quantity,completed_quantity,scrapped_quantity,work_order_status,
            lot_no,assigned_team_code,remark,deleted)
          VALUES(30,77,'WO-001','NORMAL',50,'FG-001',10,5,0,'IN_PROGRESS','LOT-001','TEAM-A','parent',0),
                (40,78,'WO-001','NORMAL',60,'FG-001',10,0,0,'IN_PROGRESS','LOT-X','TEAM-X','other tenant',0)
          """);
        jdbc.update("""
          INSERT INTO mom_work_order_operation(id,tenant_id,work_order_id,routing_operation_id,operation_no,
            operation_code,operation_name,work_center_code,standard_setup_minutes,standard_run_minutes,
            planned_quantity,completed_quantity,scrapped_quantity,operation_status)
          VALUES(31,77,30,301,10,'CUT','下料','WC-1',1,2,10,5,0,'IN_PROGRESS'),
                (32,77,30,302,20,'ASSEMBLY','装配','WC-2',1,3,10,0,0,'PENDING'),
                (41,78,40,401,10,'CUT','下料','WC-1',1,2,10,0,0,'PENDING')
          """);
        ids=new AtomicLong(100);service=new JdbcQualityInspectionService(ds,ids::incrementAndGet,
            Clock.fixed(Instant.parse("2026-12-24T08:00:00Z"),ZoneOffset.UTC));
    }

    private InspectionLotCommand lot(long tenant,String lotNo,long plan,long line,long actor) {
        return new InspectionLotCommand(tenant,lotNo,plan,"FINAL","WORK_ORDER_OPERATION","WO-001",line,
            "FG-001",null,"LOT-001",new BigDecimal("5"),actor,"test");
    }

    @Test void maintainsTenantScopedQualityPlanDraftsAndRelease() {
        var draft=service.createPlanDraft(new QualityPlanCommand(77,"QP-NEW","新检验计划","FG-001","FINAL",1,
            java.time.LocalDate.parse("2026-12-24"),null,"FIXED_SAMPLE","计划测试",java.util.List.of(
                new QualityPlanCommand.Characteristic("WIDTH","车架宽度","VARIABLE","mm",
                    new BigDecimal("10"),new BigDecimal("20"),5,0,10,"卡尺",true,null),
                new QualityPlanCommand.Characteristic("LOCK","安全锁止","ATTRIBUTE",null,
                    null,null,5,0,20,"功能检查",true,null))));
        assertEquals("DRAFT",draft.planStatus());
        assertEquals(2,draft.characteristics().size());
        assertEquals(1,service.searchPlans(77,"QP-NEW","DRAFT",20).size());
        var released=service.releasePlan(77,draft.id());
        assertEquals("RELEASED",released.planStatus());
        assertEquals("FG-001",released.materialCode());
        assertThrows(Exception.class,()->service.findPlan(78,draft.id()));
        assertThrows(IllegalStateException.class,()->service.releasePlan(77,draft.id()));
    }

    @Test void evaluatesSamplesCreatesNcrAndRecordsDispositionHistory() {
        var created=service.createLot(lot(77,"IQ-001",10,31,900));
        assertEquals("OPEN",created.lotStatus());
        service.recordResult(new InspectionResultCommand(77,"IQ-001","WIDTH",1,new BigDecimal("15"),null,901,
            LocalDateTime.parse("2026-12-24T09:00:00"),null));
        var afterFail=service.recordResult(new InspectionResultCommand(77,"IQ-001","WIDTH",2,new BigDecimal("21"),null,901,
            LocalDateTime.parse("2026-12-24T09:01:00"),"above upper spec"));
        assertEquals("IN_PROGRESS",afterFail.lotStatus());
        service.recordResult(new InspectionResultCommand(77,"IQ-001","LOCK",1,null,"PASS",901,
            LocalDateTime.parse("2026-12-24T09:02:00"),null));
        var failed=service.recordResult(new InspectionResultCommand(77,"IQ-001","LOCK",2,null,"PASS",901,
            LocalDateTime.parse("2026-12-24T09:03:00"),null));
        assertEquals("FAILED",failed.lotStatus());
        assertEquals(new BigDecimal("5.000000"),failed.failedQuantity());
        assertTrue(failed.nonconformanceNo().startsWith("NCR-"));
        String ncrNo=failed.nonconformanceNo();
        var ncr=service.changeDisposition(77,ncrNo,"REWORK",902,"返工后复检");
        assertEquals("DISPOSITIONED",ncr.status());
        assertEquals("REWORK",ncr.disposition());
        assertNotNull(ncr.reworkWorkOrderNo());
        assertEquals(1,jdbc.queryForObject("SELECT COUNT(*) FROM mom_work_order WHERE tenant_id=77 AND rework_source_ncr_id=(SELECT id FROM mom_nonconformance WHERE tenant_id=77 AND ncr_no=?)",Integer.class,ncrNo));
        assertEquals(2,jdbc.queryForObject("SELECT COUNT(*) FROM mom_work_order_operation WHERE tenant_id=77 AND work_order_id=(SELECT id FROM mom_work_order WHERE tenant_id=77 AND work_order_no=?)",Integer.class,ncr.reworkWorkOrderNo()));
        assertThrows(IllegalStateException.class,()->service.closeNcr(77,ncrNo,902),
            "REWORK disposition must not close before rework completion and final reinspection");
        jdbc.update("UPDATE mom_work_order SET completed_quantity=planned_quantity,work_order_status='COMPLETED' WHERE tenant_id=77 AND work_order_no=?",
            ncr.reworkWorkOrderNo());
        Long reworkOperationId=jdbc.queryForObject("SELECT id FROM mom_work_order_operation WHERE tenant_id=77 AND work_order_id=(SELECT id FROM mom_work_order WHERE tenant_id=77 AND work_order_no=?) ORDER BY operation_no DESC LIMIT 1",Long.class,ncr.reworkWorkOrderNo());
        jdbc.update("""
            INSERT INTO mom_inspection_lot(id,tenant_id,lot_no,quality_plan_id,inspection_type,source_document_type,
              source_document_no,source_document_line_id,material_code,inspection_quantity,inspected_quantity,
              passed_quantity,failed_quantity,lot_status,opened_by,opened_at)
            VALUES(501,77,'RW-IQ-001',10,'FINAL','WORK_ORDER_OPERATION',?,?, 'FG-001',5,2,5,0,'PASSED',901,CURRENT_TIMESTAMP)
            """,ncr.reworkWorkOrderNo(),reworkOperationId);
        assertEquals("CLOSED",service.closeNcr(77,ncrNo,902).status());
        assertEquals(1,jdbc.queryForObject("SELECT COUNT(*) FROM mom_quality_disposition_history WHERE tenant_id=77",Integer.class));
        assertEquals(7,jdbc.queryForObject("SELECT COUNT(*) FROM mom_production_trace_event WHERE tenant_id=77",Integer.class));
    }

    @Test void enforcesTenantPlanSourceAndSampleRules() {
        assertThrows(IllegalArgumentException.class,()->service.createLot(lot(78,"IQ-CROSS",20,31,900)));
        assertThrows(IllegalArgumentException.class,()->service.createLot(lot(77,"IQ-BAD-SOURCE",10,999,900)));
        service.createLot(lot(77,"IQ-002",10,31,900));
        assertThrows(IllegalArgumentException.class,()->service.recordResult(new InspectionResultCommand(78,"IQ-002","WIDTH",1,
            new BigDecimal("15"),null,901,LocalDateTime.parse("2026-12-24T09:00:00"),null)));
        assertThrows(IllegalArgumentException.class,()->service.recordResult(new InspectionResultCommand(77,"IQ-002","WIDTH",3,
            new BigDecimal("15"),null,901,LocalDateTime.parse("2026-12-24T09:00:00"),null)));
        service.recordResult(new InspectionResultCommand(77,"IQ-002","WIDTH",1,new BigDecimal("15"),null,901,
            LocalDateTime.parse("2026-12-24T09:00:00"),null));
        assertThrows(Exception.class,()->service.recordResult(new InspectionResultCommand(77,"IQ-002","WIDTH",1,
            new BigDecimal("15"),null,901,LocalDateTime.parse("2026-12-24T09:00:00"),null)));
        assertNull(service.findLot(78,"IQ-002"));
    }

    @Test void passesLotWhenAllRequiredCharacteristicsMeetAcceptance() {
        service.createLot(lot(77,"IQ-PASS",10,31,900));
        service.recordResult(new InspectionResultCommand(77,"IQ-PASS","WIDTH",1,new BigDecimal("15"),null,901,LocalDateTime.parse("2026-12-24T09:00:00"),null));
        service.recordResult(new InspectionResultCommand(77,"IQ-PASS","WIDTH",2,new BigDecimal("16"),null,901,LocalDateTime.parse("2026-12-24T09:01:00"),null));
        service.recordResult(new InspectionResultCommand(77,"IQ-PASS","LOCK",1,null,"PASS",901,LocalDateTime.parse("2026-12-24T09:02:00"),null));
        var result=service.recordResult(new InspectionResultCommand(77,"IQ-PASS","LOCK",2,null,"PASS",901,LocalDateTime.parse("2026-12-24T09:03:00"),null));
        assertEquals("PASSED",result.lotStatus());
        assertEquals(new BigDecimal("5.000000"),result.passedQuantity());
        assertNull(result.nonconformanceNo());
    }
}
