package com.mom.workflow.governance;

import com.mom.platform.security.TenantContext;
import com.mom.platform.security.TenantIdentity;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Service-layer ownership checks for Warm-Flow resources.
 *
 * <p>These checks intentionally repeat tenant predicates across task, instance,
 * definition and assignee rows. They protect ID-based service operations even
 * when a caller reaches an engine service outside the normal tenant-filtered list query.
 */
public final class WorkflowOwnershipGuard {
    private static final String TASK_OWNERSHIP_SQL = """
        SELECT COUNT(*)
          FROM flow_task t
          JOIN flow_instance i ON i.id = t.instance_id
          JOIN flow_definition d ON d.id = t.definition_id
         WHERE t.id = ?
           AND t.tenant_id = ? AND i.tenant_id = ? AND d.tenant_id = ?
           AND t.del_flag = '0' AND i.del_flag = '0' AND d.del_flag = '0'
        """;

    private static final String ASSIGNEE_SQL = """
        SELECT COUNT(*)
          FROM flow_task t
          JOIN flow_instance i ON i.id = t.instance_id
          JOIN flow_definition d ON d.id = t.definition_id
          JOIN flow_user u ON u.associated = t.id
         WHERE t.id = ?
           AND t.tenant_id = ? AND i.tenant_id = ? AND d.tenant_id = ? AND u.tenant_id = ?
           AND t.del_flag = '0' AND i.del_flag = '0' AND d.del_flag = '0' AND u.del_flag = '0'
           AND u.type IN ('1', '2', '3') AND u.processed_by = ?
        """;

    private static final String INSTANCE_SQL = """
        SELECT COUNT(*)
          FROM flow_instance i
          JOIN flow_definition d ON d.id = i.definition_id
         WHERE i.id = ? AND i.tenant_id = ? AND d.tenant_id = ?
           AND i.del_flag = '0' AND d.del_flag = '0'
        """;

    private static final String DEFINITION_SQL = """
        SELECT COUNT(*) FROM flow_definition
         WHERE id = ? AND tenant_id = ? AND del_flag = '0'
        """;

    private static final String HISTORY_SQL = """
        SELECT COUNT(*)
          FROM flow_his_task h
          JOIN flow_instance i ON i.id = h.instance_id
          JOIN flow_definition d ON d.id = h.definition_id
         WHERE h.id = ? AND h.tenant_id = ? AND i.tenant_id = ? AND d.tenant_id = ?
           AND h.del_flag = '0' AND i.del_flag = '0' AND d.del_flag = '0'
        """;

    private static final String COPY_RECIPIENT_SQL = """
        SELECT COUNT(*)
          FROM flow_his_task h
          JOIN flow_instance i ON i.id = h.instance_id
          JOIN flow_definition d ON d.id = h.definition_id
          JOIN flow_user u ON u.associated = h.id
         WHERE h.id = ?
           AND h.tenant_id = ? AND i.tenant_id = ? AND d.tenant_id = ? AND u.tenant_id = ?
           AND h.del_flag = '0' AND i.del_flag = '0' AND d.del_flag = '0' AND u.del_flag = '0'
           AND u.type = '4' AND u.processed_by = ?
        """;

    private final JdbcTemplate jdbc;

