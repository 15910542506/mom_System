package com.mom.manufacturing.api;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import javax.sql.DataSource;
import java.time.Clock;
import java.util.function.LongSupplier;

/**
 * Explicit host opt-in. The host must provide a durable LongSupplier, DataSource,
 * Clock, and fail-closed ManufacturingPermissionChecker. No unsafe fallback exists.
 */
@Configuration(proxyBeanMethods = false)
@Import({ManufacturingApiController.class, ManufacturingApiExceptionHandler.class})
public class ManufacturingApiConfiguration {
    @Bean
    public ManufacturingPersistencePort manufacturingPersistencePort(
            DataSource dataSource, LongSupplier momManufacturingIdSupplier, Clock clock) {
        return new JdbcManufacturingPersistenceAdapter(dataSource, momManufacturingIdSupplier, clock);
    }

    @Bean
    public ManufacturingApiService manufacturingApiService(
            ManufacturingPersistencePort persistence, ManufacturingPermissionChecker permissions) {
        return new ManufacturingApiService(persistence, permissions);
    }
}
