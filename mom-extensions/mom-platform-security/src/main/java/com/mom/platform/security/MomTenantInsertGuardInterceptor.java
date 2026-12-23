package com.mom.platform.security;

import com.baomidou.mybatisplus.extension.plugins.inner.InnerInterceptor;
import net.sf.jsqlparser.parser.CCJSqlParserUtil;
import net.sf.jsqlparser.schema.Column;
import net.sf.jsqlparser.statement.Statement;
import net.sf.jsqlparser.statement.insert.Insert;
import org.apache.ibatis.executor.statement.StatementHandler;

import java.sql.Connection;
import java.util.List;
import java.util.Locale;

/**
 * Rejects caller-supplied tenant_id values on MOM INSERT statements.
 *
 * <p>The MyBatis-Plus tenant interceptor appends the trusted tenant value only when
 * tenant_id is absent. Its default ignoreInsert behavior skips rewriting when the
 * column is already present, so this guard must execute before TenantLineInnerInterceptor.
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
            if (sql != null && sql.toLowerCase(Locale.ROOT).contains("insert")\n                && sql.toLowerCase(Locale.ROOT).contains("mom_")) {
                throw new IllegalStateException("Unable to validate MOM INSERT tenant column", ex);
            }
            return;
        }

        if (!(statement instanceof Insert insert)) {
            return;
        }

        String tableName = normalizeTableName(insert.getTable().getName());
        if (!tableName.startsWith("mom_") || "mom_tenant".equals(tableName)) {
            return;
        }

        TenantContext.require();
        List<Column> columns = insert.getColumns();
        if (columns == null || columns.isEmpty()) {
            throw new IllegalStateException("MOM INSERT must declare columns so tenant_id can be enforced");
        }

        boolean callerSuppliedTenant = columns.stream()
            .map(Column::getColumnName)
            .anyMatch(name -> "tenant_id".equals(unquote(name).toLowerCase(Locale.ROOT)));
        if (callerSuppliedTenant) {
            throw new SecurityException(
                "MOM INSERT must omit tenant_id; the trusted tenant interceptor supplies it"
            );
        }
    }

    private String normalizeTableName(String tableName) {
        if (tableName == null) {
            return "";
        }
        String normalized = tableName.replace("`", "").replace("\"", "").trim().toLowerCase(Locale.ROOT);
        int dot = normalized.lastIndexOf('.');
        return dot >= 0 ? normalized.substring(dot + 1) : normalized;
    }

    private String unquote(String identifier) {
        return identifier == null ? "" : identifier.replace("`", "").replace("\"", "").trim();
    }
}
