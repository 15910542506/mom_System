package com.mom.platform.ruoyi;

import org.junit.jupiter.api.Test;
import org.springdoc.core.models.GroupedOpenApi;

import static org.junit.jupiter.api.Assertions.*;

class MomOpenApiConfigurationTest {
    @Test void registersDedicatedMomManufacturingOpenApiGroup() {
        GroupedOpenApi group=new MomRuoYiIntegrationConfiguration().momManufacturingOpenApi();
        assertEquals("6.MOM制造模块",group.getGroup());
        assertTrue(group.getPackagesToScan().contains("com.mom.manufacturing.api"));
        assertTrue(group.getPathsToMatch().contains("/mom/api/v1/**"));
    }
}
