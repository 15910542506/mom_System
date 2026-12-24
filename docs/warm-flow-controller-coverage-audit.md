# Warm-Flow 2.1.1 controller coverage audit

## Audit basis

This inventory is pinned to the repository's RuoYi-Vue-Plus submodule commit
`835246ebeb7b70ee9b5c9b8dd20c935f736be4d2` and its
`ruoyi-modules/ruoyi-workflow` module. It records the actual controller surface
that must be secured before any workflow endpoint is exposed to MOM tenants.

The reusable `mom-workflow-governance` guard is **not wired into these upstream
controllers or services yet**. This document is an integration inventory, not
a claim of production readiness.

## Controller inventory

### Task controller — `/workflow/task`

| Endpoint | ID-bearing input / action | Required authorization before engine call |
|---|---|---|
| POST `/startWorkFlow` | StartProcessBo | Validate definition ownership and bind the new business record to current tenant; verify initiator and permitted start policy. |
| POST `/completeTask` | CompleteTaskBo | Resolve task ID; require current active assignment or explicit operation policy; audit completion in same transaction. |
| GET `/pageByTaskWait`, `/pageByTaskFinish`, `/pageByTaskCopy` | Current-user task/history/copy pages | Enforce tenant + authenticated-user predicates in query service; do not trust caller user IDs. |
| GET `/pageByAllTaskWait`, `/pageByAllTaskFinish` | Administrative task pages | Require tenant-scoped workflow management permission and tenant predicates. |
| GET `/getTask/{taskId}` | taskId | `requireTaskInCurrentTenant`. |
| POST `/getNextNodeList` | FlowNextNodeBo | Validate source task/instance/definition ownership according to the actual DTO fields before resolving next nodes. |
| POST `/terminationTask` | FlowTerminationBo | Resolve referenced task/instance; apply initiator/manager termination policy; audit atomically. |
| POST `/taskOperation/{taskOperation}` | TaskOperationBo | Resolve task; authorize transfer/delegate/add-signature/reduction-signature separately; audit atomically. |
| PUT `/updateAssignee/{userId}` | taskIdList | Every task must belong to current tenant; require elevated tenant workflow-admin permission; validate target user is an active member of same tenant. |
| POST `/backProcess` | BackProcessBo | Resolve task; require current assignment or explicit reject policy; audit atomically. |
| GET `/getBackTaskNode/{taskId}/{nowNodeCode}` | taskId | `requireTaskInCurrentTenant`. |
| GET `/currentTaskAllUser/{taskId}` | taskId | `requireTaskInCurrentTenant`; return only same-tenant users. |
| POST `/urgeTask` | FlowUrgeTaskBo | Resolve task/instance and authorize the requester before sending reminders. |

### Instance controller — `/workflow/instance`

| Endpoint | ID-bearing input / action | Required authorization before engine call |
|---|---|---|
| GET `/getInfo/{businessId}` | businessId | Resolve business record inside current tenant, then verify its linked instance belongs to the same tenant. Business ID is not an instance ID. |
| DELETE `/deleteByBusinessIds/{businessIds}` | businessIds | Resolve all business records and linked instances within tenant; require tenant-admin policy; reject partial cross-tenant batches. |
| DELETE `/deleteByInstanceIds/{instanceIds}`, `/deleteHisByInstanceIds/{instanceIds}` | instanceIds | Verify every instance/history row in tenant before mutation; require tenant-admin policy. |
| PUT `/cancelProcessApply` | FlowCancelBo | Verify current user is the initiator of the tenant-owned instance; audit atomically. |
| PUT `/active/{id}` | instance id | `requireInstanceInCurrentTenant`; require tenant-admin policy; audit atomically. |
| GET `/pageByRunning`, `/pageByFinish`, `/pageByCurrent` | Instance filters/pages | Tenant predicate in query service; current-user page also binds trusted user identity. |
| GET `/flowHisTaskList/{businessId}` | businessId | Resolve tenant-owned business record and linked instance before returning history/diagram. |
| GET `/flowHisTaskList?instanceId=&businessId=` | instanceId/businessId | Verify each supplied identifier and prove both resolve to the same tenant-owned instance. |
| GET `/instanceVariable/{instanceId}` | instanceId | `requireInstanceInCurrentTenant`. |
| PUT `/updateVariable` | FlowVariableBo | Resolve instance ID; require explicit variable-update permission; audit atomically. |
| POST `/invalid` | FlowInvalidBo | Resolve instance/task; apply operation-specific manager/initiator policy; audit atomically. |

