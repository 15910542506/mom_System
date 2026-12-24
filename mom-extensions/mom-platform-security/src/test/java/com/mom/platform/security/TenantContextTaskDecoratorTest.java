package com.mom.platform.security;

import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class TenantContextTaskDecoratorTest {

    private final TenantContextTaskDecorator decorator = new TenantContextTaskDecorator();

    @Test
    void propagatesOnlyTheCapturedValidatedTenantAndCleansUpAfterTask() {
        AtomicLong observedTenant = new AtomicLong();
        Runnable decorated;
        try (var scope = TenantContext.open(new TenantIdentity(77, 9, 0))) {
            decorated = decorator.decorate(() -> observedTenant.set(TenantContext.require().tenantId()));
        }

        assertTrue(TenantContext.current().isEmpty());
        decorated.run();

        assertEquals(77, observedTenant.get());
        assertTrue(TenantContext.current().isEmpty());
    }

    @Test
    void taskSubmittedWithoutTenantDoesNotInheritWorkerThreadContext() {
        AtomicReference<Boolean> observedContext = new AtomicReference<>();
        Runnable decorated = decorator.decorate(() ->
            observedContext.set(TenantContext.current().isPresent()));

        try (var workerScope = TenantContext.open(new TenantIdentity(88, 10, 0))) {
            decorated.run();
            assertFalse(observedContext.get());
            assertEquals(88, TenantContext.require().tenantId(),
                "the decorator must restore the caller/worker's prior frame after execution");
        }
    }
}
