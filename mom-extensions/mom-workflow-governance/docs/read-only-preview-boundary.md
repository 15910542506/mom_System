# Read-only workflow preview boundary

The pinned RuoYi-Vue-Plus 6.1.0 IFlwTaskService.getNextNodeList implementation is not read-only: after resolving next nodes it calls taskService.addTask(...) for each candidate and evaluates assignee variables on those generated task objects. Do not expose that method as a preview endpoint.

WorkflowPreviewBoundary adds a tenant ownership check and a host authorization policy before calling a WorkflowPreviewResolver. It has no mutation gateway or audit writer dependency, returns immutable presentation records, and rejects oversized/invalid input. It does not magically make an upstream resolver pure.

The host must implement WorkflowPreviewResolver using a non-persistent evaluator. It must not call TaskService.addTask, write flow_task, flow_user, flow_his_task, update flow_instance, or publish workflow events. Candidate assignees and permission flags must be computed in memory from the persisted task/instance/definition and a defensive variable snapshot.

Required host integration tests must snapshot row counts and relevant row values in flow_task, flow_user, flow_his_task, and flow_instance before and after both successful and exceptional preview calls. All snapshots must remain identical. Also test cross-tenant IDs, denied actors, invalid variables, and ensure the legacy getNextNodeList endpoint is not routed to the persistent upstream implementation.

This boundary is an integration seam, not proof that a host resolver is non-mutating. Keep the legacy preview endpoint disabled until the host adapter and database-backed zero-write tests are in place.
