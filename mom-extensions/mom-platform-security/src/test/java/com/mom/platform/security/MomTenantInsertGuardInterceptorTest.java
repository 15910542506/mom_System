package com.mom.platform.security;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MomTenantInsertGuardInterceptorTest {
    private final MomTenantInsertGuardInterceptor guard = new MomTenantInsertGuardInterceptor();

    @Test
    void rejectsExplicitTenantColumnEvenWhenItMatchesCurrentTenant() {
        try (var scope = TenantContext.open(new TenantIdentity(42, 7, 0))) {
            assertThrows(SecurityException.class, () ->
                guard.validateInsertSql("INSERT INTO mom_work_order (id, tenant_id, code) VALUES (1, 999, 'X')"));
        }
    }

    @Test
    void acceptsInsertWithoutTenantColumnForTrustedInterceptorToAppend() {
        try (var scope = TenantContext.open(new TenantIdentity(42, 7, 0))) {
            assertDoesNotThrow(() ->
                guard.validateInsertSql("INSERT INTO mom_work_order (id, code) VALUES (1, 'X')"));
        }
    }

    @Test
    void rejectsInsertWithoutExplicitColumnList() {
        try (var scope = TenantContext.open(new TenantIdentity(42, 7, 0))) {
            assertThrows(IllegalStateException.class, () ->
                guard.validateInsertSql("INSERT INTO mom_work_order VALUES (1, 'X')"));
        }
    }

    @Test
    void rejectsUpdateThatChangesTenantId() {
        try (var scope = TenantContext.open(new TenantIdentity(42, 7, 0))) {
            assertThrows(SecurityException.class, () ->
                guard.validateInsertSql("UPDATE mom_work_order SET tenant_id = 99 WHERE id = 1"));
        }
    }

    @Test
    void acceptsUpdateWithoutChangingTenantId() {
        try (var scope = TenantContext.open(new TenantIdentity(42, 7, 0))) {
            assertDoesNotThrow(() ->
                guard.validateInsertSql("UPDATE mom_work_order SET status = 'DONE' WHERE id = 1"));
        }
    }

    @Test
    void requiresTrustedTenantContextForMomUpdates() {
        assertThrows(IllegalStateException.class, () ->
            guard.validateInsertSql("UPDATE mom_work_order SET status = 'DONE' WHERE id = 1"));
    }

    @Test
    void doesNotApplyToGlobalTenantDirectoryOrNonMomTables() {
        assertDoesNotThrow(() -> guard.validateInsertSql(
            "INSERT INTO mom_tenant (id, tenant_name) VALUES (1, 'tenant')"));
        assertDoesNotThrow(() -> guard.validateInsertSql(
            "INSERT INTO sys_user (user_id, user_name) VALUES (1, 'admin')"));
        assertDoesNotThrow(() -> guard.validateInsertSql(
            "UPDATE sys_user SET user_name = 'admin' WHERE user_id = 1"));
    }
}
