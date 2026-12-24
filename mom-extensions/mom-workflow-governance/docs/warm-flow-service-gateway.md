# Warm-Flow service mutation gateway

WarmFlowTaskMutationGateway is the MOM host's service-layer entry point for pinned Warm-Flow task mutations:

| Upstream operation | Gateway method | Policy intent |
|---|---|---|
| completeTask / completeTaskChain | complete(taskId, traceId, callback) | COMPLETE |
| backProcess | reject(taskId, traceId, callback) | REJECT |
| terminationTask | terminate(taskId, traceId, callback) | TERMINATE_TASK |
| taskOperation / taskOperationChain | taskOperation(taskId, operation, targetUserIds, traceId, callback) | DELEGATE, TRANSFER, ADD_SIGNER, REMOVE_SIGNER |
| updateAssignee | updateAssignee(taskIds, targetUserId, traceId, callback) | REASSIGN |
| urgeTask | urge(taskIds, traceId, callback) | URGE |

Each callback must contain only the original Warm-Flow engine/service mutation. Do not perform the mutation before entering the gateway. The gateway delegates to WorkflowMutationBoundary, which validates the complete task set, applies host permission and target-member/organization checks, invokes the callback, and writes success audit in one transaction.

## Required host changes

This gateway is independent of RuoYi DTO classes. In the host's pinned FlwTaskServiceImpl adapter/decorator, replace direct LiteFlowUtils.execute, FlowEngine.workflow().reject/terminate, the updateAssignee delete/insert block, and reminder dispatch with gateway callbacks. Extract task and target IDs from the original server-validated DTOs. For batch reassignment pass the complete submitted task ID set and one target user ID; never pass only IDs returned by a query.

completeTaskChain and taskOperationChain components must also be reviewed for direct invocation from jobs, listeners, other services, or tests. Such callers must enter the same gateway or a lower-level guarded command API. A wrapper around the MVC controller is insufficient.

## Important integration boundary

The repository pins RuoYi-Vue-Plus as a Git submodule. Adding this gateway to the root repository does not rewrite that submodule's FlwTaskServiceImpl or automatically intercept its methods. Host-side adapter replacement and boot-level tests are still required before production mutation endpoints can be enabled. This commit provides the reusable guarded facade, not proof of runtime coverage.
