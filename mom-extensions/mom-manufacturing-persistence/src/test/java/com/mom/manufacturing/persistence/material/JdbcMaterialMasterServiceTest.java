package com.mom.manufacturing.persistence.material;

import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import static org.junit.jupiter.api.Assertions.*;

class JdbcMaterialMasterServiceTest {
    private JdbcMaterialMasterService service;

    @BeforeEach void setUp() {
        JdbcDataSource ds = new JdbcDataSource();
        ds.setURL("jdbc:h2:mem:material;MODE=MySQL;DB_CLOSE_DELAY=-1");
        JdbcTemplate jdbc = new JdbcTemplate(ds);
        jdbc.execute("""
                CREATE TABLE IF NOT EXISTS mom_material (
                  id BIGINT NOT NULL, tenant_id BIGINT NOT NULL, material_code VARCHAR(64) NOT NULL,
                  material_name VARCHAR(160) NOT NULL, material_type VARCHAR(24) NOT NULL,
                  base_unit VARCHAR(16) NOT NULL, material_status VARCHAR(20) NOT NULL,
                  specification VARCHAR(500), deleted TINYINT NOT NULL DEFAULT 0,
                  PRIMARY KEY(id), UNIQUE(tenant_id, material_code))
                """);
        jdbc.update("DELETE FROM mom_material");
        jdbc.update("""
                INSERT INTO mom_material(id,tenant_id,material_code,material_name,material_type,base_unit,material_status,specification,deleted)
                VALUES (1,77,'STROLLER-FRAME','童车车架','SEMI_FINISHED','EA','ENABLED','铝合金',0),
                       (4,77,'STROLLER-WHEEL','童车车轮','SEMI_FINISHED','EA','ENABLED',NULL,0),
                       (2,78,'STROLLER-FRAME','其他租户车架','SEMI_FINISHED','EA','ENABLED',NULL,0),
                       (3,77,'OLD-MAT','已删除物料','RAW','KG','DISABLED',NULL,1)
                """);
        service = new JdbcMaterialMasterService(ds, () -> 100L);
    }

    @Test void createsUpdatesAndDisablesMaterialWithinTenant() {
        MaterialReceipt created = service.create(77, "NEW-MAT", "新物料", "RAW", "KG", "不锈钢");
        assertEquals("ENABLED", created.materialStatus());
        MaterialReceipt updated = service.update(77, "NEW-MAT", "新物料-修订", "SEMI_FINISHED", "EA", "组件");
        assertEquals("新物料-修订", updated.materialName());
        assertEquals("SEMI_FINISHED", updated.materialType());
        assertEquals("DISABLED", service.setStatus(77, "NEW-MAT", "DISABLED").materialStatus());
        assertThrows(IllegalArgumentException.class, () -> service.update(78, "NEW-MAT", "跨租户", "RAW", "KG", null));
        assertThrows(IllegalArgumentException.class, () -> service.create(77, "BAD", "坏类型", "UNKNOWN", "EA", null));
    }

    @Test void searchesMaterialsWithTenantFiltersAndStablePagination() {
        MasterPage<MaterialReceipt> first = service.search(77, "童车", "SEMI_FINISHED", "ENABLED", 1, 1);
        assertEquals(2, first.total());
        assertEquals(1, first.records().size());
        assertEquals(1, first.pageNum());
        MasterPage<MaterialReceipt> second = service.search(77, "童车", "SEMI_FINISHED", "ENABLED", 2, 1);
        assertEquals(2, second.total());
        assertNotEquals(first.records().get(0).materialCode(), second.records().get(0).materialCode());
        assertEquals(1, service.search(78, "其他租户", null, null, 1, 20).total());
        assertThrows(IllegalArgumentException.class, () -> service.search(77, null, null, null, 0, 20));
        assertThrows(IllegalArgumentException.class, () -> service.search(77, null, null, null, 1, 201));
    }

    @Test void findsOnlyMaterialOwnedByRequestedTenant() {
        MaterialReceipt result = service.findByCode(77, "STROLLER-FRAME");
        assertNotNull(result);
        assertEquals(77, result.tenantId());
        assertEquals("童车车架", result.materialName());
        assertEquals("铝合金", result.specification());
        assertNull(service.findByCode(79, "STROLLER-FRAME"));
    }

    @Test void excludesDeletedMaterialAndValidatesInput() {
        assertNull(service.findByCode(77, "OLD-MAT"));
        assertThrows(IllegalArgumentException.class, () -> service.findByCode(0, "STROLLER-FRAME"));
        assertThrows(IllegalArgumentException.class, () -> service.findByCode(77, " "));
    }
}
