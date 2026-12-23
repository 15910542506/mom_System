package com.mom.platform.security;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class LongSupplierAuthenticatedUserIdProviderTest {

    @Test
    void returnsAuthenticatedPrincipalIdFromHostAdapter() {
        AuthenticatedUserIdProvider provider = new LongSupplierAuthenticatedUserIdProvider(() -> 42L);
        assertEquals(42L, provider.requireUserId());
    }

    @Test
    void rejectsMissingOrInvalidPrincipalId() {
        AuthenticatedUserIdProvider missing = new LongSupplierAuthenticatedUserIdProvider(() -> 0L);
        assertThrows(IllegalStateException.class, missing::requireUserId);

        AuthenticatedUserIdProvider invalid = new LongSupplierAuthenticatedUserIdProvider(() -> -1L);
        assertThrows(IllegalStateException.class, invalid::requireUserId);
    }
}
