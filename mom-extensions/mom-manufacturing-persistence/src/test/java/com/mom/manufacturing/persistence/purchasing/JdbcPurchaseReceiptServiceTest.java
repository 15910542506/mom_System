package com.mom.manufacturing.persistence.purchasing;

import com.mom.manufacturing.persistence.inventory.JdbcInventoryMovementService;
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

class JdbcPurchaseReceiptServiceTest {
    private JdbcTemplate jdbc;
    private JdbcPurchaseReceiptService receipts;
    private JdbcPurchaseOrderService orders;
    private AtomicLong ids;
    private final Clock clock=Clock.fixed(Instant.parse("2026-12-24T08:00:00Z"),ZoneOffset.UTC);

    @BeforeEach void setUp() {
        JdbcDataSource ds=new JdbcDataSource(); ds.setURL("jdbc:h2:mem:receiving;MODE=MySQL;DB_CLOSE_DELAY=-1");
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
        jdbc.execute("""
                CREATE TABLE IF NOT EXISTS mom_inventory_balance(id BIGINT,tenant_id BIGINT,material_code VARCHAR(64),warehouse_code VARCHAR(64),
                on_hand_quantity DECIMAL(20,6),reserved_quantity DECIMAL(20,6),safety_stock_quantity DECIMAL(20,6),
                row_version BIGINT,PRIMARY KEY(id),UNIQUE(tenant_id,material_code,warehouse_code))
                """);
        jdbc.execute("""
                CREATE TABLE IF NOT EXISTS mom_inventory_idempotency_lock(id BIGINT,tenant_id BIGINT,idempotency_key VARCHAR(128),
                PRIMARY KEY(id),UNIQUE(tenant_id,idempotency_key))
                """);
        jdbc.execute("""
                CREATE TABLE IF NOT EXISTS mom_inventory_transaction(id BIGINT,tenant_id BIGINT,transaction_no VARCHAR(96),
                idempotency_key VARCHAR(128),material_code VARCHAR(64),warehouse_code VARCHAR(64),lot_no VARCHAR(64),transaction_type VARCHAR(24),
                quantity_delta DECIMAL(20,6),source_document_type VARCHAR(32),source_document_no VARCHAR(96),
                occurred_at TIMESTAMP,actor_user_id BIGINT,remark VARCHAR(500),PRIMARY KEY(id),
                UNIQUE(tenant_id,idempotency_key),UNIQUE(tenant_id,transaction_no))
                """);
        jdbc.execute("""
                CREATE TABLE IF NOT EXISTS mom_purchase_receipt(id BIGINT,tenant_id BIGINT,receipt_no VARCHAR(64),purchase_order_id BIGINT,
                receipt_status VARCHAR(20),received_at TIMESTAMP,received_by BIGINT,idempotency_key VARCHAR(128),
                remark VARCHAR(500),posted_at TIMESTAMP,PRIMARY KEY(id),UNIQUE(tenant_id,idempotency_key),UNIQUE(tenant_id,receipt_no))
                """);
        jdbc.execute("""
                CREATE TABLE IF NOT EXISTS mom_purchase_receipt_line(id BIGINT,tenant_id BIGINT,receipt_id BIGINT,line_no INT,
                purchase_order_line_id BIGINT,received_quantity DECIMAL(20,6),accepted_quantity DECIMAL(20,6),
                rejected_quantity DECIMAL(20,6),inventory_transaction_id BIGINT,remark VARCHAR(500),PRIMARY KEY(id),
                UNIQUE(tenant_id,receipt_id,line_no))
                """);
        jdbc.update("DELETE FROM mom_purchase_receipt_line");
        jdbc.update("DELETE FROM mom_purchase_receipt");
        jdbc.update("DELETE FROM mom_inventory_transaction");
        jdbc.update("DELETE FROM mom_inventory_idempotency_lock");
        jdbc.update("DELETE FROM mom_inventory_balance");
        jdbc.update("DELETE FROM mom_purchase_order_line");
        jdbc.update("DELETE FROM mom_purchase_order");
        jdbc.update("DELETE FROM mom_supplier");
        jdbc.update("DELETE FROM mom_material");
        jdbc.update("DELETE FROM mom_warehouse");
        jdbc.update("INSERT INTO mom_supplier VALUES(1,77,'SUP-01','ENABLED',0)");
        jdbc.update("INSERT INTO mom_material VALUES(1,77,'MAT-01','ENABLED','件',0)");
        jdbc.update("INSERT INTO mom_warehouse VALUES(1,77,'WH-01','ENABLED',0)");
        ids=new AtomicLong(100);
        orders=new JdbcPurchaseOrderService(ds,ids::incrementAndGet,clock);
        var inventory=new JdbcInventoryMovementService(ds,ids::incrementAndGet,clock);
        receipts=new JdbcPurchaseReceiptService(ds,ids::incrementAndGet,clock,inventory);
        orders.createDraft(new PurchaseOrderDraftCommand(77,"PO-01","SUP-01",LocalDate.of(2026,12,24),
                null,"CNY",BigDecimal.ONE,100L,null,List.of(
                new PurchaseOrderDraftCommand.Line("MAT-01","WH-01",new BigDecimal("10"),"件",new BigDecimal("5"),null,null))));
        orders.release(77,"PO-01",200L);
    }

