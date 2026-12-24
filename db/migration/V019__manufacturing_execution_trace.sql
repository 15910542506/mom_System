-- Append-only production genealogy events. Apply after V017 on MySQL 8.0.
-- Work-order/report/operation references are tenant-composite to prevent cross-tenant links.
CREATE TABLE mom_production_trace_event (
  id BIGINT NOT NULL,
  tenant_id BIGINT NOT NULL,
  event_no VARCHAR(64) NOT NULL,
  event_type VARCHAR(32) NOT NULL COMMENT 'OPERATION_DISPATCHED, WORK_REPORTED',
  work_order_id BIGINT NOT NULL,
  work_order_operation_id BIGINT NOT NULL,
  work_report_id BIGINT NULL,
  actor_user_id BIGINT NOT NULL,
  event_at DATETIME NOT NULL,
  event_summary VARCHAR(500) NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_mom_trace_event_tenant_id (tenant_id,id),
  UNIQUE KEY uk_mom_trace_event_no (tenant_id,event_no),
  KEY idx_mom_trace_event_work_order (tenant_id,work_order_id,event_at,id),
  KEY idx_mom_trace_event_operation (tenant_id,work_order_operation_id,event_at,id),
  KEY idx_mom_trace_event_report (tenant_id,work_report_id),
  CONSTRAINT fk_mom_trace_event_work_order FOREIGN KEY (tenant_id,work_order_id)
    REFERENCES mom_work_order(tenant_id,id),
  CONSTRAINT fk_mom_trace_event_operation FOREIGN KEY (tenant_id,work_order_operation_id)
    REFERENCES mom_work_order_operation(tenant_id,id),
  CONSTRAINT fk_mom_trace_event_report FOREIGN KEY (tenant_id,work_report_id)
    REFERENCES mom_work_report(tenant_id,id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci
  COMMENT='Append-only work-order operation and reporting genealogy';
