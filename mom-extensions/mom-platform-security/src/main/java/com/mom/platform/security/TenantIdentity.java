package com.mom.platform.security;

/**
 * Authenticated tenant identity. Construct this only after server-side membership validation.
 * Never create it directly from an untrusted request parameter or header.
 */
public record TenantIdentity(long tenantId, long userId, long orgId) {
    public TenantIdentity {
        if (tenantId <= 0) throw new IllegalArgumentException("tenantId must be positive");
        if (userId <= 0) throw new IllegalArgumentException("userId must be positive");
        if (orgId < 0) throw new IllegalArgumentException("orgId must not be negative");
    }
}