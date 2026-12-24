-- Create the RuoYi workflow business extension table if the pinned upstream
-- distribution has not provisioned it yet. IDs are supplied by the host Snowflake generator.
CREATE TABLE IF NOT EXISTS flow_instance_biz_ext (
    id BIGINT NOT NULL COMMENT 'Primary key',
    instance_id BIGINT NOT NULL COMMENT 'Warm-Flow instance ID',
    business_id VARCHAR(40) DEFAULT NULL COMMENT 'Business record ID',
    business_code VARCHAR(80) DEFAULT NULL COMMENT 'Business record code',
    business_title VARCHAR(200) DEFAULT NULL COMMENT 'Business record title',
    create_dept BIGINT DEFAULT NULL,
    create_by BIGINT DEFAULT NULL,
    create_time DATETIME DEFAULT NULL,
    update_by BIGINT DEFAULT NULL,
    update_time DATETIME DEFAULT NULL,
    del_flag CHAR(1) NOT NULL DEFAULT '0',
    PRIMARY KEY (id),
    UNIQUE KEY uk_flow_biz_ext_instance (instance_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Workflow business extension';

-- Existing deployments may already have the table without a tenant key. Add it
-- conditionally so the migration is safe for both fresh and pre-existing schemas.
SET @mom_has_tenant_column = (
    SELECT COUNT(*)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'flow_instance_biz_ext'
      AND COLUMN_NAME = 'tenant_id'
);
SET @mom_add_tenant_sql = IF(
    @mom_has_tenant_column = 0,
    'ALTER TABLE flow_instance_biz_ext ADD COLUMN tenant_id VARCHAR(40) NULL COMMENT ''MOM tenant ID''',
    'SELECT 1'
);
PREPARE mom_add_tenant_stmt FROM @mom_add_tenant_sql;
EXECUTE mom_add_tenant_stmt;
DEALLOCATE PREPARE mom_add_tenant_stmt;

-- Backfill from the owning flow instance. Orphans stay NULL for explicit review.
UPDATE flow_instance_biz_ext ext
JOIN flow_instance ins ON ins.id = ext.instance_id
SET ext.tenant_id = ins.tenant_id
WHERE ext.tenant_id IS NULL;

-- Add the tenant/instance index only when it does not already exist.
SET @mom_has_tenant_index = (
    SELECT COUNT(*)
    FROM information_schema.STATISTICS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'flow_instance_biz_ext'
      AND INDEX_NAME = 'idx_flow_instance_biz_ext_tenant_instance'
);
SET @mom_add_index_sql = IF(
    @mom_has_tenant_index = 0,
    'CREATE INDEX idx_flow_instance_biz_ext_tenant_instance ON flow_instance_biz_ext (tenant_id, instance_id)',
    'SELECT 1'
);
PREPARE mom_add_index_stmt FROM @mom_add_index_sql;
EXECUTE mom_add_index_stmt;
DEALLOCATE PREPARE mom_add_index_stmt;

-- Before making tenant_id NOT NULL, resolve any orphan rows:
-- SELECT id, instance_id FROM flow_instance_biz_ext WHERE tenant_id IS NULL;
