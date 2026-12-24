# MOM 工作流平台设计（新增平台级能力）

## 1. 目标与技术选型

建设覆盖制造业务、质量、设备、物料、工程变更和行政审批的统一流程平台。流程定义采用 BPMN 2.0；复杂规则可采用 DMN；需要长周期人工案件管理时评估 CMMN。

引擎选型尚未最终锁定。固定的 RuoYi-Vue-Plus 6.1.0 上游已经集成 Warm-Flow 2.1.1（warm-flow-mybatis-plus-sb4-starter、warm-flow-plugin-ui-sb-web）及 ruoyi-workflow 业务模块，具备可复用的流程定义、实例、任务、审批操作和进度查询能力。因此第一阶段应优先对 Warm-Flow 做功能、许可证、MySQL 8、租户隔离和离线部署 POC，避免重复引入第二套引擎。Flowable 8.0.0（Apache 2.0）保留为对照候选：其 Spring Framework 7 / Spring Boot 4 技术基线方向匹配，但默认 Jackson 3 与上游 Jackson 2 存在兼容风险，必须隔离验证，禁止未经验证覆盖全局 Jackson 依赖。只有当 Warm-Flow 在 BPMN 2.0、流程版本、运行态审计、租户隔离或许可条件方面无法满足验收时，才考虑引入 Flowable。引擎版本固定到明确 release/tag，不跟随动态版本。

流程图设计器：先核查上游 Warm-Flow UI 设计器的模型格式、节点属性和扩展接口；若不能满足 BPMN 2.0 标准与可移植性要求，再采用 bpmn-js + bpmn-js-properties-panel，前端集成到 Vue 3。无论引擎选型如何，保存草稿、校验、发布、版本回滚和运行态高亮均由 MOM 自有模块实现。bpmn-js 项目采用 bpmn.io license，需在商业交付前审核该许可文本和 NOTICE 要求，不简单标注 MIT。

官方参考：
- Flowable Engine: https://github.com/flowable/flowable-engine
- Flowable 8.0.0 release: https://github.com/flowable/flowable-engine/releases
- BPMN.js: https://github.com/bpmn-io/bpmn-js

## 2. 流程设计器能力

- BPMN 2.0 拖拽建模：开始/结束、用户任务、服务任务、脚本/规则任务（脚本默认禁用）、排他/并行/包容网关、事件、定时器、子流程、边界事件。
- 属性面板：节点名称、候选角色/用户、表单、变量、超时策略、通知策略、服务调用白名单。
- 流程静态校验：无效连线、无开始/结束事件、未配置处理人、不可达节点、危险脚本、未授权服务任务。
- 发布管理：草稿、校验、发布、版本号、发布人、发布时间、变更说明、停用、回滚。
- 运行态流程图：节点状态、当前待办、耗时、异常、历史轨迹。

## 3. 运行与任务中心

- 我的待办、我发起的、已办、抄送、委托、待签收、超时任务。
- 单人审批、多人会签、或签、顺序审批、并行审批、比例通过。
- 加签、转办、委托、退回上一步、退回发起人、撤回、终止、重新发起。
- 条件分支、动态处理人、候选组、岗位/角色/组织负责人解析。
- 表单设计器、流程变量映射、附件、意见、电子签名/确认（按业务要求）。
- 消息通知：站内信、邮件、企业微信/钉钉等通过可配置适配器接入。
- 定时器、SLA、超时提醒、自动升级、超时转派；失败任务可重试和人工补偿。
- 流程实例、任务、变量、意见、附件、操作日志全链路审计。

## 4. MOM 业务场景模板

- 生产：生产订单审批、计划变更、工单暂停/恢复、超产/缺料异常、工艺变更。
- 质量：首件确认、过程异常、不合格评审、返工返修、让步接收、质量放行。
- 设备：维修申请、停机审批、维修验收、点检异常、保养计划变更。
- 物料：采购需求、领料超额、退料、报废、库存调整、替代料审批。
- 工程：BOM/工艺路线变更、ECN、图纸/文件会签与受控发布。
- 通用：请假/出差/费用/用印等企业审批（可按客户配置启用）。

## 5. 多租户和安全边界

- 流程定义、实例、任务、变量、附件和历史数据必须有 tenant_id。
- 流程定义发布、启动、任务查询、完成、转办、撤回均由服务端验证 tenantId、用户身份和组织范围。
- 引擎 tenantId 仅作为第二道隔离标识，不能替代 MOM SQL 层租户约束。
- 候选用户/角色必须按当前租户解析，禁止跨租户候选组污染。
- 服务任务只允许调用白名单服务，不允许租户管理员任意执行任意 Java 类或脚本。
- 流程事件、异步任务、定时器、消息消费必须显式传播租户上下文。
- 流程附件下载时校验 tenantId、实例权限和文件归属。
- 管理员跨租户运维须走独立权限和完整审计。

