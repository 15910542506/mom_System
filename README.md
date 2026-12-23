# 离散制造业 MOM 平台

面向离散制造与检修业务的制造运营管理平台（Manufacturing Operations Management）。

## 项目基线

- 正式仓库：`15910542506/mom_System`
- 开发分支：`develop`（所有开发先进入此分支，`main` 保持稳定）
- 后端基础框架：Dromara RuoYi-Vue-Plus **6.1.0**
- 上游仓库： https://github.com/dromara/RuoYi-Vue-Plus
- 上游分支：`6.X`
- 上游基线提交：`835246ebeb7b70ee9b5c9b8dd20c935f736be4d2`
- 上游版本声明：`pom.xml` 中 `revision=6.1.0`
- 前端：Vue 3 + TypeScript + Element Plus（采用上游官方 Vue 前端）
- 部署：私有化部署；支持离线环境
- 授权：离线 License 文件，客户端公钥验签
- 租户：多租户；租户内支持多组织/多工厂数据权限

## 技术基线提示

上游 6.1.0 的 POM 声明 JDK 21、Spring Boot 4.1.2、MyBatis-Plus 3.5.18、Sa-Token 1.46.0。该版本作为当前候选固定基线；正式合入前必须完成 JDK/Maven/前端构建及依赖兼容性验证。不得将未经验证的 `master` 或浮动分支直接作为生产依赖。

## 建设范围

1. 平台底座：租户、组织、权限、License、审计与隔离。
2. 制造主数据：产品、物料、BOM、工艺路线、工序、设备、工装、人员、班组。
3. 生产执行：订单、计划、工单、派工、报工、完工与进度。
4. 物料质量：齐套、领退补料、检验、不合格品、追溯。
5. 设备绩效：维修保养、设备状态、OEE、质量/交付/成本分析。
6. 集成与交付：ERP/PLM/WMS/SCADA、离线部署、备份恢复、升级与授权。

## 当前状态

当前提交建立 MOM 项目工程规范、架构决策与 P0 数据库初始设计；**这不是已完成的可运行系统**。上游 RuoYi-Vue-Plus 源码接入、模块集成、构建测试与业务功能将按阶段持续提交。

## 文档

- [总体架构](docs/architecture.md)
- [开发路线图与验收标准](docs/roadmap.md)
- [工程基线与上游接入记录](docs/engineering-baseline.md)
- [数据库初始化设计](db/migration/V001__mom_platform_base.sql)

## 开发约定

- 禁止直接向 `main` 推送未验收开发代码。
- 所有业务表必须具备租户归属；平台级表必须明确标注全局作用域。
- 所有数据权限必须在后端执行，不能依赖前端隐藏按钮或筛选条件。
- 新增表、索引、约束必须通过版本化迁移脚本管理。
- 不提交真实密码、私钥、客户 License 或生产数据。
