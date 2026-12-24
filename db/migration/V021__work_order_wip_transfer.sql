-- Operation-to-operation WIP transfers. Posted transfers are immutable ledger events.
-- A source operation can only transfer quantity already reported good and not transferred before.
CREATE TABLE mom_work_order_wip_transfer (
  id BIGINT NOT NULL,
  tenant_id BIGINT NOT NULL,
  transfer_no VARCHAR(64) NOT NULL,
  idempotency_key VARCHAR(128) NOT NULL,
  work_order_id BIGINT NOT NULL,
  from_operation_id BIGINT NOT NULL,
  to_operation_id BIGINT NOT NULL,
  transfer_quantity DECIMAL(20,6) NOT NULL,
  transfer_status VARCHAR(16) NOT NULL DEFAULT 'POSTED' COMMENT 'POSTED, REVERSED',
  actor_user_id BIGINT NOT NULL,
  transferred_at DATETIME NOT NULL,
  remark VARCHAR(500) NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_mom_wip_transfer_tenant_id (tenant_id,id),
  UNIQUE KEY uk_mom_wip_transfer_no (tenant_id,transfer_no),
  UNIQUE KEY uk_mom_wip_transfer_idempotency (tenant_id,idempotency_key),
  KEY idx_mom_wip_transfer_source (tenant_id,work_order_id,from_operation_id,transferred_at),
  KEY idx_mom_wip_transfer_target (tenant_id,work_order_id,to_operation_id,transferred_at),
  CONSTRAINT fk_mom_wip_transfer_work FOREIGN KEY (tenant_id,work_order_id)
    REFERENCES mom_work_order(tenant_id,id),
  CONSTRAINT fk_mom_wip_transfer_from_operation FOREIGN KEY (tenant_id,work_order_id,from_operation_id)
    REFERENCES mom_work_order_operation(tenant_id,work_order_id,id),
  CONSTRAINT fk_mom_wip_transfer_to_operation FOREIGN KEY (tenant_id,work_order_id,to_operation_id)
    REFERENCES mom_work_order_operation(tenant_id,work_order_id,id),
  CONSTRAINT ck_mom_wip_transfer_distinct CHECK (from_operation_id <> to_operation_id),
  CONSTRAINT ck_mom_wip_transfer_quantity CHECK (transfer_quantity > 0),
  CONSTRAINT ck_mom_wip_transfer_status CHECK (transfer_status IN ('POSTED','REVERSED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='Work-in-process operation transfer ledger';
