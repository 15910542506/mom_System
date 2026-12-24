-- Production material issue/return/supplement requests and lot-level stock ledger.
-- Apply after V019. Aggregate inventory balances remain the source for available stock;
-- lot balances must reconcile to the aggregate by tenant/material/warehouse.
CREATE TABLE mom_inventory_lot_balance (
  id BIGINT NOT NULL,
  tenant_id BIGINT NOT NULL,
  material_code VARCHAR(64) NOT NULL,
  warehouse_code VARCHAR(64) NOT NULL,
  lot_no VARCHAR(64) NOT NULL,
  on_hand_quantity DECIMAL(20,6) NOT NULL DEFAULT 0,
  row_version BIGINT NOT NULL DEFAULT 0,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_mom_inventory_lot_tenant_id (tenant_id,id),
  UNIQUE KEY uk_mom_inventory_lot_location (tenant_id,material_code,warehouse_code,lot_no),
  KEY idx_mom_inventory_lot_lookup (tenant_id,material_code,lot_no,warehouse_code),
  CONSTRAINT fk_mom_inventory_lot_material FOREIGN KEY (tenant_id,material_code)
    REFERENCES mom_material(tenant_id,material_code),
  CONSTRAINT fk_mom_inventory_lot_warehouse FOREIGN KEY (tenant_id,warehouse_code)
    REFERENCES mom_warehouse(tenant_id,warehouse_code),
  CONSTRAINT ck_mom_inventory_lot_quantity CHECK (on_hand_quantity >= 0 AND row_version >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='Lot-level inventory balance';

ALTER TABLE mom_inventory_transaction
  ADD COLUMN lot_no VARCHAR(64) NULL AFTER warehouse_code,
  ADD COLUMN work_order_no VARCHAR(64) NULL AFTER source_document_no,
  ADD COLUMN operation_no INT NULL AFTER work_order_no,
  ADD KEY idx_mom_inventory_txn_work_order (tenant_id,work_order_no,operation_no,occurred_at);

ALTER TABLE mom_work_order_operation
  ADD UNIQUE KEY uk_mom_work_operation_work_id (tenant_id,work_order_id,id);

CREATE TABLE mom_work_order_material_request (
  id BIGINT NOT NULL,
  tenant_id BIGINT NOT NULL,
  request_no VARCHAR(64) NOT NULL,
  request_type VARCHAR(16) NOT NULL COMMENT 'ISSUE, RETURN, SUPPLEMENT',
  request_status VARCHAR(24) NOT NULL DEFAULT 'DRAFT' COMMENT 'DRAFT, PENDING_APPROVAL, APPROVED, REJECTED, POSTED',
  work_order_id BIGINT NOT NULL,
  work_order_operation_id BIGINT NULL,
  requested_by BIGINT NOT NULL,
  approved_by BIGINT NULL,
  approved_at DATETIME NULL,
  approval_reason VARCHAR(500) NULL,
  posted_at DATETIME NULL,
  remark VARCHAR(500) NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_mom_wo_material_request_tenant_id (tenant_id,id),
  UNIQUE KEY uk_mom_wo_material_request_no (tenant_id,request_no),
  KEY idx_mom_wo_material_request_work (tenant_id,work_order_id,request_status),
  CONSTRAINT fk_mom_wo_material_request_work FOREIGN KEY (tenant_id,work_order_id)
    REFERENCES mom_work_order(tenant_id,id),
  CONSTRAINT fk_mom_wo_material_request_operation FOREIGN KEY (tenant_id,work_order_id,work_order_operation_id)
    REFERENCES mom_work_order_operation(tenant_id,work_order_id,id),
  CONSTRAINT ck_mom_wo_material_request_type CHECK (request_type IN ('ISSUE','RETURN','SUPPLEMENT')),
  CONSTRAINT ck_mom_wo_material_request_status CHECK (request_status IN ('DRAFT','PENDING_APPROVAL','APPROVED','REJECTED','POSTED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='Work-order material issue, return and supplement request';

CREATE TABLE mom_work_order_material_request_line (
  id BIGINT NOT NULL,
  tenant_id BIGINT NOT NULL,
  request_id BIGINT NOT NULL,
  line_no INT NOT NULL,
  material_code VARCHAR(64) NOT NULL,
  warehouse_code VARCHAR(64) NOT NULL,
  lot_no VARCHAR(64) NOT NULL,
  requested_quantity DECIMAL(20,6) NOT NULL,
  posted_quantity DECIMAL(20,6) NOT NULL DEFAULT 0,
  inventory_transaction_id BIGINT NULL,
  remark VARCHAR(500) NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_mom_wo_material_line_tenant_id (tenant_id,id),
  UNIQUE KEY uk_mom_wo_material_line_no (tenant_id,request_id,line_no),
  KEY idx_mom_wo_material_line_material (tenant_id,material_code,warehouse_code,lot_no),
  KEY idx_mom_wo_material_line_txn (tenant_id,inventory_transaction_id),
  CONSTRAINT fk_mom_wo_material_line_request FOREIGN KEY (tenant_id,request_id)
    REFERENCES mom_work_order_material_request(tenant_id,id),
  CONSTRAINT fk_mom_wo_material_line_material FOREIGN KEY (tenant_id,material_code)
    REFERENCES mom_material(tenant_id,material_code),
  CONSTRAINT fk_mom_wo_material_line_warehouse FOREIGN KEY (tenant_id,warehouse_code)
    REFERENCES mom_warehouse(tenant_id,warehouse_code),
  CONSTRAINT fk_mom_wo_material_line_lot FOREIGN KEY (tenant_id,material_code,warehouse_code,lot_no)
    REFERENCES mom_inventory_lot_balance(tenant_id,material_code,warehouse_code,lot_no),
  CONSTRAINT fk_mom_wo_material_line_txn FOREIGN KEY (tenant_id,inventory_transaction_id)
    REFERENCES mom_inventory_transaction(tenant_id,id),
  CONSTRAINT ck_mom_wo_material_line_quantity CHECK (requested_quantity > 0 AND posted_quantity >= 0 AND posted_quantity <= requested_quantity)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='Work-order material request lines';
