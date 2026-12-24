package com.mom.workflow.governance;

import com.mom.platform.security.TenantContext;
import com.mom.platform.security.TenantIdentity;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.Objects;
import java.util.UUID;

/**
 * Minimal append-only workflow action audit writer.
 * Call inside the same transaction as the workflow state change.
 */
public final class WorkflowActionAuditWriter {
    private final JdbcTemplate jdbc;

    public WorkflowActionAuditWriter(JdbcTemplate jdbc) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc");
    }

    public void record(long taskId, String actionCode, String outcome, String traceId) {
        TenantIdentity identity = TenantContext.require();
        if (taskId <= 0) throw new IllegalArgumentException("taskId must be positive");
        String action = requireText(actionCode, "actionCode", 64);
        String result = requireText(outcome, "outcome", 24);
        String trace = traceId == null || traceId.isBlank()
            ? UUID.randomUUID().toString()
            : requireText(traceId, "traceId", 64);
        jdbc.update("""
            INSERT INTO mom_wf_action_log
                (tenant_id, task_id, actor_user_id, action_code, outcome, trace_id, created_at)
            VALUES (?, ?, ?, ?, ?, ?, CURRENT_TIMESTAMP)
            """,
            identity.tenantId(), taskId, identity.userId(), action, result, trace);
    }

    /** Record an instance-scoped action without inventing a task ID. Requires V005 schema. */
    public void recordInstance(long instanceId, String actionCode, String outcome, String traceId) {
        TenantIdentity identity = TenantContext.require();
        if (instanceId <= 0) throw new IllegalArgumentException("instanceId must be positive");
        String action = requireText(actionCode, "actionCode", 64);
        String result = requireText(outcome, "outcome", 24);
        String trace = traceId == null || traceId.isBlank()
            ? UUID.randomUUID().toString()
            : requireText(traceId, "traceId", 64);
        jdbc.update("""
            INSERT INTO mom_wf_action_log
                (tenant_id, task_id, instance_id, actor_user_id, action_code, outcome, trace_id, created_at)
            VALUES (?, NULL, ?, ?, ?, ?, ?, CURRENT_TIMESTAMP)
            """,
            identity.tenantId(), instanceId, identity.userId(), action, result, trace);
    }

    /** Record a start request before an engine instance/task identifier is available. */
    public void recordStart(WorkflowStartRequest request, String outcome, String traceId) {
        TenantIdentity identity = TenantContext.require();
        Objects.requireNonNull(request, "request");
        String result = requireText(outcome, "outcome", 24);
        String trace = traceId == null || traceId.isBlank()
            ? UUID.randomUUID().toString()
            : requireText(traceId, "traceId", 64);
        jdbc.update("""
            INSERT INTO mom_wf_start_action_log
                (tenant_id, actor_user_id, definition_id, business_key, business_id,
                 initial_assignee_count, outcome, trace_id, created_at)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, CURRENT_TIMESTAMP)
            """,
            identity.tenantId(), identity.userId(), request.definitionId(), request.businessKey(),
            request.businessId(), request.initialAssigneeUserIds().size(), result, trace);
    }

    private static String requireText(String value, String name, int maxLength) {
        if (value == null || value.isBlank() || value.length() > maxLength) {
            throw new IllegalArgumentException(name + " must contain 1-" + maxLength + " characters");
        }
        return value.trim();
    }
}
