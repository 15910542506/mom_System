package com.mom.workflow.governance;

import com.mom.platform.security.TenantContext;
import com.mom.platform.security.TenantIdentity;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.Objects;
import java.util.function.Supplier;

/**
 * Transactional start boundary for workflow creation, where no instance or task ID exists
 * yet. The host must route every start entry point through this boundary.
 */
public final class WorkflowStartMutationBoundary {
    private final TransactionTemplate transactions;
    private final WorkflowStartPolicy policy;
    private final WorkflowActionAuditWriter audit;

    public WorkflowStartMutationBoundary(TransactionTemplate transactions,
            WorkflowStartPolicy policy, WorkflowActionAuditWriter audit) {
        this.transactions = Objects.requireNonNull(transactions, "transactions");
        this.policy = Objects.requireNonNull(policy, "policy");
        this.audit = Objects.requireNonNull(audit, "audit");
    }

    public <T> T execute(WorkflowStartRequest request, String traceId, Supplier<T> mutation) {
        Objects.requireNonNull(request, "request");
        Objects.requireNonNull(mutation, "mutation");
        return transactions.execute(status -> {
            TenantIdentity actor = TenantContext.require();
            policy.authorize(actor, request);
            T result = mutation.get();
            audit.recordStart(request, "SUCCESS", traceId);
            return result;
        });
    }

    public void execute(WorkflowStartRequest request, String traceId, Runnable mutation) {
        Objects.requireNonNull(mutation, "mutation");
        execute(request, traceId, () -> {
            mutation.run();
            return null;
        });
    }
}
