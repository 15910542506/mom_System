package com.mom.manufacturing.persistence.sales;

import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.concurrent.atomic.AtomicLong;
import static org.junit.jupiter.api.Assertions.*;

class JdbcSalesOrderServiceTest {
    private JdbcTemplate jdbc;
    private JdbcSalesOrderService service;
    private AtomicLong ids;

    @BeforeEach void setUp() {
        JdbcDataSource ds=new JdbcDataSource();
        ds.setURL("jdbc:h2:mem:sales_"+System.nanoTime()+";MODE=MySQL;DB_CLOSE_DELAY=-1");
        jdbc=new JdbcTemplate(ds);
        jdbc.execute("CREATE TABLE mom_customer(id BIGINT,tenant_id BIGINT,customer_code VARCHAR(64),customer_status VARCHAR(20),deleted TINYINT)");
        jdbc.execute("CREATE TABLE mom_material(id BIGINT,tenant_id BIGINT,material_code VARCHAR(64),base_unit VARCHAR(16),material_status VARCHAR(20),deleted TINYINT)");
        jdbc.execute("""
          CREATE TABLE mom_sales_order(id BIGINT,tenant_id BIGINT,sales_order_no VARCHAR(64),customer_code VARCHAR(64),
            order_date DATE,requested_delivery_date DATE,order_status VARCHAR(24),currency_code CHAR(3),
            total_amount DECIMAL(20,4),remark VARCHAR(500),deleted TINYINT,PRIMARY KEY(id),UNIQUE(tenant_id,sales_order_no))
          """);
        jdbc.execute("""
          CREATE TABLE mom_sales_order_line(id BIGINT,tenant_id BIGINT,sales_order_id BIGINT,line_no INT,
            material_code VARCHAR(64),ordered_quantity DECIMAL(20,6),shipped_quantity DECIMAL(20,6),
            unit_code VARCHAR(16),unit_price DECIMAL(20,6),line_amount DECIMAL(20,4),
            requested_delivery_date DATE,line_status VARCHAR(20),remark VARCHAR(500),PRIMARY KEY(id))
          """);
        jdbc.update("INSERT INTO mom_customer VALUES(1,77,'CUS-001','ENABLED',0),(2,78,'CUS-001','ENABLED',0),(3,77,'CUS-DIS','DISABLED',0)");
        jdbc.update("INSERT INTO mom_material VALUES(1,77,'FG-001','件','ENABLED',0),(2,78,'FG-001','件','ENABLED',0),(3,77,'FG-DIS','件','DISABLED',0)");
        ids=new AtomicLong(100);
        service=new JdbcSalesOrderService(ds,ids::incrementAndGet,Clock.fixed(Instant.parse("2026-12-24T00:00:00Z"),ZoneOffset.UTC));
    }

    private SalesOrderDraftCommand command(String no) {
        return new SalesOrderDraftCommand(77,no,"CUS-001",LocalDate.parse("2026-12-24"),
          LocalDate.parse("2027-01-15"),"CNY","demo",java.util.List.of(
            new SalesOrderDraftCommand.Line("FG-001",new BigDecimal("2"),"件",new BigDecimal("12.50"),null,null),
            new SalesOrderDraftCommand.Line("FG-001",new BigDecimal("3"),"件",new BigDecimal("10"),null,"second")));
    }

    @Test void createsCalculatesConfirmsReleasesAndFindsSalesOrder() {
        var created=service.createDraft(command("SO-001"));
        assertEquals("DRAFT",created.orderStatus());
        assertEquals(new BigDecimal("55.0000"),created.totalAmount());
        assertEquals(2,created.lines().size());
        assertEquals("OPEN",created.lines().get(0).lineStatus());
        assertEquals("CONFIRMED",service.confirm(77,"SO-001").orderStatus());
        assertEquals("RELEASED",service.release(77,"SO-001").orderStatus());
        assertNull(service.find(78,"SO-001"));
    }

    @Test void enforcesTenantCustomerAndMaterialAndLifecycle() {
        var crossTenant=new SalesOrderDraftCommand(79,"SO-X","CUS-001",LocalDate.parse("2026-12-24"),null,"CNY",null,
          java.util.List.of(new SalesOrderDraftCommand.Line("FG-001",BigDecimal.ONE,"件",BigDecimal.ONE,null,null)));
        assertThrows(IllegalArgumentException.class,()->service.createDraft(crossTenant));
        assertThrows(IllegalArgumentException.class,()->service.createDraft(
          new SalesOrderDraftCommand(77,"SO-DIS","CUS-DIS",LocalDate.parse("2026-12-24"),null,"CNY",null,
            java.util.List.of(new SalesOrderDraftCommand.Line("FG-001",BigDecimal.ONE,"件",BigDecimal.ONE,null,null)))));
        assertThrows(IllegalArgumentException.class,()->service.createDraft(
          new SalesOrderDraftCommand(77,"SO-MAT","CUS-001",LocalDate.parse("2026-12-24"),null,"CNY",null,
            java.util.List.of(new SalesOrderDraftCommand.Line("FG-DIS",BigDecimal.ONE,"件",BigDecimal.ONE,null,null)))));
        service.createDraft(command("SO-CANCEL"));
        assertEquals("CANCELLED",service.cancel(77,"SO-CANCEL").orderStatus());
        assertThrows(IllegalStateException.class,()->service.release(77,"SO-CANCEL"));
    }

    @Test void searchesWithTenantStatusDatesAndEscapedKeyword() {
        service.createDraft(command("SO-001"));
        service.createDraft(command("SO-002"));
        service.confirm(77,"SO-002");
        var page=service.search(77,"SO-","DRAFT",LocalDate.parse("2026-12-24"),null,1,1);
        assertEquals(1,page.total());
        assertEquals("SO-001",page.records().get(0).salesOrderNo());
        assertEquals(0,service.search(78,null,null,null,null,1,20).total());
        assertThrows(IllegalArgumentException.class,()->service.search(77,null,"BOGUS",null,null,1,20));
        assertThrows(IllegalArgumentException.class,()->service.search(77,null,null,LocalDate.parse("2027-01-01"),LocalDate.parse("2026-01-01"),1,20));
    }
}
