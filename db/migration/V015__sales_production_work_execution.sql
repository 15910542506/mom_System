-- Tenant-scoped sales demand and production execution foundation (MySQL 8.0).
-- Apply after V011. The schema intentionally separates sales demand, production orders,
-- work orders, operation snapshots and immutable shop-floor reports.

CREATE TABLE mom_customer (
  id BIGINT NOT NULL,
  tenant_id BIGINT NOT NULL,
  customer_code VARCHAR(64) NOT NULL,
  customer_name VARCHAR(160) NOT NULL,
  customer_status VARCHAR(20) NOT NULL DEFAULT 'ENABLED',
  region VARCHAR(64) NULL,
  credit_days INT NOT NULL DEFAULT 0,
  contact_name VARCHAR(80) NULL,
  contact_phone VARCHAR(40) NULL,
  email VARCHAR(160) NULL,
  address VARCHAR(500) NULL,
  remark VARCHAR(500) NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_mom_customer_tenant_id (tenant_id,id),
  UNIQUE KEY uk_mom_customer_code (tenant_id,customer_code),
  KEY idx_mom_customer_status (tenant_id,customer_status,deleted),
  CONSTRAINT fk_mom_customer_tenant FOREIGN KEY (tenant_id) REFERENCES mom_tenant(id),
  CONSTRAINT ck_mom_customer_credit_days CHECK (credit_days >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='MOM customer master';

CREATE TABLE mom_sales_order (
  id BIGINT NOT NULL,
  tenant_id BIGINT NOT NULL,
  sales_order_no VARCHAR(64) NOT NULL,
  customer_code VARCHAR(64) NOT NULL,
  order_date DATE NOT NULL,
  requested_delivery_date DATE NULL,
  order_status VARCHAR(24) NOT NULL DEFAULT 'DRAFT' COMMENT 'DRAFT, CONFIRMED, RELEASED, PARTIAL_SHIPPED, SHIPPED, CANCELLED',
  currency_code CHAR(3) NOT NULL DEFAULT 'CNY',
  total_amount DECIMAL(20,4) NOT NULL DEFAULT 0,
  remark VARCHAR(500) NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_mom_sales_order_tenant_id (tenant_id,id),
  UNIQUE KEY uk_mom_sales_order_no (tenant_id,sales_order_no),
  KEY idx_mom_sales_order_customer_date (tenant_id,customer_code,order_date),
  KEY idx_mom_sales_order_status_due (tenant_id,order_status,requested_delivery_date),
  CONSTRAINT fk_mom_sales_order_tenant FOREIGN KEY (tenant_id) REFERENCES mom_tenant(id),
  CONSTRAINT fk_mom_sales_order_customer FOREIGN KEY (tenant_id,customer_code)
    REFERENCES mom_customer(tenant_id,customer_code),
  CONSTRAINT ck_mom_sales_order_amount CHECK (total_amount >= 0),
  CONSTRAINT ck_mom_sales_order_delivery CHECK (requested_delivery_date IS NULL OR requested_delivery_date >= order_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='MOM sales order header';

CREATE TABLE mom_sales_order_line (
  id BIGINT NOT NULL,
  tenant_id BIGINT NOT NULL,
  sales_order_id BIGINT NOT NULL,
  line_no INT NOT NULL,
  material_code VARCHAR(64) NOT NULL,
  ordered_quantity DECIMAL(20,6) NOT NULL,
  shipped_quantity DECIMAL(20,6) NOT NULL DEFAULT 0,
  unit_code VARCHAR(16) NOT NULL,
  unit_price DECIMAL(20,6) NOT NULL DEFAULT 0,
  line_amount DECIMAL(20,4) NOT NULL DEFAULT 0,
  requested_delivery_date DATE NULL,
  line_status VARCHAR(20) NOT NULL DEFAULT 'OPEN' COMMENT 'OPEN, PARTIAL_SHIPPED, SHIPPED, CLOSED',
  remark VARCHAR(500) NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_mom_sales_line_tenant_id (tenant_id,id),
  UNIQUE KEY uk_mom_sales_line_no (tenant_id,sales_order_id,line_no),
  UNIQUE KEY uk_mom_sales_line_order_line (tenant_id,sales_order_id,id),
  KEY idx_mom_sales_line_material (tenant_id,material_code),
  CONSTRAINT fk_mom_sales_line_order FOREIGN KEY (tenant_id,sales_order_id)
    REFERENCES mom_sales_order(tenant_id,id),
  CONSTRAINT fk_mom_sales_line_material FOREIGN KEY (tenant_id,material_code)
    REFERENCES mom_material(tenant_id,material_code),
  CONSTRAINT ck_mom_sales_line_quantity CHECK (ordered_quantity > 0 AND shipped_quantity >= 0 AND shipped_quantity <= ordered_quantity),
  CONSTRAINT ck_mom_sales_line_price CHECK (unit_price >= 0 AND line_amount >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='MOM sales order line';

CREATE TABLE mom_production_order (
  id BIGINT NOT NULL,
  tenant_id BIGINT NOT NULL,
  production_order_no VARCHAR(64) NOT NULL,
  source_sales_order_id BIGINT NULL,
  source_sales_order_line_id BIGINT NULL,
  product_material_code VARCHAR(64) NOT NULL,
  planned_quantity DECIMAL(20,6) NOT NULL,
  completed_quantity DECIMAL(20,6) NOT NULL DEFAULT 0,
  scrapped_quantity DECIMAL(20,6) NOT NULL DEFAULT 0,
  production_status VARCHAR(24) NOT NULL DEFAULT 'DRAFT' COMMENT 'DRAFT, RELEASED, IN_PROGRESS, COMPLETED, CANCELLED',
  planned_start_date DATE NULL,
  due_date DATE NOT NULL,
  bom_id BIGINT NULL,
  routing_id BIGINT NULL,
  lot_no VARCHAR(64) NULL,
  priority_no INT NOT NULL DEFAULT 5,
  remark VARCHAR(500) NULL,
  released_by BIGINT NULL,
  released_at DATETIME NULL,
  started_at DATETIME NULL,
  completed_at DATETIME NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_mom_production_order_tenant_id (tenant_id,id),
  UNIQUE KEY uk_mom_production_order_no (tenant_id,production_order_no),
  KEY idx_mom_production_order_status_due (tenant_id,production_status,due_date,priority_no),
  KEY idx_mom_production_order_sales (tenant_id,source_sales_order_id,source_sales_order_line_id),
  CONSTRAINT fk_mom_production_order_tenant FOREIGN KEY (tenant_id) REFERENCES mom_tenant(id),
  CONSTRAINT fk_mom_production_order_sales FOREIGN KEY (tenant_id,source_sales_order_id)
    REFERENCES mom_sales_order(tenant_id,id),
  CONSTRAINT fk_mom_production_order_sales_line FOREIGN KEY (tenant_id,source_sales_order_id,source_sales_order_line_id)
    REFERENCES mom_sales_order_line(tenant_id,sales_order_id,id),
  CONSTRAINT fk_mom_production_order_product FOREIGN KEY (tenant_id,product_material_code)
    REFERENCES mom_material(tenant_id,material_code),
  CONSTRAINT fk_mom_production_order_bom FOREIGN KEY (tenant_id,bom_id)
    REFERENCES mom_bom(tenant_id,id),
  CONSTRAINT fk_mom_production_order_routing FOREIGN KEY (tenant_id,routing_id)
    REFERENCES mom_routing(tenant_id,id),
  CONSTRAINT ck_mom_production_order_quantity CHECK (planned_quantity > 0 AND completed_quantity >= 0 AND scrapped_quantity >= 0 AND completed_quantity + scrapped_quantity <= planned_quantity),
  CONSTRAINT ck_mom_production_order_priority CHECK (priority_no BETWEEN 1 AND 9),
  CONSTRAINT ck_mom_production_order_sales_pair CHECK ((source_sales_order_id IS NULL AND source_sales_order_line_id IS NULL) OR (source_sales_order_id IS NOT NULL AND source_sales_order_line_id IS NOT NULL))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='MOM production order';

CREATE TABLE mom_work_order (
  id BIGINT NOT NULL,
  tenant_id BIGINT NOT NULL,
  work_order_no VARCHAR(64) NOT NULL,
  production_order_id BIGINT NOT NULL,
  product_material_code VARCHAR(64) NOT NULL,
  planned_quantity DECIMAL(20,6) NOT NULL,
  completed_quantity DECIMAL(20,6) NOT NULL DEFAULT 0,
  scrapped_quantity DECIMAL(20,6) NOT NULL DEFAULT 0,
  work_order_status VARCHAR(24) NOT NULL DEFAULT 'CREATED' COMMENT 'CREATED, RELEASED, IN_PROGRESS, ON_HOLD, COMPLETED, CANCELLED',
  lot_no VARCHAR(64) NULL,
  planned_start_at DATETIME NULL,
  planned_end_at DATETIME NULL,
  started_at DATETIME NULL,
  completed_at DATETIME NULL,
  assigned_team_code VARCHAR(64) NULL,
  remark VARCHAR(500) NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_mom_work_order_tenant_id (tenant_id,id),
  UNIQUE KEY uk_mom_work_order_no (tenant_id,work_order_no),
  KEY idx_mom_work_order_production (tenant_id,production_order_id),
  KEY idx_mom_work_order_status (tenant_id,work_order_status,planned_start_at),
  CONSTRAINT fk_mom_work_order_production FOREIGN KEY (tenant_id,production_order_id)
    REFERENCES mom_production_order(tenant_id,id),
  CONSTRAINT fk_mom_work_order_product FOREIGN KEY (tenant_id,product_material_code)
    REFERENCES mom_material(tenant_id,material_code),
  CONSTRAINT ck_mom_work_order_quantity CHECK (planned_quantity > 0 AND completed_quantity >= 0 AND scrapped_quantity >= 0 AND completed_quantity + scrapped_quantity <= planned_quantity)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='MOM work order';

CREATE TABLE mom_work_order_operation (
  id BIGINT NOT NULL,
  tenant_id BIGINT NOT NULL,
  work_order_id BIGINT NOT NULL,
  routing_operation_id BIGINT NULL,
  operation_no INT NOT NULL,
  operation_code VARCHAR(64) NOT NULL,
  operation_name VARCHAR(160) NOT NULL,
  work_center_code VARCHAR(64) NULL,
  standard_setup_minutes DECIMAL(12,3) NOT NULL DEFAULT 0,
  standard_run_minutes DECIMAL(12,3) NOT NULL DEFAULT 0,
  planned_quantity DECIMAL(20,6) NOT NULL,
  completed_quantity DECIMAL(20,6) NOT NULL DEFAULT 0,
  scrapped_quantity DECIMAL(20,6) NOT NULL DEFAULT 0,
  operation_status VARCHAR(24) NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING, DISPATCHED, IN_PROGRESS, COMPLETED, ON_HOLD, SKIPPED',
  started_at DATETIME NULL,
  completed_at DATETIME NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_mom_work_operation_tenant_id (tenant_id,id),
  UNIQUE KEY uk_mom_work_operation_no (tenant_id,work_order_id,operation_no),
  KEY idx_mom_work_operation_center (tenant_id,work_center_code,operation_status),
  CONSTRAINT fk_mom_work_operation_work FOREIGN KEY (tenant_id,work_order_id)
    REFERENCES mom_work_order(tenant_id,id),
  CONSTRAINT fk_mom_work_operation_routing FOREIGN KEY (tenant_id,routing_operation_id)
    REFERENCES mom_routing_operation(tenant_id,id),
  CONSTRAINT ck_mom_work_operation_minutes CHECK (standard_setup_minutes >= 0 AND standard_run_minutes >= 0),
  CONSTRAINT ck_mom_work_operation_quantity CHECK (planned_quantity > 0 AND completed_quantity >= 0 AND scrapped_quantity >= 0 AND completed_quantity + scrapped_quantity <= planned_quantity)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='MOM work order operation snapshot';

CREATE TABLE mom_work_report (
  id BIGINT NOT NULL,
  tenant_id BIGINT NOT NULL,
  report_no VARCHAR(64) NOT NULL,
  work_order_id BIGINT NOT NULL,
  work_order_operation_id BIGINT NOT NULL,
  good_quantity DECIMAL(20,6) NOT NULL,
  scrap_quantity DECIMAL(20,6) NOT NULL DEFAULT 0,
  operator_user_id BIGINT NOT NULL,
  shift_code VARCHAR(24) NOT NULL,
  reported_at DATETIME NOT NULL,
  idempotency_key VARCHAR(128) NOT NULL,
  remark VARCHAR(500) NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_mom_work_report_tenant_id (tenant_id,id),
  UNIQUE KEY uk_mom_work_report_no (tenant_id,report_no),
  UNIQUE KEY uk_mom_work_report_idempotency (tenant_id,idempotency_key),
  KEY idx_mom_work_report_operation_time (tenant_id,work_order_operation_id,reported_at),
  CONSTRAINT fk_mom_work_report_work FOREIGN KEY (tenant_id,work_order_id)
    REFERENCES mom_work_order(tenant_id,id),
  CONSTRAINT fk_mom_work_report_operation FOREIGN KEY (tenant_id,work_order_operation_id)
    REFERENCES mom_work_order_operation(tenant_id,id),
  CONSTRAINT ck_mom_work_report_quantity CHECK (good_quantity >= 0 AND scrap_quantity >= 0 AND good_quantity + scrap_quantity > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='MOM immutable shop-floor report';

