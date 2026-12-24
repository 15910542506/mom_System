-- Finished-goods receipts and sales shipment posting, both linked to immutable inventory movements.
CREATE TABLE mom_finished_goods_receipt (
  id BIGINT NOT NULL,
  tenant_id BIGINT NOT NULL,
  receipt_no VARCHAR(64) NOT NULL,
  idempotency_key VARCHAR(128) NOT NULL,
  work_order_id BIGINT NOT NULL,
  work_order_operation_id BIGINT NOT NULL,
  material_code VARCHAR(64) NOT NULL,
  warehouse_code VARCHAR(64) NOT NULL,
  lot_no VARCHAR(64) NOT NULL,
  receipt_quantity DECIMAL(20,6) NOT NULL,
  receipt_status VARCHAR(16) NOT NULL DEFAULT 'POSTED',
  inventory_transaction_id BIGINT NOT NULL,
  received_by BIGINT NOT NULL,
  received_at DATETIME NOT NULL,
  remark VARCHAR(500) NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_mom_fg_receipt_tenant_id (tenant_id,id),
  UNIQUE KEY uk_mom_fg_receipt_no (tenant_id,receipt_no),
  UNIQUE KEY uk_mom_fg_receipt_idempotency (tenant_id,idempotency_key),
  UNIQUE KEY uk_mom_fg_receipt_txn (tenant_id,inventory_transaction_id),
  KEY idx_mom_fg_receipt_work_order (tenant_id,work_order_id,received_at),
  CONSTRAINT fk_mom_fg_receipt_work FOREIGN KEY (tenant_id,work_order_id)
    REFERENCES mom_work_order(tenant_id,id),
  CONSTRAINT fk_mom_fg_receipt_operation FOREIGN KEY (tenant_id,work_order_id,work_order_operation_id)
    REFERENCES mom_work_order_operation(tenant_id,work_order_id,id),
  CONSTRAINT fk_mom_fg_receipt_material FOREIGN KEY (tenant_id,material_code)
    REFERENCES mom_material(tenant_id,material_code),
  CONSTRAINT fk_mom_fg_receipt_warehouse FOREIGN KEY (tenant_id,warehouse_code)
    REFERENCES mom_warehouse(tenant_id,warehouse_code),
  CONSTRAINT fk_mom_fg_receipt_lot FOREIGN KEY (tenant_id,material_code,warehouse_code,lot_no)
    REFERENCES mom_inventory_lot_balance(tenant_id,material_code,warehouse_code,lot_no),
  CONSTRAINT fk_mom_fg_receipt_txn FOREIGN KEY (tenant_id,inventory_transaction_id)
    REFERENCES mom_inventory_transaction(tenant_id,id),
  CONSTRAINT ck_mom_fg_receipt_quantity CHECK (receipt_quantity > 0),
  CONSTRAINT ck_mom_fg_receipt_status CHECK (receipt_status='POSTED')
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='Finished goods receipts from completed work orders';

CREATE TABLE mom_sales_shipment (
  id BIGINT NOT NULL,
  tenant_id BIGINT NOT NULL,
  shipment_no VARCHAR(64) NOT NULL,
  idempotency_key VARCHAR(128) NOT NULL,
  sales_order_id BIGINT NOT NULL,
  shipment_status VARCHAR(16) NOT NULL DEFAULT 'POSTED',
  shipped_at DATETIME NOT NULL,
  shipped_by BIGINT NOT NULL,
  remark VARCHAR(500) NULL,
  posted_at DATETIME NOT NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_mom_sales_shipment_tenant_id (tenant_id,id),
  UNIQUE KEY uk_mom_sales_shipment_no (tenant_id,shipment_no),
  UNIQUE KEY uk_mom_sales_shipment_idempotency (tenant_id,idempotency_key),
  KEY idx_mom_sales_shipment_order (tenant_id,sales_order_id,shipped_at),
  CONSTRAINT fk_mom_sales_shipment_order FOREIGN KEY (tenant_id,sales_order_id)
    REFERENCES mom_sales_order(tenant_id,id),
  CONSTRAINT ck_mom_sales_shipment_status CHECK (shipment_status='POSTED')
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='Posted customer sales shipment';

CREATE TABLE mom_sales_shipment_line (
  id BIGINT NOT NULL,
  tenant_id BIGINT NOT NULL,
  shipment_id BIGINT NOT NULL,
  sales_order_id BIGINT NOT NULL,
  sales_order_line_id BIGINT NOT NULL,
  line_no INT NOT NULL,
  material_code VARCHAR(64) NOT NULL,
  warehouse_code VARCHAR(64) NOT NULL,
  lot_no VARCHAR(64) NOT NULL,
  shipped_quantity DECIMAL(20,6) NOT NULL,
  inventory_transaction_id BIGINT NOT NULL,
  remark VARCHAR(500) NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_mom_sales_shipment_line_tenant_id (tenant_id,id),
  UNIQUE KEY uk_mom_sales_shipment_line_no (tenant_id,shipment_id,line_no),
  UNIQUE KEY uk_mom_sales_shipment_line_txn (tenant_id,inventory_transaction_id),
  KEY idx_mom_sales_shipment_line_order_line (tenant_id,sales_order_id,sales_order_line_id),
  CONSTRAINT fk_mom_sales_shipment_line_header FOREIGN KEY (tenant_id,shipment_id)
    REFERENCES mom_sales_shipment(tenant_id,id),
  CONSTRAINT fk_mom_sales_shipment_line_order FOREIGN KEY (tenant_id,sales_order_id)
    REFERENCES mom_sales_order(tenant_id,id),
  CONSTRAINT fk_mom_sales_shipment_line_order_line FOREIGN KEY (tenant_id,sales_order_id,sales_order_line_id)
    REFERENCES mom_sales_order_line(tenant_id,sales_order_id,id),
  CONSTRAINT fk_mom_sales_shipment_line_material FOREIGN KEY (tenant_id,material_code)
    REFERENCES mom_material(tenant_id,material_code),
  CONSTRAINT fk_mom_sales_shipment_line_warehouse FOREIGN KEY (tenant_id,warehouse_code)
    REFERENCES mom_warehouse(tenant_id,warehouse_code),
  CONSTRAINT fk_mom_sales_shipment_line_lot FOREIGN KEY (tenant_id,material_code,warehouse_code,lot_no)
    REFERENCES mom_inventory_lot_balance(tenant_id,material_code,warehouse_code,lot_no),
  CONSTRAINT fk_mom_sales_shipment_line_txn FOREIGN KEY (tenant_id,inventory_transaction_id)
    REFERENCES mom_inventory_transaction(tenant_id,id),
  CONSTRAINT ck_mom_sales_shipment_line_quantity CHECK (line_no > 0 AND shipped_quantity > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='Sales shipment line and stock ledger link';
