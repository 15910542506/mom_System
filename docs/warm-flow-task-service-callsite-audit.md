# Warm-Flow task service call-site audit

## Pinned source and scope

Audited against RuoYi-Vue-Plus submodule commit `835246ebeb7b70ee9b5c9b8dd20c935f736be4d2`:
- `ruoyi-modules/ruoyi-workflow/src/main/java/org/dromara/workflow/controller/FlwTaskController.java`
- `ruoyi-modules/ruoyi-workflow/src/main/java/org/dromara/workflow/service/IFlwTaskService.java`
- `ruoyi-modules/ruoyi-workflow/src/main/java/org/dromara/workflow/service/impl/FlwTaskServiceImpl.java`

This is a source-level audit, not a claim that runtime interception is installed.

## Verified service call sites

| Service method | Transaction / engine behavior | Required guard and policy |
|---|---|---|
| `completeTask(CompleteTaskBo)` | `@Transactional`, `@Lock4j`; delegates the entire operation to LiteFlow chain `completeTaskChain`. | Extract `taskId` from the pinned DTO; require current active assignment (or a separately modelled operation authority) before LiteFlow executes. Audit success in the same transaction. Audit the LiteFlow component path as a separate internal entry point if it can be invoked independently. |
| `backProcess(BackProcessBo)` | `@Transactional`; reads task/instance then calls `FlowEngine.workflow().reject`. | Guard task ownership and current actor's reject authority before the first engine read/mutation; do not treat mere task visibility as reject permission. |
| `terminationTask(FlowTerminationBo)` | `@Transactional`; loads task and instance then calls engine terminate. | Guard task ownership and enforce initiator/manager/tenant-admin policy before engine operation. |
| `taskOperation(TaskOperationBo, String)` | `@Transactional`; delegates to LiteFlow chain `taskOperationChain`. | Validate task ownership and operation-specific delegate/transfer/add-signature/reduction-signature policy before chain execution. Do not infer the operation permission from task assignment alone. |
| `updateAssignee(Collection<Long>, String)` | `@Transactional`; queries IDs, deletes assignee rows, then batch inserts a new assignee. | Call `requireTasksInCurrentTenant` on the complete ID set before querying/deleting; require tenant workflow-admin permission; validate target user is an active member of the same tenant. |
| `urgeTask(FlowUrgeTaskBo)` | No transaction annotation; calls `currentTaskAllUser` and sends reminders. | Validate the complete task ID set before resolving recipients; require a defined reminder policy. Do not allow invalid/foreign IDs to be silently skipped in a mixed batch. |
| `currentTaskAllUser(List<Long>)` | Iterates IDs, loads each task and invokes `checkTaskReadAccess`; silently skips missing IDs. | Add an all-or-nothing tenant batch check at the public boundary before recipient lookup; keep read policy distinct from mutation policy. |
| `selectById(Long)` | Reads task, invokes `checkTaskReadAccess`, then resolves instance and definition. | Keep existing user/permission read check but add explicit tenant-chain guard before returning details. |
| `getBackTaskNode(Long, String)` | Reads task, then definition/node/history/instance data. | Require tenant ownership of task and related instance/definition before graph/history traversal. |
| `getNextNodeList(FlowNextNodeBo)` | Resolves next nodes using DTO-provided workflow context. | Verify every ID-bearing DTO reference (task/instance/definition as applicable) against tenant ownership before node resolution. |
| `selectByIdList(Collection<Long>)` | Performs an `IN` query and returns only rows found. | Never use returned row count as authorization; compare the entire requested set first. |
| `selectHisTaskById`, `selectByInstId(s)`, `isTaskEnd`, `getByNodeCode` | Reusable internal query methods. | Keep these behind guarded service operations; review direct callers such as LiteFlow components, listeners, timers and business services. |

## Concrete findings

1. **Batch partial-coverage hazard:** `updateAssignee` returns false only for an empty collection. For a non-empty mixed or partly nonexistent ID set, `selectByIdList` may return a subset and the method proceeds to delete/reassign rows for that subset. This is why the full-set guard must run before the query and mutation.
2. **Reminder partial-coverage hazard:** `urgeTask` delegates to `currentTaskAllUser`, which skips null and nonexistent IDs and may return recipients for only part of the submitted batch. A tenant boundary must reject the entire set before notification fan-out.
3. **LiteFlow boundary:** `completeTask` and `taskOperation` are orchestration wrappers; their actual mutation logic lives in named LiteFlow chains. Securing only the MVC controller is insufficient if chain components have other callers. The chain definitions and every component entry point must be inventoried before adding a production interceptor.
4. **Existing read permission is not tenant proof:** `checkTaskReadAccess` accepts super-admin or workflow list/edit permission and otherwise checks task assignment/initiator/copy relationships. The audited method does not itself prove that task, instance, definition and assignee rows all carry the current MOM tenant.
5. **Transaction boundary:** mutating methods above generally use `@Transactional(rollbackFor = Exception.class)`, but the current reusable guard is not yet wired into these methods. A future adapter must execute guard, engine mutation and successful audit within the same transaction. Do not add a controller-only JDBC check and claim atomic authorization/audit.

## Safe integration sequence

1. Add a host-side service decorator/interceptor around the pinned `IFlwTaskService` mutation methods, but only after proving advisor ordering places the guard inside the service transaction and before target invocation.
2. Explicitly cover LiteFlow chain components and non-MVC callers; reject invocation without a trusted tenant context.
3. Apply all-or-nothing batch checks to `updateAssignee` and `urgeTask`; add same-tenant target-member validation for reassignment.
4. Add operation-specific policy checks for complete, reject, terminate and task-operation variants.
5. Write success audit in the same transaction and verify audit failure rolls back engine state.
6. Add host-level tests proving guard-before-mutation, mixed-batch rejection, tenant mismatch, user-policy denial and audit rollback.

## Release status

The repository currently contains reusable ownership guards and this source audit, but no host boot module or verified decorator/interceptor wiring to the pinned service and LiteFlow components. Keep production workflow routes disabled until the integration and host-level tests above are complete.
