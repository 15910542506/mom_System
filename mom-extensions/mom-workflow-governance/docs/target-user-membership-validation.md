# Workflow target-user authorization

The JDBC target validator proves that each proposed recipient is an enabled member of the active tenant and has at least one enabled organization grant. Membership alone is not sufficient to authorize a transfer, delegation, or signer change.

`ValidatingWorkflowOperationPolicy` composes three fail-closed checks:

1. The host permission policy authorizes the actor for the exact task and operation.
2. The JDBC validator proves every target is an active member of the current tenant and loads enabled organization grants.
3. The host `WorkflowTargetOrganizationScopeResolver` returns allowed target organization IDs for the persisted task/instance/business scope; every target must have at least one grant intersecting that scope.

The host must implement both collaborators using persisted task/instance/business data and server-side grants. Never derive the permitted organization set from request fields. The permission policy's `authorize` method must enforce operation-specific permissions. The scope resolver must fail closed when the task organization scope is absent or ambiguous.

For Spring wiring, expose a `ValidatingWorkflowOperationPolicy` bean as the single `WorkflowOperationPolicy` consumed by `WorkflowMutationBoundary`, wrapping the host permission policy. Do not also expose the unwrapped policy under that interface. This module does not invent a task-to-organization relationship because that relationship belongs to the host business model.

The wrapper does not automatically connect upstream MVC controllers, Warm-Flow services, LiteFlow components, or scheduled dispatch. The host must route every relevant entry point through `WorkflowMutationBoundary` and prove this with host-level tests.
