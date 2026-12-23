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
    private static final ThreadLocal<Frame> CURRENT = new ThreadLocal<>();

    private TenantContext() {}

    public static Scope open(TenantIdentity identity) {
        Objects.requireNonNull(identity, "identity");
        Frame previous = CURRENT.get();
        if (previous != null && previous.identity().tenantId() != identity.tenantId()) {
            throw new IllegalStateException("Cannot switch tenant inside an active tenant scope");
        }
        Frame opened = new Frame(identity, previous);
        CURRENT.set(opened);
        return new Scope(previous, opened, Thread.currentThread());
    }

    public static Optional<TenantIdentity> current() {
        Frame frame = CURRENT.get();
        return frame == null ? Optional.empty() : Optional.of(frame.identity());
    }

    public static TenantIdentity require() {
        return current().orElseThrow(() -> new IllegalStateException("Tenant context is required"));
    }

    static Frame detach() {
        Frame previous = CURRENT.get();
        CURRENT.remove();
        return previous;
    }

    static void restore(Frame frame) {
        if (frame == null) CURRENT.remove();
        else CURRENT.set(frame);
    }

    // Package-private so the snapshot adapter can detach and restore the exact stack frame.
    record Frame(TenantIdentity identity, Frame parent) {}

    public static final class Scope implements AutoCloseable {
        private final Frame previous;
        private final Frame opened;
        private final Thread owner;
        private boolean closed;

        private Scope(Frame previous, Frame opened, Thread owner) {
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
            if (CURRENT.get() != opened) {
                throw new IllegalStateException("Tenant scopes must be closed in reverse order");
            }
            restore(previous);
            closed = true;
        }
    }
}