    @Test void postsAcceptedStockAndTracksRejectedAndPartialReceipts() {
        long lineId=jdbc.queryForObject("SELECT id FROM mom_purchase_order_line WHERE tenant_id=77",Long.class);
        PurchaseReceiptReceipt first=receipts.post(new PurchaseReceiptPostCommand(77,"PR-01","key-01","PO-01",
                clock.instant(),300L,null,List.of(new PurchaseReceiptPostCommand.Line(lineId,
                new BigDecimal("6"),new BigDecimal("5"),new BigDecimal("1"),null))));
        assertEquals("POSTED",first.receiptStatus());
        assertNotNull(first.lines().get(0).inventoryTransactionId());
        assertEquals(new BigDecimal("5.000000"),jdbc.queryForObject("SELECT on_hand_quantity FROM mom_inventory_balance WHERE tenant_id=77",BigDecimal.class));
        assertEquals("PARTIAL_RECEIVED",orders.find(77,"PO-01").orderStatus());
        PurchaseReceiptReceipt second=receipts.post(new PurchaseReceiptPostCommand(77,"PR-02","key-02","PO-01",
                clock.instant(),300L,null,List.of(new PurchaseReceiptPostCommand.Line(lineId,
                new BigDecimal("4"),new BigDecimal("4"),BigDecimal.ZERO,null))));
        assertEquals("RECEIVED",orders.find(77,"PO-01").orderStatus());
        assertEquals(new BigDecimal("9.000000"),jdbc.queryForObject("SELECT on_hand_quantity FROM mom_inventory_balance WHERE tenant_id=77",BigDecimal.class));
        assertEquals(2,jdbc.queryForObject("SELECT COUNT(*) FROM mom_inventory_transaction WHERE tenant_id=77",Integer.class));
    }

    @Test void idempotentReplayDoesNotDoublePostInventory() {
        long lineId=jdbc.queryForObject("SELECT id FROM mom_purchase_order_line WHERE tenant_id=77",Long.class);
        var command=new PurchaseReceiptPostCommand(77,"PR-REPLAY","key-replay","PO-01",clock.instant(),300L,null,
                List.of(new PurchaseReceiptPostCommand.Line(lineId,new BigDecimal("2"),new BigDecimal("2"),BigDecimal.ZERO,null)));
        assertFalse(receipts.post(command).replayed());
        assertTrue(receipts.post(command).replayed());
        assertEquals(new BigDecimal("2.000000"),jdbc.queryForObject("SELECT on_hand_quantity FROM mom_inventory_balance WHERE tenant_id=77",BigDecimal.class));
        var changed=new PurchaseReceiptPostCommand(77,"PR-REPLAY","key-replay","PO-01",clock.instant(),300L,null,
                List.of(new PurchaseReceiptPostCommand.Line(lineId,new BigDecimal("3"),new BigDecimal("3"),BigDecimal.ZERO,null)));
        assertThrows(IllegalArgumentException.class,()->receipts.post(changed));
        var changedRemark=new PurchaseReceiptPostCommand(77,"PR-REPLAY","key-replay","PO-01",clock.instant(),300L,"different remark",
                List.of(new PurchaseReceiptPostCommand.Line(lineId,new BigDecimal("2"),new BigDecimal("2"),BigDecimal.ZERO,null)));
        assertThrows(IllegalArgumentException.class,()->receipts.post(changedRemark));
    }

    @Test void rejectsDuplicatePurchaseOrderLinesInOneReceipt() {
        long lineId=jdbc.queryForObject("SELECT id FROM mom_purchase_order_line WHERE tenant_id=77",Long.class);
        assertThrows(IllegalArgumentException.class,()->new PurchaseReceiptPostCommand(77,"PR-DUP","key-dup","PO-01",
                clock.instant(),300L,null,List.of(
                new PurchaseReceiptPostCommand.Line(lineId,BigDecimal.ONE,BigDecimal.ONE,BigDecimal.ZERO,null),
                new PurchaseReceiptPostCommand.Line(lineId,BigDecimal.ONE,BigDecimal.ONE,BigDecimal.ZERO,null))));
    }

    @Test void rejectsOverReceiptAndWrongOrderLineWithoutPartialWrites() {
        long lineId=jdbc.queryForObject("SELECT id FROM mom_purchase_order_line WHERE tenant_id=77",Long.class);
        assertThrows(IllegalArgumentException.class,()->receipts.post(new PurchaseReceiptPostCommand(77,"PR-OVER","key-over","PO-01",
                clock.instant(),300L,null,List.of(new PurchaseReceiptPostCommand.Line(lineId,
                new BigDecimal("11"),new BigDecimal("11"),BigDecimal.ZERO,null)))));
        assertEquals(0,jdbc.queryForObject("SELECT COUNT(*) FROM mom_purchase_receipt WHERE tenant_id=77",Integer.class));
        assertEquals(0,jdbc.queryForObject("SELECT COUNT(*) FROM mom_inventory_transaction WHERE tenant_id=77",Integer.class));
    }

    @Test void searchesPostedReceiptsByOrderStatusAndTimeWithinTenant() {
        long lineId=jdbc.queryForObject("SELECT id FROM mom_purchase_order_line WHERE tenant_id=77",Long.class);
        receipts.post(new PurchaseReceiptPostCommand(77,"PR-SEARCH","key-search","PO-01",clock.instant(),300L,null,
                List.of(new PurchaseReceiptPostCommand.Line(lineId,new BigDecimal("2"),new BigDecimal("2"),BigDecimal.ZERO,null))));
        var page=receipts.search(77,"PO-01","POSTED",clock.instant().minusSeconds(1),
                clock.instant().plusSeconds(1),1,20);
        assertEquals(1,page.total());
        assertEquals("PR-SEARCH",page.records().get(0).receiptNo());
        assertEquals(0,receipts.search(78,null,null,null,null,1,20).total());
        assertThrows(IllegalArgumentException.class,()->receipts.search(77,null,"UNKNOWN",null,null,1,20));
        assertThrows(IllegalArgumentException.class,()->receipts.search(77,null,null,
                clock.instant().plusSeconds(1),clock.instant(),1,20));
    }
}
