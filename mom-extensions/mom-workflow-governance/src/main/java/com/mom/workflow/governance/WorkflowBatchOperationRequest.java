package com.mom.workflow.governance;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;

/** Immutable request for an all-or-nothing mutation across a bounded task set. */
public record WorkflowBatchOperationRequest(
    Set<Long> taskIds,
    WorkflowOperation operation,
    Set<Long> targetUserIds
) {
    public static final int MAX_TASKS = 500;

    public WorkflowBatchOperationRequest(Collection<Long> taskIds, WorkflowOperation operation,
                                         Collection<Long> targetUserIds) {
        this(immutableIds(taskIds, "taskIds"), operation, immutableIds(targetUserIds, "targetUserIds"));
    }

    public WorkflowBatchOperationRequest {
        Objects.requireNonNull(operation, "operation");
        taskIds = Collections.unmodifiableSet(new LinkedHashSet<>(
            Objects.requireNonNull(taskIds, "taskIds")));
        targetUserIds = Collections.unmodifiableSet(new LinkedHashSet<>(
            Objects.requireNonNull(targetUserIds, "targetUserIds")));
        if (taskIds.isEmpty() || taskIds.size() > MAX_TASKS) {
            throw new IllegalArgumentException("taskIds must contain 1-" + MAX_TASKS + " unique IDs");
        }
        requirePositive(taskIds, "taskIds");
        requirePositive(targetUserIds, "targetUserIds");
        if (operation.requiresTargetUsers() && targetUserIds.isEmpty()) {
            throw new IllegalArgumentException("This operation requires at least one target user");
        }
        if (!operation.allowsTargetUsers() && !targetUserIds.isEmpty()) {
            throw new IllegalArgumentException("This operation does not accept target users");
        }
    }

    private static Set<Long> immutableIds(Collection<Long> values, String name) {
        Objects.requireNonNull(values, name);
        return new LinkedHashSet<>(values);
    }

    private static void requirePositive(Set<Long> ids, String name) {
        if (ids.stream().anyMatch(id -> id == null || id <= 0)) {
            throw new IllegalArgumentException(name + " must contain only positive IDs");
        }
    }
}
