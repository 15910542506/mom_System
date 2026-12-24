package com.mom.workflow.governance;

import com.mom.platform.security.TenantIdentity;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/** Decorates host permissions with database-backed target membership and organization-scope checks. */
public final class ValidatingWorkflowOperationPolicy implements WorkflowOperationPolicy {
    private final WorkflowActorPermissionPolicy permissions;
    private final JdbcWorkflowTargetUserValidator targets;
    private final WorkflowTargetOrganizationScopeResolver organizationScope;

    public ValidatingWorkflowOperationPolicy(WorkflowActorPermissionPolicy permissions,
            JdbcWorkflowTargetUserValidator targets, WorkflowTargetOrganizationScopeResolver organizationScope) {
        this.permissions = Objects.requireNonNull(permissions, "permissions");
        this.targets = Objects.requireNonNull(targets, "targets");
        this.organizationScope = Objects.requireNonNull(organizationScope, "organizationScope");
    }

    @Override
    public void authorize(TenantIdentity actor, long taskId, WorkflowOperation operation) {
        permissions.authorize(actor, taskId, operation);
    }

    @Override
    public void authorizeRequest(TenantIdentity actor, WorkflowOperationRequest request) {
        Objects.requireNonNull(actor, "actor");
        Objects.requireNonNull(request, "request");
        permissions.authorize(actor, request.taskId(), request.operation());
        if (request.targetUserIds().isEmpty()) return;
        Map<Long, Set<Long>> targetOrganizations = targets.requireActiveMembers(request.targetUserIds());
        Set<Long> allowedOrganizations = organizationScope.allowedTargetOrganizationIds(
            actor, request.taskId(), request.operation());
        if (allowedOrganizations == null || allowedOrganizations.isEmpty()
                || allowedOrganizations.stream().anyMatch(id -> id == null || id <= 0)) {
            throw new SecurityException("Workflow target organization scope is unavailable");
        }
        for (Long targetUserId : request.targetUserIds()) {
            Set<Long> userOrganizations = targetOrganizations.get(targetUserId);
            if (userOrganizations == null || userOrganizations.stream().noneMatch(allowedOrganizations::contains)) {
                throw new SecurityException("Workflow target is outside the permitted organization scope");
            }
        }
    }
}
