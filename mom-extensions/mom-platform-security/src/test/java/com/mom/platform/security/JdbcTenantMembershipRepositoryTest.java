package com.mom.platform.security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

import javax.sql.DataSource;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class JdbcTenantMembershipRepositoryTest {
    private JdbcTemplate jdbc;
    private JdbcTenantMembershipRepository repository;

    @BeforeEach
    void setUp() {
        DataSource dataSource = new DriverManagerDataSource(
            "jdbc:h2:mem:mom_tenant_test;MODE=MySQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE",
            "sa", ""
        );
        jdbc = new JdbcTemplate(dataSource);
        jdbc.execute("DROP ALL OBJECTS");
        jdbc.execute("""
            CREATE TABLE mom_tenant (
                id BIGINT PRIMARY KEY,
                tenant_status VARCHAR(20) NOT NULL,
                valid_from TIMESTAMP NULL,
                valid_to TIMESTAMP NULL,
                deleted TINYINT NOT NULL DEFAULT 0
            )
            """);
        jdbc.execute("""
            CREATE TABLE mom_user_tenant (
                id BIGINT PRIMARY KEY,
                tenant_id BIGINT NOT NULL,
                user_id BIGINT NOT NULL,
                member_status VARCHAR(20) NOT NULL
            )
            """);
        repository = new JdbcTenantMembershipRepository(jdbc);

        jdbc.update("INSERT INTO mom_tenant(id, tenant_status, valid_from, valid_to, deleted) VALUES (?, ?, ?, ?, 0)",
            100L, "ENABLED", null, null);
        jdbc.update("INSERT INTO mom_tenant(id, tenant_status, valid_from, valid_to, deleted) VALUES (?, ?, ?, ?, 0)",
            101L, "DISABLED", null, null);
        jdbc.update("INSERT INTO mom_tenant(id, tenant_status, valid_from, valid_to, deleted) VALUES (?, ?, ?, ?, 0)",
            102L, "ENABLED", null, LocalDateTime.now().minusDays(1));
        jdbc.update("INSERT INTO mom_user_tenant(id, tenant_id, user_id, member_status) VALUES (1, 100, 7, 'ENABLED')");
        jdbc.update("INSERT INTO mom_user_tenant(id, tenant_id, user_id, member_status) VALUES (2, 101, 7, 'ENABLED')");
        jdbc.update("INSERT INTO mom_user_tenant(id, tenant_id, user_id, member_status) VALUES (3, 102, 7, 'ENABLED')");
        jdbc.update("INSERT INTO mom_user_tenant(id, tenant_id, user_id, member_status) VALUES (4, 100, 8, 'DISABLED')");
    }

    @Test
    void loadsOnlyTheRequestedAuthenticatedUserAndTenantMembership() {
        TenantMembership membership = repository.find(7L, 100L).orElseThrow();

        assertEquals(100L, membership.tenantId());
        assertEquals(7L, membership.userId());
        assertEquals(0L, membership.orgId());
        assertEquals(TenantMembership.MembershipStatus.ENABLED, membership.membershipStatus());
        assertEquals(TenantMembership.TenantStatus.ENABLED, membership.tenantStatus());
    }

    @Test
    void mapsDisabledAndExpiredTenantStatesForFailClosedValidation() {
        assertEquals(TenantMembership.TenantStatus.DISABLED,
            repository.find(7L, 101L).orElseThrow().tenantStatus());
        assertEquals(TenantMembership.TenantStatus.EXPIRED,
            repository.find(7L, 102L).orElseThrow().tenantStatus());
    }

    @Test
    void returnsEmptyForNonMemberOrAnotherUsersMembership() {
        assertTrue(repository.find(9L, 100L).isEmpty());
        assertTrue(repository.find(7L, 999L).isEmpty());
    }

    @Test
    void rejectsInvalidLookupKeys() {
        assertThrows(IllegalArgumentException.class, () -> repository.find(0L, 100L));
        assertThrows(IllegalArgumentException.class, () -> repository.find(7L, 0L));
    }
}
