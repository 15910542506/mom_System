package com.mom.workflow.governance;

import com.mom.platform.security.TenantIdentity;

/** Host-owned actor permission check; target membership and organization scope are enforced separately. */
@FunctionalInterface
public interface WorkflowActorPermissionPolicy {
    void authorize(TenantIdentity actor, long taskId, WorkflowOperation operation);
}
