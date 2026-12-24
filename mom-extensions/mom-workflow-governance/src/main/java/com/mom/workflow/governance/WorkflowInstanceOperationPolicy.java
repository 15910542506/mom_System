package com.mom.workflow.governance;

import com.mom.platform.security.TenantIdentity;

/** Host-owned authorization for workflow instance-level mutations. */
@FunctionalInterface
public interface WorkflowInstanceOperationPolicy {
    void authorize(TenantIdentity actor, long instanceId, WorkflowOperation operation);
}
