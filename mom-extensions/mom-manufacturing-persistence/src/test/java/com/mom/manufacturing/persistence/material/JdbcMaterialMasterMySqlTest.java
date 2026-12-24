package com.mom.manufacturing.persistence.material;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.Statement;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.*;

@EnabledIfEnvironmentVariable(named = "MYSQL_TEST_URL", matches = ".+")
class JdbcMaterialMasterMySqlTest {
    private JdbcTemplate jdbc;
    private JdbcMaterialMasterService service;

    @BeforeEach void setUp() throws Exception {
        DriverManagerDataSource ds = new DriverManagerDataSource();
        ds.setDriverClassName("com.mysql.cj.jdbc.Driver");
        ds.setUrl(System.getenv("MYSQL_TEST_URL"));
        ds.setUsername(System.getenv("MYSQL_TEST_USER"));
        ds.setPassword(System.getenv("MYSQL_TEST_PASSWORD"));
        DataSource dataSource = ds;
        jdbc = new JdbcTemplate(dataSource);
        try (Connection connection = dataSource.getConnection(); Statement sql = connection.createStatement()) {
            sql.execute("DROP TABLE IF EXISTS mom_material");
            sql.execute("""
                    CREATE TABLE mom_material (
                      id BIGINT NOT NULL PRIMARY KEY, tenant_id BIGINT NOT NULL,
                      material_code VARCHAR(64) NOT NULL, material_name VARCHAR(160) NOT NULL,
                      material_type VARCHAR(24) NOT NULL, base_unit VARCHAR(16) NOT NULL,
                      material_status VARCHAR(20) NOT NULL DEFAULT 'ENABLED', specification VARCHAR(500),
                      deleted TINYINT NOT NULL DEFAULT 0,
                      UNIQUE KEY uk_material (tenant_id, material_code)
                    ) ENGINE=InnoDB
                    """);
        }
        AtomicLong ids = new AtomicLong(1000);
        service = new JdbcMaterialMasterService(dataSource, ids::incrementAndGet);
    }

    @Test void tenantScopedCreateUpdateAndStatusArePersistedOnMySql() {
        MaterialReceipt first = service.create(77, "FRAME", "车架", "SEMI_FINISHED", "EA", "铝合金");
        MaterialReceipt otherTenant = service.create(78, "FRAME", "另一租户车架", "SEMI_FINISHED", "EA", null);
        assertEquals(77, first.tenantId());
        assertEquals(78, otherTenant.tenantId());
        assertEquals("车架", service.findByCode(77, "FRAME").materialName());
        assertEquals("另一租户车架", service.findByCode(78, "FRAME").materialName());
        assertEquals(1, service.search(77, "FRAME", null, "ENABLED", 1, 10).total());
        assertEquals(1, service.search(78, "FRAME", null, null, 1, 10).total());

        MaterialReceipt updated = service.update(77, "FRAME", "车架总成", "FINISHED", "EA", "焊接总成");
        assertEquals("车架总成", updated.materialName());
        assertEquals("FINISHED", updated.materialType());
        assertEquals("DISABLED", service.setStatus(77, "FRAME", "DISABLED").materialStatus());
        assertEquals("ENABLED", service.findByCode(78, "FRAME").materialStatus());
    }

    @Test void tenantUniqueKeyAndTypeValidationAreEnforced() {
        service.create(77, "DUP", "重复测试", "RAW", "KG", null);
        assertThrows(DuplicateKeyException.class,
                () -> service.create(77, "DUP", "重复测试2", "RAW", "KG", null));
        assertThrows(IllegalArgumentException.class,
                () -> service.create(77, "BAD", "非法类型", "UNKNOWN", "EA", null));
        assertNull(service.findByCode(78, "DUP"));
    }
}
