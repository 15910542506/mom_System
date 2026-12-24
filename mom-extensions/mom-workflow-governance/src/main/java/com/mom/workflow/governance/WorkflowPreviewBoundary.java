package com.mom.workflow.governance;

import com.mom.platform.security.TenantIdentity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Tenant-checked boundary for read-only workflow previews.
 *
 * <p>This boundary deliberately has no mutation or audit writer dependency.
 * The host resolver remains responsible for using a genuinely in-memory
 * evaluator; this class cannot make a mutating upstream resolver read-only.
 */
public final class WorkflowPreviewBoundary {
    private final WorkflowOwnershipGuard ownership;
    private final WorkflowPreviewPolicy policy;
    private final WorkflowPreviewResolver resolver;

    public WorkflowPreviewBoundary(WorkflowOwnershipGuard ownership,
                                   WorkflowPreviewPolicy policy,
                                   WorkflowPreviewResolver resolver) {
        this.ownership = Objects.requireNonNull(ownership, "ownership");
        this.policy = Objects.requireNonNull(policy, "policy");
        this.resolver = Objects.requireNonNull(resolver, "resolver");
    }

    public List<WorkflowPreviewNode> preview(long taskId, Map<String, Object> variables) {
        if (taskId <= 0) throw new IllegalArgumentException("taskId must be positive");
        if (variables != null && variables.size() > 256) {
            throw new IllegalArgumentException("variables must contain at most 256 entries");
        }
        Map<String, Object> snapshot = new LinkedHashMap<>();
        if (variables != null) {
            variables.forEach((key, value) -> {
                if (key == null || key.isBlank()) {
                    throw new IllegalArgumentException("variable names must not be blank");
                }
                snapshot.put(key, value);
            });
        }
        TenantIdentity actor = ownership.requireTaskInCurrentTenant(taskId);
        policy.authorize(actor, taskId);
        List<WorkflowPreviewNode> result = resolver.resolve(
            taskId, Collections.unmodifiableMap(snapshot));
        if (result == null || result.isEmpty()) return List.of();
        if (result.stream().anyMatch(Objects::isNull)) {
            throw new IllegalStateException("preview resolver returned a null node");
        }
        return List.copyOf(new ArrayList<>(result));
    }
}
