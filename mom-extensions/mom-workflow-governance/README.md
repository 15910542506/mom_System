# MOM Workflow Governance

Reusable tenant ownership guards, operation authorization seams, transactional mutation boundaries and audit writers for Warm-Flow.

## Host wiring

Import MomWorkflowGovernanceConfiguration. The host must provide WorkflowActorPermissionPolicy, WorkflowTargetOrganizationScopeResolver based on persisted task/instance/business scope, WorkflowInstanceOperationPolicy, and a transaction manager sharing the datasource used by Warm-Flow and MOM audit tables.

The configuration creates the composite WorkflowOperationPolicy and WarmFlowTaskMutationGateway automatically. The gateway exposes guarded service-level methods for complete, reject, terminate, delegate/transfer/signature operations, copy, batch reassignment and reminders.

Copy recipients must be supplied as the complete recipient set and are checked by the composite policy for active same-tenant membership and intersection with the persisted task organization scope before the engine copy write. The host must dispatch copy notifications through a transactional outbox (or an equivalent after-commit mechanism); direct external message delivery inside a transaction is not rollback-safe.

This module does not automatically proxy RuoYi FlwTaskServiceImpl or LiteFlow components. The host must replace direct mutation calls with gateway callbacks and provide boot-level tests for denied invocation, transaction rollback, complete batch coverage and audit atomicity. Keep production workflow mutation endpoints disabled until those tests pass.

Workflow start uses a separate WorkflowStartMutationBoundary because no task or instance ID exists before the engine creates the first task. The host must provide WorkflowStartPolicy and validate definition availability, business-record tenant ownership/actor authority, and every initial assignee's active membership and organization scope. V006 stores a trace-keyed start audit using tenant, definition, business identity and assignee count; it does not fabricate an instance/task ID. Route every start entry point through this boundary and keep direct upstream start calls disabled until boot-level coverage proves this wiring.

The pinned upstream node-preview method currently calls taskService.addTask; remove that persistent write from preview before exposing it as a read-only endpoint. See [pinned start and preview audit](../docs/pinned-warm-flow-start-and-preview-audit.md) for the exact start chain, resume path and required zero-write tests.
