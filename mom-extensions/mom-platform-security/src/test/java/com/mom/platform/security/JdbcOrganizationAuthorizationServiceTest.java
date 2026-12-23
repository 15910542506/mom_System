package com.mom.platform.security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

import javax.sql.DataSource;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class JdbcOrganizationAuthorizationServiceTest {
    private JdbcTemplate jdbc;
    private JdbcOrganizationAuthorizationService service;
    private final TenantIdentity identity = new TenantIdentity(100L, 7L, 0L);

    @BeforeEach
    void setUp() {
        DataSource dataSource = new DriverManagerDataSource(
            "jdbc:h2:mem:mom_org_test;MODE=MySQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE",
            "sa", ""
        );
        jdbc = new JdbcTemplate(dataSource);
        jdbc.execute("DROP ALL OBJECTS");
        jdbc.execute("""
            CREATE TABLE mom_org (
                id BIGINT PRIMARY KEY,
                tenant_id BIGINT NOT NULL,
                parent_id BIGINT NOT NULL,
                org_status VARCHAR(20) NOT NULL,
                deleted TINYINT NOT NULL DEFAULT 0
            )
            """);
        jdbc.execute("""
            CREATE TABLE mom_user_org_grant (
                id BIGINT PRIMARY KEY,
                tenant_id BIGINT NOT NULL,
                user_id BIGINT NOT NULL,
                org_id BIGINT NOT NULL,
                scope_type VARCHAR(20) NOT NULL
            )
            """);
        jdbc.update("INSERT INTO mom_org VALUES (10, 100, 0, 'ENABLED', 0)");
        jdbc.update("INSERT INTO mom_org VALUES (11, 100, 10, 'ENABLED', 0)");
        jdbc.update("INSERT INTO mom_org VALUES (12, 100, 10, 'DISABLED', 0)");
        jdbc.update("INSERT INTO mom_org VALUES (20, 200, 0, 'ENABLED', 0)");
        service = new JdbcOrganizationAuthorizationService(jdbc);
    }

    @Test
    void subtreeGrantIncludesEnabledDescendantsOnly() {
        grant(1, 100, 7, 10, "SUBTREE");

        try (var scope = TenantContext.open(identity)) {
            assertEquals(Set.of(10L, 11L), service.accessibleOrganizationIds());
            service.requireAccess(11L);
            assertThrows(SecurityException.class, () -> service.requireAccess(12L));
        }
    }

    @Test
    void selfGrantDoesNotIncludeChildren() {
        grant(1, 100, 7, 10, "SELF");

        try (var scope = TenantContext.open(identity)) {
            assertEquals(Set.of(10L), service.accessibleOrganizationIds());
            assertThrows(SecurityException.class, () -> service.requireAccess(11L));
        }
    }

    @Test
    void noGrantMeansNoOrganizationAccessAndOtherTenantGrantsAreIgnored() {
        grant(1, 200, 7, 20, "SUBTREE");

        try (var scope = TenantContext.open(identity)) {
            assertTrue(service.accessibleOrganizationIds().isEmpty());
            assertThrows(SecurityException.class, () -> service.requireAccess(10L));
        }
    }

    @Test
    void grantToDisabledNodeFailsClosed() {
        grant(1, 100, 7, 12, "SELF");

        try (var scope = TenantContext.open(identity)) {
            assertThrows(IllegalStateException.class, service::accessibleOrganizationIds);
        }
    }

    private void grant(long id, long tenantId, long userId, long orgId, String scope) {
        jdbc.update("INSERT INTO mom_user_org_grant VALUES (?, ?, ?, ?, ?)", id, tenantId, userId, orgId, scope);
    }
}
