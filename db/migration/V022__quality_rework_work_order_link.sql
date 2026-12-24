-- Rework work orders are tenant-linked to the source NCR and parent work order.
-- Rework orders copy the parent routing snapshot from the failed operation onward.
ALTER TABLE mom_work_order
  ADD COLUMN work_order_type VARCHAR(16) NOT NULL DEFAULT 'NORMAL' AFTER work_order_no,
  ADD COLUMN parent_work_order_id BIGINT NULL AFTER production_order_id,
  ADD COLUMN rework_source_ncr_id BIGINT NULL AFTER parent_work_order_id,
  ADD UNIQUE KEY uk_mom_work_order_rework_ncr (tenant_id,rework_source_ncr_id),
  ADD KEY idx_mom_work_order_parent (tenant_id,parent_work_order_id),
  ADD CONSTRAINT fk_mom_work_order_parent FOREIGN KEY (tenant_id,parent_work_order_id)
    REFERENCES mom_work_order(tenant_id,id),
  ADD CONSTRAINT fk_mom_work_order_rework_ncr FOREIGN KEY (tenant_id,rework_source_ncr_id)
    REFERENCES mom_nonconformance(tenant_id,id),
  ADD CONSTRAINT ck_mom_work_order_type CHECK (
    (work_order_type='NORMAL' AND rework_source_ncr_id IS NULL)
    OR (work_order_type='REWORK' AND rework_source_ncr_id IS NOT NULL)
  );