### Definition controller — `/workflow/definition`

| Endpoint | ID-bearing input / action | Required authorization before engine call |
|---|---|---|
| GET `/{id}`, GET `/xmlString/{id}`, POST `/exportDef/{id}` | definition id | `requireDefinitionInCurrentTenant`; exports must not disclose foreign-tenant definition content. |
| POST `/`, PUT `/` | FlowDefinition | On update, verify existing definition tenant; on create, stamp tenant server-side and prohibit caller-supplied tenant ID. |
| PUT `/publish/{id}`, PUT `/unPublish/{id}`, PUT `/active/{id}` | definition id | Verify definition ownership and require tenant workflow-admin permission; audit state changes. |
| DELETE `/{ids}`, POST `/copy/{id}` | definition ids | Verify every source definition belongs to tenant; copied definition must be stamped to current tenant. |
| POST `/importDef` | definition JSON file | Validate imported references, category and ownership; stamp tenant server-side; reject cross-tenant references. |
| GET `/list`, GET `/unPublishList` | definition query | Enforce tenant predicate in list queries. |

### Other workflow controllers

- `/workflow/eventWait`: list, summary, detail `/{id}`, trigger and revive `/{id}/revive` must resolve each wait record to its owning tenant instance before read or mutation. Timer-trigger entry points also need a trusted tenant snapshot; never infer tenant from a request parameter.
- `/workflow/category`: category list/tree/detail/export are shared-catalog reads only if the product policy explicitly declares them global. Tenant-context add/edit/delete must remain blocked until a platform-admin-only management path exists.
- `/workflow/spel`: expression list/detail may be shared read-only configuration. Tenant-context add/edit/delete must remain blocked; expressions are executable configuration and require platform-admin governance, review and audit.
- `/workflow/leave` (`TestLeaveController`): upstream demo business endpoints are not production MOM functionality. Keep disabled/unrouted in production until replaced by a tenant-scoped MOM business module and migrated schema.

## Implementation gaps and release gates

1. No upstream controller/service call site currently invokes `WorkflowOwnershipGuard`; therefore the presence of the guard bean alone does not secure these routes.
2. Guard coverage must include service methods invoked internally by non-controller callers (scheduled jobs, event handlers, message consumers and other business services), not only MVC entry points.
3. DTO-to-ID extraction must be implemented against the pinned DTO definitions. Do not guess property names or treat a business ID as a flow instance ID.
4. Operation policies must distinguish assignee, initiator, delegate, candidate, manager and tenant administrator. A generic "has flow_user row" check is insufficient.
5. Multi-ID operations must authorize the complete set before performing any mutation; no partial success across tenants.
6. Workflow mutation, authorization and `WorkflowActionAuditWriter.record` must share one transaction. Audit failure must roll back the workflow state change.
7. Add MockMvc/service integration tests for every route above, including foreign-tenant IDs, missing IDs, inactive memberships, unauthorized actors, mixed-tenant batches, and audit rollback.
8. Verify event/timer asynchronous propagation and ensure all workflow engine entry points require a valid tenant context.
9. Keep production workflow routes disabled until the above gates pass. Existing SQL tenant predicates are defense in depth, not a substitute for service-level authorization.

## Pinned upstream source files

- `ruoyi-modules/ruoyi-workflow/src/main/java/org/dromara/workflow/controller/FlwTaskController.java`
- `ruoyi-modules/ruoyi-workflow/src/main/java/org/dromara/workflow/controller/FlwInstanceController.java`
- `ruoyi-modules/ruoyi-workflow/src/main/java/org/dromara/workflow/controller/FlwDefinitionController.java`
- `ruoyi-modules/ruoyi-workflow/src/main/java/org/dromara/workflow/controller/FlwEventWaitController.java`
- `ruoyi-modules/ruoyi-workflow/src/main/java/org/dromara/workflow/controller/FlwCategoryController.java`
- `ruoyi-modules/ruoyi-workflow/src/main/java/org/dromara/workflow/controller/FlwSpelController.java`
- `ruoyi-modules/ruoyi-workflow/src/main/java/org/dromara/workflow/controller/TestLeaveController.java`
