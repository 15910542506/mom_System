package com.mom.manufacturing.api;

import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

import javax.sql.DataSource;
import java.time.Clock;
import java.util.function.LongSupplier;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

/** Verifies explicit host wiring and fail-closed startup requirements. */
class ManufacturingApiConfigurationTest {

    @Test
    void wiresApiOnlyWhenHostSuppliesAllRequiredInfrastructure() {
        try (AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext()) {
            context.registerBean(DataSource.class, () -> mock(DataSource.class));
            context.registerBean("momManufacturingIdSupplier", LongSupplier.class, () -> () -> 42L);
            context.registerBean(Clock.class, Clock::systemUTC);
            context.registerBean(ManufacturingPermissionChecker.class, () -> permission -> { });
            context.register(ManufacturingApiConfiguration.class);
            assertDoesNotThrow(context::refresh);

            assertNotNull(context.getBean(ManufacturingPersistencePort.class));
            assertNotNull(context.getBean(ManufacturingApiService.class));
            assertNotNull(context.getBean(ManufacturingApiController.class));
            assertNotNull(context.getBean(ManufacturingApiExceptionHandler.class));
        }
    }

    @Test
    void refusesToStartWithoutHostPermissionChecker() {
        try (AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext()) {
            context.registerBean(DataSource.class, () -> mock(DataSource.class));
            context.registerBean("momManufacturingIdSupplier", LongSupplier.class, () -> () -> 42L);
            context.registerBean(Clock.class, Clock::systemUTC);
            context.register(ManufacturingApiConfiguration.class);

            assertThrows(RuntimeException.class, context::refresh);
        }
    }

    @Test
    void refusesToStartWithoutDurableIdSupplier() {
        try (AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext()) {
            context.registerBean(DataSource.class, () -> mock(DataSource.class));
            context.registerBean(Clock.class, Clock::systemUTC);
            context.registerBean(ManufacturingPermissionChecker.class, () -> permission -> { });
            context.register(ManufacturingApiConfiguration.class);

            assertThrows(RuntimeException.class, context::refresh);
        }
    }
}
