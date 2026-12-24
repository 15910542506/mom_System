package com.mom.platform.security;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MomTenantInsertGuardInterceptorTest {
    private final MomTenantInsertGuardInterceptor guard = new MomTenantInsertGuardInterceptor();

    @Test
    void rejectsExplicitTenantColumnOnMomAndWarmFlowInserts() {
        try (var scope = TenantContext.open(new TenantIdentity(42, 7, 0))) {
            assertThrows(SecurityException.class, () ->
                guard.validateInsertSql("INSERT INTO mom_work_order (id, tenant_id, code) VALUES (1, 999, 'X')"));
            assertThrows(SecurityException.class, () ->
                guard.validateInsertSql("INSERT INTO flow_task (id, tenant_id, node_code) VALUES (1, '999', 'N1')"));
        }
    }

    @Test
    void acceptsTenantScopedInsertWithoutTenantColumnForTrustedInterceptor() {
        try (var scope = TenantContext.open(new TenantIdentity(42, 7, 0))) {
            assertDoesNotThrow(() ->
                guard.validateInsertSql("INSERT INTO mom_work_order (id, code) VALUES (1, 'X')"));
            assertDoesNotThrow(() ->
                guard.validateInsertSql("INSERT INTO flow_task (id, node_code) VALUES (1, 'N1')"));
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
    void rejectsTenantIdChangesOnMomAndWarmFlowUpdates() {
        try (var scope = TenantContext.open(new TenantIdentity(42, 7, 0))) {
            assertThrows(SecurityException.class, () ->
                guard.validateInsertSql("UPDATE mom_work_order SET tenant_id = 99 WHERE id = 1"));
            assertThrows(SecurityException.class, () ->
                guard.validateInsertSql("UPDATE flow_instance SET tenant_id = '99' WHERE id = 1"));
        }
    }

    @Test
    void acceptsUpdateWithoutChangingTenantId() {
        try (var scope = TenantContext.open(new TenantIdentity(42, 7, 0))) {
            assertDoesNotThrow(() ->
                guard.validateInsertSql("UPDATE mom_work_order SET status = 'DONE' WHERE id = 1"));
            assertDoesNotThrow(() ->
                guard.validateInsertSql("UPDATE flow_task SET node_name = 'Approved' WHERE id = 1"));
        }
    }

    @Test
    void requiresTrustedTenantContextForTenantScopedUpdatesAndDeletes() {
        assertThrows(IllegalStateException.class, () ->
            guard.validateInsertSql("UPDATE mom_work_order SET status = 'DONE' WHERE id = 1"));
        assertThrows(IllegalStateException.class, () ->
            guard.validateInsertSql("UPDATE flow_task SET node_name = 'Approved' WHERE id = 1"));
        assertThrows(IllegalStateException.class, () ->
            guard.validateInsertSql("DELETE FROM flow_task WHERE id = 1"));
    }

    @Test
    void blocksTenantRequestsFromMutatingGlobalWorkflowCatalogs() {
        try (var scope = TenantContext.open(new TenantIdentity(42, 7, 0))) {
            assertThrows(SecurityException.class, () ->
                guard.validateInsertSql("INSERT INTO flow_category (category_id, category_name) VALUES (1, 'Shared')"));
            assertThrows(SecurityException.class, () ->
                guard.validateInsertSql("UPDATE flow_spel SET status = '0' WHERE id = 1"));
            assertThrows(SecurityException.class, () ->
                guard.validateInsertSql("DELETE FROM flow_category WHERE category_id = 1"));
        }
    }

    @Test
    void failsClosedWhenGlobalWorkflowMutationSqlCannotBeParsed() {
        try (var scope = TenantContext.open(new TenantIdentity(42, 7, 0))) {
            assertThrows(IllegalStateException.class, () ->
                guard.validateInsertSql("UPDATE flow_category SET category_name ="));
        }
    }

    @Test
    void doesNotApplyToGlobalTenantDirectoryOrNonMomTablesOutsideTenantContext() {
        assertDoesNotThrow(() -> guard.validateInsertSql(
            "INSERT INTO mom_tenant (id, tenant_name) VALUES (1, 'tenant')"));
        assertDoesNotThrow(() -> guard.validateInsertSql(
            "INSERT INTO flow_category (category_id, category_name) VALUES (1, 'Common')"));
        assertDoesNotThrow(() -> guard.validateInsertSql(
            "INSERT INTO sys_user (user_id, user_name) VALUES (1, 'admin')"));
    }
}
