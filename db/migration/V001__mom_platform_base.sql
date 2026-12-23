-- MOM platform base schema (MySQL 8.0)
-- Scope: tenant, organization hierarchy, user-organization grants, offline license registry.
-- All tenant-owned tables include tenant_id. Apply only after review in a disposable database.

CREATE TABLE IF NOT EXISTS mom_tenant (
  id BIGINT NOT NULL COMMENT 'Tenant ID',
  tenant_code VARCHAR(64) NOT NULL,
  tenant_name VARCHAR(160) NOT NULL,
  tenant_status VARCHAR(20) NOT NULL DEFAULT 'ENABLED',
  valid_from DATETIME NULL,
  valid_to DATETIME NULL,
  remark VARCHAR(500) NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_mom_tenant_code (tenant_code),
  UNIQUE KEY uk_mom_tenant_id (id),
  KEY idx_mom_tenant_status (tenant_status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='MOM tenant';

CREATE TABLE IF NOT EXISTS mom_org (
  id BIGINT NOT NULL COMMENT 'Organization ID',
  tenant_id BIGINT NOT NULL,
  parent_id BIGINT NOT NULL DEFAULT 0,
  org_code VARCHAR(64) NOT NULL,
  org_name VARCHAR(160) NOT NULL,
  org_type VARCHAR(24) NOT NULL COMMENT 'GROUP, COMPANY, FACTORY, WORKSHOP, LINE, WORK_CENTER, TEAM',
  ancestors VARCHAR(2000) NOT NULL DEFAULT '0',
  sort_no INT NOT NULL DEFAULT 0,
  org_status VARCHAR(20) NOT NULL DEFAULT 'ENABLED',
  address VARCHAR(500) NULL,
  contact_name VARCHAR(80) NULL,
  contact_phone VARCHAR(40) NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_mom_org_tenant_code (tenant_id, org_code),
  UNIQUE KEY uk_mom_org_tenant_id (tenant_id, id),
  KEY idx_mom_org_tenant_parent (tenant_id, parent_id),
  KEY idx_mom_org_tenant_type (tenant_id, org_type),
  CONSTRAINT fk_mom_org_tenant FOREIGN KEY (tenant_id) REFERENCES mom_tenant(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='Tenant organization tree';

CREATE TABLE IF NOT EXISTS mom_user_tenant (
  id BIGINT NOT NULL,
  tenant_id BIGINT NOT NULL,
  user_id BIGINT NOT NULL COMMENT 'RuoYi-Vue-Plus user ID',
  member_status VARCHAR(20) NOT NULL DEFAULT 'ENABLED',
  member_role VARCHAR(32) NOT NULL DEFAULT 'USER' COMMENT 'Tenant-local role; platform roles remain in upstream IAM',
  joined_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_mom_user_tenant (tenant_id, user_id),
  KEY idx_mom_user_tenant_user (user_id, member_status),
  CONSTRAINT fk_mom_user_tenant_tenant FOREIGN KEY (tenant_id) REFERENCES mom_tenant(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='Tenant membership';

CREATE TABLE IF NOT EXISTS mom_user_org_grant (
  id BIGINT NOT NULL,
  tenant_id BIGINT NOT NULL,
  user_id BIGINT NOT NULL COMMENT 'RuoYi-Vue-Plus user ID',
  org_id BIGINT NOT NULL,
  scope_type VARCHAR(20) NOT NULL DEFAULT 'SUBTREE' COMMENT 'SELF or SUBTREE',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_mom_user_org (tenant_id, user_id, org_id),
  KEY idx_mom_user_org_user (tenant_id, user_id),
  CONSTRAINT fk_mom_user_org_tenant FOREIGN KEY (tenant_id) REFERENCES mom_tenant(id),
  CONSTRAINT fk_mom_user_org_org FOREIGN KEY (tenant_id, org_id) REFERENCES mom_org(tenant_id, id),
  CONSTRAINT fk_mom_user_org_membership FOREIGN KEY (tenant_id, user_id) REFERENCES mom_user_tenant(tenant_id, user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='User organization grants';

CREATE TABLE IF NOT EXISTS mom_license_registry (
  id BIGINT NOT NULL,
  license_no VARCHAR(96) NOT NULL,
  tenant_id BIGINT NOT NULL,
  customer_name VARCHAR(160) NOT NULL,
  product_code VARCHAR(64) NOT NULL,
  license_version INT NOT NULL,
  issued_at DATETIME NOT NULL,
  not_before DATETIME NOT NULL,
  expires_at DATETIME NOT NULL,
  license_sha256 CHAR(64) NOT NULL,
  license_status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' COMMENT 'ACTIVE, EXPIRED, REVOKED, INVALID',
  last_verified_at DATETIME NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_mom_license_no (license_no),
  UNIQUE KEY uk_mom_license_sha (license_sha256),
  KEY idx_mom_license_tenant_status (tenant_id, license_status),
  CONSTRAINT fk_mom_license_tenant FOREIGN KEY (tenant_id) REFERENCES mom_tenant(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='Offline license registry';

-- License payload/signature and public-key material are intentionally not stored here.
-- Private signing keys must remain in the isolated license issuer, never in this repository.
-- Production migration must be reconciled with upstream tenant/user table conventions before deployment.
