# 离散制造业 MOM 平台

面向离散制造与检修业务的制造运营管理平台（Manufacturing Operations Management）。

## 项目基线

- 正式仓库：`15910542506/mom_System`
- 开发分支：`develop`（所有开发先进入此分支，`main` 保持稳定）
- 后端基础框架：Dromara RuoYi-Vue-Plus **6.1.0**
- 后端源码子模块：`framework/ruoyi-vue-plus`
- 前端源码子模块：`frontend/plus-ui`
- 后端上游固定提交：`835246ebeb7b70ee9b5c9b8dd20c935f736be4d2`
- 前端上游固定提交：`8f681f3c758cb0fdaaab13f8ba8d51b50c8acfe1`（6.X-Vue）
- 部署：私有化部署；支持离线环境
- 授权：离线 License 文件，客户端公钥验签
- 租户：多租户；租户内支持多组织/多工厂数据权限

## 获取完整源码

本项目通过 Git Submodule 固定上游源码版本，保留上游独立历史和许可证。首次克隆请使用：

```bash
git clone --recurse-submodules https://github.com/15910542506/mom_System.git
cd mom_System
git checkout develop
git submodule status
```

已克隆但未下载子模块时执行：

```bash
git submodule update --init --recursive
```

## 技术基线

后端上游固定在 RuoYi-Vue-Plus 6.1.0。MOM 构建目标为 Java 17（通过 Maven 属性覆盖上游默认值），Spring Boot 4.1.2、MyBatis-Plus 3.5.18、Sa-Token 1.46.0。前端采用官方 6.X-Vue 分支。上游源码接入后仍须执行干净环境构建、依赖兼容性与安全验证，不能把源码已固定等同于构建已通过。

## 建设范围

1. 平台底座：租户、组织、权限、License、审计与隔离。
2. 制造主数据：产品、物料、BOM、工艺路线、工序、设备、工装、人员、班组。
3. 生产执行：订单、计划、工单、派工、报工、完工与进度。
4. 物料质量：齐套、领退补料、检验、不合格品、追溯。
5. 设备绩效：维修保养、设备状态、OEE、质量/交付/成本分析。
6. 集成与交付：ERP/PLM/WMS/SCADA、离线部署、备份恢复、升级与授权。

## 当前状态

已建立工程规范、架构决策、P0 数据库初始设计，并将后端和前端上游源码固定为 Git 子模块。**已增加独立的 Ed25519 License 验签模块与单元测试，并建立对应 CI 测试任务；已补充租户隔离设计和租户成员模型。完整前后端构建、License 模块实际测试及业务模块集成仍待 CI/本地环境验证，因此不是已完成的可运行 MOM 系统。**

## 文档

- [总体架构](docs/architecture.md)
- [开发路线图与验收标准](docs/roadmap.md)
- [工程基线与上游接入记录](docs/engineering-baseline.md)
- [数据库初始化设计](db/migration/V001__mom_platform_base.sql)
- [租户隔离设计](docs/tenant-isolation-design.md)
- [RuoYi 认证与 MyBatis 租户隔离接入记录](docs/ruoyi-tenant-integration.md)
- [租户成员模型](docs/tenant-membership-model.md)
- [离线 License 规范](docs/offline-license-spec.md)
- [工作流平台设计](docs/workflow-platform-design.md)
- [报表与 BI 平台设计](docs/reporting-bi-platform-design.md)
- [平台级能力扩展路线图](docs/platform-capabilities-roadmap.md)

## 开发约定

- 禁止直接向 `main` 推送未验收开发代码。
- 所有业务表必须具备租户归属；平台级表必须明确标注全局作用域。
- 所有数据权限必须在后端执行，不能依赖前端隐藏按钮或筛选条件。
- 新增表、索引、约束必须通过版本化迁移脚本管理。
- 不提交真实密码、私钥、客户 License 或生产数据。
