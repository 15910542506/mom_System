# Workflow instance mutation boundary

Instance-scoped actions must not be authorized through an arbitrary task ID. The
`WorkflowInstanceMutationBoundary` performs an explicit instance + definition
tenant ownership check, invokes the host's `WorkflowInstanceOperationPolicy`,
runs the mutation, and writes an instance-scoped audit row in one transaction.

## Audit schema

V005 makes `mom_wf_action_log.task_id` nullable and adds `instance_id`.
Task actions continue to populate `task_id` and leave `instance_id`
NULL. Instance actions populate `instance_id` and leave `task_id`
NULL. No sentinel task ID is used.

## Host integration requirements

- Provide a concrete `WorkflowInstanceOperationPolicy` that checks tenant-local
  workflow administration permission, organization scope, and any business-state rules.
- Route every instance deletion entry point through this boundary, including controller,
  service, scheduled, and LiteFlow-triggered paths.
- Use the same datasource and transaction manager as Warm-Flow and the audit table.
- The boundary does not itself invoke or wrap upstream Warm-Flow services.
- Apply V005 before enabling instance-scoped mutations; verify existing audit data and
  database migration compatibility in the deployment target.
