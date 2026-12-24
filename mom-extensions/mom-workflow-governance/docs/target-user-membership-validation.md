# Workflow target-user membership validation

`JdbcWorkflowTargetUserValidator` performs a tenant-context-scoped database lookup
against the MOM base schema (`mom_user_tenant`, `mom_tenant`,
`mom_user_org_grant`, and `mom_org`). It fails closed unless every target:

- is an enabled member of the active tenant;
- belongs to a tenant that is enabled, not deleted, and within its validity window;
- has at least one active organization grant pointing to an enabled, non-deleted organization.

The result is an immutable map of target user IDs to their active organization IDs.
The lookup accepts at most 500 unique targets and uses parameterized SQL.

## Authorization boundary

This validator establishes membership and active organization assignment only. It does
not infer whether a target organization is permitted for a particular task, process,
work center, or business object. The host's `WorkflowOperationPolicy` must compare
the returned organization IDs with the resource's actual business scope and enforce
operation-specific permissions before the mutation callback runs.

For each target-bearing operation, the host policy should call this validator inside
the same transaction and then apply resource-specific organization checks. The MOM
host must still route all Warm-Flow service and LiteFlow entry points through the
mutation boundary.
