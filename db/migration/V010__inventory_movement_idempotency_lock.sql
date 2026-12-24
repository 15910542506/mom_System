-- Serialize requests that share a tenant-scoped inventory idempotency key.
-- The unique row lock is held until the stock update and transaction ledger insert commit.
CREATE TABLE mom_inventory_idempotency_lock (
  id BIGINT NOT NULL,
  tenant_id BIGINT NOT NULL,
  idempotency_key VARCHAR(128) NOT NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_mom_inventory_idempotency_lock (tenant_id, idempotency_key),
  CONSTRAINT fk_mom_inventory_idempotency_lock_tenant
    FOREIGN KEY (tenant_id) REFERENCES mom_tenant(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci
  COMMENT='MOM inventory movement idempotency serialization';
