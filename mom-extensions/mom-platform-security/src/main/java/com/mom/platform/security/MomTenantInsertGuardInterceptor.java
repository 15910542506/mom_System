package com.mom.platform.security;

import com.baomidou.mybatisplus.extension.plugins.inner.InnerInterceptor;
import net.sf.jsqlparser.parser.CCJSqlParserUtil;
import net.sf.jsqlparser.schema.Column;
import net.sf.jsqlparser.statement.Statement;
import net.sf.jsqlparser.statement.insert.Insert;
import net.sf.jsqlparser.statement.update.Update;
import net.sf.jsqlparser.statement.update.UpdateSet;
import org.apache.ibatis.executor.statement.StatementHandler;

import java.sql.Connection;
import java.util.List;
import java.util.Locale;

/**
 * Enforces trusted tenant ownership for tenant-scoped INSERT and UPDATE statements.
 *
 * <p>INSERT must omit tenant_id so TenantLineInnerInterceptor can inject it.
 * UPDATE must not assign tenant_id. Both operations require a trusted tenant context.
 */
public final class MomTenantInsertGuardInterceptor implements InnerInterceptor {

    @Override
    public void beforePrepare(StatementHandler sh, Connection connection, Integer transactionTimeout) {
        validateInsertSql(sh.getBoundSql().getSql());
    }

    void validateInsertSql(String sql) {
        final Statement statement;
        try {
            statement = CCJSqlParserUtil.parse(sql);
        } catch (Exception ex) {
            if (TenantTablePolicy.looksLikeTenantScopedTable(sql)
                && (sql.toLowerCase(Locale.ROOT).contains("insert")
                    || sql.toLowerCase(Locale.ROOT).contains("update"))) {
                throw new IllegalStateException("Unable to validate tenant-scoped write ownership", ex);
            }
            return;
        }

        if (statement instanceof Insert insert) {
            validateInsert(insert);
        } else if (statement instanceof Update update) {
            validateUpdate(update);
        }
    }

    private void validateInsert(Insert insert) {
        String tableName = TenantTablePolicy.normalize(insert.getTable().getName());
        if (!TenantTablePolicy.isTenantScoped(tableName)) {
            return;
        }

        TenantContext.require();
        List<Column> columns = insert.getColumns();
        if (columns == null || columns.isEmpty()) {
            throw new IllegalStateException("Tenant-scoped INSERT must declare columns so tenant_id can be enforced");
        }

        boolean callerSuppliedTenant = columns.stream()
            .map(Column::getColumnName)
            .anyMatch(name -> "tenant_id".equals(normalizeIdentifier(name)));
        if (callerSuppliedTenant) {
            throw new SecurityException(
                "Tenant-scoped INSERT must omit tenant_id; the trusted tenant interceptor supplies it"
            );
        }
    }

    private void validateUpdate(Update update) {
        String tableName = TenantTablePolicy.normalize(update.getTable().getName());
        if (!TenantTablePolicy.isTenantScoped(tableName)) {
            return;
        }

        TenantContext.require();
        List<UpdateSet> updateSets = update.getUpdateSets();
        if (updateSets == null) {
            return;
        }

        boolean changesTenant = updateSets.stream()
            .flatMap(set -> set.getColumns().stream())
            .map(Column::getColumnName)
            .anyMatch(name -> "tenant_id".equals(normalizeIdentifier(name)));
        if (changesTenant) {
            throw new SecurityException("Tenant-scoped UPDATE must never modify tenant_id");
        }
    }

    private String normalizeIdentifier(String identifier) {
        return identifier == null ? "" : identifier.replace("`", "").trim().toLowerCase(Locale.ROOT);
    }
}
