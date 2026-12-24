package com.mom.manufacturing.persistence.material;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.Statement;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.*;

@EnabledIfEnvironmentVariable(named = "MYSQL_TEST_URL", matches = ".+")
class JdbcWarehouseMasterMySqlTest {
    private JdbcTemplate jdbc;
    private JdbcWarehouseMasterService service;

    @BeforeEach void setUp() throws Exception {
        DriverManagerDataSource ds = new DriverManagerDataSource();
        ds.setDriverClassName("com.mysql.cj.jdbc.Driver");
        ds.setUrl(System.getenv("MYSQL_TEST_URL"));
        ds.setUsername(System.getenv("MYSQL_TEST_USER"));
        ds.setPassword(System.getenv("MYSQL_TEST_PASSWORD"));
        DataSource dataSource = ds;
        jdbc = new JdbcTemplate(dataSource);
        try (Connection connection = dataSource.getConnection(); Statement sql = connection.createStatement()) {
            sql.execute("DROP TABLE IF EXISTS mom_warehouse");
            sql.execute("DROP TABLE IF EXISTS mom_org");
            sql.execute("""
                    CREATE TABLE mom_org (
                      tenant_id BIGINT NOT NULL, id BIGINT NOT NULL,
                      PRIMARY KEY(id), UNIQUE KEY uk_org_tenant_id (tenant_id,id)
                    ) ENGINE=InnoDB
                    """);
            sql.execute("""
                    CREATE TABLE mom_warehouse (
                      id BIGINT NOT NULL PRIMARY KEY, tenant_id BIGINT NOT NULL,
                      warehouse_code VARCHAR(64) NOT NULL, warehouse_name VARCHAR(160) NOT NULL,
                      warehouse_status VARCHAR(20) NOT NULL DEFAULT 'ENABLED', org_id BIGINT NULL,
                      deleted TINYINT NOT NULL DEFAULT 0,
                      UNIQUE KEY uk_warehouse (tenant_id,warehouse_code),
                      CONSTRAINT fk_warehouse_org FOREIGN KEY (tenant_id,org_id) REFERENCES mom_org(tenant_id,id)
                    ) ENGINE=InnoDB
                    """);
            sql.execute("INSERT INTO mom_org(tenant_id,id) VALUES (77,7001),(78,7002)");
        }
        AtomicLong ids = new AtomicLong(2000);
        service = new JdbcWarehouseMasterService(dataSource, ids::incrementAndGet);
    }

    @Test void tenantScopedWarehouseLifecycleAndOrganizationBoundaryAreEnforced() {
        WarehouseReceipt created = service.create(77, "WH-MAIN", "主仓库", null);
        assertEquals("ENABLED", created.warehouseStatus());
        WarehouseReceipt updated = service.update(77, "WH-MAIN", "主仓库-修订", 7001L);
        assertEquals(7001L, updated.organizationId());
        assertEquals("DISABLED", service.setStatus(77, "WH-MAIN", "DISABLED").warehouseStatus());

        WarehouseReceipt otherTenant = service.create(78, "WH-MAIN", "其他租户仓库", 7002L);
        assertEquals(78, otherTenant.tenantId());
        assertEquals(1, service.search(77, "WH-MAIN", "DISABLED", 1, 10).total());
        assertEquals(1, service.search(78, "WH-MAIN", null, 1, 10).total());
        assertNull(service.findByCode(79, "WH-MAIN"));
        assertThrows(DataIntegrityViolationException.class,
                () -> service.update(77, "WH-MAIN", "越权组织", 7002L));
        assertEquals(7001L, service.findByCode(77, "WH-MAIN").organizationId());
    }

    @Test void invalidOrganizationAndDuplicateCodeAreRejected() {
        service.create(77, "WH-1", "一号仓", null);
        assertThrows(DataIntegrityViolationException.class,
                () -> service.create(77, "WH-2", "跨租户组织", 7002L));
        assertThrows(DataIntegrityViolationException.class,
                () -> service.create(77, "WH-1", "重复仓库", null));
    }
}
