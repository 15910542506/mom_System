package com.mom.workflow.governance;

import com.mom.platform.security.TenantContext;
import com.mom.platform.security.TenantIdentity;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.*;

/**
 * Database-backed validation for workflow target users. A target must be an enabled
 * member of the current tenant and have at least one enabled, non-deleted organization
 * grant pointing to an enabled organization. The host policy must still compare these
 * organizations with the task/instance business scope before authorizing the operation.
 */
public final class JdbcWorkflowTargetUserValidator {
    public static final int MAX_TARGET_USERS = 500;

    private final JdbcTemplate jdbc;

    public JdbcWorkflowTargetUserValidator(JdbcTemplate jdbc) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc");
    }

    public Map<Long, Set<Long>> requireActiveMembers(Collection<Long> targetUserIds) {
        TenantIdentity actor = TenantContext.require();
        Set<Long> ids = validatedIds(targetUserIds);
        String placeholders = String.join(", ", Collections.nCopies(ids.size(), "?"));
        String sql = """
            SELECT DISTINCT m.user_id, g.org_id
              FROM mom_user_tenant m
              JOIN mom_tenant t ON t.id = m.tenant_id
              JOIN mom_user_org_grant g
                ON g.tenant_id = m.tenant_id AND g.user_id = m.user_id
              JOIN mom_org o
                ON o.tenant_id = g.tenant_id AND o.id = g.org_id
             WHERE m.tenant_id = ?
               AND m.user_id IN (%s)
               AND m.member_status = 'ENABLED'
               AND t.tenant_status = 'ENABLED'
               AND t.deleted = 0
               AND (t.valid_from IS NULL OR t.valid_from <= CURRENT_TIMESTAMP)
               AND (t.valid_to IS NULL OR t.valid_to > CURRENT_TIMESTAMP)
               AND o.org_status = 'ENABLED'
               AND o.deleted = 0
            """.formatted(placeholders);
        Object[] args = new Object[ids.size() + 1];
        args[0] = actor.tenantId();
        int index = 1;
        for (Long id : ids) args[index++] = id;

        Map<Long, Set<Long>> result = new LinkedHashMap<>();
        jdbc.query(sql, rs -> {
            long userId = rs.getLong("user_id");
            long orgId = rs.getLong("org_id");
            result.computeIfAbsent(userId, ignored -> new LinkedHashSet<>()).add(orgId);
        }, args);

        if (!result.keySet().containsAll(ids)) {
            // Do not disclose whether a missing target is foreign, disabled, or unassigned.
            throw new SecurityException("One or more workflow targets are not active tenant members");
        }
        Map<Long, Set<Long>> immutable = new LinkedHashMap<>();
        result.forEach((userId, orgIds) ->
            immutable.put(userId, Collections.unmodifiableSet(new LinkedHashSet<>(orgIds))));
        return Collections.unmodifiableMap(immutable);
    }

    private static Set<Long> validatedIds(Collection<Long> values) {
        if (values == null || values.isEmpty() || values.size() > MAX_TARGET_USERS) {
            throw new IllegalArgumentException("targetUserIds must contain 1-" + MAX_TARGET_USERS + " IDs");
        }
        Set<Long> ids = new LinkedHashSet<>();
        for (Long id : values) {
            if (id == null || id <= 0) {
                throw new IllegalArgumentException("targetUserIds must contain only positive IDs");
            }
            ids.add(id);
        }
        if (ids.size() > MAX_TARGET_USERS) {
            throw new IllegalArgumentException("targetUserIds exceeds the maximum size");
        }
        return ids;
    }
}
