package com.mom.workflow.governance;

import com.mom.platform.security.TenantIdentity;
import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.transaction.PlatformTransactionManager;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class MomWorkflowGovernanceConfigurationTest {
    @Test
    void configurationAlwaysWiresCompositeTargetPolicyIntoMutationBoundary() {
        JdbcDataSource dataSource = new JdbcDataSource();
        dataSource.setURL("jdbc:h2:mem:workflow_config_" + System.nanoTime());
        try (var context = new AnnotationConfigApplicationContext()) {
            context.registerBean(JdbcTemplate.class, () -> new JdbcTemplate(dataSource));
            context.registerBean(PlatformTransactionManager.class,
                () -> new DataSourceTransactionManager(dataSource));
            context.registerBean(WorkflowActorPermissionPolicy.class,
                () -> (actor, taskId, operation) -> assertEquals(7L, actor.userId()));
            context.registerBean(WorkflowTargetOrganizationScopeResolver.class,
                () -> (actor, taskId, operation) -> Set.of(1001L));
            context.registerBean(WorkflowInstanceOperationPolicy.class,
                () -> (actor, instanceId, operation) -> {});
            context.registerBean(WorkflowStartPolicy.class,
                () -> (actor, request) -> assertEquals(7L, actor.userId()));
            context.register(MomWorkflowGovernanceConfiguration.class);
            context.refresh();

            assertInstanceOf(ValidatingWorkflowOperationPolicy.class,
                context.getBean(WorkflowOperationPolicy.class));
            assertNotNull(context.getBean(WorkflowMutationBoundary.class));
            assertNotNull(context.getBean(WorkflowInstanceMutationBoundary.class));
            assertNotNull(context.getBean(WorkflowStartMutationBoundary.class));
        }
    }
}
