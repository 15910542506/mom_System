# Workflow target-user authorization

The JDBC target validator proves that each proposed recipient is an enabled member of the active tenant and has at least one enabled organization grant. Membership alone is not sufficient to authorize a transfer, delegation, or signer change.

## Required Spring integration

The host supplies two narrow collaborators:

- WorkflowActorPermissionPolicy: operation-specific authorization of the actor for a persisted task.
- WorkflowTargetOrganizationScopeResolver: allowed target organization IDs derived from persisted task/instance/business scope and server-side grants. It must never trust organization IDs supplied by the request.

When MomWorkflowGovernanceConfiguration is imported, it creates the WorkflowOperationPolicy composite itself. Do not define a second WorkflowOperationPolicy bean or inject a host policy directly into WorkflowMutationBoundary; doing so would bypass the platform target checks. Missing either host collaborator prevents application startup (fail closed).

The composite executes three checks in order: host actor permission; JDBC validation that every target is an active member of the current tenant; and intersection of each target's enabled organization grants with the host-resolved task scope. Missing, empty, or invalid scope is denied.

The host must route every relevant Warm-Flow service and LiteFlow entry point through WorkflowMutationBoundary. This configuration does not automatically intercept upstream controllers, services, chain components, or scheduled dispatch.
