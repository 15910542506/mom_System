package com.mom.platform.security;

/**
 * Trusted membership lookup result loaded by the server from MOM membership tables.
 * Never construct this record from request fields without a database-backed lookup.
 */
public record TenantMembership(
    long tenantId,
    long userId,
    long orgId,
    MembershipStatus membershipStatus,
    TenantStatus tenantStatus
) {
    public TenantMembership {
        if (tenantId <= 0) throw new IllegalArgumentException("tenantId must be positive");
        if (userId <= 0) throw new IllegalArgumentException("userId must be positive");
        if (orgId < 0) throw new IllegalArgumentException("orgId must not be negative");
        if (membershipStatus == null) throw new IllegalArgumentException("membershipStatus is required");
        if (tenantStatus == null) throw new IllegalArgumentException("tenantStatus is required");
    }

    public enum MembershipStatus { ENABLED, DISABLED, PENDING, REVOKED }
    public enum TenantStatus { ENABLED, DISABLED, EXPIRED }
}
