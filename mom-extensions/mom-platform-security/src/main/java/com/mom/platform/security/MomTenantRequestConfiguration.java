package com.mom.platform.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * Provides request-level tenant adapter beans.
 * The host application must supply AuthenticatedUserIdProvider and register the interceptor
 * after its Sa-Token authentication interceptor, restricted to tenant-owned MOM API paths.
 */
@Configuration(proxyBeanMethods = false)
public class MomTenantRequestConfiguration {

    @Bean
    public JdbcTenantMembershipRepository momJdbcTenantMembershipRepository(JdbcTemplate jdbcTemplate) {
        return new JdbcTenantMembershipRepository(jdbcTemplate);
    }

    @Bean
    public JdbcOrganizationAuthorizationService momJdbcOrganizationAuthorizationService(JdbcTemplate jdbcTemplate) {
        return new JdbcOrganizationAuthorizationService(jdbcTemplate);
    }

    @Bean
    public TenantMembershipValidator momTenantMembershipValidator() {
        return new TenantMembershipValidator();
    }

    @Bean
    public TenantContextInterceptor momTenantContextInterceptor(
        AuthenticatedUserIdProvider userIdProvider,
        JdbcTenantMembershipRepository membershipRepository,
        TenantMembershipValidator membershipValidator
    ) {
        return new TenantContextInterceptor(userIdProvider, membershipRepository, membershipValidator);
    }
}
