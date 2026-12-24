# MOM 源码完整性审计（develop）

审计基准：`develop` 当前源码树及两个固定 Git Submodule 的提交。本文区分“源码存在”“模块构建通过”和“完整系统可运行”，不得互相替代。

## 1. 仓库结构与源码存在性

| 部分 | 当前情况 | 结论 |
|---|---|---|
| `frontend/plus-ui` | Git Submodule，固定提交 `8f681f3c758cb0fdaaab13f8ba8d51b50c8acfe1`；上游树 574 个条目 | 前端基础框架源码存在；不是 MOM 业务前端已完成 |
| `framework/ruoyi-vue-plus` | Git Submodule，固定提交 `835246ebeb7b70ee9b5c9b8dd20c935f736be4d2`；上游树 1782 个条目 | RuoYi 基础框架源码存在；GitHub 主仓库页面只显示子模块指针 |
| `mom-extensions` | 7 个自研模块、约 209 个 Java 源文件 | 业务后端源码存在；原先缺少统一 Maven reactor 入口 |
| `db` | migration、demo、integration、test SQL | 数据库结构及演示闭环脚本存在；不是运行态数据库服务 |
| `docs` | 架构、开发、部署、API 等文档 | 文档存在，仍需与实际可运行版本同步 |
| `deploy` | 当前分支没有该目录 | 生产部署配置模板缺失 |
| MOM 前端业务页面 | 固定前端子模块的 views 主要是 RuoYi 系统、监控、工作流、demo 页面；未检索到 MOM 制造业务页面/API 模块 | **生产、库存、质量、采购、销售等 MOM 专属前端页面尚未补齐** |

## 2. 已确认的具体缺口

1. `mom-extensions/pom.xml` 原先不存在，开发者只能逐个模块调用 Maven。已新增 Maven reactor 聚合入口，默认聚合 License、安全、制造核心、持久化和 API 模块；RuoYi 集成模块放在 `ruoyi-integration` profile。
2. Windows 后端构建脚本原先逐个安装模块。已调整为通过统一 reactor 执行测试和 package。
3. CI 新增统一 reactor 测试任务；必须以新提交对应的 Actions 结果为准。
4. `deploy/` 尚无正式模板。由于完整 Admin 宿主尚未通过 Java 17 构建/启动，不应先提交声称可直接生产使用的 compose 或 Nginx 配置。
5. 前端上游模板已有登录、系统管理、工作流等页面，但尚无与当前 MOM 后端 API 对应的完整制造业务页面。需要逐模块补充路由、菜单、API 类型、页面、权限和联调测试。

## 3. 完整性验收缺口

| 验收项 | 当前证据 | 状态 |
|---|---|---|
| 子模块源码固定版本可取回 | 两个 Git Submodule 固定 SHA 可访问 | 已确认 |
| 完整源码 ZIP | Actions 递归 checkout 并打包 | 已有工作流；每次下载仍需核对 artifact SHA |
| MOM 后端统一构建入口 | 新增 `mom-extensions/pom.xml` 和 CI reactor job | 等待本次 CI 验证 |
| 前端 MOM 业务功能 | 当前上游前端未发现 MOM 页面 | 未完成 |
| 完整 Admin JAR | 上游 Snail AI 1.1.1 字节码版本与 JDK 17 冲突 | 未完成 |
| 数据库迁移 | MySQL 8 migration/demo smoke tests | CI 覆盖的脚本范围内通过，不等于部署库验收 |
| 真实登录及权限验证 | 尚无完整宿主启动后的 HTTP/API E2E 证据 | 未完成 |
| 生产部署配置 | `deploy/` 不存在 | 未完成 |

## 4. 后续补全顺序

1. 先让本次统一 Maven reactor CI 通过，修复所有编译和依赖问题。
2. 处理 JDK 17 下完整 RuoYi Admin 宿主依赖兼容，生成真实可运行 JAR。
3. 按后端实际 API 合同补齐前端 MOM 页面：基础资料、BOM/工艺、采购、库存、生产计划/工单/报工/WIP、质量/NCR/返工、完工入库、销售发货、追溯和看板。
4. 为每个页面补齐 API client、类型定义、表单校验、权限指令、菜单 SQL、加载/错误/空状态和自动化测试。
5. 补齐 MySQL 8、Redis、宿主应用、Nginx 的部署模板和 Windows 本地启动说明。
6. 使用演示租户执行真实 HTTP 登录和端到端业务流程，保存可重复的测试证据。

## 5. 分支约束

所有修复仅提交到 `develop`，Java 目标固定 JDK 17。若 `develop` 与 `main` 分叉，不自动合并 `main` 的提交；先审查差异和影响，再决定是否回移。
