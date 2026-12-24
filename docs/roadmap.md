# MOM 项目路线图与验收标准

## P0 平台底座

### P0-01 工程基线
- [x] 固定 RuoYi-Vue-Plus 后端 6.1.0 上游提交 SHA。
- [x] 固定官方 Vue 前端 6.X-Vue 上游提交 SHA。
- [x] 通过 Git Submodule 声明上游源码，保留上游历史和许可。
- [x] 建立架构、数据库草案、开发约定和忽略规则。
- [ ] 拉取子模块并在干净环境完成前后端构建。
- [x] 建立 CI 后端、前端构建、License 与平台安全单元测试任务；已取得成功运行记录。
- [ ] 将 MOM 自有模块接入上游 Maven 聚合工程及前端路由/权限体系。

验收：干净环境递归克隆可获得固定源码；前后端构建通过；依赖版本固定；无私钥/密码入库。

### P0-02 多租户与组织中心
- 租户、集团/法人、工厂/分厂、车间、产线、工作中心、班组。
- 用户与租户、组织授权关系。
- 组织树查询、启停用、编码唯一性与层级约束。

验收：两个租户，每租户三个工厂；组织关系和用户授权正确。

### P0-03 权限与数据隔离
- 登录态租户上下文；后端统一拦截与服务层校验。
- 租户隔离、组织数据范围、平台运维跨租户审计。
- 防止通过 ID、导出、批量接口、异步任务、缓存键绕过隔离。

验收：跨租户读写全部拒绝；租户内跨工厂访问按授权拒绝；导出/后台任务同样隔离。

### P0-04 离线 License
- 独立签发工具与私钥管理。
- 客户端公钥验签、授权内容和配额校验。
- 过期、篡改、模块未授权、数量超限、机器绑定失败等场景。

验收：合法 License 通过；篡改/过期/错误客户/未授权模块均拒绝；私钥不在客户端。

### P0-05 安全与回归
- 租户隔离、组织越权、License、审计、并发与异常测试。
- 依赖漏洞扫描、配置安全检查。

验收：形成可重复执行的自动化测试报告。

## P1 制造主数据
产品、物料、计量单位、BOM、工艺路线、工序、工作中心、设备、工装、人员、班组、生产日历。

## P2 订单与生产执行
客户订单、生产订单、计划排程、工单、工序派工、开工、报工、暂停、完工、进度跟踪。

## P3 物料与质量
物料齐套、领料/退料/补料、批次管理、来料/过程/完工检验、不合格品、返工返修。

## P4 设备、追溯与绩效
点检、保养、维修、故障管理；产品全流程追溯；OEE、质量、交付与成本分析。

## P5 工作流、报表 BI 与集成交付

### P5-A 工作流平台
Flowable 8 + BPMN 2.0 设计器，覆盖表单、任务中心、审批模式、SLA、通知、监控、版本和租户隔离。详细方案见 [工作流平台设计](workflow-platform-design.md)。

### P5-B 报表与 BI
Apache Superset 自助 BI + JasperReports 固定格式报表，建设数据集、指标语义层、仪表盘、报表模板、调度导出和租户行级安全。详细方案见 [报表与 BI 平台设计](reporting-bi-platform-design.md)。

### P5-C 集成与交付
ERP/PLM/WMS/SCADA 接口、设备数据采集、离线安装包、升级回滚、备份恢复、License 签发续期。

## 当前进度

- [x] 正式开发分支 `develop` 已创建。
- [x] 上游后端和前端版本已固定为子模块指针。
- [x] 架构、路线图和 P0 数据库草案已建立。
- [ ] 子模块递归克隆与构建验证。
- [x] MOM 自有安全核心：租户上下文、异步上下文快照、组织授权解析、租户成员状态验证、MyBatis TenantLineHandler 策略、数据库成员查询与请求拦截器适配构件已提交。
- [x] MOM 安全适配构件：JDBC 成员查询、请求拦截器、Spring Bean 配置、MyBatis 租户拦截器安装器及顺序测试已提交。
- [x] MOM 写入字段防篡改：拦截 MOM 业务 INSERT 伪造 `tenant_id`，拒绝 UPDATE 修改 `tenant_id`，并要求可信租户上下文；单元测试及 CI 已通过。
- [ ] MyBatis SQL 全通道审计：DELETE/SELECT、JOIN/子查询、批量、多语句、XML/原生 SQL、插件忽略与 JDBC 绕过仍待 MySQL 8 集成验证。
- [ ] 将 MOM 自有模块接入正式 Maven 聚合工程并在宿主应用加载配置；Sa-Token 后的请求拦截器注册仍待宿主完成。
- [ ] 使用真实 MySQL 完成 SQL 租户过滤、组织授权、原生 SQL 与异步请求集成测试。
- [ ] 完成 MySQL 端到端跨租户/组织隔离测试、审计链路及 P0-02 至 P0-05 生产功能。


## 2026-12-24 制造业务闭环推进记录

- [x] 新增 V002 制造执行数据模型迁移草案：工单、工序、报工、库存余额/流水、领退补料、工序间在制品、质量检验/缺陷/返工、完工入库、销售发货、追溯事件。
- [x] 新增制造闭环事务约束、状态机、API 命名空间、童车企业验收场景与 Swagger 宿主验收标准。
- [ ] V002 尚未在 MySQL 8 实例执行；需要验证 DDL、约束、索引、升级/回滚策略及租户隔离。
- [ ] 服务层、Mapper、Controller、DTO、权限校验、幂等与事务实现尚未完成。
- [ ] 前端页面/菜单、实际 OpenAPI 生成与 Swagger UI 宿主接入尚未完成。
- [ ] 童车示范企业数据仍是验收设计，不代表已创建或已落库。
- [ ] 必须在固定 RuoYi 宿主应用中完成真实接口与跨租户测试后，才可验收该闭环。

## 2026-12-24 follow-up execution

- [x] Detected and removed the accidental duplicate schema migration V002__mom_manufacturing_execution.sql; retained the original V002__warm_flow_tenant_extension.sql.
- [x] Corrected the migration guide to include V009, V010, V011, V015 and V017, and distinguished the V018 stroller quality demo fixture from schema migrations.
- [x] Audited existing execution schema: V015 already defines production orders, work orders, operation snapshots and immutable work reports; V009 defines stock balances/ledger/reservations; V017 defines inspection lots, samples and NCR disposition.
- [x] Added tenant-scoped work-report history and work-order operation progress queries to persistence, API port/adapter/service/controller, plus a persistence test and API integration documentation.
- [ ] New Java changes have not yet been compiled or tested in GitHub Actions; CI status must be checked before claiming pass.
- [ ] Material issue/return/supplement, inter-operation WIP, rework automation, finished-goods receipt, sales shipment and production genealogy remain to be implemented against the existing V009/V015/V017 models.

- [x] Added V019 tenant-composite production trace event table; CI migration smoke now applies it after V017 and verifies the table exists.
- [x] Dispatch and work-report posting append genealogy events inside the same transaction; actor identity is sourced from authenticated tenant context.
- [x] Added GET report-history, operation-progress and production-trace APIs with tenant-scoped query permissions and limit validation.
- [ ] Stage 2 implementation is committed but awaits a non-cancelled Java 17 CI run; H2 tests were extended for history, progress, trace ordering and tenant isolation.
