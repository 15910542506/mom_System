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

已在 MOM 自有安全模块中增加 Warm-Flow 核心表白名单，覆盖 flow_definition、flow_node、flow_skip、flow_instance、flow_task、flow_his_task、flow_user、flow_event_wait；flow_instance_biz_ext 由 V002 增加 tenant_id 后纳入。flow_category 与 flow_spel 暂按平台全局配置表处理，租户上下文内的 INSERT/UPDATE/DELETE 已被写守卫拒绝；平台管理员维护入口尚未实现。test_leave 为演示表，当前按租户表强制注入 tenant_id，因上游 DDL 无该列会失败关闭，不得启用演示接口。注意：代码已纳入插件策略不等于宿主运行时已装配，也不等于已通过 SQL 集成测试。

### 2.3 JOIN 必须逐表验证

已检查的 FlwTaskMapper 查询会关联 FlowUser、FlowTask、FlowDefinition、FlowInstance 和 FlowInstanceBizExt。即使扩展表有 tenant_id，也不能证明其他引擎表以及 JOIN 结果没有跨租户泄露。必须审计 Warm-Flow starter 内部 Mapper、动态 SQL、分页 count SQL、批量更新/删除及引擎服务调用路径。

### 2.4 权限注解不等于租户归属校验

@SaCheckPermission 只解决权限点，不会自动证明流程定义、实例、任务、变量、历史任务属于当前租户。每次通过 ID 读取或变更流程对象时，都必须由服务端验证对象归属、当前用户处理权和组织授权。

### 2.5 异步与事件上下文

定时器、事件监听、LiteFlow 组件、消息通知、异步任务可能脱离原始 HTTP 线程。必须在任务持久化时记录 tenant_id，并在执行时从可信持久化记录恢复上下文；不能依赖 ThreadLocal 自动跨线程传播，也不能在上下文缺失时退化成全局处理。

## 3. POC 必须完成的工作

