package com.mom.workflow.governance;

import com.mom.platform.security.TenantIdentity;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.Collection;
import java.util.Objects;
import java.util.function.Supplier;

/** Transactional enforcement boundary to invoke before every Warm-Flow mutation or LiteFlow dispatch. */
public final class WorkflowMutationBoundary {
    private final TransactionTemplate transactions;
    private final WorkflowOwnershipGuard ownership;
    private final WorkflowOperationPolicy policy;
    private final WorkflowActionAuditWriter audit;

    public WorkflowMutationBoundary(TransactionTemplate transactions, WorkflowOwnershipGuard ownership,
                                    WorkflowOperationPolicy policy, WorkflowActionAuditWriter audit) {
        this.transactions = Objects.requireNonNull(transactions, "transactions");
        this.ownership = Objects.requireNonNull(ownership, "ownership");
        this.policy = Objects.requireNonNull(policy, "policy");
        this.audit = Objects.requireNonNull(audit, "audit");
    }

    /** Compatibility entry point for targetless operations. */
    public <T> T execute(long taskId, WorkflowOperation operation, String actionCode,
                         String traceId, Supplier<T> mutation) {
        return execute(new WorkflowOperationRequest(taskId, operation, java.util.Set.of()),
            actionCode, traceId, mutation);
    }

    /** Target-bearing operations pass every proposed recipient to the host policy before mutation. */
    public <T> T execute(long taskId, WorkflowOperation operation, Collection<Long> targetUserIds,
                         String actionCode, String traceId, Supplier<T> mutation) {
        return execute(new WorkflowOperationRequest(taskId, operation, targetUserIds),
            actionCode, traceId, mutation);
    }

    public <T> T execute(WorkflowOperationRequest request, String actionCode,
                         String traceId, Supplier<T> mutation) {
        Objects.requireNonNull(request, "request");
        Objects.requireNonNull(mutation, "mutation");
        return transactions.execute(status -> {
            TenantIdentity actor = request.operation().requiresCurrentAssignee()
                ? ownership.requireTaskAssignedToCurrentUser(request.taskId())
                : ownership.requireTaskInCurrentTenant(request.taskId());
            policy.authorizeRequest(actor, request);
            T result = mutation.get();
            audit.record(request.taskId(), actionCode, "SUCCESS", traceId);
            return result;
        });
    }

    /**
     * Validates the complete task set and every task's operation policy before
     * running one batch mutation. All task changes and per-task audit rows share
     * one transaction; any failure rolls the whole batch back.
     */
    public <T> T executeBatch(WorkflowBatchOperationRequest request, String actionCode,
                              String traceId, Supplier<T> mutation) {
        Objects.requireNonNull(request, "request");
        Objects.requireNonNull(mutation, "mutation");
        if (traceId == null || traceId.isBlank() || traceId.length() > 59) {
            throw new IllegalArgumentException("Batch traceId must contain 1-59 characters");
        }
        return transactions.execute(status -> {
            TenantIdentity actor = request.operation().requiresCurrentAssignee()
                ? ownership.requireTasksAssignedToCurrentUser(request.taskIds())
                : ownership.requireTasksInCurrentTenant(request.taskIds());

            for (Long taskId : request.taskIds()) {
                WorkflowOperationRequest item = new WorkflowOperationRequest(
                    taskId, request.operation(), request.targetUserIds());
                policy.authorizeRequest(actor, item);
            }

            T result = mutation.get();
            int index = 0;
            for (Long taskId : request.taskIds()) {
                audit.record(taskId, actionCode, "SUCCESS", traceId + ":" + index++);
            }
            return result;
        });
    }

    public void execute(long taskId, WorkflowOperation operation, String actionCode,
                        String traceId, Runnable mutation) {
        Objects.requireNonNull(mutation, "mutation");
        execute(taskId, operation, actionCode, traceId, () -> { mutation.run(); return null; });
    }

    public void execute(long taskId, WorkflowOperation operation, Collection<Long> targetUserIds,
                        String actionCode, String traceId, Runnable mutation) {
        Objects.requireNonNull(mutation, "mutation");
        execute(taskId, operation, targetUserIds, actionCode, traceId,
            () -> { mutation.run(); return null; });
    }

    public void executeBatch(WorkflowBatchOperationRequest request, String actionCode,
                             String traceId, Runnable mutation) {
        Objects.requireNonNull(mutation, "mutation");
        executeBatch(request, actionCode, traceId, () -> { mutation.run(); return null; });
    }
}
