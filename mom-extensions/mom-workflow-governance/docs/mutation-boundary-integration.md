# Workflow mutation boundary integration

## Purpose

WorkflowMutationBoundary is the supported transaction and authorization seam for host-side Warm-Flow mutations. It is a reusable enforcement component, not an automatic interception of upstream controllers or LiteFlow chains.

## Host requirements

1. Provide exactly one WorkflowOperationPolicy implementation. It must enforce operation-specific tenant-local permissions, active membership, organization scope, and same-tenant active membership for every target user.
2. Configure the boundary with the transaction manager used by both Warm-Flow tables and mom_wf_action_log.
3. Route every mutating entry point through WorkflowMutationBoundary.execute before any LiteFlow chain dispatch or protected-state read.
4. Keep the callback limited to the operation covered by its WorkflowOperation; do not invoke an unguarded alternate chain.
5. COMPLETE, DELEGATE, TRANSFER, ADD_SIGNER, and REMOVE_SIGNER require current-assignee plus operation-policy checks. URGE and DELETE_INSTANCE still require tenant ownership and explicit host policy; the enum grants no permission by itself.
6. Validate all batch IDs and target users before the first mutation. Use batch ownership guards for batch operations; do not loop single-ID mutations where partial success is possible.
7. Derive actor identity from TenantContext; never trust operator identity from request DTOs. Overwrite Warm-Flow completion handler fields from trusted identity before dispatch.
8. Ensure every direct LiteFlow chain caller is routed through this boundary or independently guarded. A service facade is insufficient if another bean can invoke the chain directly.

## Transaction and audit semantics

The boundary starts or joins a Spring transaction through TransactionTemplate. Its transaction manager must cover Warm-Flow mutation tables and the audit table. A successful mutation is followed by a SUCCESS audit insert in the same transaction; audit failure propagates and rolls back the mutation. Rejected attempts are not recorded by this success-audit writer because the transaction may roll back; use a separately committed security-event channel if denial auditing is required.

## Release gate

This component does not automatically proxy upstream FlwTaskServiceImpl or LiteFlow components. Production workflow mutation APIs remain disabled until the host wires every mutation entry point, supplies a real policy implementation, validates direct chain access, and passes boot-level integration tests proving denied calls execute no chain components and audit failures roll back engine state.
