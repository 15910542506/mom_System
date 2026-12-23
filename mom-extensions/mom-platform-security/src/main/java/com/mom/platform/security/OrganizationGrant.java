package com.mom.platform.security;

/** Server-stored organization grant; never construct from client-submitted organization IDs. */
public record OrganizationGrant(long tenantId, long userId, long orgId, ScopeType scopeType) {
    public OrganizationGrant {
        if (tenantId <= 0 || userId <= 0 || orgId <= 0 || scopeType == null) {
            throw new IllegalArgumentException("Invalid organization grant");
        }
    }

    public enum ScopeType { SELF, SUBTREE }
}