package com.mom.manufacturing.persistence.purchasing;

import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.*;

class JdbcPurchaseOrderServiceTest {
    private JdbcPurchaseOrderService service;
    private JdbcTemplate jdbc;
    private AtomicLong ids;

    @BeforeEach void setUp() {
        JdbcDataSource ds=new JdbcDataSource();
        ds.setURL("jdbc:h2:mem:purchase;MODE=MySQL;DB_CLOSE_DELAY=-1");
        jdbc=new JdbcTemplate(ds);
        jdbc.execute("CREATE TABLE IF NOT EXISTS mom_supplier(id BIGINT,tenant_id BIGINT,supplier_code VARCHAR(64),supplier_status VARCHAR(20),deleted TINYINT,PRIMARY KEY(id),UNIQUE(tenant_id,supplier_code))");
        jdbc.execute("CREATE TABLE IF NOT EXISTS mom_material(id BIGINT,tenant_id BIGINT,material_code VARCHAR(64),material_status VARCHAR(20),base_unit VARCHAR(16),deleted TINYINT,PRIMARY KEY(id),UNIQUE(tenant_id,material_code))");
        jdbc.execute("CREATE TABLE IF NOT EXISTS mom_warehouse(id BIGINT,tenant_id BIGINT,warehouse_code VARCHAR(64),warehouse_status VARCHAR(20),deleted TINYINT,PRIMARY KEY(id),UNIQUE(tenant_id,warehouse_code))");
        jdbc.execute("""
                CREATE TABLE IF NOT EXISTS mom_purchase_order(id BIGINT,tenant_id BIGINT,purchase_order_no VARCHAR(64),supplier_code VARCHAR(64),
                  order_date DATE,expected_date DATE,order_status VARCHAR(24),currency_code CHAR(3),exchange_rate DECIMAL(18,8),
                  total_amount DECIMAL(20,4),buyer_user_id BIGINT,approved_by BIGINT,approved_at TIMESTAMP,remark VARCHAR(500),
                  deleted TINYINT,PRIMARY KEY(id),UNIQUE(tenant_id,purchase_order_no))
                """);
        jdbc.execute("""
                CREATE TABLE IF NOT EXISTS mom_purchase_order_line(id BIGINT,tenant_id BIGINT,purchase_order_id BIGINT,line_no INT,
                  material_code VARCHAR(64),warehouse_code VARCHAR(64),ordered_quantity DECIMAL(20,6),
                  received_quantity DECIMAL(20,6),rejected_quantity DECIMAL(20,6),unit_code VARCHAR(16),
                  unit_price DECIMAL(20,6),line_amount DECIMAL(20,4),expected_date DATE,line_status VARCHAR(20),
                  remark VARCHAR(500),PRIMARY KEY(id),UNIQUE(tenant_id,purchase_order_id,line_no))
                """);
        jdbc.update("DELETE FROM mom_purchase_order_line");
        jdbc.update("DELETE FROM mom_purchase_order");
        jdbc.update("DELETE FROM mom_supplier");
        jdbc.update("DELETE FROM mom_material");
        jdbc.update("DELETE FROM mom_warehouse");
        jdbc.update("INSERT INTO mom_supplier VALUES(1,77,'SUP-01','ENABLED',0),(2,78,'SUP-01','ENABLED',0),(3,77,'SUP-OFF','DISABLED',0)");
        jdbc.update("INSERT INTO mom_material VALUES(1,77,'MAT-01','ENABLED','件',0),(2,78,'MAT-01','ENABLED','件',0),(3,77,'MAT-OFF','DISABLED','件',0)");
        jdbc.update("INSERT INTO mom_warehouse VALUES(1,77,'WH-01','ENABLED',0),(2,78,'WH-01','ENABLED',0),(3,77,'WH-OFF','DISABLED',0)");
        ids=new AtomicLong(100);
        service=new JdbcPurchaseOrderService(ds,ids::incrementAndGet,Clock.fixed(Instant.parse("2026-12-24T08:00:00Z"),ZoneOffset.UTC));
    }

    private PurchaseOrderDraftCommand command(String no) {
        return new PurchaseOrderDraftCommand(77,no,"SUP-01",LocalDate.of(2026,12,24),LocalDate.of(2026,12,31),
                "CNY",new BigDecimal("1.00000000"),100L,"test order",List.of(
                new PurchaseOrderDraftCommand.Line("MAT-01","WH-01",new BigDecimal("10.000000"),"件",
                        new BigDecimal("12.345600"),null,"第一行"),
                new PurchaseOrderDraftCommand.Line("MAT-01","WH-01",new BigDecimal("2.000000"),"件",
                        new BigDecimal("20.000000"),null,null)));
    }

    @Test void createsDraftWithCalculatedTotalsAndReleasesWithAudit() {
        PurchaseOrderReceipt draft=service.createDraft(command("PO-001"));
        assertEquals("DRAFT",draft.orderStatus());
        assertEquals(2,draft.lines().size());
        assertEquals(new BigDecimal("163.4560"),draft.totalAmount());
        assertEquals(new BigDecimal("123.4560"),draft.lines().get(0).lineAmount());
        PurchaseOrderReceipt released=service.release(77,"PO-001",200L);
        assertEquals("RELEASED",released.orderStatus());
        assertEquals(200L,released.approvedBy());
        assertEquals(Instant.parse("2026-12-24T08:00:00Z"),released.approvedAt());
        assertThrows(IllegalStateException.class,()->service.release(77,"PO-001",200L));
    }

