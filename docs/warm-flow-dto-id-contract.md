# Warm-Flow DTO identifier and service-call contract

## Audit basis

This contract is checked against pinned RuoYi-Vue-Plus source commit
835246ebeb7b70ee9b5c9b8dd20c935f736be4d2. It complements
warm-flow-controller-coverage-audit.md with concrete DTO property names and
service-level observations. It is an implementation contract, not a statement
that upstream endpoints are already secured.

## Task DTO identifiers

| DTO | Exact property | Resource | Required gate |
|---|---|---|---|
| CompleteTaskBo | taskId: Long | active task | Check tenant, instance and definition; then check operation-specific current actor policy before complete. |
| FlowTerminationBo record | taskId(): Long | active task | Check task ownership and initiator/manager termination policy. |
| TaskOperationBo | taskId: Long | active task | Check task ownership and separately authorize delegate, transfer, add-signature and reduction-signature. Validate every target user as an active member of this tenant. |
| BackProcessBo | taskId: Long | active task | Check ownership and current-assignee/reject policy. |
| FlowNextNodeBo | taskId: Long (nullable in DTO) | active task | Reject missing ID for tenant workflow use; check ownership before calculating next nodes. |
| FlowUrgeTaskBo | taskIdList: List<Long> | multiple active tasks | Validate non-empty IDs, authorize the entire set before sending any reminder, and reject mixed/foreign batches atomically. |
| CompleteTaskBo.flowCopyList | nested recipient user IDs | tenant users | Validate all copy recipients against active membership in the same tenant before creating copy history. |

The FlowNextNodeBo.taskId field is not annotated as required in the pinned
source; a MOM-facing adapter must enforce it rather than relying on upstream
bean validation.

## Instance and business identifiers

| DTO / route | Exact property | Identifier meaning | Required gate |
|---|---|---|---|
| FlowVariableBo record | instanceId() | workflow instance ID | requireInstanceInCurrentTenant before reading or changing variables. |
| FlowInvalidBo record | id() | workflow instance ID | Verify tenant-owned instance and operation-specific invalidation policy. |
| FlowCancelBo record | businessId() | business primary key, string | Resolve tenant-owned flow_instance_biz_ext row by business ID, then verify linked instance and definition. |
| StartProcessBo | businessId: String, flowCode: String, bizExt | business primary key + definition code + business extension | Resolve definition by flowCode within current tenant; server-stamp tenant on extension; do not accept tenant identity from request payload. |
| FlowInstanceBo | businessId: String, startUserId, createByIds | query filters | Never use caller-supplied user filters as authorization; bind trusted authenticated user and tenant predicates server-side. |

The pinned FlowInstanceBizExt entity maps to flow_instance_biz_ext and
contains instanceId, businessId, businessCode, and businessTitle; the upstream
entity has no tenant field in this pinned source model. MOM migration V002 adds
tenant_id to the table. Therefore the tenant-owned business-to-instance lookup
must explicitly require flow_instance_biz_ext.tenant_id = currentTenant, then
join flow_instance and flow_definition with matching tenant IDs. Never
convert a business ID to a numeric instance ID or pass it directly to
requireInstanceInCurrentTenant.

## Event-wait and timer entry points

- FlowTimerTriggerBo.waitId: Long is an event-wait row ID; businessId is an optional business ID; variables are caller-supplied workflow variables.
- FlowEventWaitBo is a query DTO. Its filters include flowCode, businessId, nodeCode, eventName, status and event type lists. Every result and summary must remain tenant-scoped; caller-supplied businessId is a filter, not proof of ownership.
- The pinned FlwEventWaitServiceImpl.manualTrigger loads the wait record by waitId, checks only that it exists and is a TIMER_START event, then calls FlowEngine.insService().startByTimer using the wait record's definition ID and node code. A MOM adapter must insert tenant/definition ownership validation before that engine call, and stamp the generated business extension with the current tenant.
- The pinned revive(id) calls the engine directly using an event-wait ID. It needs an ownership check against the wait record and its owning definition/instance before mutation.
- The scheduled engine timer path does not pass through this MVC service. It must be secured at the engine event dispatch / scheduled execution boundary with a trusted tenant snapshot. A request interceptor alone is insufficient.

## Service-level observations that affect integration

- FlwTaskServiceImpl.startWorkFlow runs the startProcessChain LiteFlow chain inside a transaction and distributed lock. Authorization and tenant stamping must happen inside the same transactional service boundary before the chain can create engine rows.
- completeTask similarly runs completeTaskChain inside a transaction and lock. A controller-only check is not sufficient because service and LiteFlow entry points may be called internally.
- FlwInstanceServiceImpl.queryByBusinessId(Long) resolves the instance using the business ID and then loads its definition. The MOM guard must protect this business-ID resolution itself, before any result is returned.
- FlwEventWaitServiceImpl.manualTrigger and revive call engine services directly; they are distinct authorization boundaries, not ordinary CRUD.
- Workflow state mutation, ownership/actor checks and audit insertion must share the same transaction. A failed audit write must roll back the engine mutation. If an upstream chain crosses transaction boundaries or dispatches asynchronous work, the adapter must prove atomicity or use an explicit outbox pattern.

## Required integration test cases

1. Exact DTO ID extraction for each field above, including record accessors.
2. Missing FlowNextNodeBo.taskId rejected before engine access.
3. Mixed-tenant FlowUrgeTaskBo.taskIdList rejected before any reminder.
4. Foreign tenant business ID rejected by getInfo, cancel, history and timer-start paths without revealing whether the foreign record exists.
5. Caller-supplied StartProcessBo.bizExt cannot override tenant identity.
6. Foreign tenant event-wait ID rejected by manual trigger and revive.
7. Scheduled timer dispatch restores only a trusted tenant snapshot and clears context after success or failure.
8. Workflow mutation and audit write roll back together on audit failure.

## Production gate

The upstream controller/service implementation is not patched by this
document. The existing reusable guard remains unwired until a MOM host module
provides concrete adapters around the pinned service boundaries and verifies
them with integration tests. Keep workflow production routes disabled until
that work is complete.
