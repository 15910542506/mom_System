package com.mom.workflow.governance;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;

/** Immutable, validated input for starting a workflow before an instance/task ID exists. */
public record WorkflowStartRequest(long definitionId, String businessKey, String businessId,
                                   Set<Long> initialAssigneeUserIds) {
    public WorkflowStartRequest(long definitionId, String businessKey, String businessId,
                                Collection<Long> initialAssigneeUserIds) {
        this(definitionId, requireText(businessKey, "businessKey", 128),
            requireText(businessId, "businessId", 128), validatedUsers(initialAssigneeUserIds));
    }

    public WorkflowStartRequest {
        if (definitionId <= 0) throw new IllegalArgumentException("definitionId must be positive");
        businessKey = requireText(businessKey, "businessKey", 128);
        businessId = requireText(businessId, "businessId", 128);
        initialAssigneeUserIds = validatedUsers(initialAssigneeUserIds);
    }

    private static Set<Long> validatedUsers(Collection<Long> values) {
        Objects.requireNonNull(values, "initialAssigneeUserIds");
        if (values.isEmpty() || values.size() > 500) {
            throw new IllegalArgumentException("initialAssigneeUserIds must contain 1-500 users");
        }
        LinkedHashSet<Long> result = new LinkedHashSet<>();
        for (Long id : values) {
            if (id == null || id <= 0) throw new IllegalArgumentException("assignee user IDs must be positive");
            if (!result.add(id)) throw new IllegalArgumentException("duplicate initial assignee user ID");
        }
        return Set.copyOf(result);
    }

    private static String requireText(String value, String name, int max) {
        if (value == null || value.isBlank() || value.trim().length() > max) {
            throw new IllegalArgumentException(name + " must contain 1-" + max + " characters");
        }
        return value.trim();
    }
}
