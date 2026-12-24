# Workflow service-layer security integration

## Scope

Warm-Flow SQL tenant predicates are a necessary but insufficient boundary. The engine exposes ID-based task, instance, definition, history and copy operations. Before any operation, MOM must verify the complete ownership chain and, for task actions, the current user's active assignment.

## Warm-Flow schema relationships

The pinned upstream 2.1.1 MySQL DDL defines tenant_id VARCHAR(40) on flow_task, flow_instance, flow_definition, flow_his_task and flow_user. A live task joins its instance and definition. The assignee relation is flow_user.associated = flow_task.id, with types 1/2/3 for approver/transfer/delegate permissions. Copy recipients use type 4 and associate to flow_his_task.id.

## MOM-owned guard

`mom-workflow-governance` provides:

- `WorkflowOwnershipGuard`: tenant-safe checks for task, instance, definition, history and copy recipient; task action additionally checks user assignment.
- Batch authorization: `requireTasksInCurrentTenant` and `requireTasksAssignedToCurrentUser` validate the complete distinct ID set in one query and reject empty, missing, foreign-tenant or unauthorized batches before the caller mutates anything. The caller must invoke authorization before entering its mutation loop and must not catch-and-continue per ID.
- `WorkflowActionAuditWriter`: writes tenant/actor/task/action/outcome/trace metadata to `mom_wf_action_log`.
- `MomWorkflowGovernanceConfiguration`: exposes both as Spring beans when imported by the host.

The guard uses parameterized JDBC with explicit tenant predicates on every joined tenant-owned table. This is deliberate defense in depth because JDBC calls do not pass through MyBatis-Plus tenant interceptors. Foreign-tenant and missing IDs produce the same denial to avoid resource enumeration.

## Integration contract and release gate

The RuoYi host must call the guard in all controller/service entry points before calling Warm-Flow engine methods. The integration inventory includes task page/detail, task complete, transfer/delegate/signature changes, reject/back, termination, urge, instance page/detail/progress/cancel/restart, definition read/start/publish, history detail and copy detail. A service action must execute the guard and engine mutation in one transaction; write the action audit in that same transaction.

A current user may not be authorized for every operation simply because they have a flow_user row. Add an operation-specific policy for manager, initiator, candidate group and delegated authority; do not broaden the basic task-assignee check to accommodate all operations.

## Migration

Apply `V004__workflow_action_audit.sql` after V001-V003. The table is tenant-scoped and must be protected by the existing mom_* tenant policy. Do not enable production workflow endpoints until host call sites and MockMvc tests prove that every ID-based operation is guarded.
