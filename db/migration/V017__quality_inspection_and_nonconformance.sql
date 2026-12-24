-- Tenant-scoped inspection plans, inspection lots, measured results and nonconformance disposition.
-- MySQL 8.0. Quality findings are append-only; stock/WIP disposition posting is performed by
-- a separate integration workflow and is deliberately not implied by these quality records.

CREATE TABLE mom_quality_plan (
  id BIGINT NOT NULL,
  tenant_id BIGINT NOT NULL,
  plan_code VARCHAR(64) NOT NULL,
  plan_name VARCHAR(160) NOT NULL,
  material_code VARCHAR(64) NOT NULL,
  inspection_type VARCHAR(24) NOT NULL COMMENT 'INCOMING, IN_PROCESS, FINAL',
  revision_no INT NOT NULL,
  plan_status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' COMMENT 'DRAFT, RELEASED, OBSOLETE',
  effective_from DATE NOT NULL,
  effective_to DATE NULL,
  sampling_method VARCHAR(32) NOT NULL DEFAULT 'FIXED_SAMPLE',
  remark VARCHAR(500) NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_mom_quality_plan_tenant_id (tenant_id,id),
  UNIQUE KEY uk_mom_quality_plan_revision (tenant_id,plan_code,revision_no),
  KEY idx_mom_quality_plan_effective (tenant_id,material_code,inspection_type,plan_status,effective_from,effective_to),
  CONSTRAINT fk_mom_quality_plan_tenant FOREIGN KEY (tenant_id) REFERENCES mom_tenant(id),
  CONSTRAINT fk_mom_quality_plan_material FOREIGN KEY (tenant_id,material_code) REFERENCES mom_material(tenant_id,material_code),
  CONSTRAINT ck_mom_quality_plan_revision CHECK (revision_no > 0),
  CONSTRAINT ck_mom_quality_plan_range CHECK (effective_to IS NULL OR effective_to >= effective_from)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='MOM quality inspection plan';

CREATE TABLE mom_quality_plan_characteristic (
  id BIGINT NOT NULL,
  tenant_id BIGINT NOT NULL,
  quality_plan_id BIGINT NOT NULL,
  characteristic_code VARCHAR(64) NOT NULL,
  characteristic_name VARCHAR(160) NOT NULL,
  characteristic_type VARCHAR(20) NOT NULL COMMENT 'VARIABLE, ATTRIBUTE',
  unit_code VARCHAR(16) NULL,
  lower_spec DECIMAL(20,6) NULL,
  upper_spec DECIMAL(20,6) NULL,
  sample_size INT NOT NULL,
  acceptance_number INT NOT NULL DEFAULT 0,
  sequence_no INT NOT NULL,
  inspection_method VARCHAR(160) NULL,
  required_flag TINYINT NOT NULL DEFAULT 1,
  remark VARCHAR(500) NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_mom_quality_characteristic_tenant_id (tenant_id,id),
  UNIQUE KEY uk_mom_quality_characteristic_code (tenant_id,quality_plan_id,characteristic_code),
  KEY idx_mom_quality_characteristic_sequence (tenant_id,quality_plan_id,sequence_no),
  CONSTRAINT fk_mom_quality_characteristic_plan FOREIGN KEY (tenant_id,quality_plan_id)
    REFERENCES mom_quality_plan(tenant_id,id),
  CONSTRAINT ck_mom_quality_characteristic_sample CHECK (sample_size > 0 AND acceptance_number >= 0 AND acceptance_number < sample_size),
  CONSTRAINT ck_mom_quality_characteristic_spec CHECK (lower_spec IS NULL OR upper_spec IS NULL OR lower_spec <= upper_spec),
  CONSTRAINT ck_mom_quality_characteristic_required CHECK (required_flag IN (0,1)),
  CONSTRAINT ck_mom_quality_characteristic_type CHECK (
    (characteristic_type='VARIABLE' AND unit_code IS NOT NULL AND (lower_spec IS NOT NULL OR upper_spec IS NOT NULL))
    OR (characteristic_type='ATTRIBUTE' AND lower_spec IS NULL AND upper_spec IS NULL)
  )
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='MOM inspection characteristics and acceptance criteria';

CREATE TABLE mom_inspection_lot (
  id BIGINT NOT NULL,
  tenant_id BIGINT NOT NULL,
  lot_no VARCHAR(64) NOT NULL,
  quality_plan_id BIGINT NOT NULL,
  inspection_type VARCHAR(24) NOT NULL,
  source_document_type VARCHAR(32) NOT NULL,
  source_document_no VARCHAR(64) NOT NULL,
  source_document_line_id BIGINT NULL,
  material_code VARCHAR(64) NOT NULL,
  warehouse_code VARCHAR(64) NULL,
  batch_no VARCHAR(64) NULL,
  inspection_quantity DECIMAL(20,6) NOT NULL,
  inspected_quantity INT NOT NULL DEFAULT 0 COMMENT 'Number of recorded samples',
  passed_quantity DECIMAL(20,6) NOT NULL DEFAULT 0,
  failed_quantity DECIMAL(20,6) NOT NULL DEFAULT 0,
  lot_status VARCHAR(24) NOT NULL DEFAULT 'OPEN' COMMENT 'OPEN, IN_PROGRESS, PASSED, FAILED, CLOSED',
  opened_by BIGINT NOT NULL,
  opened_at DATETIME NOT NULL,
  closed_by BIGINT NULL,
  closed_at DATETIME NULL,
  remark VARCHAR(500) NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_mom_inspection_lot_tenant_id (tenant_id,id),
  UNIQUE KEY uk_mom_inspection_lot_no (tenant_id,lot_no),
  KEY idx_mom_inspection_lot_source (tenant_id,source_document_type,source_document_no),
  KEY idx_mom_inspection_lot_status (tenant_id,lot_status,opened_at),
  CONSTRAINT fk_mom_inspection_lot_plan FOREIGN KEY (tenant_id,quality_plan_id)
    REFERENCES mom_quality_plan(tenant_id,id),
  CONSTRAINT fk_mom_inspection_lot_material FOREIGN KEY (tenant_id,material_code)
    REFERENCES mom_material(tenant_id,material_code),
  CONSTRAINT fk_mom_inspection_lot_warehouse FOREIGN KEY (tenant_id,warehouse_code)
    REFERENCES mom_warehouse(tenant_id,warehouse_code),
  CONSTRAINT ck_mom_inspection_lot_quantity CHECK (inspection_quantity > 0 AND inspected_quantity >= 0 AND passed_quantity >= 0 AND failed_quantity >= 0),
  CONSTRAINT ck_mom_inspection_lot_type CHECK (inspection_type IN ('INCOMING','IN_PROCESS','FINAL'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='MOM inspection lot';

CREATE TABLE mom_inspection_result (
  id BIGINT NOT NULL,
  tenant_id BIGINT NOT NULL,
  inspection_lot_id BIGINT NOT NULL,
  characteristic_id BIGINT NOT NULL,
  sample_no INT NOT NULL,
  measured_value DECIMAL(20,6) NULL,
  attribute_result VARCHAR(8) NULL COMMENT 'PASS, FAIL',
  result_status VARCHAR(8) NOT NULL COMMENT 'PASS, FAIL',
  inspector_user_id BIGINT NOT NULL,
  inspected_at DATETIME NOT NULL,
  remark VARCHAR(500) NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_mom_inspection_result_tenant_id (tenant_id,id),
  UNIQUE KEY uk_mom_inspection_result_sample (tenant_id,inspection_lot_id,characteristic_id,sample_no),
  KEY idx_mom_inspection_result_characteristic (tenant_id,characteristic_id,result_status),
  CONSTRAINT fk_mom_inspection_result_lot FOREIGN KEY (tenant_id,inspection_lot_id)
    REFERENCES mom_inspection_lot(tenant_id,id),
  CONSTRAINT fk_mom_inspection_result_characteristic FOREIGN KEY (tenant_id,characteristic_id)
    REFERENCES mom_quality_plan_characteristic(tenant_id,id),
  CONSTRAINT ck_mom_inspection_result_sample CHECK (sample_no > 0),
  CONSTRAINT ck_mom_inspection_result_status CHECK (result_status IN ('PASS','FAIL')),
  CONSTRAINT ck_mom_inspection_result_attribute CHECK (attribute_result IS NULL OR attribute_result IN ('PASS','FAIL'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='Immutable inspection sample result';

CREATE TABLE mom_nonconformance (
  id BIGINT NOT NULL,
  tenant_id BIGINT NOT NULL,
  ncr_no VARCHAR(64) NOT NULL,
  inspection_lot_id BIGINT NOT NULL,
  defect_code VARCHAR(64) NOT NULL,
  severity VARCHAR(16) NOT NULL COMMENT 'MINOR, MAJOR, CRITICAL',
  defect_quantity DECIMAL(20,6) NOT NULL,
  disposition VARCHAR(24) NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING, REWORK, USE_AS_IS, REJECT, RETURN_TO_SUPPLIER',
  ncr_status VARCHAR(20) NOT NULL DEFAULT 'OPEN' COMMENT 'OPEN, DISPOSITIONED, CLOSED',
  opened_by BIGINT NOT NULL,
  opened_at DATETIME NOT NULL,
  disposition_by BIGINT NULL,
  disposition_at DATETIME NULL,
  closed_by BIGINT NULL,
  closed_at DATETIME NULL,
  remark VARCHAR(500) NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_mom_nonconformance_tenant_id (tenant_id,id),
  UNIQUE KEY uk_mom_nonconformance_no (tenant_id,ncr_no),
  KEY idx_mom_nonconformance_lot (tenant_id,inspection_lot_id,ncr_status),
  CONSTRAINT fk_mom_nonconformance_lot FOREIGN KEY (tenant_id,inspection_lot_id)
    REFERENCES mom_inspection_lot(tenant_id,id),
  CONSTRAINT ck_mom_nonconformance_quantity CHECK (defect_quantity > 0),
  CONSTRAINT ck_mom_nonconformance_severity CHECK (severity IN ('MINOR','MAJOR','CRITICAL')),
  CONSTRAINT ck_mom_nonconformance_disposition CHECK (disposition IN ('PENDING','REWORK','USE_AS_IS','REJECT','RETURN_TO_SUPPLIER'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='MOM nonconformance record';

CREATE TABLE mom_quality_disposition_history (
  id BIGINT NOT NULL,
  tenant_id BIGINT NOT NULL,
  nonconformance_id BIGINT NOT NULL,
  previous_disposition VARCHAR(24) NOT NULL,
  new_disposition VARCHAR(24) NOT NULL,
  actor_user_id BIGINT NOT NULL,
  action_at DATETIME NOT NULL,
  reason VARCHAR(500) NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_mom_quality_disposition_tenant_id (tenant_id,id),
  KEY idx_mom_quality_disposition_ncr (tenant_id,nonconformance_id,action_at),
  CONSTRAINT fk_mom_quality_disposition_ncr FOREIGN KEY (tenant_id,nonconformance_id)
    REFERENCES mom_nonconformance(tenant_id,id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='Append-only quality disposition history';
