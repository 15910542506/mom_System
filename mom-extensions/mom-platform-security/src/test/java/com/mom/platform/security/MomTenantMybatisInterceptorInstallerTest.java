package com.mom.platform.security;

import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.OptimisticLockerInnerInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.TenantLineInnerInterceptor;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MomTenantMybatisInterceptorInstallerTest {

    @Test
    void installsTenantInterceptorBeforeExistingHandlers() {
        MybatisPlusInterceptor interceptor = new MybatisPlusInterceptor();
        interceptor.addInnerInterceptor(new OptimisticLockerInnerInterceptor());

        MomTenantMybatisInterceptorInstaller.install(interceptor);

        assertEquals(2, interceptor.getInterceptors().size());
        assertInstanceOf(TenantLineInnerInterceptor.class, interceptor.getInterceptors().get(0));
        assertInstanceOf(OptimisticLockerInnerInterceptor.class, interceptor.getInterceptors().get(1));
    }

    @Test
    void movesExistingTenantInterceptorToTheFrontWithoutDuplicatingIt() {
        MybatisPlusInterceptor interceptor = new MybatisPlusInterceptor();
        interceptor.addInnerInterceptor(new OptimisticLockerInnerInterceptor());
        TenantLineInnerInterceptor tenant = new TenantLineInnerInterceptor(new MomTenantLineHandler());
        interceptor.addInnerInterceptor(tenant);

        MomTenantMybatisInterceptorInstaller.install(interceptor);
        MomTenantMybatisInterceptorInstaller.install(interceptor);

        assertEquals(2, interceptor.getInterceptors().size());
        assertSame(tenant, interceptor.getInterceptors().get(0));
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