## 6. 核心业务表（MOM 自有表）

建议表前缀 `mom_wf_`：
- `mom_wf_model`：流程模型与 BPMN XML 草稿。
- `mom_wf_definition`：已发布流程定义版本、引擎 definition id、状态。
- `mom_wf_form`：表单定义及 schema 版本。
- `mom_wf_business_binding`：业务类型、业务主键与流程实例绑定。
- `mom_wf_task_extension`：MOM 待办扩展字段、组织/岗位处理人快照。
- `mom_wf_action_log`：审批动作、意见、来源、时间、客户端追踪号。
- `mom_wf_notification`：通知发送、重试和回执。
- `mom_wf_sla_policy`：SLA 时限、日历、升级策略。
- `mom_wf_tenant_config`：租户级流程功能开关与通知配置。

最终选定引擎的运行表需要按官方支持的 schema 管理策略维护；不可随意改写引擎内部表结构。若复用 Warm-Flow，先按固定版本核心表 DDL 与租户扩展迁移执行；所有 MOM 业务扩展表必须 tenant_id 非空并建立索引。

## 7. 交付阶段与验收

1. 引擎对比 POC：优先验证 Warm-Flow 2.1.1 与 MOM TenantLineHandler 的 MySQL 8 集成、流程能力和离线交付；以同一套验收用例对照 Flowable 8，再锁定唯一生产引擎。
2. BPMN 模型 CRUD、校验、发布、版本和 bpmn-js 设计器。
3. 任务中心、审批动作、表单和组织处理人解析。
4. 定时器、消息、通知、SLA、运行监控。
5. 租户/组织隔离、安全审计和压力测试。
6. 生产、质量、设备、物料流程模板。

验收：至少两个租户互不可见；用户只能处理当前租户和授权组织的任务；并行会签、退回、转办、超时、版本升级和历史追踪均有自动化测试。


## 8. 固定上游 Warm-Flow 复用评估（2026-12-24）

固定上游 commit 835246ebeb7b70ee9b5c9b8dd20c935f736be4d2 的 ruoyi-workflow 已包含：
- 流程定义、分类、实例、任务、历史任务、候选用户、流程变量和实例业务扩展 Mapper/Service。
- 待办、已办、抄送、流程发起、任务完成、终止、转办/委派/加签/减签、退回、撤销、催办、运行进度查询等 Controller/Service。
- Warm-Flow MyBatis-Plus Starter 与 Web UI 插件，并有部分 Service 单元测试。

当前审计发现的关键阻断：
1. MOM SQL 租户策略现已扩展至 Warm-Flow 核心表；MOM RuoYi 适配器已自动注册 /workflow/** 请求上下文，并在读取用户 ID 前显式执行 StpUtil.checkLogin。仍需通过宿主 MockMvc 测试验证 clientId 校验、租户成员校验和异常清理链路。
2. 上游流程引擎核心表使用 flow_* 命名，其中 8 张核心表的上游 DDL 已有 tenant_id varchar(40)，但当前 MomTenantLineHandler 不会自动过滤这些表；flow_category、flow_spel、flow_instance_biz_ext 等辅助/扩展表尚无 tenant_id，必须决定全局共享或补充租户字段。
3. 流程任务 Mapper 存在跨 FlowUser、FlowTask、FlowDefinition、FlowInstance、FlowInstanceBizExt 的 JOIN。只在单个业务扩展表加租户过滤不足以证明整个 JOIN 安全；每个可租户化表、关联条件和引擎内部 SQL 都要纳入验证。
4. 现有上游 Controller 提供丰富的审批操作，但权限注解和用户过滤并不等价于租户隔离。必须在服务层校验流程定义、实例、任务与当前 tenant/user/org 的归属，不能只靠菜单权限或前端隐藏。
5. Warm-Flow 定时器、事件监听、异步任务和消息回调必须显式恢复租户上下文；缺失上下文时应失败关闭，不能回退到全局查询。

实施原则：
- 不直接修改上游 Git 子模块；在 MOM 自有适配层封装请求、服务、Mapper/引擎扩展。
- POC 先确认 Warm-Flow 官方支持的租户/租户标识扩展点、核心表 DDL、任务查询 SQL 和流程事件执行模型。
- 明确选择“共享表 tenant_id + 强制 SQL 过滤”或“按租户独立 schema/database”等策略；不得只靠流程变量保存 tenantId。
- 在完成双租户 MySQL 8 集成测试前，/workflow/** 不得开放给生产租户业务使用。
- Flowable 与 Warm-Flow 通过同一套验收用例比较后再定最终引擎，避免同时维护两套运行时。

详细检查项见 docs/warm-flow-tenant-readiness-audit.md。
