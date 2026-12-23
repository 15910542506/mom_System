package com.mom.platform.security;

import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Import this configuration in the MOM host application to activate tenant SQL filtering.
 * It modifies the already configured upstream MybatisPlusInterceptor without editing the
 * pinned RuoYi-Vue-Plus submodule.
 */
@Configuration(proxyBeanMethods = false)
public class MomTenantMybatisConfiguration {

    @Bean
    public static BeanPostProcessor momTenantMybatisInterceptorInstaller() {
        return new BeanPostProcessor() {
            @Override
            public Object postProcessAfterInitialization(Object bean, String beanName) {
                if (bean instanceof MybatisPlusInterceptor interceptor) {
                    MomTenantMybatisInterceptorInstaller.install(interceptor);
                }
                return bean;
            }
        };
    }
}
