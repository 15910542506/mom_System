package com.mom.manufacturing.persistence.material;

import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import static org.junit.jupiter.api.Assertions.*;

class JdbcWarehouseMasterServiceTest {
    private JdbcWarehouseMasterService service;

    @BeforeEach void setUp() {
        JdbcDataSource ds = new JdbcDataSource();
        ds.setURL("jdbc:h2:mem:warehouse;MODE=MySQL;DB_CLOSE_DELAY=-1");
        JdbcTemplate jdbc = new JdbcTemplate(ds);
        jdbc.execute("""
                CREATE TABLE IF NOT EXISTS mom_warehouse (
                  id BIGINT NOT NULL, tenant_id BIGINT NOT NULL, warehouse_code VARCHAR(64) NOT NULL,
                  warehouse_name VARCHAR(160) NOT NULL, warehouse_status VARCHAR(20) NOT NULL,
                  org_id BIGINT, deleted TINYINT NOT NULL DEFAULT 0,
                  PRIMARY KEY(id), UNIQUE(tenant_id, warehouse_code))
                """);
        jdbc.update("DELETE FROM mom_warehouse");
        jdbc.update("""
                INSERT INTO mom_warehouse(id,tenant_id,warehouse_code,warehouse_name,warehouse_status,org_id,deleted)
                VALUES (1,77,'WH-MAIN','主仓库','ENABLED',7001,0),
                       (4,77,'WH-SECOND','备用仓库','ENABLED',NULL,0),
                       (2,78,'WH-MAIN','其他租户仓库','ENABLED',NULL,0),
                       (3,77,'WH-OLD','已删除仓库','DISABLED',NULL,1)
                """);
        service = new JdbcWarehouseMasterService(ds, () -> 200L);
    }

    @Test void createsUpdatesAndDisablesWarehouseWithinTenant() {
        WarehouseReceipt created = service.create(77, "WH-NEW", "新仓库", null);
        assertEquals("ENABLED", created.warehouseStatus());
        WarehouseReceipt updated = service.update(77, "WH-NEW", "新仓库-修订", 7001L);
        assertEquals("新仓库-修订", updated.warehouseName());
        assertEquals(7001L, updated.organizationId());
        assertEquals("DISABLED", service.setStatus(77, "WH-NEW", "DISABLED").warehouseStatus());
        assertThrows(IllegalArgumentException.class, () -> service.update(78, "WH-NEW", "跨租户", null));
        assertThrows(IllegalArgumentException.class, () -> service.create(77, "BAD", "坏仓库", 0L));
    }

    @Test void searchesWarehousesWithTenantFiltersAndStablePagination() {
        MasterPage<WarehouseReceipt> first = service.search(77, "仓库", "ENABLED", 1, 1);
        assertEquals(2, first.total());
        assertEquals(1, first.records().size());
        MasterPage<WarehouseReceipt> second = service.search(77, "仓库", "ENABLED", 2, 1);
        assertEquals(2, second.total());
        assertNotEquals(first.records().get(0).warehouseCode(), second.records().get(0).warehouseCode());
        assertEquals(1, service.search(78, "其他租户", null, 1, 20).total());
        assertThrows(IllegalArgumentException.class, () -> service.search(77, null, null, 0, 20));
        assertThrows(IllegalArgumentException.class, () -> service.search(77, null, null, 1, 201));
    }

    @Test void findsOnlyWarehouseOwnedByRequestedTenant() {
        WarehouseReceipt result = service.findByCode(77, "WH-MAIN");
        assertNotNull(result);
        assertEquals(77, result.tenantId());
        assertEquals("主仓库", result.warehouseName());
        assertEquals(7001L, result.organizationId());
        assertNull(service.findByCode(79, "WH-MAIN"));
    }

    @Test void supportsUnassignedOrganizationAndExcludesDeletedWarehouse() {
        WarehouseReceipt result = service.findByCode(78, "WH-MAIN");
        assertNotNull(result);
        assertNull(result.organizationId());
        assertNull(service.findByCode(77, "WH-OLD"));
        assertThrows(IllegalArgumentException.class, () -> service.findByCode(0, "WH-MAIN"));
        assertThrows(IllegalArgumentException.class, () -> service.findByCode(77, " "));
    }
}
