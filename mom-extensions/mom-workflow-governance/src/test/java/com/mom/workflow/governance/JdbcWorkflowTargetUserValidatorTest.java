package com.mom.workflow.governance;

import com.mom.platform.security.TenantContext;
import com.mom.platform.security.TenantIdentity;
import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class JdbcWorkflowTargetUserValidatorTest {
    private JdbcTemplate jdbc;
    private JdbcWorkflowTargetUserValidator validator;

    @BeforeEach
    void setUp() {
        JdbcDataSource source = new JdbcDataSource();
        source.setURL("jdbc:h2:mem:targets_" + System.nanoTime() + ";MODE=MySQL;DB_CLOSE_DELAY=-1");
        jdbc = new JdbcTemplate(source);
        jdbc.execute("CREATE TABLE mom_tenant (id BIGINT PRIMARY KEY, tenant_status VARCHAR(20), valid_from TIMESTAMP NULL, valid_to TIMESTAMP NULL, deleted TINYINT)");
        jdbc.execute("CREATE TABLE mom_user_tenant (tenant_id BIGINT, user_id BIGINT, member_status VARCHAR(20))");
        jdbc.execute("CREATE TABLE mom_user_org_grant (tenant_id BIGINT, user_id BIGINT, org_id BIGINT)");
        jdbc.execute("CREATE TABLE mom_org (tenant_id BIGINT, id BIGINT, org_status VARCHAR(20), deleted TINYINT)");
        jdbc.update("INSERT INTO mom_tenant VALUES (101, 'ENABLED', NULL, NULL, 0), (202, 'ENABLED', NULL, NULL, 0), (303, 'DISABLED', NULL, NULL, 0)");
        jdbc.update("INSERT INTO mom_user_tenant VALUES (101, 7, 'ENABLED'), (101, 8, 'ENABLED'), (101, 9, 'DISABLED'), (202, 10, 'ENABLED'), (303, 11, 'ENABLED'), (101, 12, 'ENABLED')");
        jdbc.update("INSERT INTO mom_org VALUES (101, 1001, 'ENABLED', 0), (101, 1002, 'ENABLED', 0), (101, 1003, 'DISABLED', 0), (202, 2001, 'ENABLED', 0), (303, 3001, 'ENABLED', 0)");
        jdbc.update("INSERT INTO mom_user_org_grant VALUES (101, 8, 1001), (101, 8, 1002), (101, 9, 1001), (202, 10, 2001), (303, 11, 3001), (101, 12, 1003)");
        validator = new JdbcWorkflowTargetUserValidator(jdbc);
    }

    @Test
    void returnsAllEnabledTenantLocalOrganizationGrants() {
        try (var scope = TenantContext.open(new TenantIdentity(101, 7, 1001))) {
            Map<Long, Set<Long>> result = validator.requireActiveMembers(List.of(8L));
            assertEquals(Set.of(1001L, 1002L), result.get(8L));
            assertThrows(UnsupportedOperationException.class, () -> result.put(9L, Set.of(1001L)));
            assertThrows(UnsupportedOperationException.class, () -> result.get(8L).add(1003L));
        }
    }

    @Test
    void rejectsDisabledForeignTenantAndOrganizationUnassignedTargets() {
        try (var scope = TenantContext.open(new TenantIdentity(101, 7, 1001))) {
            assertThrows(SecurityException.class, () -> validator.requireActiveMembers(List.of(8L, 9L)));
            assertThrows(SecurityException.class, () -> validator.requireActiveMembers(List.of(10L)));
            assertThrows(SecurityException.class, () -> validator.requireActiveMembers(List.of(11L)));
            assertThrows(SecurityException.class, () -> validator.requireActiveMembers(List.of(12L)));
            assertThrows(SecurityException.class, () -> validator.requireActiveMembers(List.of(99L)));
        }
    }

    @Test
    void rejectsMissingContextAndInvalidOrOversizedInput() {
        assertThrows(IllegalStateException.class, () -> validator.requireActiveMembers(List.of(8L)));
        try (var scope = TenantContext.open(new TenantIdentity(101, 7, 1001))) {
            assertThrows(IllegalArgumentException.class, () -> validator.requireActiveMembers(List.of()));
            assertThrows(IllegalArgumentException.class, () -> validator.requireActiveMembers(List.of(0L)));
            assertThrows(IllegalArgumentException.class, () ->
                validator.requireActiveMembers(java.util.stream.LongStream.rangeClosed(1, 501).boxed().toList()));
        }
    }
}
