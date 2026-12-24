-- Instance-level workflow actions must be auditable without a fabricated task_id.
ALTER TABLE mom_wf_action_log
    MODIFY COLUMN task_id BIGINT NULL,
    ADD COLUMN instance_id BIGINT NULL AFTER task_id,
    ADD KEY idx_mom_wf_action_tenant_instance_time (tenant_id, instance_id, created_at);

-- Existing V004 rows remain task-scoped (instance_id NULL). New instance-scoped rows
-- have task_id NULL and a positive instance_id populated by WorkflowActionAuditWriter.
