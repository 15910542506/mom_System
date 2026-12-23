package com.mom.platform.security;

import java.util.Objects;
import java.util.function.LongSupplier;

/**
 * Bridges the host IAM's authenticated principal accessor into the security module.
 * The supplied accessor must read the authenticated server-side session only.
 */
public final class LongSupplierAuthenticatedUserIdProvider implements AuthenticatedUserIdProvider {
    private final LongSupplier userIdSupplier;

    public LongSupplierAuthenticatedUserIdProvider(LongSupplier userIdSupplier) {
        this.userIdSupplier = Objects.requireNonNull(userIdSupplier, "userIdSupplier");
    }

    @Override
    public long requireUserId() {
        long userId = userIdSupplier.getAsLong();
        if (userId <= 0) {
            throw new IllegalStateException("Authenticated user ID is unavailable");
        }
        return userId;
    }
}
