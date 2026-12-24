-- RuoYi workflow module entities reference these global configuration tables,
-- but the pinned upstream MySQL workflow script does not create them.
-- They are global platform catalogs: MOM tenant-scoped requests may read them,
-- but the SQL write guard rejects tenant-context INSERT/UPDATE/DELETE.

CREATE TABLE IF NOT EXISTS flow_category (
    category_id BIGINT NOT NULL COMMENT 'Workflow category ID',
    parent_id BIGINT NOT NULL DEFAULT 0 COMMENT 'Parent category ID',
    ancestors VARCHAR(2000) NOT NULL DEFAULT '0' COMMENT 'Ancestor IDs',
    category_name VARCHAR(100) NOT NULL COMMENT 'Category name',
    order_num BIGINT NOT NULL DEFAULT 0 COMMENT 'Display order',
    create_dept BIGINT DEFAULT NULL,
    create_by BIGINT DEFAULT NULL,
    create_time DATETIME DEFAULT NULL,
    update_by BIGINT DEFAULT NULL,
    update_time DATETIME DEFAULT NULL,
    del_flag CHAR(1) NOT NULL DEFAULT '0',
    PRIMARY KEY (category_id),
    KEY idx_flow_category_parent_order (parent_id, order_num)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Global workflow category catalog';

CREATE TABLE IF NOT EXISTS flow_spel (
    id BIGINT NOT NULL COMMENT 'Primary key',
    component_name VARCHAR(160) NOT NULL COMMENT 'Component name',
    method_name VARCHAR(160) NOT NULL COMMENT 'Method name',
    method_params VARCHAR(1000) DEFAULT NULL COMMENT 'Method parameters',
    view_spel VARCHAR(1000) NOT NULL COMMENT 'SpEL expression preview',
    status CHAR(1) NOT NULL DEFAULT '0' COMMENT '0 enabled, 1 disabled',
    remark VARCHAR(500) DEFAULT NULL,
    create_dept BIGINT DEFAULT NULL,
    create_by BIGINT DEFAULT NULL,
    create_time DATETIME DEFAULT NULL,
    update_by BIGINT DEFAULT NULL,
    update_time DATETIME DEFAULT NULL,
    del_flag CHAR(1) NOT NULL DEFAULT '0',
    PRIMARY KEY (id),
    KEY idx_flow_spel_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Global workflow SpEL catalog';
