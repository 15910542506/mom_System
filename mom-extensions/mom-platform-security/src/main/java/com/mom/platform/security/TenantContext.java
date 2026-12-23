package com.mom.platform.security;

import java.util.Objects;
import java.util.Optional;

/**
 * Request/thread scoped tenant identity.
 *
 * The authentication layer must validate tenant membership and organization grants before
 * opening a context. Always use try-with-resources so pooled threads cannot leak identity.
 */
public final class TenantContext {
    private static final ThreadLocal<TenantIdentity> CURRENT = new ThreadLocal<>();

    private TenantContext() {}

    public static Scope open(TenantIdentity identity) {
        Objects.requireNonNull(identity, "identity");
        TenantIdentity previous = CURRENT.get();
        if (previous != null && previous.tenantId() != identity.tenantId()) {
            throw new IllegalStateException("Cannot switch tenant inside an active tenant scope");
        }
        CURRENT.set(identity);
        return new Scope(previous, identity, Thread.currentThread());
    }

    public static Optional<TenantIdentity> current() {
        return Optional.ofNullable(CURRENT.get());
    }

    public static TenantIdentity require() {
        return current().orElseThrow(() -> new IllegalStateException("Tenant context is required"));
    }

    static TenantIdentity detach() {
        TenantIdentity previous = CURRENT.get();
        CURRENT.remove();
        return previous;
    }

    static void restore(TenantIdentity identity) {
        if (identity == null) CURRENT.remove();
        else CURRENT.set(identity);
    }

    public static final class Scope implements AutoCloseable {
        private final TenantIdentity previous;
        private final TenantIdentity opened;
        private final Thread owner;
        private boolean closed;

        private Scope(TenantIdentity previous, TenantIdentity opened, Thread owner) {
            this.previous = previous;
            this.opened = opened;
            this.owner = owner;
        }

        @Override
        public void close() {
            if (closed) return;
            if (Thread.currentThread() != owner) {
                throw new IllegalStateException("Tenant scope must be closed on its owner thread");
            }
            if (!Objects.equals(CURRENT.get(), opened)) {
                throw new IllegalStateException("Tenant scopes must be closed in reverse order");
            }
            restore(previous);
            closed = true;
        }
    }
}