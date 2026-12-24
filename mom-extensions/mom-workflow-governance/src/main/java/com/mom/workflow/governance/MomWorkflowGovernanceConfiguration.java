package com.mom.workflow.governance;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;

@Configuration(proxyBeanMethods = false)
public class MomWorkflowGovernanceConfiguration {

    @Bean
    WorkflowOwnershipGuard workflowOwnershipGuard(JdbcTemplate jdbcTemplate) {
        return new WorkflowOwnershipGuard(jdbcTemplate);
    }

    @Bean
    WorkflowActionAuditWriter workflowActionAuditWriter(JdbcTemplate jdbcTemplate) {
        return new WorkflowActionAuditWriter(jdbcTemplate);
    }
}