    public WorkflowOwnershipGuard(JdbcTemplate jdbc) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc");
    }

    public TenantIdentity requireTaskInCurrentTenant(long taskId) {
        TenantIdentity identity = TenantContext.require();
        requirePositiveId(taskId, "taskId");
        String tenant = Long.toString(identity.tenantId());
        requireOne(TASK_OWNERSHIP_SQL, "Workflow task not found in current tenant",
            taskId, tenant, tenant, tenant);
        return identity;
    }

    public TenantIdentity requireTaskAssignedToCurrentUser(long taskId) {
        TenantIdentity identity = requireTaskInCurrentTenant(taskId);
        String tenant = Long.toString(identity.tenantId());
        requireOne(ASSIGNEE_SQL, "Workflow task is not assigned to current user",
            taskId, tenant, tenant, tenant, tenant, Long.toString(identity.userId()));
        return identity;
    }

    /**
     * Authorize an entire task batch before the caller performs any mutation.
     * Duplicate IDs are collapsed; empty, null, and non-positive IDs are rejected.
     * A mixed-tenant or partially missing batch is denied as one unit.
     */
    public TenantIdentity requireTasksInCurrentTenant(Collection<Long> taskIds) {
        TenantIdentity identity = TenantContext.require();
        Set<Long> ids = validatedIds(taskIds, "taskIds");
        String placeholders = ids.stream().map(id -> "?").collect(Collectors.joining(", "));
        String sql = """
            SELECT COUNT(DISTINCT t.id)
              FROM flow_task t
              JOIN flow_instance i ON i.id = t.instance_id
              JOIN flow_definition d ON d.id = t.definition_id
             WHERE t.id IN (%s)
               AND t.tenant_id = ? AND i.tenant_id = ? AND d.tenant_id = ?
               AND t.del_flag = '0' AND i.del_flag = '0' AND d.del_flag = '0'
            """.formatted(placeholders);
        Object[] args = new Object[ids.size() + 3];
        int index = 0;
        for (Long id : ids) args[index++] = id;
        String tenant = Long.toString(identity.tenantId());
        args[index++] = tenant;
        args[index++] = tenant;
        args[index] = tenant;
        requireBatchCount(sql, args, ids.size(), "Workflow task batch is not wholly owned by current tenant");
        return identity;
    }

    /**
     * Authorize every task in a batch for the current actor before any mutation.
     * Combine this with the endpoint's operation policy; assignment alone does
     * not grant tenant-admin privileges.
     */
    public TenantIdentity requireTasksAssignedToCurrentUser(Collection<Long> taskIds) {
        TenantIdentity identity = TenantContext.require();
        Set<Long> ids = validatedIds(taskIds, "taskIds");
        String placeholders = ids.stream().map(id -> "?").collect(Collectors.joining(", "));
        String sql = """
            SELECT COUNT(DISTINCT t.id)
              FROM flow_task t
              JOIN flow_instance i ON i.id = t.instance_id
              JOIN flow_definition d ON d.id = t.definition_id
              JOIN flow_user u ON u.associated = t.id
             WHERE t.id IN (%s)
               AND t.tenant_id = ? AND i.tenant_id = ? AND d.tenant_id = ? AND u.tenant_id = ?
               AND t.del_flag = '0' AND i.del_flag = '0' AND d.del_flag = '0' AND u.del_flag = '0'
               AND u.type IN ('1', '2', '3') AND u.processed_by = ?
            """.formatted(placeholders);
        Object[] args = new Object[ids.size() + 5];
        int index = 0;
        for (Long id : ids) args[index++] = id;
        String tenant = Long.toString(identity.tenantId());
        args[index++] = tenant;
        args[index++] = tenant;
        args[index++] = tenant;
        args[index++] = tenant;
        args[index] = Long.toString(identity.userId());
        requireBatchCount(sql, args, ids.size(), "Workflow task batch is not wholly assigned to current user");
        return identity;
    }

    private static Set<Long> validatedIds(Collection<Long> values, String name) {
        if (values == null || values.isEmpty()) {
            throw new IllegalArgumentException(name + " must not be empty");
        }
        Set<Long> ids = new LinkedHashSet<>();
        for (Long id : values) {
            if (id == null || id <= 0) {
                throw new IllegalArgumentException(name + " must contain only positive IDs");
            }
            ids.add(id);
        }
        return ids;
    }

    private void requireBatchCount(String sql, Object[] args, int expected, String message) {
        Integer count = jdbc.queryForObject(sql, Integer.class, args);
        if (count == null || count != expected) {
            throw new SecurityException(message);
        }
    }

    public TenantIdentity requireInstanceInCurrentTenant(long instanceId) {
        TenantIdentity identity = TenantContext.require();
        requirePositiveId(instanceId, "instanceId");
        String tenant = Long.toString(identity.tenantId());
        requireOne(INSTANCE_SQL, "Workflow instance not found in current tenant",
            instanceId, tenant, tenant);
        return identity;
    }

    public TenantIdentity requireDefinitionInCurrentTenant(long definitionId) {
        TenantIdentity identity = TenantContext.require();
        requirePositiveId(definitionId, "definitionId");
        requireOne(DEFINITION_SQL, "Workflow definition not found in current tenant",
            definitionId, Long.toString(identity.tenantId()));
        return identity;
    }

    public TenantIdentity requireHistoryTaskInCurrentTenant(long historyTaskId) {
        TenantIdentity identity = TenantContext.require();
        requirePositiveId(historyTaskId, "historyTaskId");
        String tenant = Long.toString(identity.tenantId());
        requireOne(HISTORY_SQL, "Workflow history task not found in current tenant",
            historyTaskId, tenant, tenant, tenant);
        return identity;
    }

    public TenantIdentity requireCopyRecipient(long historyTaskId) {
        TenantIdentity identity = requireHistoryTaskInCurrentTenant(historyTaskId);
        String tenant = Long.toString(identity.tenantId());
        requireOne(COPY_RECIPIENT_SQL, "Workflow copy is not assigned to current user",
            historyTaskId, tenant, tenant, tenant, tenant, Long.toString(identity.userId()));
        return identity;
    }

    private void requireOne(String sql, String message, Object... args) {
        Integer count = jdbc.queryForObject(sql, Integer.class, args);
        if (count == null || count != 1) {
            // Do not disclose whether a foreign-tenant resource exists.
            throw new SecurityException(message);
        }
    }

    private static void requirePositiveId(long id, String name) {
        if (id <= 0) throw new IllegalArgumentException(name + " must be positive");
    }
}
