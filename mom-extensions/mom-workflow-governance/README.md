# MOM Workflow Governance

Reusable tenant ownership guards, operation authorization seams, transactional mutation boundaries and audit writers for Warm-Flow.

## Host wiring

Import MomWorkflowGovernanceConfiguration. The host must provide WorkflowActorPermissionPolicy, WorkflowTargetOrganizationScopeResolver based on persisted task/instance/business scope, WorkflowInstanceOperationPolicy, and a transaction manager sharing the datasource used by Warm-Flow and MOM audit tables.

The configuration creates the composite WorkflowOperationPolicy and WarmFlowTaskMutationGateway automatically. The gateway exposes guarded service-level methods for complete, reject, terminate, delegate/transfer/signature operations, batch reassignment and reminders.

This module does not automatically proxy RuoYi FlwTaskServiceImpl or LiteFlow components. The host must replace direct mutation calls with gateway callbacks and provide boot-level tests for denied invocation, transaction rollback, complete batch coverage and audit atomicity. Keep production workflow mutation endpoints disabled until those tests pass.
