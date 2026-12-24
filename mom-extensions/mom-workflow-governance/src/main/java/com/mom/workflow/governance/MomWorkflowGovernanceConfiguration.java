package com.mom.workflow.governance;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

@Configuration(proxyBeanMethods = false)
public class MomWorkflowGovernanceConfiguration {

    @Bean
    WorkflowOwnershipGuard workflowOwnershipGuard(JdbcTemplate jdbcTemplate) {
        return new WorkflowOwnershipGuard(jdbcTemplate);
    }

    @Bean
    JdbcWorkflowTargetUserValidator jdbcWorkflowTargetUserValidator(JdbcTemplate jdbcTemplate) {
        return new JdbcWorkflowTargetUserValidator(jdbcTemplate);
    }

    @Bean
    WorkflowActionAuditWriter workflowActionAuditWriter(JdbcTemplate jdbcTemplate) {
        return new WorkflowActionAuditWriter(jdbcTemplate);
    }

    /**
     * The host must provide a WorkflowOperationPolicy bean and a transaction
     * manager backed by the same datasource as Warm-Flow and the audit table.
     */
    /**
     * Instance deletion is deliberately separate from task ownership. The host must
     * supply an instance-level policy implementation before this boundary is usable.
     */
    @Bean
    WorkflowInstanceMutationBoundary workflowInstanceMutationBoundary(
        PlatformTransactionManager transactionManager,
        WorkflowOwnershipGuard ownership,
        WorkflowInstanceOperationPolicy policy,
        WorkflowActionAuditWriter audit
    ) {
        return new WorkflowInstanceMutationBoundary(
            new TransactionTemplate(transactionManager), ownership, policy, audit);
    }

    @Bean
    WorkflowMutationBoundary workflowMutationBoundary(
        PlatformTransactionManager transactionManager,
        WorkflowOwnershipGuard ownership,
        WorkflowOperationPolicy policy,
        WorkflowActionAuditWriter audit
    ) {
        return new WorkflowMutationBoundary(
            new TransactionTemplate(transactionManager), ownership, policy, audit);
    }
}
