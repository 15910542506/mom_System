package com.mom.platform.ruoyi;

import com.mom.manufacturing.api.ManufacturingApiConfiguration;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.context.annotation.Import;

import javax.sql.DataSource;
import java.util.function.LongSupplier;

/**
 * Activates MOM REST endpoints after the integration adapter has exposed the host's durable ID generator and DataSource.
 */
@AutoConfiguration(after = MomRuoYiIntegrationConfiguration.class)
@ConditionalOnBean({DataSource.class, LongSupplier.class})
@Import(ManufacturingApiConfiguration.class)
public class MomManufacturingApiAutoConfiguration {
}
