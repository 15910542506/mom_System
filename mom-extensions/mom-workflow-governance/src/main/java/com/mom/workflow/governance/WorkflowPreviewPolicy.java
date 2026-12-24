package com.mom.workflow.governance;

import com.mom.platform.security.TenantIdentity;

/** Host-owned authorization for previewing a task's possible next nodes. */
@FunctionalInterface
public interface WorkflowPreviewPolicy {
    void authorize(TenantIdentity actor, long taskId);
}
