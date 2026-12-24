# Warm-Flow service mutation gateway

WarmFlowTaskMutationGateway is the MOM host's service-layer entry point for the pinned Warm-Flow task mutations. WarmFlowTaskOperationMapper maps the exact pinned upstream wire codes (delegateTask, transferTask, addSignature, reductionSignature) and rejects unknown codes or malformed target IDs.

| Upstream operation | Gateway method | Policy intent |
|---|---|---|
| completeTask / completeTaskChain | complete(taskId, traceId, callback) | COMPLETE |
| backProcess | reject(taskId, traceId, callback) | REJECT |
| terminationTask | terminate(taskId, traceId, callback) | TERMINATE_TASK |
| taskOperation / taskOperationChain | taskOperation(taskId, mappedOperation, targetUserIds, traceId, callback) | DELEGATE, TRANSFER, ADD_SIGNER, REMOVE_SIGNER |
| updateAssignee | updateAssignee(taskIds, targetUserId, traceId, callback) | REASSIGN |
| urgeTask | urge(taskIds, traceId, callback) | URGE |

## DTO handling requirements

The pinned CompleteTaskBo includes a client-populatable handler field. The host must overwrite it with the authenticated MOM actor ID (or reject a conflicting value) before dispatching completeTaskChain; never trust it as identity evidence. Resolve taskId from CompleteTaskBo.taskId, BackProcessBo.getTaskId(), FlowTerminationBo.taskId(), and TaskOperationBo.getTaskId(). For taskOperation, map only the four exact enum codes above. For delegate/transfer use TaskOperationBo.userId; for add/reduction signature use every TaskOperationBo.userIds entry. Parse all string IDs strictly before entering the gateway; never drop malformed IDs or accept partial lists. For updateAssignee, parse the path userId as a positive long and pass the complete submitted task ID collection. For urgeTask, pass the complete bo.getTaskIdList().

Each callback must contain only the original Warm-Flow engine/service mutation. Do not perform the mutation before entering the gateway. The gateway delegates to WorkflowMutationBoundary, which validates the complete task set, applies host permission and target-member/organization checks, invokes the callback, and writes success audit in one transaction.

## Required host changes

In the host's pinned FlwTaskServiceImpl adapter/decorator, replace direct LiteFlowUtils.execute, FlowEngine.workflow().reject/terminate, the updateAssignee delete/insert block, and reminder dispatch with gateway callbacks. For completeTask, enter the gateway before invoking LiteFlowUtils.execute(COMPLETE_TASK_CHAIN,...); for taskOperation, enter it before invoking TASK_OPERATION_CHAIN. Keep the original service transaction around the entire gateway call and verify that the gateway TransactionTemplate participates in the same transaction manager/data source.

completeTaskChain and taskOperationChain components must also be reviewed for direct invocation from jobs, listeners, other services, or tests. Such callers must enter the same gateway or a lower-level guarded command API. A wrapper around the MVC controller is insufficient.

## Important integration boundary

The repository pins RuoYi-Vue-Plus as a Git submodule. Adding this gateway and mapper to the root repository does not rewrite that submodule's FlwTaskServiceImpl or automatically intercept its methods. Host-side adapter replacement and boot-level tests are still required before production mutation endpoints can be enabled. This commit provides reusable guarded service primitives and exact DTO mapping, not proof of runtime coverage.
