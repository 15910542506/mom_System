package com.mom.platform.security;

import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.OptimisticLockerInnerInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.TenantLineInnerInterceptor;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MomTenantMybatisInterceptorInstallerTest {

    @Test
    void installsInsertGuardAndTenantInterceptorBeforeExistingHandlers() {
        MybatisPlusInterceptor interceptor = new MybatisPlusInterceptor();
        interceptor.addInnerInterceptor(new OptimisticLockerInnerInterceptor());

        MomTenantMybatisInterceptorInstaller.install(interceptor);

        assertEquals(3, interceptor.getInterceptors().size());
        assertInstanceOf(MomTenantInsertGuardInterceptor.class, interceptor.getInterceptors().get(0));
        assertInstanceOf(TenantLineInnerInterceptor.class, interceptor.getInterceptors().get(1));
        assertInstanceOf(OptimisticLockerInnerInterceptor.class, interceptor.getInterceptors().get(2));
    }

    @Test
    void installationIsIdempotentAndPreservesExistingTenantInterceptor() {
        MybatisPlusInterceptor interceptor = new MybatisPlusInterceptor();
        interceptor.addInnerInterceptor(new OptimisticLockerInnerInterceptor());
        TenantLineInnerInterceptor tenant = new TenantLineInnerInterceptor(new MomTenantLineHandler());
        interceptor.addInnerInterceptor(tenant);

        MomTenantMybatisInterceptorInstaller.install(interceptor);
        MomTenantInsertGuardInterceptor guard =
            (MomTenantInsertGuardInterceptor) interceptor.getInterceptors().get(0);
        MomTenantMybatisInterceptorInstaller.install(interceptor);

        assertEquals(3, interceptor.getInterceptors().size());
        assertSame(guard, interceptor.getInterceptors().get(0));
        assertSame(tenant, interceptor.getInterceptors().get(1));
    }

    @Test
    void rejectsAmbiguousMultipleTenantInterceptors() {
        MybatisPlusInterceptor interceptor = new MybatisPlusInterceptor();
        interceptor.addInnerInterceptor(new TenantLineInnerInterceptor(new MomTenantLineHandler()));
        interceptor.addInnerInterceptor(new TenantLineInnerInterceptor(new MomTenantLineHandler()));

        assertThrows(IllegalStateException.class,
            () -> MomTenantMybatisInterceptorInstaller.install(interceptor));
    }
}
