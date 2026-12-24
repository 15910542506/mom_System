-- A workflow start has no instance/task identifier until the engine mutation completes.
-- Record the authorized creation intent by tenant, business identity and trace ID instead.
CREATE TABLE mom_wf_start_action_log (
    id BIGINT NOT NULL AUTO_INCREMENT,
    tenant_id BIGINT NOT NULL,
    actor_user_id BIGINT NOT NULL,
    definition_id BIGINT NOT NULL,
    business_key VARCHAR(128) NOT NULL,
    business_id VARCHAR(128) NOT NULL,
    initial_assignee_count INT NOT NULL,
    outcome VARCHAR(24) NOT NULL,
    trace_id VARCHAR(64) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_mom_wf_start_tenant_trace (tenant_id, trace_id),
    KEY idx_mom_wf_start_tenant_business (tenant_id, business_key, business_id, created_at),
    KEY idx_mom_wf_start_tenant_definition (tenant_id, definition_id, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
