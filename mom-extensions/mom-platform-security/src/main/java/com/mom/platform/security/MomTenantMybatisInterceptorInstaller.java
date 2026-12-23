package com.mom.platform.security;

import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.InnerInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.TenantLineInnerInterceptor;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Installs MOM tenant filtering as the first MyBatis-Plus inner interceptor.
 * Tenant filtering must run before upstream data-permission and pagination handlers.
 */
public final class MomTenantMybatisInterceptorInstaller {

    private MomTenantMybatisInterceptorInstaller() {
    }

    public static void install(MybatisPlusInterceptor interceptor) {
        Objects.requireNonNull(interceptor, "interceptor");
        List<InnerInterceptor> chain = new ArrayList<>(interceptor.getInterceptors());

        int existingIndex = -1;\n        int guardIndex = -1;
        for (int i = 0; i < chain.size(); i++) {
            if (chain.get(i) instanceof MomTenantInsertGuardInterceptor) {\n                if (guardIndex >= 0) {\n                    throw new IllegalStateException("Multiple MOM tenant insert guards are configured");\n                }\n                guardIndex = i;\n            }\n            if (chain.get(i) instanceof TenantLineInnerInterceptor) {
                if (existingIndex >= 0) {
                    throw new IllegalStateException("Multiple TenantLineInnerInterceptor instances are configured");
                }
                existingIndex = i;
            }
        }

        InnerInterceptor tenantInterceptor = existingIndex >= 0
            ? chain.remove(existingIndex)
            : new TenantLineInnerInterceptor(new MomTenantLineHandler());
        chain.add(0, tenantInterceptor);
        interceptor.setInterceptors(chain);

        if (interceptor.getInterceptors().get(0) != tenantInterceptor) {
            throw new IllegalStateException("MOM tenant interceptor must be first in the MyBatis chain");
        }
    }
}