1. 获取并固定 Warm-Flow starter 版本及其完整依赖树、许可证和官方租户扩展点。
2. 已检查上游 script/sql/ry_workflow.sql：8 张核心表已有 tenant_id varchar(40)。MOM TenantLineHandler 与 INSERT/UPDATE 写守卫已扩展到这些表；V002 为 flow_instance_biz_ext 增加 tenant_id 并按实例归属回填。POC 仍需逐表审查主外键、索引、引擎内部 Mapper 和实际版本 DDL。
3. 明确共享表 tenant_id 或租户独立 schema/database 方案。flow_category、flow_spel 当前作为全局配置表，租户上下文内的写操作由 guard 拒绝；独立平台管理员维护入口尚未实现。若产品决定租户自定义，必须增加 tenant_id。核心表 tenant_id 为 varchar(40)，适配层使用 MOM long tenantId 的规范十进制字符串表达式，必须通过 MySQL 8 验证。所有查询/更新/删除均强制租户条件。
4. 适配 /workflow/** 的租户请求上下文，保证在 Sa-Token 登录认证之后运行。
5. 服务层以当前 TenantContext 为唯一租户来源；请求体、路径参数、流程变量均不得覆盖 tenant_id。
6. 审计 JOIN、子查询、分页 count、批量操作、流程启动、任务完成、撤回、转办、历史轨迹和附件下载。
7. 为定时器、事件监听、LiteFlow、消息消费和异步线程建立可信租户上下文恢复机制。
8. 使用 MySQL 8 Testcontainers 建立租户 A/B 双租户测试：互相不可见、不能通过伪造实例/任务 ID 读取或操作、候选人不能跨租户、异步任务不能串租户。
9. 建立无 TenantContext、未知 tenant_id、停用成员、过期租户时的失败关闭测试。
10. 对 Warm-Flow 和 Flowable 使用同一套用例、数据模型与压力基准比较，再决定最终引擎。

## 4. 当前结论与限制

- Warm-Flow 已有审批业务能力，适合作为首选复用候选。
- MOM 安全模块的 SQL 表策略和 INSERT/UPDATE 写守卫已扩展到 Warm-Flow 核心表；/workflow/** 请求拦截器注册顺序、宿主实际装配和服务层对象归属校验仍未完成。
- V002 尚需在已安装 Warm-Flow schema 的数据库中执行并验证回填结果；目前尚无服务层归属校验和 MySQL 8 双租户端到端测试证据。
- 因此，**不能把当前上游工作流模块描述为已实现 MOM 多租户安全，也不能在生产环境直接开放工作流业务接口**。
- 不直接修改上游 Git 子模块；所有适配与增强在 MOM 自有模块中实现。


## 5. DDL 复核补充

对固定上游 script/sql/ry_workflow.sql 的复核结果：
- 已有 tenant_id varchar(40)：flow_definition、flow_node、flow_skip、flow_instance、flow_task、flow_his_task、flow_user、flow_event_wait。
- 尚无 tenant_id：flow_category、flow_spel、flow_instance_biz_ext、test_leave。
- 这只是上游 SQL 脚本的静态审查；实际安装版本、升级脚本、starter 内部 SQL 仍须对照。
- Warm-Flow 核心表 tenant_id 是字符串，而 MOM 当前 TenantIdentity 使用 long。必须定义唯一的字符串化规则（例如十进制租户 ID），并对空值、前导零、超长、伪造值进行测试；不得依赖数据库隐式类型转换作为安全边界。
- 流程分类、表达式定义是否全局共享需形成产品决策；若为租户私有配置必须增加 tenant_id 并强制过滤。flow_instance_biz_ext 关联实例，应增加 tenant_id 或在每次读写时通过带租户谓词的实例关联约束归属。演示 test_leave 不得作为正式 MOM 业务数据模型。


## 6. 本轮代码落地（develop）

- TenantTablePolicy 增加 Warm-Flow 核心表白名单。
- MomTenantLineHandler 现在覆盖 MOM 租户表和 Warm-Flow 核心流程表；流程租户 ID 以规范十进制字符串表达，避免将 varchar tenant_id 当数值比较。
- MomTenantInsertGuardInterceptor 的 INSERT/UPDATE 保护扩展到上述 Warm-Flow 表：禁止调用方写 tenant_id、禁止更新 tenant_id、无可信 TenantContext 拒绝。
- db/migration/V002__warm_flow_tenant_extension.sql 为 flow_instance_biz_ext 增加 tenant_id，并按 flow_instance.tenant_id 回填；孤儿记录保留 NULL 供数据质量检查，不自动归属到任意租户。
- flow_category、flow_spel 暂作为平台级全局配置表，不纳入租户行过滤；必须限制为平台管理员可维护。若将来开放租户自定义，需新增 tenant_id 和相应测试。

重要：上述代码仍需由宿主应用导入并运行，且需 MySQL 8 双租户测试。不能据此宣称工作流已生产就绪。


## 7. 全局配置与演示表保护

- flow_category、flow_spel 暂定平台全局配置；MomTenantInsertGuardInterceptor 已拒绝持有 TenantContext 的请求对其执行 INSERT/UPDATE/DELETE。租户只读列表仍是共享数据；平台管理员独立维护入口尚未实现。
- test_leave 没有 tenant_id，已纳入租户 SQL 白名单以强制追加 tenant_id 谓词；在真实 DDL 上会因缺少列而失败关闭。正式部署不得开放该演示接口，后续应移除演示控制器或迁移为正式 MOM 业务表。


## 8. Warm-Flow 官方多租户集成方式

Warm-Flow 官方多租户文档明确区分 ORM 集成方式：MyBatis-Plus 模式应使用 MyBatis-Plus 自身的 TenantLineHandler；通用 Warm-Flow TenantHandler 目前由 MyBatis 扩展消费，MyBatis-Plus 扩展不读取它。因此本项目采用 MOM 的统一 TenantLineHandler 表白名单，不再叠加一套 Warm-Flow 通用 TenantHandler。POC 仍需核实 2.1.1 starter 的实际默认配置，避免双重 SQL 改写。

参考：
- https://warm-flow.cn/master/advanced/tenant.html
- https://sgs98.github.io/warm-flow-doc/master/advanced/tenant.html


## 9. 当前运行时接入状态

MOM RuoYi adapter 已自动注册 /mom/** 和 /workflow/** 的 TenantContextInterceptor，并在读取 LoginHelper.getUserId() 前调用 StpUtil.checkLogin()。但尚未建立宿主应用 MockMvc 端到端用例，尚未在 MySQL 8 Testcontainers 上验证 TenantLineInnerInterceptor 对 flow_* VARCHAR(40) 与 MOM BIGINT tenant_id 的实际 SQL 行为。当前 CI 的 H2/单元测试只能证明策略代码和 SQL AST 解析，不替代真实 MySQL 集成测试。


## 10. Pinned RuoYi workflow schema reconciliation

The pinned RuoYi-Vue-Plus 6.1.0 submodule commit `835246ebeb7b70ee9b5c9b8dd20c935f736be4d2` declares Warm-Flow 2.1.1. Its checked-in `script/sql/ry_workflow.sql` creates the eight Warm-Flow core tables but does not create `flow_instance_biz_ext`, `flow_category`, or `flow_spel`, although the workflow entities map to these names. Migrations V002/V003 now create the missing extension/catalog tables and tenant-scope the business extension. Confirm column lengths and seed data against the exact pinned module before production rollout.

Global `flow_category` and `flow_spel` writes are intentionally denied while TenantContext is active. A dedicated platform-administrator maintenance endpoint and audit path are still required; tenant workflow controllers must not bypass the write guard.


## 11. 数据库迁移与上线前数据检查

执行顺序（MySQL 8）：

1. 按固定上游版本执行 RuoYi 系统基础 SQL。
2. 执行上游 `framework/ruoyi-vue-plus/script/sql/ry_workflow.sql`，创建 Warm-Flow 八张核心表。
3. 执行 `db/migration/V001__mom_platform_base.sql`。
4. 执行 `db/migration/V002__warm_flow_tenant_extension.sql`，创建/补齐业务扩展表及 tenant_id。
5. 执行 `db/migration/V003__warm_flow_global_catalogs.sql`，创建流程分类和 SpEL 全局目录。

上线上下文启用前，必须检查所有租户业务表的 tenant_id 是否为空。上游 Warm-Flow 核心表把 tenant_id 定义为可空字段，历史数据不能自动归属到某个 MOM 租户；必须由业务数据负责人提供映射，禁止将全部 NULL 行粗暴更新为同一个租户。审计 SQL 和执行说明见 `db/migration/README.md`。

`flow_category`、`flow_spel` 是共享平台目录，租户请求只读；当前 guard 会拒绝 TenantContext 下的写操作。平台管理员独立维护 API、权限与审计尚未实现，因此不能开放这两张表的写入口。请假演示表 `test_leave` 不属于八张核心表；演示接口必须保持关闭，直至正式迁移并通过租户验证。

Warm-Flow 定时器目前不得仅因引擎支持就直接开启。必须先接入定时任务的租户恢复、失败重试、重复触发幂等和审计，再允许 `warm-flow.timer-enabled=true`。
