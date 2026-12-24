package com.mom.platform.ruoyi;

import com.baomidou.mybatisplus.core.incrementer.IdentifierGenerator;
import com.mom.manufacturing.api.ManufacturingPermissionChecker;
import com.mom.platform.security.TenantContextInterceptor;
import org.junit.jupiter.api.Test;
import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.InterceptorRegistration;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class MomOpenApiConfigurationTest {
    @Test void registersDedicatedMomManufacturingOpenApiGroup() {
        GroupedOpenApi group=new MomRuoYiIntegrationConfiguration().momManufacturingOpenApi();
        assertEquals("6.MOM制造模块",group.getGroup());
        assertTrue(group.getPackagesToScan().contains("com.mom.manufacturing.api"));
        assertTrue(group.getPathsToMatch().contains("/mom/api/v1/**"));
    }

    @Test void adaptsRuoYiMyBatisSnowflakeGenerator() {
        IdentifierGenerator generator=entity->424242L;
        assertEquals(424242L,new MomRuoYiIntegrationConfiguration()
            .momManufacturingIdSupplier(generator).getAsLong());
    }

    @Test void requiresDedicatedPermissionForOpenApiAndSwaggerUi() throws Exception {
        AtomicReference<String> checked=new AtomicReference<>();
        WebMvcConfigurer configurer=new MomRuoYiIntegrationConfiguration().momTenantContextWebMvcConfigurer(
            new TenantContextInterceptor(null,null,null),checked::set);
        CapturingRegistry registry=new CapturingRegistry();
        configurer.addInterceptors(registry);

        assertEquals(2,registry.added.size());
        assertTrue(registry.added.get(1).preHandle(null,null,null));
        assertEquals("mom:api-docs:query",checked.get());
    }

    @Test void propagatesDeniedDocumentationPermission() {
        ManufacturingPermissionChecker denied=permission->{throw new SecurityException("denied");};
        WebMvcConfigurer configurer=new MomRuoYiIntegrationConfiguration().momTenantContextWebMvcConfigurer(
            new TenantContextInterceptor(null,null,null),denied);
        CapturingRegistry registry=new CapturingRegistry();
        configurer.addInterceptors(registry);

        assertThrows(SecurityException.class,()->registry.added.get(1).preHandle(null,null,null));
    }

    private static final class CapturingRegistry extends InterceptorRegistry {
        private final List<HandlerInterceptor> added=new ArrayList<>();
        @Override public InterceptorRegistration addInterceptor(HandlerInterceptor interceptor) {
            added.add(interceptor);
            return super.addInterceptor(interceptor);
        }
    }
}
