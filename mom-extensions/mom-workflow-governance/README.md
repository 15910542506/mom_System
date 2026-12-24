# MOM Workflow Governance

Reusable tenant ownership guards, operation authorization seams, transactional mutation boundaries and audit writers for Warm-Flow.

## Host wiring

Import MomWorkflowGovernanceConfiguration. The host must provide:

- WorkflowActorPermissionPolicy for operation-specific actor authorization;
- WorkflowTargetOrganizationScopeResolver based on persisted task/instance/business scope;
- WorkflowInstanceOperationPolicy for instance-level operations;
- a transaction manager sharing the datasource used by Warm-Flow and MOM audit tables.

The configuration creates the composite WorkflowOperationPolicy automatically. Do not register a competing WorkflowOperationPolicy bean. Target-user membership and organization intersection are enforced by the platform composite before WorkflowMutationBoundary invokes the mutation callback.

This module does not automatically proxy RuoYi FlwTaskServiceImpl or LiteFlow components. The host must route all mutation entry points through the boundary and provide boot-level tests for denied invocation, transaction rollback, complete batch coverage and audit atomicity. Keep production workflow mutation endpoints disabled until those tests pass.
