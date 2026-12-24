package com.mom.workflow.governance;

import com.mom.platform.security.TenantIdentity;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.Objects;
import java.util.function.Supplier;

/** Transactional boundary for instance-scoped operations; task IDs are never used as substitutes. */
public final class WorkflowInstanceMutationBoundary {
    private final TransactionTemplate transactions;
    private final WorkflowOwnershipGuard ownership;
    private final WorkflowInstanceOperationPolicy policy;
    private final WorkflowActionAuditWriter audit;

    public WorkflowInstanceMutationBoundary(TransactionTemplate transactions,
            WorkflowOwnershipGuard ownership, WorkflowInstanceOperationPolicy policy,
            WorkflowActionAuditWriter audit) {
        this.transactions = Objects.requireNonNull(transactions, "transactions");
        this.ownership = Objects.requireNonNull(ownership, "ownership");
        this.policy = Objects.requireNonNull(policy, "policy");
        this.audit = Objects.requireNonNull(audit, "audit");
    }

    public <T> T execute(long instanceId, WorkflowOperation operation, String actionCode,
                         String traceId, Supplier<T> mutation) {
        Objects.requireNonNull(operation, "operation");
        Objects.requireNonNull(mutation, "mutation");
        if (operation != WorkflowOperation.DELETE_INSTANCE) {
            throw new IllegalArgumentException("Operation is not an instance-level mutation");
        }
        return transactions.execute(status -> {
            TenantIdentity actor = ownership.requireInstanceInCurrentTenant(instanceId);
            policy.authorize(actor, instanceId, operation);
            T result = mutation.get();
            audit.recordInstance(instanceId, actionCode, "SUCCESS", traceId);
            return result;
        });
    }

    public void execute(long instanceId, WorkflowOperation operation, String actionCode,
                        String traceId, Runnable mutation) {
        Objects.requireNonNull(mutation, "mutation");
        execute(instanceId, operation, actionCode, traceId, () -> {
            mutation.run();
            return null;
        });
    }
}
