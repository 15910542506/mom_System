package com.mom.workflow.governance;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

@Configuration(proxyBeanMethods = false)
public class MomWorkflowGovernanceConfiguration {
    @Bean WorkflowOwnershipGuard workflowOwnershipGuard(JdbcTemplate jdbc) { return new WorkflowOwnershipGuard(jdbc); }
    @Bean JdbcWorkflowTargetUserValidator jdbcWorkflowTargetUserValidator(JdbcTemplate jdbc) { return new JdbcWorkflowTargetUserValidator(jdbc); }
    @Bean WorkflowActionAuditWriter workflowActionAuditWriter(JdbcTemplate jdbc) { return new WorkflowActionAuditWriter(jdbc); }
    @Bean WorkflowOperationPolicy workflowOperationPolicy(WorkflowActorPermissionPolicy actorPermissions,
            JdbcWorkflowTargetUserValidator targetValidator, WorkflowTargetOrganizationScopeResolver scopeResolver) {
        return new ValidatingWorkflowOperationPolicy(actorPermissions, targetValidator, scopeResolver);
    }
    @Bean WorkflowStartMutationBoundary workflowStartMutationBoundary(PlatformTransactionManager manager,
            WorkflowStartPolicy policy, WorkflowActionAuditWriter audit) {
        return new WorkflowStartMutationBoundary(new TransactionTemplate(manager), policy, audit);
    }
    @Bean WorkflowInstanceMutationBoundary workflowInstanceMutationBoundary(PlatformTransactionManager manager,
            WorkflowOwnershipGuard ownership, WorkflowInstanceOperationPolicy policy, WorkflowActionAuditWriter audit) {
        return new WorkflowInstanceMutationBoundary(new TransactionTemplate(manager), ownership, policy, audit);
    }
    @Bean WorkflowMutationBoundary workflowMutationBoundary(PlatformTransactionManager manager,
            WorkflowOwnershipGuard ownership, WorkflowOperationPolicy policy, WorkflowActionAuditWriter audit) {
        return new WorkflowMutationBoundary(new TransactionTemplate(manager), ownership, policy, audit);
    }
    @Bean WarmFlowTaskMutationGateway warmFlowTaskMutationGateway(WorkflowMutationBoundary boundary) {
        return new WarmFlowTaskMutationGateway(boundary);
    }
}
