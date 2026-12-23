package com.mom.platform.security;

/** Tenant-owned node in the authoritative organization tree. Root nodes use parentId=0. */
public record OrganizationNode(long tenantId, long id, long parentId, boolean enabled) {
    public OrganizationNode {
        if (tenantId <= 0 || id <= 0 || parentId < 0 || id == parentId) {
            throw new IllegalArgumentException("Invalid organization node");
        }
    }
}