package com.mom.workflow.governance;

import com.mom.platform.security.TenantIdentity;

/**
 * Host-owned authorization for workflow creation. Implementations must verify that the
 * definition is available to the tenant, the business record belongs to the tenant and
 * actor, and every initial assignee is an active authorized tenant member in scope.
 */
@FunctionalInterface
public interface WorkflowStartPolicy {
    void authorize(TenantIdentity actor, WorkflowStartRequest request);
}
