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

## 源码目录结构

仓库按“前端业务界面、MOM 后端业务模块、基础平台框架”三部分组织。**这三个目录各司其职，不需要再额外套一层 `backend/`，也不要把基础平台框架误认为 MOM 自研业务代码。**

```text
mom_System/
├── frontend/
│   └── plus-ui/                         # 前端代码：Vue 页面、路由、组件、API 请求
│
├── mom-extensions/                      # 后端代码：MOM 自研 Java 业务模块
│   ├── mom-manufacturing-api/            # REST API、控制器
│   ├── mom-manufacturing-core/           # 制造业务领域逻辑
│   ├── mom-manufacturing-persistence/    # 数据库访问、持久化
│   ├── mom-platform-security/            # 平台安全、租户隔离
│   ├── mom-ruoyi-integration/             # 与基础平台集成
│   ├── mom-workflow-governance/           # 工作流治理
│   └── mom-license/                       # 离线授权
│
├── framework/
│   └── ruoyi-vue-plus/                   # 基础平台框架：Spring Boot 宿主、通用能力
│
├── db/                                   # 数据库迁移、初始化、演示和集成 SQL
├── docs/                                 # 架构、开发、部署、API 和用户文档
├── scripts/                              # 构建、检查、部署和数据维护脚本
├── deploy/                               # Docker、Nginx 和部署配置
└── .github/                              # CI/CD 工作流
```

| 目录 | 代码归属 | 主要内容 |
|---|---|---|
| `frontend/plus-ui/` | 前端 | Vue 页面、菜单、导航、表格表单、图表、API 请求 |
| `mom-extensions/` | MOM 后端 | Java 17 / Spring Boot 业务模块 |
| `framework/ruoyi-vue-plus/` | 基础平台 | RuoYi-Vue-Plus 上游框架和后端宿主 |
| `db/` | 数据库 | Migration、初始化 SQL、演示数据、集成 SQL |
| `docs/` | 文档 | 架构、开发规范、部署、API、用户手册 |
| `scripts/`、`.github/`、`deploy/` | 工程交付 | 构建、CI/CD、部署配置 |

**Git 子模块说明：** `frontend/plus-ui/` 与 `framework/ruoyi-vue-plus/` 是固定提交的 Git Submodule；`mom-extensions/` 是本仓库直接维护的 MOM 自研源码。完整源码请使用递归克隆或 Actions 的 Complete Source Bundle，普通 GitHub Download ZIP 不包含子模块内容。

## 获取完整源码

> **重要：不要使用 GitHub 页面上的 `Code → Download ZIP` 获取完整项目。** 该 ZIP 不包含 Git Submodule 的实际源码，前端 `frontend/plus-ui` 和后端框架 `framework/ruoyi-vue-plus` 会缺失，下载后无法完整构建。

推荐方式（需要安装 Git）：

```bash
git clone --branch develop --recurse-submodules https://github.com/15910542506/mom_System.git
cd mom_System
git submodule status --recursive
```

如果希望使用 ZIP，请下载 GitHub Actions 自动生成的 **完整源码 Artifact**：

1. 打开 GitHub 仓库的 **Actions → MOM Complete Source Bundle**。
2. 选择最新成功且对应目标 `develop` 提交的运行记录。
3. 在页面底部 **Artifacts** 下载 `mom-System-complete-source-<commit>`。
4. **只需解压一次**，解压后直接得到 `mom_System/` 完整项目目录，包含前端、后端子模块、数据库、文档及隐藏的 CI 配置。

包内的 `SOURCE-BUNDLE.txt` 记录主仓库提交和固定的子模块版本。该包是完整源码，不代表已经构建好的可运行安装包；当前后端完整宿主构建/启动仍需通过部署指南中的发布门禁。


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

已建立 MOM 制造业务模块、数据库迁移、童车演示闭环数据和自动化 CI。当前 CI 已验证前端生产构建、多个 MOM 后端模块测试/编译、RuoYi MOM 集成适配器测试，以及 MySQL 8 迁移和演示数据断言。**完整 RuoYi Admin 宿主的最终可执行包构建与运行态验收仍是独立发布门禁**；上游 Snail AI 依赖存在 Java 字节码版本与 Java 17 目标兼容问题，不能将模块级 CI 通过描述为完整 MOM 系统已经可部署上线。

## 文档

- [前后端分离部署、启动与打包指南](docs/deployment-frontend-backend.md)
- [源码完整性审计与待补齐清单](docs/completeness-audit.md)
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
