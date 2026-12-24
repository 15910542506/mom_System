# Pinned Warm-Flow start and preview integration audit

## Source baseline

This audit is against the RuoYi-Vue-Plus submodule pinned at
`835246ebeb7b70ee9b5c9b8dd20c935f736be4d2` (RuoYi-Vue-Plus 6.1.0).

Relevant upstream files:

- `ruoyi-workflow/.../service/impl/FlwTaskServiceImpl.java`
- `ruoyi-workflow/.../domain/bo/StartProcessBo.java`
- `ruoyi-workflow/.../domain/context/StartProcessContext.java`
- `ruoyi-workflow/.../liteflow/start/StartPrepareRequestComponent.java`
- `ruoyi-workflow/.../liteflow/start/StartExistsComponent.java`
- `ruoyi-workflow/.../liteflow/start/StartPrepareInstanceComponent.java`
- `ruoyi-workflow/.../liteflow/start/StartExecuteComponent.java`
- `ruoyi-workflow/.../liteflow/start/StartResumeComponent.java`
- `ruoyi-workflow/.../controller/FlwTaskController.java`

## Start call path and security requirements

1. `POST /workflow/task/startWorkFlow` accepts `StartProcessBo` and calls
   `IFlwTaskService.startWorkFlow`.
2. `FlwTaskServiceImpl.startWorkFlow` opens a Spring transaction, takes a lock keyed
   by `flowCode + businessId`, creates `StartProcessContext`, and executes
   LiteFlow chain `startProcessChain`.
3. `StartPrepareRequestComponent` copies businessId, variables and bizExt into the
   context; adds initiator, initiator department and businessId variables; then looks
   up an existing `FlowInstance` by businessId.
4. `StartExistsComponent` branches between new creation and resume. This means the
   guarded start policy must explicitly validate both a new definition start and an
   existing-instance resume; a resume is still a write (variable merge, instance
   update and business extension upsert).
5. New creation uses `StartPrepareInstanceComponent` to resolve the published
   definition by `flowCode`, then `StartExecuteComponent` calls
   `FlowEngine.workflow().start`, persists business extension data and returns
   instance/task IDs. Resume uses `StartResumeComponent` and updates the existing
   instance and business extension.
6. `StartProcessBo` has `businessId`, `flowCode`, optional `handler`,
   `variables` and `bizExt`; it does not carry a trusted definition ID or a
   complete resolved initial-assignee set. The host must resolve the effective
   definition and initial handlers server-side from the published definition,
   handler override and variables, then pass the verified identity/scope to
   `WorkflowStartPolicy`. Never trust client-supplied handler or variables as
   authorization evidence.
7. The existing-instance lookup shown in the pinned component is by businessId.
   Tenant filtering must be verified on the actual mapper path and the policy must
   independently reject a cross-tenant or mismatched business/definition instance.
   Do not assume that the service-level lock provides tenant isolation.

## Preview endpoint is not read-only

`POST /workflow/task/getNextNodeList` calls `IFlwTaskService.getNextNodeList`.
After computing candidate nodes, the pinned implementation invokes
`taskService.addTask(node, instance, definition, ...)` for each candidate to
evaluate assignee permissions. That call may persist task rows. The endpoint is
therefore not safe to expose as a read-only preview under its current implementation.

Required remediation before enabling the endpoint:

- Replace task creation with a pure candidate/assignee-resolution API that does not
  insert task, user-association or history rows.
- If the upstream engine cannot provide pure resolution, implement a dedicated
  in-memory evaluator using definition/node metadata and the permission resolver.
- Add integration tests that snapshot task, user-association and history table counts
  before/after preview, including success and exception paths; all counts must remain
  unchanged.
- Keep the endpoint disabled until the zero-write property is proven against the
  pinned engine and actual database.

## Integration gate

The new `WorkflowStartMutationBoundary` is a reusable guard seam, not an automatic
replacement for `FlwTaskServiceImpl` or LiteFlow components. A MOM host must route
the service entry and all alternate/direct chain invocations through it, preserve
the upstream transaction and lock semantics, resolve the actual assignees server-side,
and test denied starts, resume ownership, rollback, duplicate submissions and audit
atomicity. Production start and preview endpoints remain disabled until these tests
pass.
