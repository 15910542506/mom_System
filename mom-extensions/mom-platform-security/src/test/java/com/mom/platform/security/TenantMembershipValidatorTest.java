package com.mom.platform.security;

import com.mom.platform.security.TenantMembership.MembershipStatus;
import com.mom.platform.security.TenantMembership.TenantStatus;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TenantMembershipValidatorTest {

    private final TenantMembershipValidator validator = new TenantMembershipValidator();

    @Test
    void createsIdentityOnlyForEnabledTenantAndMembership() {
        TenantMembership membership = new TenantMembership(
            11, 22, 33, MembershipStatus.ENABLED, TenantStatus.ENABLED);

        assertEquals(new TenantIdentity(11, 22, 33), validator.requireActive(membership));
    }

    @Test
    void rejectsMissingMembership() {
        assertThrows(IllegalStateException.class, () -> validator.requireActive(null));
    }

    @Test
    void rejectsDisabledOrPendingMembership() {
        for (MembershipStatus status : MembershipStatus.values()) {
            if (status == MembershipStatus.ENABLED) continue;
            TenantMembership membership = new TenantMembership(
                11, 22, 33, status, TenantStatus.ENABLED);
            assertThrows(IllegalStateException.class, () -> validator.requireActive(membership));
        }
    }

    @Test
    void rejectsDisabledOrExpiredTenant() {
        for (TenantStatus status : TenantStatus.values()) {
            if (status == TenantStatus.ENABLED) continue;
            TenantMembership membership = new TenantMembership(
                11, 22, 33, MembershipStatus.ENABLED, status);
            assertThrows(IllegalStateException.class, () -> validator.requireActive(membership));
        }
    }
}
