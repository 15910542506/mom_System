# Pinned Warm-Flow service mutation inventory

Baseline: RuoYi-Vue-Plus submodule commit
`835246ebeb7b70ee9b5c9b8dd20c935f736be4d2`.

This inventory is based on the pinned `IFlwTaskService` and
`FlwTaskServiceImpl`. It is a host integration checklist, not evidence that
the upstream service has already been replaced or runtime-protected.

## Direct service mutation paths

| Service method | Observed mutation path | Required MOM boundary |
|---|---|---|
| `completeTask(CompleteTaskBo)` | `LiteFlowUtils.execute(COMPLETE_TASK_CHAIN, ...)` | Enter `WarmFlowTaskMutationGateway.complete` before LiteFlow execution; overwrite/reject client-populatable `handler` using authenticated MOM actor |
| `backProcess(BackProcessBo)` | `FlowEngine.workflow().reject(command)` | `reject` before any task/instance reads used for mutation; preserve service transaction |
| `terminationTask(FlowTerminationBo)` | `FlowEngine.workflow().terminate(command)` | `terminate` before engine mutation |
| `taskOperation(TaskOperationBo, String)` | `LiteFlowUtils.execute(TASK_OPERATION_CHAIN, ...)` | Map only pinned operation codes, strictly parse every target ID, enter `taskOperation` before chain execution |
| `updateAssignee(Collection<Long>, String)` | Selects existing tasks, deletes user associations, inserts new associations | `updateAssignee` with the complete submitted task ID set before select/delete; never authorize only the subset returned by a query |
| `urgeTask(FlowUrgeTaskBo)` | Resolves current task users and dispatches reminders | `urge` with the complete submitted task ID set before resolving recipients or sending any message |
| `setCopy(Task, List<FlowCopyBo>)` | Calls `taskService.copy`, then dispatches copy messages | Add a dedicated guarded copy operation; validate task ownership and every copy recipient as active same-tenant members before the engine write; use transactional outbox for message delivery |
| `startWorkFlow(StartProcessBo)` | Executes `START_PROCESS_CHAIN` | Treat as a workflow-instance/task creation boundary; validate tenant, definition availability, business ownership and all resolved initial assignees before chain execution |
| `getNextNodeList(FlowNextNodeBo)` | Calls `taskService.addTask` while constructing the preview result | This is not read-only: remove task creation from preview or move it behind a dedicated guarded mutation boundary. A preview endpoint must not persist tasks |

## Additional indirect paths

- Review all LiteFlow components in `completeTaskChain`,
  `taskOperationChain`, and `startProcessChain`. Each component must be
  safe when invoked from a job, listener, another service, or test without
  the MVC controller.
- Search all callers of `FlowEngine.workflow().reject/terminate`,
  `FlowEngine.userService().deleteByTaskIds/saveBatch`,
  `taskService.copy`, `taskService.addTask`, and LiteFlow chain execution.
- Review workflow instance deletion separately through
  `WorkflowInstanceMutationBoundary`.
- Reminder/copy message delivery must not escape a database transaction and
  then survive a rollback. Prefer a transactional outbox with idempotent
  dispatch.

## Integration sequence

1. Implement host-side service replacement/decorator for the pinned
   `IFlwTaskService`; do not modify the pinned submodule implicitly.
2. Route all mutation methods through MOM boundaries before any partial query,
   delete, insert, engine call, or external message dispatch.
3. Add dedicated gateway operations for copy and workflow start, and remove
   persistent writes from the node-preview path.
4. Verify all target identities against active tenant membership and
   persisted organization/business scope. Client-supplied identity and scope
   fields are never authorization evidence.
5. Verify the same transaction manager and datasource cover Warm-Flow writes
   and MOM audit/outbox records.
6. Add host-level tests proving every public and indirect invocation path is
   guarded, cross-tenant and partial-batch requests fail closed, and audit
   failure rolls back engine/database mutations.
7. Keep production workflow mutation endpoints disabled until these tests
   pass. A reusable gateway or mapper alone does not establish runtime
   coverage.

## Known status

The MOM governance module currently provides guarded primitives for complete,
reject, terminate, task operations, batch reassignment and urge. The pinned
upstream `FlwTaskServiceImpl` has not been replaced by this root-repository
change. Copy, start, and preview-task creation require additional design and
implementation. No claim of complete runtime integration is made.
