package com.mom.platform.security;

import java.util.Objects;
import java.util.concurrent.Callable;

/**
 * Explicit tenant-context propagation for asynchronous work.
 * Capture only after authentication/authorization. Do not use InheritableThreadLocal.
 */
public record TenantContextSnapshot(TenantIdentity identity) {
    public TenantContextSnapshot {
        Objects.requireNonNull(identity, "identity");
    }

    public static TenantContextSnapshot capture() {
        return new TenantContextSnapshot(TenantContext.require());
    }

    public Runnable wrap(Runnable task) {
        Objects.requireNonNull(task, "task");
        return () -> runWithContext(task);
    }

    public <T> Callable<T> wrap(Callable<T> task) {
        Objects.requireNonNull(task, "task");
        return () -> callWithContext(task);
    }

    private void runWithContext(Runnable task) {
        TenantContext.Frame previous = TenantContext.detach();
        try (TenantContext.Scope ignored = TenantContext.open(identity)) {
            task.run();
        } finally {
            TenantContext.restore(previous);
        }
    }

    private <T> T callWithContext(Callable<T> task) throws Exception {
        TenantContext.Frame previous = TenantContext.detach();
        try (TenantContext.Scope ignored = TenantContext.open(identity)) {
            return task.call();
        } finally {
            TenantContext.restore(previous);
        }
    }
}