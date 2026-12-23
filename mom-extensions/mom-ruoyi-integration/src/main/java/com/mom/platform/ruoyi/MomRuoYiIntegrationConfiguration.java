package com.mom.platform.ruoyi;

import com.mom.platform.security.AuthenticatedUserIdProvider;
import com.mom.platform.security.MomPlatformSecurityConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

/**
 * Explicit import point for a MOM host running the pinned RuoYi-Vue-Plus baseline.
 * The host must still register TenantContextInterceptor after the Sa-Token interceptor.
 */
@Configuration(proxyBeanMethods = false)
@Import(MomPlatformSecurityConfiguration.class)
public class MomRuoYiIntegrationConfiguration {

    @Bean
    @ConditionalOnMissingBean(AuthenticatedUserIdProvider.class)
    public AuthenticatedUserIdProvider momAuthenticatedUserIdProvider() {
        return new RuoYiAuthenticatedUserIdProvider();
    }
}
