package com.mom.platform.security;

import net.sf.jsqlparser.expression.LongValue;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MomTenantLineHandlerTest {

    private final MomTenantLineHandler handler = new MomTenantLineHandler();

    @AfterEach
    void clearContext() {
        // Each test owns and closes its scope; this assertion catches accidental leakage.
        assertTrue(TenantContext.current().isEmpty());
    }

    @Test
    void scopesOnlyMomTenantTablesAndKeepsTenantDirectoryGlobal() {
        assertFalse(handler.ignoreTable("mom_org"));
        assertFalse(handler.ignoreTable("mom_work_order"));
        assertTrue(handler.ignoreTable("mom_tenant"));
        assertTrue(handler.ignoreTable("sys_user"));
        assertTrue(handler.ignoreTable("sys_role"));
    }

    @Test
    void usesAuthenticatedTenantIdFromContext() {
        try (TenantContext.Scope ignored = TenantContext.open(new TenantIdentity(42, 7, 9))) {
            assertEquals("tenant_id", handler.getTenantIdColumn());
            assertEquals(new LongValue(42), handler.getTenantId());
        }
    }

    @Test
    void failsClosedWhenTenantContextIsMissing() {
        assertThrows(IllegalStateException.class, handler::getTenantId);
    }
}
