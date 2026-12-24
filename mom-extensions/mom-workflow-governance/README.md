# MOM Workflow Governance

This module adds MOM-owned service-layer authorization checks around the pinned Warm-Flow 2.1.1 schema. It does not modify the upstream RuoYi submodule and does not replace Warm-Flow's engine.

## Required call sites

Before every ID-based operation, the host workflow service must call the matching guard:

- task detail/read: `requireTaskInCurrentTenant(taskId)`
- approve, transfer, delegate, add/remove signer, reject, withdraw or terminate: `requireTaskAssignedToCurrentUser(taskId)` (use an explicit operation-specific permission policy for operations that legitimately allow a delegate/manager)
- instance detail, progress and attachment lookup: `requireInstanceInCurrentTenant(instanceId)`
- definition detail/start: `requireDefinitionInCurrentTenant(definitionId)`
- history detail: `requireHistoryTaskInCurrentTenant(historyTaskId)`
- copy detail: `requireCopyRecipient(historyTaskId)`

The checks repeat tenant predicates across task, instance, definition and flow_user rows and intentionally return the same denial for missing and foreign-tenant IDs. The tenant string is always the canonical decimal form of the trusted MOM tenant ID.

## Audit

Call `WorkflowActionAuditWriter.record` in the same database transaction as each state-changing action. Persist only bounded action/outcome/trace metadata here; business-sensitive approval content should use a separately classified and access-controlled audit payload.

## Integration status

The guard is a reusable security component, not proof that upstream controllers invoke it. The host must wire it into every relevant `IFlwTaskService` and `IFlwInstanceService` call path, add MockMvc tests for all exposed endpoints, and prove transaction rollback keeps audit and workflow state consistent. Until those call sites are wired and tested, do not expose the upstream workflow controllers to production tenants.


## Pinned DTO identifier adapter

`WarmFlowCommandIds` is compiled against the pinned RuoYi-Vue-Plus 6.1.0
`ruoyi-workflow` artifact. It extracts exact typed identifiers from task,
instance, business, and event-wait command DTOs. It intentionally does not
perform authorization or call the engine: integration code must authorize
all extracted IDs (including every member of a batch) through
`WorkflowOwnershipGuard` before invoking the corresponding service.

The adapter prevents a common category error: `businessId` is never returned
as an engine instance ID, and `FlowTimerTriggerBo.waitId` is explicitly an
event-wait resource. This is a compile-time DTO contract, not proof that
upstream controllers or scheduled engine dispatch are already intercepted.
