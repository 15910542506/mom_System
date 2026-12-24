-- MOM manufacturing master data and inventory foundation (MySQL 8.0)
-- Apply after V001..V006. This migration creates tenant-scoped persistence tables only;
-- service/API integration and transactional stock mutation remain separate release gates.

CREATE TABLE mom_material (
  id BIGINT NOT NULL,
  tenant_id BIGINT NOT NULL,
  material_code VARCHAR(64) NOT NULL,
  material_name VARCHAR(160) NOT NULL,
  material_type VARCHAR(24) NOT NULL COMMENT 'RAW, SEMI_FINISHED, FINISHED, AUXILIARY',
  base_unit VARCHAR(16) NOT NULL,
  material_status VARCHAR(20) NOT NULL DEFAULT 'ENABLED',
  specification VARCHAR(500) NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_mom_material_tenant_id (tenant_id, id),
  UNIQUE KEY uk_mom_material_code (tenant_id, material_code),
  KEY idx_mom_material_type (tenant_id, material_type, material_status),
  CONSTRAINT fk_mom_material_tenant FOREIGN KEY (tenant_id) REFERENCES mom_tenant(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='MOM material master';

CREATE TABLE mom_warehouse (
  id BIGINT NOT NULL,
  tenant_id BIGINT NOT NULL,
  warehouse_code VARCHAR(64) NOT NULL,
  warehouse_name VARCHAR(160) NOT NULL,
  warehouse_status VARCHAR(20) NOT NULL DEFAULT 'ENABLED',
  org_id BIGINT NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_mom_warehouse_tenant_id (tenant_id, id),
  UNIQUE KEY uk_mom_warehouse_code (tenant_id, warehouse_code),
  KEY idx_mom_warehouse_status (tenant_id, warehouse_status),
  CONSTRAINT fk_mom_warehouse_tenant FOREIGN KEY (tenant_id) REFERENCES mom_tenant(id),
  CONSTRAINT fk_mom_warehouse_org FOREIGN KEY (tenant_id, org_id) REFERENCES mom_org(tenant_id, id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='MOM warehouse';

CREATE TABLE mom_bom (
  id BIGINT NOT NULL,
  tenant_id BIGINT NOT NULL,
  bom_code VARCHAR(64) NOT NULL,
  parent_material_code VARCHAR(64) NOT NULL,
  revision_no INT NOT NULL,
  bom_status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' COMMENT 'DRAFT, RELEASED, OBSOLETE',
  effective_from DATE NOT NULL,
  effective_to DATE NULL,
  change_reason VARCHAR(500) NULL,
  released_by BIGINT NULL,
  released_at DATETIME NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_mom_bom_tenant_id (tenant_id, id),
  UNIQUE KEY uk_mom_bom_revision (tenant_id, bom_code, revision_no),
  KEY idx_mom_bom_material_effective (tenant_id, parent_material_code, bom_status, effective_from, effective_to),
  CONSTRAINT fk_mom_bom_tenant FOREIGN KEY (tenant_id) REFERENCES mom_tenant(id),
  CONSTRAINT fk_mom_bom_parent_material FOREIGN KEY (tenant_id, parent_material_code)
    REFERENCES mom_material(tenant_id, material_code),
  CONSTRAINT ck_mom_bom_revision CHECK (revision_no > 0),
  CONSTRAINT ck_mom_bom_effective_range CHECK (effective_to IS NULL OR effective_to >= effective_from)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='MOM bill of material revision';

CREATE TABLE mom_bom_line (
  id BIGINT NOT NULL,
  tenant_id BIGINT NOT NULL,
  bom_id BIGINT NOT NULL,
  line_no INT NOT NULL,
  component_material_code VARCHAR(64) NOT NULL,
  required_quantity DECIMAL(20,6) NOT NULL,
  unit_code VARCHAR(16) NOT NULL,
  scrap_rate DECIMAL(9,6) NOT NULL DEFAULT 0,
  issue_policy VARCHAR(20) NOT NULL DEFAULT 'PICK' COMMENT 'PICK, BACKFLUSH',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_mom_bom_line_tenant_id (tenant_id, id),
  UNIQUE KEY uk_mom_bom_line_no (tenant_id, bom_id, line_no),
  KEY idx_mom_bom_line_component (tenant_id, component_material_code),
  CONSTRAINT fk_mom_bom_line_bom FOREIGN KEY (tenant_id, bom_id) REFERENCES mom_bom(tenant_id, id),
  CONSTRAINT fk_mom_bom_line_material FOREIGN KEY (tenant_id, component_material_code)
    REFERENCES mom_material(tenant_id, material_code),
  CONSTRAINT ck_mom_bom_line_quantity CHECK (required_quantity > 0),
  CONSTRAINT ck_mom_bom_line_scrap CHECK (scrap_rate >= 0 AND scrap_rate < 1)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='MOM BOM component line';

CREATE TABLE mom_bom_substitute (
  id BIGINT NOT NULL,
  tenant_id BIGINT NOT NULL,
  bom_line_id BIGINT NOT NULL,
  substitute_material_code VARCHAR(64) NOT NULL,
  priority_no INT NOT NULL,
  conversion_ratio DECIMAL(20,8) NOT NULL,
  substitute_status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' COMMENT 'DRAFT, RELEASED, OBSOLETE',
  effective_from DATE NOT NULL,
  effective_to DATE NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_mom_bom_substitute_tenant_id (tenant_id, id),
  KEY idx_mom_bom_substitute_select (tenant_id, bom_line_id, substitute_status, effective_from, effective_to, priority_no),
  CONSTRAINT fk_mom_bom_substitute_line FOREIGN KEY (tenant_id, bom_line_id) REFERENCES mom_bom_line(tenant_id, id),
  CONSTRAINT fk_mom_bom_substitute_material FOREIGN KEY (tenant_id, substitute_material_code)
    REFERENCES mom_material(tenant_id, material_code),
  CONSTRAINT ck_mom_bom_substitute_priority CHECK (priority_no > 0),
  CONSTRAINT ck_mom_bom_substitute_ratio CHECK (conversion_ratio > 0),
  CONSTRAINT ck_mom_bom_substitute_range CHECK (effective_to IS NULL OR effective_to >= effective_from)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='MOM BOM substitute material rules';

CREATE TABLE mom_routing (
  id BIGINT NOT NULL,
  tenant_id BIGINT NOT NULL,
  routing_code VARCHAR(64) NOT NULL,
  parent_material_code VARCHAR(64) NOT NULL,
  revision_no INT NOT NULL,
  routing_status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' COMMENT 'DRAFT, RELEASED, OBSOLETE',
  effective_from DATE NOT NULL,
  effective_to DATE NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_mom_routing_tenant_id (tenant_id, id),
  UNIQUE KEY uk_mom_routing_revision (tenant_id, routing_code, revision_no),
  KEY idx_mom_routing_material_effective (tenant_id, parent_material_code, routing_status, effective_from, effective_to),
  CONSTRAINT fk_mom_routing_tenant FOREIGN KEY (tenant_id) REFERENCES mom_tenant(id),
  CONSTRAINT fk_mom_routing_material FOREIGN KEY (tenant_id, parent_material_code)
    REFERENCES mom_material(tenant_id, material_code),
  CONSTRAINT ck_mom_routing_revision CHECK (revision_no > 0),
  CONSTRAINT ck_mom_routing_range CHECK (effective_to IS NULL OR effective_to >= effective_from)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='MOM production routing revision';

CREATE TABLE mom_routing_operation (
  id BIGINT NOT NULL,
  tenant_id BIGINT NOT NULL,
  routing_id BIGINT NOT NULL,
  operation_no INT NOT NULL,
  operation_code VARCHAR(64) NOT NULL,
  operation_name VARCHAR(160) NOT NULL,
  work_center_code VARCHAR(64) NULL,
  standard_setup_minutes DECIMAL(12,3) NOT NULL DEFAULT 0,
  standard_run_minutes DECIMAL(12,3) NOT NULL DEFAULT 0,
  outsource_flag TINYINT NOT NULL DEFAULT 0,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_mom_routing_operation_tenant_id (tenant_id, id),
  UNIQUE KEY uk_mom_routing_operation_no (tenant_id, routing_id, operation_no),
  UNIQUE KEY uk_mom_routing_operation_code (tenant_id, routing_id, operation_code),
  KEY idx_mom_routing_operation_work_center (tenant_id, work_center_code),
  CONSTRAINT fk_mom_routing_operation_routing FOREIGN KEY (tenant_id, routing_id)
    REFERENCES mom_routing(tenant_id, id),
  CONSTRAINT ck_mom_routing_operation_minutes CHECK (standard_setup_minutes >= 0 AND standard_run_minutes >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='MOM routing operation';

CREATE TABLE mom_inventory_balance (
  id BIGINT NOT NULL,
  tenant_id BIGINT NOT NULL,
  material_code VARCHAR(64) NOT NULL,
  warehouse_code VARCHAR(64) NOT NULL,
  on_hand_quantity DECIMAL(20,6) NOT NULL DEFAULT 0,
  reserved_quantity DECIMAL(20,6) NOT NULL DEFAULT 0,
  safety_stock_quantity DECIMAL(20,6) NOT NULL DEFAULT 0,
  row_version BIGINT NOT NULL DEFAULT 0 COMMENT 'Optimistic locking version',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_mom_inventory_balance_tenant_id (tenant_id, id),
  UNIQUE KEY uk_mom_inventory_balance_location (tenant_id, material_code, warehouse_code),
  KEY idx_mom_inventory_balance_warehouse (tenant_id, warehouse_code, material_code),
  CONSTRAINT fk_mom_inventory_balance_material FOREIGN KEY (tenant_id, material_code)
    REFERENCES mom_material(tenant_id, material_code),
  CONSTRAINT fk_mom_inventory_balance_warehouse FOREIGN KEY (tenant_id, warehouse_code)
    REFERENCES mom_warehouse(tenant_id, warehouse_code),
  CONSTRAINT ck_mom_inventory_balance_nonnegative CHECK (
    on_hand_quantity >= 0 AND reserved_quantity >= 0 AND safety_stock_quantity >= 0
  ),
  CONSTRAINT ck_mom_inventory_balance_reservation CHECK (reserved_quantity <= on_hand_quantity),
  CONSTRAINT ck_mom_inventory_balance_version CHECK (row_version >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='MOM inventory balance by warehouse';

CREATE TABLE mom_inventory_transaction (
  id BIGINT NOT NULL,
  tenant_id BIGINT NOT NULL,
  transaction_no VARCHAR(96) NOT NULL,
  idempotency_key VARCHAR(128) NOT NULL,
  material_code VARCHAR(64) NOT NULL,
  warehouse_code VARCHAR(64) NOT NULL,
  transaction_type VARCHAR(24) NOT NULL COMMENT 'RECEIPT, ISSUE, RETURN, ADJUSTMENT, TRANSFER_IN, TRANSFER_OUT',
  quantity_delta DECIMAL(20,6) NOT NULL,
  source_document_type VARCHAR(32) NULL,
  source_document_no VARCHAR(96) NULL,
  occurred_at DATETIME NOT NULL,
  actor_user_id BIGINT NULL,
  remark VARCHAR(500) NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_mom_inventory_txn_tenant_id (tenant_id, id),
  UNIQUE KEY uk_mom_inventory_txn_no (tenant_id, transaction_no),
  UNIQUE KEY uk_mom_inventory_txn_idempotency (tenant_id, idempotency_key),
  KEY idx_mom_inventory_txn_material_time (tenant_id, material_code, occurred_at),
  KEY idx_mom_inventory_txn_source (tenant_id, source_document_type, source_document_no),
  CONSTRAINT fk_mom_inventory_txn_material FOREIGN KEY (tenant_id, material_code)
    REFERENCES mom_material(tenant_id, material_code),
  CONSTRAINT fk_mom_inventory_txn_warehouse FOREIGN KEY (tenant_id, warehouse_code)
    REFERENCES mom_warehouse(tenant_id, warehouse_code),
  CONSTRAINT ck_mom_inventory_txn_delta CHECK (quantity_delta <> 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='Append-only inventory movement ledger';

CREATE TABLE mom_inventory_reservation (
  id BIGINT NOT NULL,
  tenant_id BIGINT NOT NULL,
  reservation_no VARCHAR(96) NOT NULL,
  reservation_line_no INT NOT NULL,
  source_document_type VARCHAR(32) NOT NULL,
  source_document_no VARCHAR(96) NOT NULL,
  material_code VARCHAR(64) NOT NULL,
  warehouse_code VARCHAR(64) NOT NULL,
  requested_quantity DECIMAL(20,6) NOT NULL,
  reserved_quantity DECIMAL(20,6) NOT NULL DEFAULT 0,
  reservation_status VARCHAR(20) NOT NULL DEFAULT 'OPEN' COMMENT 'OPEN, PARTIAL, RESERVED, RELEASED, CONSUMED',
  row_version BIGINT NOT NULL DEFAULT 0,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_mom_inventory_reservation_tenant_id (tenant_id, id),
  UNIQUE KEY uk_mom_inventory_reservation_line (tenant_id, reservation_no, reservation_line_no),
  KEY idx_mom_inventory_reservation_source (tenant_id, source_document_type, source_document_no, reservation_status),
  KEY idx_mom_inventory_reservation_stock (tenant_id, material_code, warehouse_code, reservation_status),
  CONSTRAINT fk_mom_inventory_reservation_material FOREIGN KEY (tenant_id, material_code)
    REFERENCES mom_material(tenant_id, material_code),
  CONSTRAINT fk_mom_inventory_reservation_warehouse FOREIGN KEY (tenant_id, warehouse_code)
    REFERENCES mom_warehouse(tenant_id, warehouse_code),
  CONSTRAINT ck_mom_inventory_reservation_quantities CHECK (
    requested_quantity > 0 AND reserved_quantity >= 0 AND reserved_quantity <= requested_quantity
  ),
  CONSTRAINT ck_mom_inventory_reservation_version CHECK (row_version >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='MOM inventory reservation requests';
