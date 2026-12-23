package com.mom.platform.security;

/**
 * Adapter implemented by the host IAM integration (for example, using Sa-Token LoginHelper).
 * Implementations must return the authenticated server-side principal ID, never a request value.
 */
@FunctionalInterface
public interface AuthenticatedUserIdProvider {
    long requireUserId();
}
