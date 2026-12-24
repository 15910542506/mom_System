package com.mom.platform.security;

import net.sf.jsqlparser.expression.StringValue;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MomTenantLineHandlerTest {

    private final MomTenantLineHandler handler = new MomTenantLineHandler();

    @AfterEach
    void clearContext() {
        assertTrue(TenantContext.current().isEmpty());
    }

    @Test
    void scopesMomAndWarmFlowTenantTablesButKeepsGlobalTablesOutside() {
        assertFalse(handler.ignoreTable("mom_org"));
        assertFalse(handler.ignoreTable("mom_work_order"));
        assertTrue(handler.ignoreTable("mom_tenant"));
        assertFalse(handler.ignoreTable("flow_definition"));
        assertFalse(handler.ignoreTable("flow_task"));
        assertFalse(handler.ignoreTable("flow_event_wait"));
        assertFalse(handler.ignoreTable("flow_instance_biz_ext"));
        assertTrue(handler.ignoreTable("flow_category"));
        assertTrue(handler.ignoreTable("flow_spel"));
        assertFalse(handler.ignoreTable("test_leave"));
        assertTrue(handler.ignoreTable("sys_user"));
    }

    @Test
    void usesCanonicalStringTenantIdFromTrustedContext() {
        try (TenantContext.Scope ignored = TenantContext.open(new TenantIdentity(42, 7, 9))) {
            assertEquals("tenant_id", handler.getTenantIdColumn());
            assertEquals(new StringValue("42"), handler.getTenantId());
        }
    }

    @Test
    void failsClosedWhenTenantContextIsMissing() {
        assertThrows(IllegalStateException.class, handler::getTenantId);
    }
}
