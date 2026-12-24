# Warm-Flow LiteFlow boundary audit

## Source baseline

Audited against pinned RuoYi-Vue-Plus commit `835246ebeb7b70ee9b5c9b8dd20c935f736be4d2`, module `ruoyi-modules/ruoyi-workflow`.

Reviewed:
- `liteflow/complete/CompletePrepareComponent.java`
- `liteflow/complete/CompleteExecuteComponent.java`
- `liteflow/operation/TaskOpPrepareComponent.java`
- `liteflow/operation/TaskOpLoadComponent.java`
- `liteflow/operation/TaskOpExecuteComponent.java`
- `liteflow/operation/TaskOpNotifyComponent.java`
- `liteflow/instance/InstanceDeleteLoadComponent.java`
- `liteflow/instance/InstanceDeleteEventComponent.java`
- `liteflow/instance/InstanceDeleteExecuteComponent.java`
- `resources/liteflow/task-chain.el.xml`
- `resources/liteflow/instance-chain.el.xml`

This is a source-level call-graph/security audit, not proof of runtime advice or component interception.

## Findings by execution chain

### Task completion

The service method `completeTask(CompleteTaskBo)` dispatches the `completeTaskChain` LiteFlow chain. The prepare component loads `FlowTask` by DTO task ID, then loads its instance, before the execute component calls `FlowEngine.workflow().complete`.

Security implications:
- The complete-set task/instance/definition tenant and active-assignee guard must run before the chain dispatch, not after `completePrepare` has read task state.
- `CompleteExecuteComponent` creates `OperatorContext` from `CompleteTaskBo.handler`; the host must overwrite/validate this field from the authenticated MOM identity. A client-controlled handler must never become the engine actor.
- Completion can include selected next assignees and copy recipients in variables. Those target users require active same-tenant membership and applicable organization/role policy; checking only the current task assignee is insufficient.
- If any other caller can dispatch `completeTaskChain` directly, the component boundary also needs trusted-context enforcement or the chain must be made inaccessible outside the guarded facade.

### Task operation

The task operation chain prepares operation enum and operator from `LoginHelper`, loads task and node, then executes delegate, transfer, add-signer or remove-signer commands, followed optionally by notification.

Security implications:
- `TaskOpLoadComponent` reads the task before any MOM tenant ownership check. Guard at the public service boundary before LiteFlow dispatch.
- Operation permissions differ: delegation/transfer, add-signature and remove-signature must not be granted solely by the existence of a `flow_user` assignment. Validate operation-specific authority and target user membership.
- `TaskOpNotifyComponent` sends notifications after successful engine operation. The notification path must use already validated same-tenant recipients and should not become an alternate mutation entry point.
- Keep operator identity derived from the authenticated MOM tenant identity, not an arbitrary request field.

### Instance deletion

The instance deletion chain loads a batch of instances by business IDs or instance IDs, checks creator/super-admin status in the event component, then deletes instance/task/history/copy-user rows.

Security implications:
- The load component can return only a subset for a mixed or partly missing request. A strict all-or-nothing check must compare the complete requested ID set before any event or delete operation.
- For business-ID deletion, resolve all matched instances and then verify every instance, definition, tenant and initiating/administrative authority before emitting any business delete event.
- The event component currently checks creator identity or RuoYi super-admin. MOM must additionally require current tenant ownership; platform super-admin must not implicitly bypass tenant boundaries.
- The execute component performs multi-table deletion. Authorization and deletion must share one transaction, and deletion audit must be in that transaction.
- Review event handler side effects: if external business deletion events are not transactional, use an outbox committed with the delete rather than sending irreversible effects before transaction commit.

## Integration architecture decision

A controller-only interceptor is insufficient because LiteFlow components perform direct engine reads and mutations. A service facade/decorator is the preferred first enforcement boundary only if all application callers use it. Component-level trusted-context checks are still needed for chains that can be invoked directly.

Do not install an AOP interceptor until a host integration test proves:
1. MOM tenant context is present at invocation;
2. guard executes before LiteFlow chain dispatch;
3. the guard and target service share one transaction;
4. failed guard prevents every component from running;
5. audit failure rolls back database workflow state;
6. external events are deferred through a transactional outbox where required.

## Release gate

The MOM repository currently has reusable JDBC ownership guards but no verified host-side service decorator, LiteFlow component interceptor, or boot-level integration test. Keep workflow mutation endpoints disabled for production until these boundaries are implemented and tested.
