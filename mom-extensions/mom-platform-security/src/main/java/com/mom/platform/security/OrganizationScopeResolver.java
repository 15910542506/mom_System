package com.mom.platform.security;

import java.util.*;

/**
 * Fail-closed resolver for tenant-local organization grants.
 * Input nodes and grants must come from trusted server-side repositories.
 */
public final class OrganizationScopeResolver {
    private OrganizationScopeResolver() {}

    public static Set<Long> resolve(
            TenantIdentity identity,
            Collection<OrganizationNode> allNodes,
            Collection<OrganizationGrant> allGrants) {
        Objects.requireNonNull(identity, "identity");
        Objects.requireNonNull(allNodes, "allNodes");
        Objects.requireNonNull(allGrants, "allGrants");

        Map<Long, OrganizationNode> nodes = new HashMap<>();
        for (OrganizationNode node : allNodes) {
            if (node.tenantId() != identity.tenantId()) continue;
            if (nodes.putIfAbsent(node.id(), node) != null) {
                throw new IllegalStateException("Duplicate organization ID in tenant tree");
            }
        }
        validateTree(nodes);

        Set<Long> allowed = new HashSet<>();
        for (OrganizationGrant grant : allGrants) {
            if (grant.tenantId() != identity.tenantId() || grant.userId() != identity.userId()) continue;
            OrganizationNode grantedNode = nodes.get(grant.orgId());
            if (grantedNode == null || !grantedNode.enabled()) {
                throw new IllegalStateException("Organization grant references missing or disabled node");
            }
            allowed.add(grantedNode.id());
            if (grant.scopeType() == OrganizationGrant.ScopeType.SUBTREE) {
                for (OrganizationNode candidate : nodes.values()) {
                    if (candidate.enabled() && isDescendantOrSelf(candidate.id(), grantedNode.id(), nodes)) {
                        allowed.add(candidate.id());
                    }
                }
            }
        }
        return Collections.unmodifiableSet(allowed);
    }

    private static boolean isDescendantOrSelf(long candidateId, long ancestorId,
                                               Map<Long, OrganizationNode> nodes) {
        long current = candidateId;
        while (current != 0) {
            if (current == ancestorId) return true;
            OrganizationNode node = nodes.get(current);
            if (node == null) return false;
            current = node.parentId();
        }
        return false;
    }

    private static void validateTree(Map<Long, OrganizationNode> nodes) {
        for (OrganizationNode node : nodes.values()) {
            if (node.parentId() != 0 && !nodes.containsKey(node.parentId())) {
                throw new IllegalStateException("Organization parent is missing in tenant tree");
            }
            Set<Long> visited = new HashSet<>();
            long current = node.id();
            while (current != 0) {
                if (!visited.add(current)) throw new IllegalStateException("Organization cycle detected");
                OrganizationNode parent = nodes.get(current);
                if (parent == null) break;
                current = parent.parentId();
            }
        }
    }
}