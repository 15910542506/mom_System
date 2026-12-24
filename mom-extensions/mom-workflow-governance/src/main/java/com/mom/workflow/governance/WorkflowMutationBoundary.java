package com.mom.workflow.governance;

import com.mom.platform.security.TenantIdentity;
import org.springframework.transaction.support.TransactionTemplate;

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

    /** Authorization, engine mutation and success audit share one transaction. */
    public <T> T execute(long taskId, WorkflowOperation operation, String actionCode,
                         String traceId, Supplier<T> mutation) {
        if (taskId <= 0) throw new IllegalArgumentException("taskId must be positive");
        Objects.requireNonNull(operation, "operation");
        Objects.requireNonNull(mutation, "mutation");
        return transactions.execute(status -> {
            TenantIdentity actor = operation.requiresCurrentAssignee()
                ? ownership.requireTaskAssignedToCurrentUser(taskId)
                : ownership.requireTaskInCurrentTenant(taskId);
            policy.authorize(actor, taskId, operation);
            T result = mutation.get();
            audit.record(taskId, actionCode, "SUCCESS", traceId);
            return result;
        });
    }

    public void execute(long taskId, WorkflowOperation operation, String actionCode,
                        String traceId, Runnable mutation) {
        Objects.requireNonNull(mutation, "mutation");
        execute(taskId, operation, actionCode, traceId, () -> { mutation.run(); return null; });
    }
}
