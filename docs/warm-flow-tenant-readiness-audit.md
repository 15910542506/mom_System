# Warm-Flow 租户隔离就绪度审计

日期：2026-12-24
审计对象：RuoYi-Vue-Plus 固定上游 commit 835246ebeb7b70ee9b5c9b8dd20c935f736be4d2 中的 ruoyi-workflow 模块。
结论：**功能可复用，但当前不能作为多租户生产工作流直接启用。**

## 1. 已核实的能力

上游模块依赖：
- warm-flow-mybatis-plus-sb4-starter
- warm-flow-plugin-ui-sb-web
- ruoyi-common-liteflow

已检查的控制器/服务接口包括：
- 流程定义、流程分类、流程实例和流程任务。
- 启动流程、完成任务、待办/已办/抄送查询。
- 任务委派、转办、加签/减签、退回、终止、催办。
- 流程撤销、作废、挂起/激活、历史轨迹和变量查询。
- 有部分服务层单元测试。

因此，第一选择应是复用 Warm-Flow 并补齐 MOM 企业级能力，而不是立即引入第二套流程引擎。

## 2. 租户隔离阻断项

### 2.1 请求路径没有被现有 MOM 租户拦截器自动覆盖

现有 MOM 安全模块设计的业务路径为 /mom/**；上游工作流控制器使用 /workflow/**。若不显式将工作流路径纳入经过 Sa-Token 认证之后的租户请求上下文，控制器和服务可能在没有 TenantContext 的情况下执行。

### 2.2 引擎核心表不在当前租户拦截表范围内

现有 MomTenantLineHandler 只处理 mom_* 表（mom_tenant 除外）。上游工作流实体和 Mapper 使用 flow_* 表名；例如 FlowInstanceBizExt 映射 flow_instance_biz_ext。因此现有租户拦截器不会自动给这些表添加 tenant_id 谓词。

### 2.3 JOIN 必须逐表验证

已检查的 FlwTaskMapper 查询会关联 FlowUser、FlowTask、FlowDefinition、FlowInstance 和 FlowInstanceBizExt。即使扩展表有 tenant_id，也不能证明其他引擎表以及 JOIN 结果没有跨租户泄露。必须审计 Warm-Flow starter 内部 Mapper、动态 SQL、分页 count SQL、批量更新/删除及引擎服务调用路径。

### 2.4 权限注解不等于租户归属校验

@SaCheckPermission 只解决权限点，不会自动证明流程定义、实例、任务、变量、历史任务属于当前租户。每次通过 ID 读取或变更流程对象时，都必须由服务端验证对象归属、当前用户处理权和组织授权。

### 2.5 异步与事件上下文

定时器、事件监听、LiteFlow 组件、消息通知、异步任务可能脱离原始 HTTP 线程。必须在任务持久化时记录 tenant_id，并在执行时从可信持久化记录恢复上下文；不能依赖 ThreadLocal 自动跨线程传播，也不能在上下文缺失时退化成全局处理。

## 3. POC 必须完成的工作

1. 获取并固定 Warm-Flow starter 版本及其完整依赖树、许可证和官方租户扩展点。
2. 导出并审查引擎核心表 DDL，确认定义、实例、任务、历史、用户关联、变量、抄送、监听事件表的表名和主外键。
3. 明确共享表 tenant_id 或租户独立 schema/database 方案。若采用共享表，所有核心表必须有 tenant_id、索引和唯一约束；所有查询/更新/删除均强制租户条件。
4. 适配 /workflow/** 的租户请求上下文，保证在 Sa-Token 登录认证之后运行。
5. 服务层以当前 TenantContext 为唯一租户来源；请求体、路径参数、流程变量均不得覆盖 tenant_id。
6. 审计 JOIN、子查询、分页 count、批量操作、流程启动、任务完成、撤回、转办、历史轨迹和附件下载。
7. 为定时器、事件监听、LiteFlow、消息消费和异步线程建立可信租户上下文恢复机制。
8. 使用 MySQL 8 Testcontainers 建立租户 A/B 双租户测试：互相不可见、不能通过伪造实例/任务 ID 读取或操作、候选人不能跨租户、异步任务不能串租户。
9. 建立无 TenantContext、未知 tenant_id、停用成员、过期租户时的失败关闭测试。
10. 对 Warm-Flow 和 Flowable 使用同一套用例、数据模型与压力基准比较，再决定最终引擎。

## 4. 当前结论与限制

- Warm-Flow 已有审批业务能力，适合作为首选复用候选。
- 现有 MOM 租户模块并未覆盖 flow_* 表和 /workflow/** 请求路径。
- 目前尚无完成上述核心表改造、服务层归属校验和 MySQL 8 双租户测试的证据。
- 因此，**不能把当前上游工作流模块描述为已实现 MOM 多租户安全，也不能在生产环境直接开放工作流业务接口**。
- 不直接修改上游 Git 子模块；所有适配与增强在 MOM 自有模块中实现。
