package com.mom.workflow.governance;

import com.mom.platform.security.TenantIdentity;

/** Host-owned policy for operation permissions, organization scope and target membership. */
@FunctionalInterface
public interface WorkflowOperationPolicy {
    void authorize(TenantIdentity actor, long taskId, WorkflowOperation operation);

    /**
     * Target-bearing operations must be explicitly supported by the host. The default
     * preserves simple policies for targetless operations but fails closed for targets.
     */
    default void authorizeRequest(TenantIdentity actor, WorkflowOperationRequest request) {
        if (!request.targetUserIds().isEmpty()) {
            throw new UnsupportedOperationException(
                "Host policy must validate target users for this workflow operation");
        }
        authorize(actor, request.taskId(), request.operation());
    }
}
