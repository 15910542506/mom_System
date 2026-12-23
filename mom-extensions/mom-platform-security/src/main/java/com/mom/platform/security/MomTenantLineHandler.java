package com.mom.platform.security;

import com.baomidou.mybatisplus.extension.plugins.handler.TenantLineHandler;
import net.sf.jsqlparser.expression.Expression;
import net.sf.jsqlparser.expression.LongValue;

/**
 * Tenant-line policy for MOM-owned tables.
 *
 * <p>Every tenant-owned business table must use the {@code mom_} prefix and contain a
 * {@code tenant_id} column. The global tenant directory is the only MOM table excluded.
 * Upstream RuoYi tables remain outside this policy until their own tenancy model is migrated.
 */
public final class MomTenantLineHandler implements TenantLineHandler {

    private static final String TENANT_TABLE_PREFIX = "mom_";
    private static final String GLOBAL_TENANT_TABLE = "mom_tenant";

    @Override
    public Expression getTenantId() {
        // Fail closed: SQL touching a tenant-owned table cannot run without a validated context.
        return new LongValue(TenantContext.require().tenantId());
    }

    @Override
    public String getTenantIdColumn() {
        return "tenant_id";
    }

    @Override
    public boolean ignoreTable(String tableName) {
        if (tableName == null || tableName.isBlank()) {
            return true;
        }
        String normalized = tableName.replace("`", "").trim().toLowerCase(java.util.Locale.ROOT);
        return !normalized.startsWith(TENANT_TABLE_PREFIX)
            || GLOBAL_TENANT_TABLE.equals(normalized);
    }
}
