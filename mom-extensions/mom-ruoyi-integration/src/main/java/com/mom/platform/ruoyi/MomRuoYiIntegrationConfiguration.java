package com.mom.platform.ruoyi;

import com.mom.platform.security.AuthenticatedUserIdProvider;
import com.mom.manufacturing.api.ManufacturingPermissionChecker;
import com.mom.platform.security.MomPlatformSecurityConfiguration;
import com.mom.platform.security.TenantContextInterceptor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Explicit integration point for a MOM host running the pinned RuoYi-Vue-Plus baseline.
 * The tenant interceptor calls StpUtil.checkLogin itself before loading tenant membership,
 * so it remains safe even if MVC configurer ordering differs from the upstream interceptor.
 */
@Configuration(proxyBeanMethods = false)
@Import(MomPlatformSecurityConfiguration.class)
public class MomRuoYiIntegrationConfiguration {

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
    public WebMvcConfigurer momTenantContextWebMvcConfigurer(TenantContextInterceptor interceptor) {
        return new WebMvcConfigurer() {
            @Override
            public void addInterceptors(InterceptorRegistry registry) {
                registry.addInterceptor(interceptor)
                    .addPathPatterns("/mom/**", "/workflow/**");
            }
        };
    }
}
