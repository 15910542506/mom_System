package com.mom.platform.security;

import com.baomidou.mybatisplus.extension.plugins.handler.TenantLineHandler;
import net.sf.jsqlparser.expression.Expression;
import net.sf.jsqlparser.expression.StringValue;

/**
 * Tenant-line policy for MOM and explicitly allowlisted Warm-Flow tables.
 *
 * <p>Warm-Flow stores tenant_id as VARCHAR(40), while MOM's canonical tenant key is
 * a positive long. A canonical decimal StringValue avoids unsafe numeric coercion
 * against VARCHAR tenant columns. MySQL also accepts this numeric string against
 * MOM BIGINT tenant_id columns; this behavior must be verified by the pending MySQL 8 integration tests.
 */
public final class MomTenantLineHandler implements TenantLineHandler {

    @Override
    public Expression getTenantId() {
        return new StringValue(Long.toString(TenantContext.require().tenantId()));
    }

    @Override
    public String getTenantIdColumn() {
        return "tenant_id";
    }

    @Override
    public boolean ignoreTable(String tableName) {
        return !TenantTablePolicy.isTenantScoped(tableName);
    }
}
