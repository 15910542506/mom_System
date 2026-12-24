# Warm-Flow 工作流预览只读性审计

日期：2026-12-24  
审计基线：RuoYi-Vue-Plus 6.1.0 pinned commit `835246ebeb7b70ee9b5c9b8dd20c935f736be4d2` 中的 `FlwTaskServiceImpl`。

## 1. 结论

当前不能把上游“获取下一节点”接口直接作为只读预览实现。MOM 的 `WorkflowPreviewBoundary` 只提供租户归属、预览授权和输入快照边界；宿主提供的 `WorkflowPreviewResolver` 必须单独证明没有持久化、事件、消息或外部副作用。

**生产预览入口保持关闭**，直到宿主集成真实引擎的只读实现，并通过真实 MySQL 8 集成测试。

## 2. 已从固定 RuoYi 源码确认的调用链

在 pinned commit 的文件：

`ruoyi-modules/ruoyi-workflow/src/main/java/org/dromara/workflow/service/impl/FlwTaskServiceImpl.java`

方法 `getNextNodeList(FlowNextNodeBo)` 执行以下步骤：

1. 通过 `taskService.getById` 读取任务。
2. 通过 `insService.getById` 读取流程实例。
3. 通过 `defService.getById` 读取流程定义。
4. 合并实例变量和本次请求变量。
5. 调用 `nodeService.getNextNodeList(...)` 计算候选节点，并过滤中间节点。
6. 对每个候选节点调用 `taskService.addTask(node, instance, definition, WorkflowContext.create(), SkipType.PASS...)`。
7. 对构造出的任务调用 `ExpressionUtil.evalVariable(buildNextTaskList, mergeVariable, null, false)`，最后将权限列表写回候选节点。

第 6 步明确经过引擎的任务创建服务；不能因该方法名为“获取下一节点”就认为它只读。它可能创建任务记录及关联办理人数据，禁止在预览请求中调用。事务回滚、只比较记录数量或只检查最终状态均不能替代无写入设计。

## 3. 不可直接复用的能力

- `FlwTaskServiceImpl.getNextNodeList`：明确调用 `TaskService.addTask`，禁止复用。
- `TaskService.addTask`：属于任务创建路径，不能在预览里调用，即使随后删除或回滚。
- `ExpressionUtil.evalVariable`：负责办理人表达式求值；源码注释明确允许 `#{@bean.method(...)}` 形式，可能执行任意 Spring Bean 方法，不得作为安全的预览表达式引擎。
- `PermissionHandler.convertPermissions`：上游 `ExpressionUtil.evalVariable(List<Task>, FlowParams)` 捕获转换器异常后直接忽略（`catch (Exception ignored)`），随后仍将原权限列表用于后续处理。预览路径不得照搬这种降级行为；租户/组织办理人转换失败必须失败关闭，不能把未经解析的角色、部门或用户标识当作已授权办理人。
- `nextHandle`：上游办理人求值会合并 `FlowParams.nextHandler`（追加或替换模式）。预览不得接受客户端传入的下一办理人作为授权依据；如需预览模拟输入，必须明确标记为模拟数据，不能作为实际流程授权结果。
- `PermissionHandler` 及自定义办理人解析器：必须按租户约束用户/角色/岗位/组织解析；不能信任请求变量直接提供的用户 ID，也不能允许任意 bean 方法或脚本执行。
- `NodeService.getNextNodeList`：虽然其返回候选节点，但需要进一步审查实际 Warm-Flow 2.1.1 实现中的定义加载、条件表达式、网关解析、扩展策略及事件钩子。未通过集成测试前，不应宣称其整体无副作用。

## 4. 安全的实现方向

后续宿主适配器按以下分层实现：

1. **授权读取层**：由 MOM ownership guard 验证 task、instance、definition 均属于当前租户；预览策略校验当前用户的任务读取/预览权限。禁止从客户端接受 tenantId、可信 definitionId 或当前办理人身份。
2. **流程快照层**：只读加载已发布流程定义、当前节点、连线/网关配置、实例变量；将引擎实体转换为不可变 MOM DTO，不向后续解析层暴露 Mapper、Service 或可变 ORM 实体。
3. **纯节点计算层**：对已加载的节点/连线快照和变量快照做确定性内存计算。条件表达式采用受限语法/白名单操作符；禁用任意 SpEL bean 调用、脚本执行和可写自定义策略。办理人转换器异常必须失败关闭；不沿用上游吞异常后继续的逻辑。
4. **办理人解析层**：使用独立的只读解析接口；只返回当前租户内有效用户/角色/组织标识。所有外部目录访问须为只读并受租户、组织范围和超时约束。不得调用引擎任务创建服务或写入 flow_user。
5. **结果层**：仅返回不可变的候选节点和展示用办理人摘要，不返回可被客户端当作授权凭证的原始引擎对象。

如果无法证明某个节点条件或办理人表达式是纯函数，应明确返回“该配置不支持预览”，而不是执行未知代码或退化调用写路径。

## 5. 必须通过的验收

- 预览成功、条件不匹配、解析器异常三条路径，均不改变 `flow_task`、`flow_user`、`flow_his_task`、`flow_instance` 的行数据。
- 对关键行执行前后快照/哈希比较，而不只是行数比较；覆盖更新现有行但计数不变的情况。
- 拦截并断言预览过程中没有调用 `TaskService.addTask`、任务/用户/历史写 Mapper、事件发布、通知发送和外部写 API。
- 双租户 MySQL 8 Testcontainers：跨租户 task/instance/definition/候选人均不可见。
- 验证未知变量类型、循环结构、超深/超大变量、恶意表达式和解析器异常均失败关闭。
- 通过宿主 Boot/MockMvc 集成测试验证认证、TenantContext、组织权限和异常清理。
- 只有全部通过后，才允许宿主将预览 resolver 注册为生产 Bean 并开放对应 endpoint。

## 6. 当前代码状态

- `WorkflowPreviewBoundary`：租户对象归属检查、预览授权、JSON 兼容输入的深度不可变快照。
- `WorkflowPreviewResolver`：宿主适配契约；其 Javadoc 禁止调用任务创建、办理人持久化、历史写入、实例变更和事件发布。
- 当前 H2 测试覆盖授权顺序、跨租户拒绝、成功/异常路径行数不变及嵌套输入不可变性。
- 上述 H2 测试尚未证明真实 Warm-Flow 2.1.1 resolver 无写入；也未替代 MySQL 8 行级快照、写调用拦截和宿主端到端测试。

**状态：只读边界已加固；真实引擎纯内存节点与办理人解析尚未实现，生产预览仍不可启用。**
