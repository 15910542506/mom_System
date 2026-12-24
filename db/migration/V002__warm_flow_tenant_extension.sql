-- Extend Warm-Flow's business-instance extension with an explicit tenant key.
-- Core engine tables already contain tenant_id VARCHAR(40) in the pinned upstream DDL.
-- Existing extension rows are backfilled from their owning flow_instance.
-- Orphaned rows remain NULL for an explicit data-quality review; do not silently assign
-- them to an arbitrary tenant. New writes are tenant-injected by the MyBatis-Plus plugin.

ALTER TABLE flow_instance_biz_ext
    ADD COLUMN tenant_id VARCHAR(40) NULL COMMENT 'MOM tenant ID';

UPDATE flow_instance_biz_ext ext
JOIN flow_instance ins ON ins.id = ext.instance_id
SET ext.tenant_id = ins.tenant_id
WHERE ext.tenant_id IS NULL;

CREATE INDEX idx_flow_instance_biz_ext_tenant_instance
    ON flow_instance_biz_ext (tenant_id, instance_id);

-- Before making tenant_id NOT NULL, resolve any orphan rows:
-- SELECT id, instance_id FROM flow_instance_biz_ext WHERE tenant_id IS NULL;
