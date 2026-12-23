package com.mom.platform.security;

import org.springframework.jdbc.core.JdbcTemplate;

import java.util.List;
import java.util.Optional;

/**
 * Server-side membership lookup. The caller must obtain userId from the authenticated
 * IAM session; tenantId is only a selector and is never trusted without this lookup.
 */
public final class JdbcTenantMembershipRepository {
    private final JdbcTemplate jdbcTemplate;

    public JdbcTenantMembershipRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public Optional<TenantMembership> find(long userId, long tenantId) {
        if (userId <= 0 || tenantId <= 0) {
            throw new IllegalArgumentException("userId and tenantId must be positive");
        }
        String sql = """
            SELECT m.tenant_id, m.user_id, m.member_status,
                   CASE
                     WHEN (t.valid_from IS NOT NULL AND t.valid_from > CURRENT_TIMESTAMP)
                       OR (t.valid_to IS NOT NULL AND t.valid_to <= CURRENT_TIMESTAMP)
                     THEN 'EXPIRED'
                     ELSE t.tenant_status
                   END AS effective_tenant_status
              FROM mom_user_tenant m
              JOIN mom_tenant t ON t.id = m.tenant_id
             WHERE m.user_id = ?
               AND m.tenant_id = ?
               AND t.deleted = 0
             LIMIT 1
            """;
        List<TenantMembership> rows = jdbcTemplate.query(sql, (rs, rowNum) ->
            new TenantMembership(
                rs.getLong("tenant_id"),
                rs.getLong("user_id"),
                0L,
                TenantMembership.MembershipStatus.valueOf(rs.getString("member_status")),
                TenantMembership.TenantStatus.valueOf(rs.getString("effective_tenant_status"))
            ), userId, tenantId);
        return rows.stream().findFirst();
    }
}
