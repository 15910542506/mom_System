package com.mom.platform.security;

import org.springframework.jdbc.core.JdbcTemplate;

import java.util.List;
import java.util.Set;

/**
 * Loads tenant-local organization nodes and grants from the database and resolves
 * the authenticated user's accessible organization IDs. Every call is scoped by
 * the server-established TenantIdentity, not by request-supplied user or tenant IDs.
 */
public final class JdbcOrganizationAuthorizationService {
    private final JdbcTemplate jdbcTemplate;

    public JdbcOrganizationAuthorizationService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public Set<Long> accessibleOrganizationIds() {
        TenantIdentity identity = TenantContext.require();
        List<OrganizationNode> nodes = jdbcTemplate.query("""
            SELECT tenant_id, id, parent_id, org_status, deleted
              FROM mom_org
             WHERE tenant_id = ?
               AND deleted = 0
            """, (rs, rowNum) -> new OrganizationNode(
                rs.getLong("tenant_id"),
                rs.getLong("id"),
                rs.getLong("parent_id"),
                "ENABLED".equals(rs.getString("org_status"))
            ), identity.tenantId());

        List<OrganizationGrant> grants = jdbcTemplate.query("""
            SELECT tenant_id, user_id, org_id, scope_type
              FROM mom_user_org_grant
             WHERE tenant_id = ?
               AND user_id = ?
            """, (rs, rowNum) -> new OrganizationGrant(
                rs.getLong("tenant_id"),
                rs.getLong("user_id"),
                rs.getLong("org_id"),
                OrganizationGrant.ScopeType.valueOf(rs.getString("scope_type"))
            ), identity.tenantId(), identity.userId());

        return OrganizationScopeResolver.resolve(identity, nodes, grants);
    }

    public void requireAccess(long targetOrgId) {
        if (targetOrgId <= 0 || !accessibleOrganizationIds().contains(targetOrgId)) {
            throw new SecurityException("Organization access denied");
        }
    }
}
