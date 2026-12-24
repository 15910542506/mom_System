-- Transaction-scoped serialization rows for inventory movement idempotency keys.
-- Rows are deleted in the same transaction after the movement ledger is written.
CREATE TABLE mom_inventory_idempotency_lock (
  id BIGINT NOT NULL,
  tenant_id BIGINT NOT NULL,
  idempotency_key VARCHAR(128) NOT NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_mom_inventory_idempotency_lock_key (tenant_id, idempotency_key),
  CONSTRAINT fk_mom_inventory_idempotency_lock_tenant
    FOREIGN KEY (tenant_id) REFERENCES mom_tenant(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci
  COMMENT='Short-lived transaction locks for inventory movement idempotency';
