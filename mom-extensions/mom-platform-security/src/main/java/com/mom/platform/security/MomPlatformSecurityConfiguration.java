package com.mom.platform.security;

import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

/**
 * Convenience import for MOM host applications. The host must still provide
 * AuthenticatedUserIdProvider and register TenantContextInterceptor after Sa-Token auth.
 */
@Configuration(proxyBeanMethods = false)
@Import({
    MomTenantMybatisConfiguration.class,
    MomTenantRequestConfiguration.class
})
public class MomPlatformSecurityConfiguration {
}
