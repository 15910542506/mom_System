package com.mom.workflow.governance;

import com.mom.platform.security.TenantContext;
import com.mom.platform.security.TenantIdentity;
import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.*;

class WorkflowPreviewBoundaryTest {
    private JdbcTemplate jdbc;
    private WorkflowOwnershipGuard ownership;

    @BeforeEach
    void setUp() {
        JdbcDataSource source = new JdbcDataSource();
        source.setURL("jdbc:h2:mem:preview_" + System.nanoTime() + ";MODE=MySQL;DB_CLOSE_DELAY=-1");
        jdbc = new JdbcTemplate(source);
        jdbc.execute("CREATE TABLE flow_definition (id BIGINT PRIMARY KEY, tenant_id VARCHAR(40), del_flag CHAR(1))");
        jdbc.execute("CREATE TABLE flow_instance (id BIGINT PRIMARY KEY, definition_id BIGINT, tenant_id VARCHAR(40), del_flag CHAR(1))");
        jdbc.execute("CREATE TABLE flow_task (id BIGINT PRIMARY KEY, instance_id BIGINT, definition_id BIGINT, tenant_id VARCHAR(40), del_flag CHAR(1))");
        jdbc.update("INSERT INTO flow_definition VALUES (11, '101', '0')");
        jdbc.update("INSERT INTO flow_instance VALUES (111, 11, '101', '0')");
        jdbc.update("INSERT INTO flow_task VALUES (1111, 111, 11, '101', '0')");
        ownership = new WorkflowOwnershipGuard(jdbc);
    }

    @Test
    void authorizesTenantBeforeCallingReadOnlyResolverAndReturnsImmutableResult() {
        WorkflowPreviewBoundary boundary = new WorkflowPreviewBoundary(
            ownership,
            (actor, taskId) -> assertEquals(7, actor.userId()),
            (taskId, variables) -> {
                assertEquals(1111, taskId);
                assertEquals("urgent", variables.get("priority"));
                assertThrows(UnsupportedOperationException.class,
                    () -> variables.put("changed", true));
                return List.of(new WorkflowPreviewNode("approve", "审批", "7,8"));
            });
        try (var scope = TenantContext.open(new TenantIdentity(101, 7, 0))) {
            List<WorkflowPreviewNode> result = boundary.preview(1111, Map.of("priority", "urgent"));
            assertEquals("approve", result.getFirst().nodeCode());
            assertThrows(UnsupportedOperationException.class, () -> result.add(
                new WorkflowPreviewNode("x", "X", null)));
        }
    }

    @Test
    void deniedPreviewNeverInvokesResolver() {
        AtomicBoolean invoked = new AtomicBoolean();
        WorkflowPreviewBoundary boundary = new WorkflowPreviewBoundary(
            ownership, (actor, taskId) -> { throw new SecurityException("denied"); },
            (taskId, variables) -> { invoked.set(true); return List.of(); });
        try (var scope = TenantContext.open(new TenantIdentity(101, 7, 0))) {
            assertThrows(SecurityException.class, () -> boundary.preview(1111, Map.of()));
        }
        assertFalse(invoked.get());
    }

    @Test
    void rejectsForeignTenantTaskBeforeResolver() {
        AtomicBoolean invoked = new AtomicBoolean();
        WorkflowPreviewBoundary boundary = new WorkflowPreviewBoundary(
            ownership, (actor, taskId) -> {}, (taskId, variables) -> {
                invoked.set(true);
                return List.of();
            });
        try (var scope = TenantContext.open(new TenantIdentity(202, 7, 0))) {
            assertThrows(SecurityException.class, () -> boundary.preview(1111, Map.of()));
        }
        assertFalse(invoked.get());
    }

    @Test
    void rejectsInvalidInputBeforeDatabaseAccess() {
        WorkflowPreviewBoundary boundary = new WorkflowPreviewBoundary(
            ownership, (actor, taskId) -> {}, (taskId, variables) -> List.of());
        try (var scope = TenantContext.open(new TenantIdentity(101, 7, 0))) {
            assertThrows(IllegalArgumentException.class, () -> boundary.preview(0, Map.of()));
            assertThrows(IllegalArgumentException.class,
                () -> boundary.preview(1111, Map.of("", "bad")));
        }
    }
}
