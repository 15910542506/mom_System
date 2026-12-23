package com.mom.platform.security;

import com.mom.platform.security.TenantMembership.MembershipStatus;
import com.mom.platform.security.TenantMembership.TenantStatus;

/**
 * Converts a trusted membership lookup into an authenticated tenant identity.
 * Denies access unless both the tenant and the user's membership are enabled.
 */
public final class TenantMembershipValidator {

    public TenantIdentity requireActive(TenantMembership membership) {
        if (membership == null) {
            throw new IllegalStateException("Tenant membership was not found");
        }
        if (membership.membershipStatus() != MembershipStatus.ENABLED) {
            throw new IllegalStateException("Tenant membership is not enabled");
        }
        if (membership.tenantStatus() != TenantStatus.ENABLED) {
            throw new IllegalStateException("Tenant is not enabled");
        }
        return new TenantIdentity(membership.tenantId(), membership.userId(), membership.orgId());
    }
}
