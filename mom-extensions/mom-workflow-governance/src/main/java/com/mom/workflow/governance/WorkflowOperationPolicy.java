package com.mom.workflow.governance;

import com.mom.platform.security.TenantIdentity;

/** Host-owned policy for operation-specific permissions, organization scope and target membership. */
@FunctionalInterface
public interface WorkflowOperationPolicy {
    void authorize(TenantIdentity actor, long taskId, WorkflowOperation operation);
}
