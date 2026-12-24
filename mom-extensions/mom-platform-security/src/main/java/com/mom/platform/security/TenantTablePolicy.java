package com.mom.platform.security;

import java.util.Locale;
import java.util.Set;

/**
 * Central allowlist of tables protected by the MOM tenant-line interceptor.
 *
 * <p>Warm-Flow 2.1.1 core tables use flow_ names and declare tenant_id in the pinned
 * upstream MySQL schema. The business extension table is covered by MOM migration V002.
 * The demo table is deliberately included even though its upstream DDL lacks tenant_id:
 * SQL then fails closed until the demo controller/table is removed or migrated.
 */
final class TenantTablePolicy {

    private static final Set<String> WARM_FLOW_TENANT_TABLES = Set.of(
        "flow_definition",
        "flow_node",
        "flow_skip",
        "flow_instance",
        "flow_task",
        "flow_his_task",
        "flow_user",
        "flow_event_wait",
        "flow_instance_biz_ext",
        "test_leave"
    );

    private static final Set<String> GLOBAL_WORKFLOW_CONFIG_TABLES = Set.of(
        "flow_category",
        "flow_spel"
    );

    private TenantTablePolicy() {
    }

    static boolean isTenantScoped(String tableName) {
        String normalized = normalize(tableName);
        if (normalized.startsWith("mom_")) {
            return !"mom_tenant".equals(normalized);
        }
        return WARM_FLOW_TENANT_TABLES.contains(normalized);
    }

    static boolean isGlobalWorkflowConfigTable(String tableName) {
        return GLOBAL_WORKFLOW_CONFIG_TABLES.contains(normalize(tableName));
    }

    static boolean looksLikeTenantScopedTable(String sql) {
        if (sql == null || sql.isBlank()) {
            return false;
        }
        String normalized = sql.toLowerCase(Locale.ROOT);
        if (normalized.contains("mom_")) {
            return true;
        }
        return WARM_FLOW_TENANT_TABLES.stream().anyMatch(normalized::contains)\n            || GLOBAL_WORKFLOW_CONFIG_TABLES.stream().anyMatch(normalized::contains);
    }

    static String normalize(String tableName) {
        if (tableName == null) {
            return "";
        }
        String normalized = tableName.replace("`", "").trim().toLowerCase(Locale.ROOT);
        int dot = normalized.lastIndexOf('.');
        return dot >= 0 ? normalized.substring(dot + 1) : normalized;
    }
}
