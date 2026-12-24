package com.mom.manufacturing.persistence.mrp;

import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import java.math.BigDecimal;
import java.time.LocalDate;
import static org.junit.jupiter.api.Assertions.*;

class JdbcMaterialRequirementsPlanningServiceTest {
    private JdbcTemplate jdbc;
    private JdbcMaterialRequirementsPlanningService service;

    @BeforeEach void setUp() {
        JdbcDataSource ds=new JdbcDataSource();ds.setURL("jdbc:h2:mem:mrp_"+System.nanoTime()+";MODE=MySQL;DB_CLOSE_DELAY=-1");
        jdbc=new JdbcTemplate(ds);
        jdbc.execute("CREATE TABLE mom_material(id BIGINT,tenant_id BIGINT,material_code VARCHAR(64),base_unit VARCHAR(16),material_status VARCHAR(20),deleted TINYINT)");
        jdbc.execute("CREATE TABLE mom_bom(id BIGINT,tenant_id BIGINT,parent_material_code VARCHAR(64),revision_no INT,bom_status VARCHAR(20),effective_from DATE,effective_to DATE,deleted TINYINT)");
        jdbc.execute("CREATE TABLE mom_bom_line(id BIGINT,tenant_id BIGINT,bom_id BIGINT,line_no INT,component_material_code VARCHAR(64),required_quantity DECIMAL(20,6),unit_code VARCHAR(16),scrap_rate DECIMAL(9,6))");
        jdbc.execute("CREATE TABLE mom_bom_substitute(id BIGINT,tenant_id BIGINT,bom_line_id BIGINT,substitute_material_code VARCHAR(64),priority_no INT,conversion_ratio DECIMAL(20,8),substitute_status VARCHAR(20),effective_from DATE,effective_to DATE)");
        jdbc.execute("CREATE TABLE mom_inventory_balance(tenant_id BIGINT,material_code VARCHAR(64),warehouse_code VARCHAR(64),on_hand_quantity DECIMAL(20,6),reserved_quantity DECIMAL(20,6),safety_stock_quantity DECIMAL(20,6))");
        jdbc.update("""
          INSERT INTO mom_material VALUES
          (1,77,'FG-001','件','ENABLED',0),(2,77,'SF-001','件','ENABLED',0),
          (3,77,'RM-001','个','ENABLED',0),(4,77,'RM-002','个','ENABLED',0),
          (5,77,'RM-003','个','ENABLED',0),(6,78,'RM-001','个','ENABLED',0)
          """);
        jdbc.update("""
          INSERT INTO mom_bom VALUES
          (10,77,'FG-001',1,'RELEASED','2026-01-01',NULL,0),
          (20,77,'SF-001',1,'RELEASED','2026-01-01',NULL,0),
          (30,78,'FG-001',1,'RELEASED','2026-01-01',NULL,0)
          """);
        jdbc.update("""
          INSERT INTO mom_bom_line VALUES
          (11,77,10,10,'SF-001',2,'件',0.1),
          (12,77,10,20,'RM-002',1,'个',0),
          (13,77,20,10,'RM-001',2,'个',0.1),
          (31,78,30,10,'RM-001',1,'个',0)
          """);
        jdbc.update("INSERT INTO mom_bom_substitute VALUES(40,77,12,'RM-003',1,1.5,'RELEASED','2026-01-01',NULL)");
        jdbc.update("INSERT INTO mom_inventory_balance VALUES(77,'RM-001','WH-01',5,1,1),(78,'RM-001','WH-X',100,0,0)");
        service=new JdbcMaterialRequirementsPlanningService(ds);
    }

    @Test void explodesMultilevelBomAppliesEffectiveSubstituteAndNetsTenantStock() {
        var result=service.calculate(77,"FG-001",new BigDecimal("2"),LocalDate.parse("2026-12-24"),0);
        assertEquals(2,result.requirements().size());
        assertEquals(1,result.substitutions().size());
        assertEquals("RM-003",result.substitutions().get(0).plannedMaterialCode());
        assertEquals(0,new BigDecimal("3").compareTo(result.requirements().stream()
            .filter(x->x.materialCode().equals("RM-003")).findFirst().orElseThrow().requiredQuantity()));
        var rm1=result.shortages().stream().filter(x->x.materialCode().equals("RM-001")).findFirst().orElseThrow();
        assertEquals(0,new BigDecimal("3").compareTo(rm1.availableQuantity()));
        assertEquals(0,new BigDecimal("7").compareTo(rm1.shortageQuantity()));
        var rm3=result.purchaseSuggestions().stream().filter(x->x.materialCode().equals("RM-003")).findFirst().orElseThrow();
        assertEquals(0,new BigDecimal("3").compareTo(rm3.suggestedQuantity()));
        assertEquals(LocalDate.parse("2026-12-24"),rm3.requiredDate());
    }

    @Test void rejectsMissingEffectiveRootBomAndInvalidQuantities() {
        assertThrows(IllegalArgumentException.class,()->service.calculate(77,"UNKNOWN",BigDecimal.ONE,LocalDate.parse("2026-12-24"),0));
        assertThrows(IllegalArgumentException.class,()->service.calculate(77,"FG-001",BigDecimal.ZERO,LocalDate.parse("2026-12-24"),0));
        assertThrows(IllegalArgumentException.class,()->service.calculate(78,"FG-001",BigDecimal.ONE,LocalDate.parse("2026-12-24"),0));
    }
}
