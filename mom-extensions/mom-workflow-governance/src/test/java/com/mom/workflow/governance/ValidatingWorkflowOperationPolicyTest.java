package com.mom.workflow.governance;

import com.mom.platform.security.TenantContext;
import com.mom.platform.security.TenantIdentity;
import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import static org.junit.jupiter.api.Assertions.*;

class ValidatingWorkflowOperationPolicyTest {
    private JdbcWorkflowTargetUserValidator validator;
    private final TenantIdentity actor = new TenantIdentity(101, 7, 1001);

    @BeforeEach void setUp() {
        JdbcDataSource source = new JdbcDataSource();
        source.setURL("jdbc:h2:mem:target_policy_" + System.nanoTime() + ";MODE=MySQL;DB_CLOSE_DELAY=-1");
        JdbcTemplate jdbc = new JdbcTemplate(source);
        jdbc.execute("CREATE TABLE mom_tenant (id BIGINT PRIMARY KEY, tenant_status VARCHAR(20), valid_from TIMESTAMP NULL, valid_to TIMESTAMP NULL, deleted TINYINT)");
        jdbc.execute("CREATE TABLE mom_user_tenant (tenant_id BIGINT, user_id BIGINT, member_status VARCHAR(20))");
        jdbc.execute("CREATE TABLE mom_user_org_grant (tenant_id BIGINT, user_id BIGINT, org_id BIGINT)");
        jdbc.execute("CREATE TABLE mom_org (tenant_id BIGINT, id BIGINT, org_status VARCHAR(20), deleted TINYINT)");
        jdbc.update("INSERT INTO mom_tenant VALUES (101, 'ENABLED', NULL, NULL, 0)");
        jdbc.update("INSERT INTO mom_user_tenant VALUES (101, 8, 'ENABLED'), (101, 9, 'ENABLED')");
        jdbc.update("INSERT INTO mom_org VALUES (101, 1001, 'ENABLED', 0), (101, 1002, 'ENABLED', 0)");
        jdbc.update("INSERT INTO mom_user_org_grant VALUES (101, 8, 1001), (101, 9, 1002)");
        validator = new JdbcWorkflowTargetUserValidator(jdbc);
    }

    @Test void permitsActiveTargetWithinTaskOrganizationScope() {
        AtomicBoolean permissionChecked = new AtomicBoolean();
        WorkflowOperationPolicy permissions = (identity, taskId, operation) -> {
            assertEquals(actor, identity); assertEquals(1111, taskId);
            assertEquals(WorkflowOperation.TRANSFER, operation); permissionChecked.set(true);
        };
        var policy = new ValidatingWorkflowOperationPolicy(permissions, validator,
            (identity, taskId, operation) -> Set.of(1001L));
        try (var scope = TenantContext.open(actor)) {
            assertDoesNotThrow(() -> policy.authorizeRequest(actor,
                new WorkflowOperationRequest(1111, WorkflowOperation.TRANSFER, List.of(8L))));
        }
        assertTrue(permissionChecked.get());
    }

    @Test void rejectsActiveTargetOutsideTaskOrganizationScope() {
        var policy = new ValidatingWorkflowOperationPolicy((identity, taskId, operation) -> {},
            validator, (identity, taskId, operation) -> Set.of(1001L));
        try (var scope = TenantContext.open(actor)) {
            assertThrows(SecurityException.class, () -> policy.authorizeRequest(actor,
                new WorkflowOperationRequest(1111, WorkflowOperation.TRANSFER, List.of(9L))));
        }
    }

    @Test void rejectsInactiveOrForeignTargetsBeforeResolvingScope() {
        AtomicBoolean scopeResolved = new AtomicBoolean();
        var policy = new ValidatingWorkflowOperationPolicy((identity, taskId, operation) -> {}, validator,
            (identity, taskId, operation) -> { scopeResolved.set(true); return Set.of(1001L); });
        try (var scope = TenantContext.open(actor)) {
            assertThrows(SecurityException.class, () -> policy.authorizeRequest(actor,
                new WorkflowOperationRequest(1111, WorkflowOperation.TRANSFER, List.of(99L))));
        }
        assertFalse(scopeResolved.get());
    }

    @Test void hostPermissionDenialStopsTargetLookup() {
        AtomicBoolean scopeResolved = new AtomicBoolean();
        var policy = new ValidatingWorkflowOperationPolicy(
            (identity, taskId, operation) -> { throw new SecurityException("denied"); }, validator,
            (identity, taskId, operation) -> { scopeResolved.set(true); return Set.of(1001L); });
        try (var scope = TenantContext.open(actor)) {
            assertThrows(SecurityException.class, () -> policy.authorizeRequest(actor,
                new WorkflowOperationRequest(1111, WorkflowOperation.TRANSFER, List.of(8L))));
        }
        assertFalse(scopeResolved.get());
    }

    @Test void failsClosedWhenHostCannotResolveOrganizationScope() {
        var policy = new ValidatingWorkflowOperationPolicy((identity, taskId, operation) -> {},
            validator, (identity, taskId, operation) -> Set.of());
        try (var scope = TenantContext.open(actor)) {
            assertThrows(SecurityException.class, () -> policy.authorizeRequest(actor,
                new WorkflowOperationRequest(1111, WorkflowOperation.TRANSFER, List.of(8L))));
        }
    }
}
