package com.mom.platform.ruoyi;

import com.baomidou.mybatisplus.core.incrementer.IdentifierGenerator;
import com.mom.platform.security.AuthenticatedUserIdProvider;
import com.mom.manufacturing.api.ManufacturingPermissionChecker;
import com.mom.platform.security.MomPlatformSecurityConfiguration;
import com.mom.platform.security.TenantContextInterceptor;
import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.time.Clock;
import java.util.function.LongSupplier;

/**
 * Explicit integration point for a MOM host running the pinned RuoYi-Vue-Plus baseline.
 * Tenant context and API documentation both remain fail-closed behind host permissions.
 */
@AutoConfiguration
@Import(MomPlatformSecurityConfiguration.class)
public class MomRuoYiIntegrationConfiguration {

    @Bean
    @ConditionalOnBean(IdentifierGenerator.class)
    @ConditionalOnMissingBean(LongSupplier.class)
    public LongSupplier momManufacturingIdSupplier(IdentifierGenerator generator) {
        return () -> generator.nextId(null).longValue();
    }

    @Bean
    @ConditionalOnMissingBean(Clock.class)
    public Clock momClock() {
        return Clock.systemUTC();
    }

    @Bean
    @ConditionalOnMissingBean(AuthenticatedUserIdProvider.class)
    public AuthenticatedUserIdProvider momAuthenticatedUserIdProvider() {
        return new RuoYiAuthenticatedUserIdProvider();
    }

    @Bean
    @ConditionalOnMissingBean(ManufacturingPermissionChecker.class)
    public ManufacturingPermissionChecker momManufacturingPermissionChecker() {
        return new RuoYiManufacturingPermissionChecker();
    }

    @Bean
    public GroupedOpenApi momManufacturingOpenApi() {
        return GroupedOpenApi.builder()
            .group("6.MOM制造模块")
            .packagesToScan("com.mom.manufacturing.api")
            .pathsToMatch("/mom/api/v1/**")
            .build();
    }

    @Bean
    public WebMvcConfigurer momTenantContextWebMvcConfigurer(
            TenantContextInterceptor interceptor, ManufacturingPermissionChecker permissions) {
        return new WebMvcConfigurer() {
            @Override
            public void addInterceptors(InterceptorRegistry registry) {
                registry.addInterceptor(interceptor)
                    .addPathPatterns("/mom/**", "/workflow/**");
                HandlerInterceptor docsPermission = new HandlerInterceptor() {
                    @Override
                    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
                        permissions.requirePermission("mom:api-docs:query");
                        return true;
                    }
                };
                registry.addInterceptor(docsPermission)
                    .addPathPatterns("/v3/api-docs", "/v3/api-docs/**",
                        "/swagger-ui.html", "/swagger-ui/**");
            }
        };
    }
}
