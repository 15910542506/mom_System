package com.mom.platform.security;

import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.Set;
import static org.junit.jupiter.api.Assertions.*;

class OrganizationScopeResolverTest {
    private final TenantIdentity user = new TenantIdentity(1, 7, 100);
    private final List<OrganizationNode> tree = List.of(
        new OrganizationNode(1, 100, 0, true),
        new OrganizationNode(1, 110, 100, true),
        new OrganizationNode(1, 111, 110, true),
        new OrganizationNode(1, 120, 100, true),
        new OrganizationNode(1, 121, 120, false),
        new OrganizationNode(2, 200, 0, true)
    );

    @Test
    void selfGrantOnlyAllowsSelectedNode() {
        var grants = List.of(new OrganizationGrant(1, 7, 110, OrganizationGrant.ScopeType.SELF));
        assertEquals(Set.of(110L), OrganizationScopeResolver.resolve(user, tree, grants));
    }

    @Test
    void subtreeGrantIncludesEnabledDescendantsOnly() {
        var grants = List.of(new OrganizationGrant(1, 7, 100, OrganizationGrant.ScopeType.SUBTREE));
        assertEquals(Set.of(100L, 110L, 111L, 120L),
            OrganizationScopeResolver.resolve(user, tree, grants));
    }

    @Test
    void noGrantMeansDenyAll() {
        assertTrue(OrganizationScopeResolver.resolve(user, tree, List.of()).isEmpty());
    }

    @Test
    void ignoresOtherUsersAndTenants() {
        var grants = List.of(
            new OrganizationGrant(1, 8, 100, OrganizationGrant.ScopeType.SUBTREE),
            new OrganizationGrant(2, 7, 200, OrganizationGrant.ScopeType.SUBTREE)
        );
        assertTrue(OrganizationScopeResolver.resolve(user, tree, grants).isEmpty());
    }

    @Test
    void rejectsGrantToDisabledOrMissingNode() {
        var grants = List.of(new OrganizationGrant(1, 7, 121, OrganizationGrant.ScopeType.SELF));
        assertThrows(IllegalStateException.class,
            () -> OrganizationScopeResolver.resolve(user, tree, grants));
    }

    @Test
    void rejectsBrokenTreeAndCycles() {
        var broken = List.of(new OrganizationNode(1, 100, 999, true));
        assertThrows(IllegalStateException.class,
            () -> OrganizationScopeResolver.resolve(user, broken, List.of()));
        var cycle = List.of(
            new OrganizationNode(1, 100, 110, true),
            new OrganizationNode(1, 110, 100, true)
        );
        assertThrows(IllegalStateException.class,
            () -> OrganizationScopeResolver.resolve(user, cycle, List.of()));
    }
}