    @Test void preventsCrossTenantAndDisabledMasterData() {
        PurchaseOrderDraftCommand crossTenant=new PurchaseOrderDraftCommand(77,"PO-X","SUP-01",
                LocalDate.of(2026,12,24),null,"CNY",BigDecimal.ONE,null,null,
                List.of(new PurchaseOrderDraftCommand.Line("MAT-01","WH-01",BigDecimal.ONE,"件",BigDecimal.ONE,null,null)));
        assertDoesNotThrow(()->service.createDraft(crossTenant));
        PurchaseOrderDraftCommand disabledSupplier=new PurchaseOrderDraftCommand(77,"PO-OFF","SUP-OFF",
                LocalDate.of(2026,12,24),null,"CNY",BigDecimal.ONE,null,null,
                List.of(new PurchaseOrderDraftCommand.Line("MAT-01","WH-01",BigDecimal.ONE,"件",BigDecimal.ONE,null,null)));
        assertThrows(IllegalStateException.class,()->service.createDraft(disabledSupplier));
        PurchaseOrderDraftCommand disabledMaterial=new PurchaseOrderDraftCommand(77,"PO-MAT","SUP-01",
                LocalDate.of(2026,12,24),null,"CNY",BigDecimal.ONE,null,null,
                List.of(new PurchaseOrderDraftCommand.Line("MAT-OFF","WH-01",BigDecimal.ONE,"件",BigDecimal.ONE,null,null)));
        assertThrows(IllegalStateException.class,()->service.createDraft(disabledMaterial));
        PurchaseOrderDraftCommand disabledWarehouse=new PurchaseOrderDraftCommand(77,"PO-WH","SUP-01",
                LocalDate.of(2026,12,24),null,"CNY",BigDecimal.ONE,null,null,
                List.of(new PurchaseOrderDraftCommand.Line("MAT-01","WH-OFF",BigDecimal.ONE,"件",BigDecimal.ONE,null,null)));
        assertThrows(IllegalStateException.class,()->service.createDraft(disabledWarehouse));
        PurchaseOrderDraftCommand wrongUnit=new PurchaseOrderDraftCommand(77,"PO-UNIT","SUP-01",
                LocalDate.of(2026,12,24),null,"CNY",BigDecimal.ONE,null,null,
                List.of(new PurchaseOrderDraftCommand.Line("MAT-01","WH-01",BigDecimal.ONE,"kg",BigDecimal.ONE,null,null)));
        assertThrows(IllegalArgumentException.class,()->service.createDraft(wrongUnit));
    }

    @Test void releaseRejectsEmptyDraftAndTenantCannotReadOtherOrder() {
        jdbc.update("""
                INSERT INTO mom_purchase_order(id,tenant_id,purchase_order_no,supplier_code,order_date,order_status,
                  currency_code,exchange_rate,total_amount,deleted)
                VALUES(500,77,'PO-EMPTY','SUP-01','2026-12-24','DRAFT','CNY',1,0,0)
                """);
        assertThrows(IllegalStateException.class,()->service.release(77,"PO-EMPTY",200));
        assertNull(service.find(78,"PO-001"));
        assertNull(service.find(77,"MISSING"));
    }

    @Test void validatesAmountsAndLineBounds() {
        assertThrows(IllegalArgumentException.class,()->new PurchaseOrderDraftCommand(77,"PO-BAD","SUP-01",
                LocalDate.now(),null,"CNY",BigDecimal.ZERO,null,null,
                List.of(new PurchaseOrderDraftCommand.Line("MAT-01","WH-01",BigDecimal.ONE,"件",BigDecimal.ONE,null,null))));
        assertThrows(IllegalArgumentException.class,()->new PurchaseOrderDraftCommand(77,"PO-BAD","SUP-01",
                LocalDate.now(),null,"CNY",BigDecimal.ONE,null,null,List.of()));
    }

    @Test void searchesOrdersByTenantStatusDateAndStablePagination() {
        service.createDraft(command("PO-SEARCH-01"));
        service.createDraft(command("PO-SEARCH-02"));
        service.release(77,"PO-SEARCH-02",200L);
        var page=service.search(77,"PO-SEARCH","DRAFT",LocalDate.of(2026,12,24),
                LocalDate.of(2026,12,24),1,1);
        assertEquals(2,page.total());
        assertEquals(1,page.records().size());
        assertEquals("PO-SEARCH-01",page.records().get(0).purchaseOrderNo());
        assertEquals(0,service.search(78,null,null,null,null,1,20).total());
        assertThrows(IllegalArgumentException.class,()->service.search(77,null,"UNKNOWN",null,null,1,20));
        assertThrows(IllegalArgumentException.class,()->service.search(77,null,null,
                LocalDate.of(2026,12,25),LocalDate.of(2026,12,24),1,20));
    }
}
