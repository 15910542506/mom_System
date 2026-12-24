package com.mom.platform.security;

import org.springframework.core.task.TaskDecorator;

import java.util.Optional;

/**
 * Explicit tenant propagation for Spring-managed executor tasks.
 *
 * <p>Configure this decorator on MOM-owned ThreadPoolTaskExecutor instances only.
 * It captures the submitting thread's already-validated tenant identity and clears
 * any worker-thread context for tasks submitted without a tenant identity.
 */
public final class TenantContextTaskDecorator implements TaskDecorator {

    @Override
    public Runnable decorate(Runnable task) {
        if (task == null) {
            throw new IllegalArgumentException("task must not be null");
        }
        Optional<TenantContextSnapshot> captured = TenantContext.current()
            .map(TenantContextSnapshot::new);

        return () -> {
            TenantContext.Frame previous = TenantContext.detach();
            try {
                if (captured.isPresent()) {
                    try (TenantContext.Scope ignored = TenantContext.open(captured.get().identity())) {
                        task.run();
                    }
                } else {
                    task.run();
                }
            } finally {
                TenantContext.restore(previous);
            }
        };
    }
}
