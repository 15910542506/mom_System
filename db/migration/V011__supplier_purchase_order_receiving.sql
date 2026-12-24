-- Supplier, purchase order and receiving schema. MySQL 8.0.
-- Tenant identity must be derived by the host from authenticated context.
CREATE TABLE mom_supplier (
 id BIGINT NOT NULL, tenant_id BIGINT NOT NULL, supplier_code VARCHAR(64) NOT NULL,
 supplier_name VARCHAR(160) NOT NULL, supplier_status VARCHAR(20) NOT NULL DEFAULT 'ENABLED',
 contact_name VARCHAR(80), contact_phone VARCHAR(40), email VARCHAR(160), address VARCHAR(500),
 tax_registration_no VARCHAR(64), payment_terms_days INT NOT NULL DEFAULT 0,
 currency_code CHAR(3) NOT NULL DEFAULT 'CNY', remark VARCHAR(500),
 created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
 deleted TINYINT NOT NULL DEFAULT 0, PRIMARY KEY(id),
 UNIQUE KEY uk_mom_supplier_tenant_id(tenant_id,id),
 UNIQUE KEY uk_mom_supplier_code(tenant_id,supplier_code),
 KEY idx_mom_supplier_status(tenant_id,supplier_status,supplier_name),
 CONSTRAINT fk_mom_supplier_tenant FOREIGN KEY(tenant_id) REFERENCES mom_tenant(id),
 CONSTRAINT ck_mom_supplier_status CHECK(supplier_status IN ('ENABLED','DISABLED')),
 CONSTRAINT ck_mom_supplier_terms CHECK(payment_terms_days>=0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='MOM supplier master';

CREATE TABLE mom_purchase_order (
 id BIGINT NOT NULL, tenant_id BIGINT NOT NULL, purchase_order_no VARCHAR(64) NOT NULL,
 supplier_code VARCHAR(64) NOT NULL, order_date DATE NOT NULL, expected_date DATE,
 order_status VARCHAR(24) NOT NULL DEFAULT 'DRAFT',
 currency_code CHAR(3) NOT NULL DEFAULT 'CNY', exchange_rate DECIMAL(18,8) NOT NULL DEFAULT 1,
 total_amount DECIMAL(20,4) NOT NULL DEFAULT 0, buyer_user_id BIGINT, approved_by BIGINT,
 approved_at DATETIME, remark VARCHAR(500), created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
 deleted TINYINT NOT NULL DEFAULT 0, PRIMARY KEY(id),
 UNIQUE KEY uk_mom_po_tenant_id(tenant_id,id),
 UNIQUE KEY uk_mom_po_no(tenant_id,purchase_order_no),
 KEY idx_mom_po_supplier_date(tenant_id,supplier_code,order_date),
 KEY idx_mom_po_status_date(tenant_id,order_status,order_date),
 CONSTRAINT fk_mom_po_tenant FOREIGN KEY(tenant_id) REFERENCES mom_tenant(id),
 CONSTRAINT fk_mom_po_supplier FOREIGN KEY(tenant_id,supplier_code) REFERENCES mom_supplier(tenant_id,supplier_code),
 CONSTRAINT ck_mom_po_status CHECK(order_status IN ('DRAFT','RELEASED','PARTIAL_RECEIVED','RECEIVED','CLOSED','CANCELLED')),
 CONSTRAINT ck_mom_po_amount CHECK(total_amount>=0),
 CONSTRAINT ck_mom_po_exchange CHECK(exchange_rate>0),
 CONSTRAINT ck_mom_po_dates CHECK(expected_date IS NULL OR expected_date>=order_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='MOM purchase order';

CREATE TABLE mom_purchase_order_line (
 id BIGINT NOT NULL, tenant_id BIGINT NOT NULL, purchase_order_id BIGINT NOT NULL,
 line_no INT NOT NULL, material_code VARCHAR(64) NOT NULL, warehouse_code VARCHAR(64) NOT NULL,
 ordered_quantity DECIMAL(20,6) NOT NULL, received_quantity DECIMAL(20,6) NOT NULL DEFAULT 0,
 rejected_quantity DECIMAL(20,6) NOT NULL DEFAULT 0, unit_code VARCHAR(16) NOT NULL,
 unit_price DECIMAL(20,6) NOT NULL, line_amount DECIMAL(20,4) NOT NULL,
 expected_date DATE, line_status VARCHAR(20) NOT NULL DEFAULT 'OPEN', remark VARCHAR(500),
 created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
 PRIMARY KEY(id), UNIQUE KEY uk_mom_po_line_tenant_id(tenant_id,id),
 UNIQUE KEY uk_mom_po_line_no(tenant_id,purchase_order_id,line_no),
 KEY idx_mom_po_line_material(tenant_id,material_code),
 CONSTRAINT fk_mom_po_line_header FOREIGN KEY(tenant_id,purchase_order_id) REFERENCES mom_purchase_order(tenant_id,id),
 CONSTRAINT fk_mom_po_line_material FOREIGN KEY(tenant_id,material_code) REFERENCES mom_material(tenant_id,material_code),
 CONSTRAINT fk_mom_po_line_warehouse FOREIGN KEY(tenant_id,warehouse_code) REFERENCES mom_warehouse(tenant_id,warehouse_code),
 CONSTRAINT ck_mom_po_line_qty CHECK(ordered_quantity>0 AND received_quantity>=0 AND rejected_quantity>=0 AND received_quantity+rejected_quantity<=ordered_quantity),
 CONSTRAINT ck_mom_po_line_price CHECK(unit_price>=0 AND line_amount>=0),
 CONSTRAINT ck_mom_po_line_status CHECK(line_status IN ('OPEN','PARTIAL','RECEIVED','CLOSED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='MOM purchase order lines';

CREATE TABLE mom_purchase_receipt (
 id BIGINT NOT NULL, tenant_id BIGINT NOT NULL, receipt_no VARCHAR(64) NOT NULL,
 purchase_order_id BIGINT NOT NULL, receipt_status VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
 received_at DATETIME NOT NULL, received_by BIGINT, idempotency_key VARCHAR(128) NOT NULL,
 remark VARCHAR(500), posted_at DATETIME, created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 PRIMARY KEY(id), UNIQUE KEY uk_mom_receipt_tenant_id(tenant_id,id),
 UNIQUE KEY uk_mom_receipt_no(tenant_id,receipt_no),
 UNIQUE KEY uk_mom_receipt_idempotency(tenant_id,idempotency_key),
 KEY idx_mom_receipt_order(tenant_id,purchase_order_id,received_at),
 CONSTRAINT fk_mom_receipt_order FOREIGN KEY(tenant_id,purchase_order_id) REFERENCES mom_purchase_order(tenant_id,id),
 CONSTRAINT ck_mom_receipt_status CHECK(receipt_status IN ('DRAFT','POSTED','CANCELLED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='MOM purchase receipt';

CREATE TABLE mom_purchase_receipt_line (
 id BIGINT NOT NULL, tenant_id BIGINT NOT NULL, receipt_id BIGINT NOT NULL,
 line_no INT NOT NULL, purchase_order_line_id BIGINT NOT NULL,
 received_quantity DECIMAL(20,6) NOT NULL, accepted_quantity DECIMAL(20,6) NOT NULL,
 rejected_quantity DECIMAL(20,6) NOT NULL DEFAULT 0, inventory_transaction_id BIGINT,
 remark VARCHAR(500), created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 PRIMARY KEY(id), UNIQUE KEY uk_mom_receipt_line_tenant_id(tenant_id,id),
 UNIQUE KEY uk_mom_receipt_line_no(tenant_id,receipt_id,line_no),
 UNIQUE KEY uk_mom_receipt_line_txn(tenant_id,inventory_transaction_id),
 CONSTRAINT fk_mom_receipt_line_header FOREIGN KEY(tenant_id,receipt_id) REFERENCES mom_purchase_receipt(tenant_id,id),
 CONSTRAINT fk_mom_receipt_line_po_line FOREIGN KEY(tenant_id,purchase_order_line_id) REFERENCES mom_purchase_order_line(tenant_id,id),
 CONSTRAINT fk_mom_receipt_line_inventory FOREIGN KEY(tenant_id,inventory_transaction_id) REFERENCES mom_inventory_transaction(tenant_id,id),
 CONSTRAINT ck_mom_receipt_line_qty CHECK(received_quantity>0 AND accepted_quantity>=0 AND rejected_quantity>=0 AND accepted_quantity+rejected_quantity=received_quantity)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='MOM purchase receipt lines linked to inventory ledger';
