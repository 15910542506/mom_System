package com.mom.platform.security;

import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.InnerInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.TenantLineInnerInterceptor;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Installs MOM's insert guard and tenant filtering before upstream data-permission,
 * pagination, and optimistic-lock handlers.
 */
public final class MomTenantMybatisInterceptorInstaller {

    private MomTenantMybatisInterceptorInstaller() {
    }

    public static void install(MybatisPlusInterceptor interceptor) {
        Objects.requireNonNull(interceptor, "interceptor");
        List<InnerInterceptor> chain = new ArrayList<>(interceptor.getInterceptors());

        InnerInterceptor tenantInterceptor = null;
        InnerInterceptor insertGuard = null;
        for (InnerInterceptor candidate : chain) {
            if (candidate instanceof TenantLineInnerInterceptor) {
                if (tenantInterceptor != null) {
                    throw new IllegalStateException("Multiple TenantLineInnerInterceptor instances are configured");
                }
                tenantInterceptor = candidate;
            }
            if (candidate instanceof MomTenantInsertGuardInterceptor) {
                if (insertGuard != null) {
                    throw new IllegalStateException("Multiple MOM tenant insert guards are configured");
                }
                insertGuard = candidate;
            }
        }

        chain.removeIf(candidate ->
            candidate instanceof TenantLineInnerInterceptor
                || candidate instanceof MomTenantInsertGuardInterceptor);

        if (tenantInterceptor == null) {
            tenantInterceptor = new TenantLineInnerInterceptor(new MomTenantLineHandler());
        }
        if (insertGuard == null) {
            insertGuard = new MomTenantInsertGuardInterceptor();
        }

        chain.add(0, tenantInterceptor);
        chain.add(0, insertGuard);
        interceptor.setInterceptors(chain);

        List<InnerInterceptor> installed = interceptor.getInterceptors();
        if (installed.size() < 2
            || installed.get(0) != insertGuard
            || installed.get(1) != tenantInterceptor) {
            throw new IllegalStateException("MOM insert guard and tenant interceptor must lead the MyBatis chain");
        }
    }
}
