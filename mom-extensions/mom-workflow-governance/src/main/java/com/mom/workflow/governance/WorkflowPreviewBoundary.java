package com.mom.workflow.governance;

import com.mom.platform.security.TenantIdentity;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Tenant-checked boundary for read-only workflow previews.
 *
 * <p>This boundary deliberately has no mutation or audit writer dependency.
 * The host resolver remains responsible for using a genuinely in-memory
 * evaluator; this class cannot make a mutating upstream resolver read-only.
 */
public final class WorkflowPreviewBoundary {
    private static final int MAX_ROOT_VARIABLES = 256;
    private static final int MAX_VALUE_DEPTH = 16;
    private static final int MAX_VALUE_NODES = 4096;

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
        if (variables != null && variables.size() > MAX_ROOT_VARIABLES) {
            throw new IllegalArgumentException("variables must contain at most "
                + MAX_ROOT_VARIABLES + " entries");
        }
        Map<String, Object> snapshot = immutableVariables(variables);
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

    private static Map<String, Object> immutableVariables(Map<String, Object> variables) {
        Map<String, Object> snapshot = new LinkedHashMap<>();
        if (variables == null) return snapshot;
        Set<Object> visiting = Collections.newSetFromMap(new IdentityHashMap<>());
        int[] nodes = {0};
        variables.forEach((key, value) -> {
            if (key == null || key.isBlank()) {
                throw new IllegalArgumentException("variable names must not be blank");
            }
            snapshot.put(key, freeze(value, 0, nodes, visiting));
        });
        return snapshot;
    }

    private static Object freeze(Object value, int depth, int[] nodes, Set<Object> visiting) {
        if (++nodes[0] > MAX_VALUE_NODES) {
            throw new IllegalArgumentException("preview variables exceed the value-node limit");
        }
        if (depth > MAX_VALUE_DEPTH) {
            throw new IllegalArgumentException("preview variables exceed the nesting limit");
        }
        if (value == null || value instanceof String || value instanceof Boolean
            || value instanceof Byte || value instanceof Short || value instanceof Integer
            || value instanceof Long || value instanceof BigInteger || value instanceof BigDecimal) {
            return value;
        }
        if (value instanceof Float number) {
            if (!Float.isFinite(number)) throw new IllegalArgumentException("preview numbers must be finite");
            return number;
        }
        if (value instanceof Double number) {
            if (!Double.isFinite(number)) throw new IllegalArgumentException("preview numbers must be finite");
            return number;
        }
        if (!visiting.add(value)) {
            throw new IllegalArgumentException("preview variables must not contain cycles");
        }
        try {
            if (value instanceof Map<?, ?> map) {
                Map<String, Object> copy = new LinkedHashMap<>();
                map.forEach((key, nested) -> {
                    if (!(key instanceof String name) || name.isBlank()) {
                        throw new IllegalArgumentException("nested variable keys must be non-blank strings");
                    }
                    copy.put(name, freeze(nested, depth + 1, nodes, visiting));
                });
                return Collections.unmodifiableMap(copy);
            }
            if (value instanceof List<?> list) {
                List<Object> copy = new ArrayList<>(list.size());
                for (Object nested : list) {
                    copy.add(freeze(nested, depth + 1, nodes, visiting));
                }
                return Collections.unmodifiableList(copy);
            }
            throw new IllegalArgumentException("preview variables must contain only JSON-compatible values");
        } finally {
            visiting.remove(value);
        }
    }
}
