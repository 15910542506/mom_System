package com.mom.workflow.governance;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;

/** Immutable, validated description of one task mutation and its target users. */
public record WorkflowOperationRequest(
    long taskId,
    WorkflowOperation operation,
    Set<Long> targetUserIds
) {
    public WorkflowOperationRequest(long taskId, WorkflowOperation operation,
                                    Collection<Long> targetUserIds) {
        this(taskId, operation, immutableTargets(targetUserIds));
    }

    public WorkflowOperationRequest {
        if (taskId <= 0) throw new IllegalArgumentException("taskId must be positive");
        Objects.requireNonNull(operation, "operation");
        targetUserIds = Collections.unmodifiableSet(new LinkedHashSet<>(
            Objects.requireNonNull(targetUserIds, "targetUserIds")));
        if (targetUserIds.stream().anyMatch(id -> id == null || id <= 0)) {
            throw new IllegalArgumentException("target user IDs must be positive");
        }
        if (operation.requiresTargetUsers() && targetUserIds.isEmpty()) {
            throw new IllegalArgumentException("This operation requires at least one target user");
        }
        if (!operation.allowsTargetUsers() && !targetUserIds.isEmpty()) {
            throw new IllegalArgumentException("This operation does not accept target users");
        }
    }

    private static Set<Long> immutableTargets(Collection<Long> targets) {
        Objects.requireNonNull(targets, "targetUserIds");
        return new LinkedHashSet<>(targets);
    }
}
