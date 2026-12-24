package com.mom.workflow.governance;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;

/** Strict mapping for the pinned RuoYi-Vue-Plus TaskOperationEnum wire codes. */
public final class WarmFlowTaskOperationMapper {
    private WarmFlowTaskOperationMapper() { }

    public static WorkflowOperation requireOperation(String code) {
        if (code == null) throw new IllegalArgumentException("Task operation code is required");
        return switch (code) {
            case "delegateTask" -> WorkflowOperation.DELEGATE;
            case "transferTask" -> WorkflowOperation.TRANSFER;
            case "addSignature" -> WorkflowOperation.ADD_SIGNER;
            case "reductionSignature" -> WorkflowOperation.REMOVE_SIGNER;
            default -> throw new IllegalArgumentException("Unsupported Warm-Flow task operation code");
        };
    }

    /** Converts upstream string IDs without silently dropping malformed or duplicate entries. */
    public static Set<Long> requireTargetUserIds(Collection<String> rawIds) {
        Objects.requireNonNull(rawIds, "rawIds");
        if (rawIds.isEmpty()) throw new IllegalArgumentException("At least one target user is required");
        Set<Long> ids = new LinkedHashSet<>();
        for (String raw : rawIds) {
            if (raw == null || raw.isBlank()) throw new IllegalArgumentException("Target user ID is blank");
            final long id;
            try { id = Long.parseLong(raw); }
            catch (NumberFormatException ex) { throw new IllegalArgumentException("Target user ID is invalid", ex); }
            if (id <= 0) throw new IllegalArgumentException("Target user ID must be positive");
            ids.add(id);
        }
        if (ids.isEmpty()) throw new IllegalArgumentException("At least one target user is required");
        return Set.copyOf(ids);
    }

    public static long requireTargetUserId(String rawId) {
        return requireTargetUserIds(java.util.List.of(rawId)).iterator().next();
    }
}
