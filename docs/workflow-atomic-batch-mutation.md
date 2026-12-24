# Atomic workflow batch mutation

Use `WorkflowBatchOperationRequest` and `WorkflowMutationBoundary.executeBatch` for multi-task mutations. The request deduplicates task and target IDs, rejects invalid IDs, requires 1–500 unique tasks, and applies the same operation/target set to each task.

Execution order inside one transaction:

1. Validate the entire task set against the current tenant and, for assignee-only operations, the current actor's assignment on every task.
2. Invoke the host `WorkflowOperationPolicy.authorizeRequest` once per task, with the complete target-user set. Every call must succeed before mutation starts.
3. Invoke the supplied batch mutation exactly once.
4. Append one success audit row per task. Trace IDs are derived as `<batchTraceId>:<zero-based-index>`; the supplied batch trace ID is limited to 59 characters.
5. Commit all business changes and audit rows together. Any authorization, mutation, or audit failure rolls back the whole transaction.

The batch mutation callback must itself execute all Warm-Flow updates using the same datasource and transaction manager. Do not call `executeBatch` in a loop or execute independent per-task transactions. The API is a safe primitive; it is not automatically wired into upstream Warm-Flow controllers or LiteFlow components.

Target membership, active tenant membership, organization scope and operation permissions remain host-policy responsibilities. A batch permission policy must evaluate all task IDs before callback execution. Instance deletion remains a separate instance-level boundary.
