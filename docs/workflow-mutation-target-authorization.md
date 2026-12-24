# Workflow mutation target authorization

`WorkflowMutationBoundary` accepts an immutable `WorkflowOperationRequest` for target-bearing operations (delegate, transfer, add/remove signer, and optional urge recipients).

The host's `WorkflowOperationPolicy` must override `authorizeRequest` to validate every target user against the authenticated actor's tenant, enabled membership status, operation-specific permission, and applicable organization scope. The compatibility default intentionally rejects any non-empty target list; it does not silently treat target IDs as authorized.

The boundary validates positive task and target IDs and requires at least one target for delegate/transfer/signer changes. These structural checks do not establish membership or permission. The host policy must perform trusted server-side lookups before the mutation callback executes. Keep those checks, Warm-Flow mutation, and success audit in the same transaction.

This is a single-task request boundary. Do not implement multi-task batch operations by looping over it: a future batch API must validate the complete task and target sets before any mutation and commit or roll back the entire batch atomically. Instance deletion also needs a dedicated instance ownership boundary rather than using a task ID as a proxy.
