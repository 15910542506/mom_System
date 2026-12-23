package com.mom.platform.security;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.concurrent.Callable;

import static org.junit.jupiter.api.Assertions.*;

class TenantContextTest {
    private final TenantIdentity tenantA = new TenantIdentity(100, 10, 1001);
    private final TenantIdentity tenantB = new TenantIdentity(200, 20, 2001);

    @AfterEach
    void cleanThread() {
        TenantContext.detach();
    }

    @Test
    void requiresContextByDefault() {
        assertTrue(TenantContext.current().isEmpty());
        assertThrows(IllegalStateException.class, TenantContext::require);
    }

    @Test
    void scopeRestoresPreviousIdentity() {
        try (var outer = TenantContext.open(tenantA)) {
            assertEquals(tenantA, TenantContext.require());
            try (var inner = TenantContext.open(new TenantIdentity(100, 11, 1002))) {
                assertEquals(11, TenantContext.require().userId());
            }
            assertEquals(tenantA, TenantContext.require());
        }
        assertTrue(TenantContext.current().isEmpty());
    }

    @Test
    void preventsSwitchingTenantInNestedScope() {
        try (var ignored = TenantContext.open(tenantA)) {
            assertThrows(IllegalStateException.class, () -> TenantContext.open(tenantB));
            assertEquals(tenantA, TenantContext.require());
        }
    }

    @Test
    void rejectsOutOfOrderScopeCloseEvenWhenNestedIdentityIsEqual() {
        var outer = TenantContext.open(tenantA);
        var inner = TenantContext.open(tenantA);
        assertThrows(IllegalStateException.class, outer::close);
        inner.close();
        outer.close();
        assertTrue(TenantContext.current().isEmpty());
    }

    @Test
    void snapshotPropagatesAndRestoresWorkerThreadContext() throws Exception {
        TenantContextSnapshot snapshot;
        try (var ignored = TenantContext.open(tenantA)) {
            snapshot = TenantContextSnapshot.capture();
        }

        Callable<Long> task = snapshot.wrap(() -> TenantContext.require().tenantId());
        assertEquals(100L, task.call());
        assertTrue(TenantContext.current().isEmpty());
    }

    @Test
    void snapshotRestoresPreexistingWorkerContext() throws Exception {
        TenantContextSnapshot snapshot = new TenantContextSnapshot(tenantA);
        try (var ignored = TenantContext.open(tenantB)) {
            assertEquals(100L, snapshot.wrap(() -> TenantContext.require().tenantId()).call());
            assertEquals(tenantB, TenantContext.require());
        }
    }

    @Test
    void scopeCannotCloseFromAnotherThread() throws InterruptedException {
        var scope = TenantContext.open(tenantA);
        var failure = new java.util.concurrent.atomic.AtomicReference<Throwable>();
        Thread thread = new Thread(() -> {
            try { scope.close(); } catch (Throwable ex) { failure.set(ex); }
        });
        thread.start();
        thread.join();
        assertInstanceOf(IllegalStateException.class, failure.get());
        scope.close();
    }
}