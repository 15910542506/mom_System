-- MOM workflow action audit. Append-only by application policy.
CREATE TABLE IF NOT EXISTS mom_wf_action_log (
    id BIGINT NOT NULL AUTO_INCREMENT,
    tenant_id BIGINT NOT NULL,
    task_id BIGINT NOT NULL,
    actor_user_id BIGINT NOT NULL,
    action_code VARCHAR(64) NOT NULL,
    outcome VARCHAR(24) NOT NULL,
    trace_id VARCHAR(64) NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_mom_wf_action_tenant_task_time (tenant_id, task_id, created_at),
    KEY idx_mom_wf_action_tenant_actor_time (tenant_id, actor_user_id, created_at),
    UNIQUE KEY uk_mom_wf_action_tenant_trace (tenant_id, trace_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='MOM workflow action audit';
