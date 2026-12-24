package com.mom.workflow.governance;

import com.mom.platform.security.TenantContext;
import com.mom.platform.security.TenantIdentity;
import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.ArrayList;
import java.util.LinkedHashMap;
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
        jdbc.execute("CREATE TABLE flow_user (id BIGINT PRIMARY KEY, task_id BIGINT, type INT, processed_by BIGINT)");
        jdbc.execute("CREATE TABLE flow_his_task (id BIGINT PRIMARY KEY, tenant_id VARCHAR(40), processed_by BIGINT)");
        jdbc.update("INSERT INTO flow_definition VALUES (11, '101', '0')");
        jdbc.update("INSERT INTO flow_instance VALUES (111, 11, '101', '0')");
        jdbc.update("INSERT INTO flow_task VALUES (1111, 111, 11, '101', '0')");
        jdbc.update("INSERT INTO flow_user VALUES (1, 1111, 1, 7)");
        jdbc.update("INSERT INTO flow_his_task VALUES (2, '101', 7)");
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
            assertEquals("approve", result.get(0).nodeCode());
            assertThrows(UnsupportedOperationException.class, () -> result.add(
                new WorkflowPreviewNode("x", "X", null)));
        }
    }

    @Test
    void resolverReceivesDeepImmutableSnapshotDetachedFromCallerValues() {
        Map<String, Object> nested = new LinkedHashMap<>();
        List<Object> entries = new ArrayList<>(List.of("before"));
        nested.put("entries", entries);
        Map<String, Object> input = new LinkedHashMap<>();
        input.put("payload", nested);
        WorkflowPreviewBoundary boundary = new WorkflowPreviewBoundary(
            ownership, (actor, taskId) -> {}, (taskId, variables) -> {
                Map<?, ?> payload = (Map<?, ?>) variables.get("payload");
                List<?> frozenEntries = (List<?>) payload.get("entries");
                assertEquals("before", frozenEntries.get(0));
                assertThrows(UnsupportedOperationException.class, () -> ((List) frozenEntries).add("x"));
                assertThrows(UnsupportedOperationException.class, () -> ((Map) payload).put("x", "y"));
                return List.of();
            });
        try (var scope = TenantContext.open(new TenantIdentity(101, 7, 0))) {
            boundary.preview(1111, input);
        }
        entries.set(0, "after");
        assertEquals("after", entries.get(0));
    }

    @Test
    void rejectsCyclesAndNonJsonObjectsBeforeDatabaseAccess() {
        WorkflowPreviewBoundary boundary = new WorkflowPreviewBoundary(
            ownership, (actor, taskId) -> {}, (taskId, variables) -> List.of());
        Map<String, Object> cyclic = new LinkedHashMap<>();
        cyclic.put("self", cyclic);
        try (var scope = TenantContext.open(new TenantIdentity(101, 7, 0))) {
            assertThrows(IllegalArgumentException.class, () -> boundary.preview(1111, cyclic));
            assertThrows(IllegalArgumentException.class,
                () -> boundary.preview(1111, Map.of("unsupported", new Object())));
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

    @Test
    void previewBoundaryDoesNotChangeWorkflowRowsOnSuccessOrResolverFailure() {
        WorkflowPreviewBoundary successful = new WorkflowPreviewBoundary(
            ownership, (actor, taskId) -> {},
            (taskId, variables) -> List.of(new WorkflowPreviewNode("approve", "审批", "7")));
        Map<String, List<Map<String, Object>>> before = workflowRowSnapshot();
        try (var scope = TenantContext.open(new TenantIdentity(101, 7, 0))) {
            assertEquals(1, successful.preview(1111, Map.of()).size());
        }
        assertEquals(before, workflowRowSnapshot(), "successful preview must not change workflow row contents");

        WorkflowPreviewBoundary failing = new WorkflowPreviewBoundary(
            ownership, (actor, taskId) -> {},
            (taskId, variables) -> { throw new IllegalStateException("resolver failure"); });
        try (var scope = TenantContext.open(new TenantIdentity(101, 7, 0))) {
            assertThrows(IllegalStateException.class, () -> failing.preview(1111, Map.of()));
        }
        assertEquals(before, workflowRowSnapshot(), "failed preview must not change workflow row contents");
    }

    private Map<String, List<Map<String, Object>>> workflowRowSnapshot() {
        // Compare complete rows, not only counts: an UPDATE can preserve row counts.
        return Map.of(
            "flow_task", jdbc.queryForList("SELECT * FROM flow_task ORDER BY id"),
            "flow_user", jdbc.queryForList("SELECT * FROM flow_user ORDER BY id"),
            "flow_his_task", jdbc.queryForList("SELECT * FROM flow_his_task ORDER BY id"),
            "flow_instance", jdbc.queryForList("SELECT * FROM flow_instance ORDER BY id")
        );
    }
}
