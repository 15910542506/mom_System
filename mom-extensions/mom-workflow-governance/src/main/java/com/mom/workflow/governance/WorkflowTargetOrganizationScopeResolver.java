package com.mom.workflow.governance;

import com.mom.platform.security.TenantIdentity;
import java.util.Set;

/** Host-owned resolver for persisted task organization scope; never trust request-supplied organization IDs. */
@FunctionalInterface
public interface WorkflowTargetOrganizationScopeResolver {
    Set<Long> allowedTargetOrganizationIds(TenantIdentity actor, long taskId, WorkflowOperation operation);
}
