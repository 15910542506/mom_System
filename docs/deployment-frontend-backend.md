# MOM 前后端分离部署与启动指南

本文对应仓库 `15910542506/mom_System` 的 `develop` 分支。项目采用前后端分离结构，但源码仍保留在同一个 Git 仓库中；不要把整个仓库误认为只有一个 Maven 工程。

> **Java 17 运行边界**：正式运行包不包含上游 `ruoyi-ai` / Snail AI 应用模块（AI 源码和上游子模块未删除）；其余 RuoYi Admin 宿主及 MOM 集成按 Java 17 构建。MOM 制造、库存、质量、生产、追溯和工作流不依赖该 Snail AI 模块。AI 聊天/Agent 功能在此运行配置中不可用。

## 1. 源码目录识别

| 路径 | 角色 | 是否需要部署 |
|---|---|---|
| `frontend/plus-ui/` | Vue 前端源码（Git 子模块） | 构建后部署静态文件 |
| `framework/ruoyi-vue-plus/` | RuoYi Spring Boot 后端宿主源码（Git 子模块） | 宿主可执行包构建成功后部署 |
| `mom-extensions/mom-manufacturing-api/` | MOM 制造 REST API | 随宿主后端集成，不单独部署 |
| `mom-extensions/mom-manufacturing-core/` | 制造领域业务规则 | 后端依赖，不单独部署 |
| `mom-extensions/mom-manufacturing-persistence/` | 数据库持久化实现 | 后端依赖，不单独部署 |
| `mom-extensions/mom-platform-security/` | MOM 安全与租户上下文 | 后端依赖，不单独部署 |
| `mom-extensions/mom-ruoyi-integration/` | MOM 与 RuoYi 宿主适配 | 后端依赖，不单独部署 |
| `mom-extensions/mom-workflow-governance/`、`mom-license/` | 工作流治理、离线授权模块 | 后端依赖/独立模块，按集成方式打包 |
| `db/migration/` | 数据库结构迁移脚本 | 部署/升级时执行 |
| `db/demo/` | 演示企业数据 | 仅演示/测试环境执行 |
| `db/integration/` | 宿主平台菜单等集成 SQL | 集成部署时按说明执行 |
| `docs/`、`scripts/`、`.github/` | 文档、脚本、CI | 通常不作为运行服务部署 |

## 2. 推荐的服务器部署目录

建议在服务器上将“部署产物”和“源码”分开。以下是建议的 Linux 目录，不要求把源码目录原样复制到生产服务器：

```text
/opt/mom/
├── frontend/
│   └── dist/                    # 前端 pnpm build 生成的静态文件
├── backend/
│   ├── app/                     # 后端可执行 JAR（宿主构建成功后放入）
│   └── config/
│       └── application-prod.yml # 外置生产配置，不提交 Git
├── nginx/
│   └── conf.d/
│       └── mom.conf             # 前端静态站点与 /prod-api 反向代理
├── db/
│   ├── migration/               # 版本化数据库迁移脚本
│   └── integration/             # 宿主菜单/权限集成 SQL
├── logs/
└── scripts/
    ├── start-backend.sh
    └── stop-backend.sh
```

数据库 MySQL 8、Redis 等基础服务建议独立部署或由运维平台统一管理。生产密码、License 私钥、数据库口令、Token 密钥只能放在服务器安全配置或密钥管理系统中，不得放进前端环境文件或提交到 Git。

## 3. 获取完整源码（Windows PowerShell）

先安装 Git、Node.js 22.12.x、JDK 17、Maven（项目后端优先使用 Maven Wrapper）、MySQL 8。克隆时必须递归下载子模块：

```powershell
git clone --branch develop --recurse-submodules https://github.com/15910542506/mom_System.git
cd mom_System
git submodule status
```

如果之前下载过主仓库但前端/框架目录为空：

```powershell
git checkout develop
git submodule sync --recursive
git submodule update --init --recursive
git submodule status
```

子模块状态行前面若出现 `-`，表示尚未初始化；应先执行上面的 update 命令。不要用 GitHub 页面上的普通 Download ZIP 代替递归克隆。

## Windows 一键检查与独立构建脚本

完整源码 ZIP 解压后，在仓库根目录打开 PowerShell：

```powershell
Set-ExecutionPolicy -Scope Process Bypass
.\scripts\windows\verify-environment.ps1
.\scripts\windows\build-frontend.ps1
.\scripts\windows\build-backend-modules.ps1
```

脚本会检查 Node.js 22.12.0、pnpm 10.34.5、JDK 17、Maven 和源码目录，并分别构建前端与 MOM 后端模块。具体环境要求和脚本能力边界见 [scripts/windows/README.md](../scripts/windows/README.md)。

**注意：后端模块构建不等于完整 Admin 宿主构建。** 完整后端宿主的 Java 17 兼容、启动、数据库连接和登录验收仍未完成，不能将下面的模块级命令视为可运行后端交付。

## 4. 前端：开发启动与生产打包

前端工作目录：`frontend/plus-ui`。

### 4.1 环境版本

- Node.js：22.12.0（与 CI 一致）
- pnpm：10.34.5（与 CI 一致）

PowerShell：

```powershell
node --version
corepack enable
corepack prepare pnpm@10.34.5 --activate
pnpm --version
```

### 4.2 安装依赖

```powershell
cd frontend/plus-ui
pnpm install --frozen-lockfile
```

`--frozen-lockfile` 会严格使用仓库锁文件；若失败，先检查 Node/pnpm 版本和网络/私有 npm 源，不要先删除锁文件。

### 4.3 本地开发启动

```powershell
pnpm dev
```

启动后以终端输出的本地地址为准（通常为 Vite 开发服务器地址）。本地联调前，需要确认前端开发环境文件中的 API base URL / proxy 指向后端地址；不要把生产服务器地址或密钥写进提交文件。

### 4.4 生产打包

```powershell
pnpm build
```

Vite 默认输出目录为 `dist/`。打包完成后，将 `frontend/plus-ui/dist/` 内的静态文件发布到服务器 `/opt/mom/frontend/dist/`，由 Nginx 提供访问。CI 已使用相同锁文件安装方式和 `pnpm build` 命令验证前端构建。

## 5. 后端：模块构建与宿主启动

后端目标版本固定为 **JDK 17**。不要用 JDK 21/更高版本替代，也不要擅自升级依赖。后端包含两层：

1. RuoYi-Vue-Plus 宿主：`framework/ruoyi-vue-plus/`；
2. MOM 扩展模块：`mom-extensions/`。

MOM 扩展模块是宿主的依赖，不是每个模块单独启动一个服务。

### 5.1 检查 Java 环境

```powershell
java -version
```

输出应为 Java 17。进入 RuoYi 子模块后使用仓库自带 Maven Wrapper（Windows 通常为 `mvnw.cmd`）。

### 5.2 构建 MOM 模块（模块级验证命令）

在仓库根目录执行。首次构建需要可访问 Maven 仓库：

```powershell
mvn -B -f mom-extensions/mom-license/pom.xml test
mvn -B -f mom-extensions/mom-platform-security/pom.xml test
mvn -B -f mom-extensions/mom-manufacturing-core/pom.xml test
mvn -B -f mom-extensions/mom-manufacturing-core/pom.xml -DskipTests install
mvn -B -f mom-extensions/mom-manufacturing-persistence/pom.xml test
mvn -B -f mom-extensions/mom-platform-security/pom.xml -DskipTests install
mvn -B -f mom-extensions/mom-manufacturing-persistence/pom.xml -DskipTests install
mvn -B -f mom-extensions/mom-manufacturing-api/pom.xml test
mvn -B -f mom-extensions/mom-manufacturing-api/pom.xml -DskipTests install
mvn -B -f mom-extensions/mom-ruoyi-integration/pom.xml test
```

上述命令用于构建/测试 MOM 模块并将模块安装到本机 Maven 仓库；它们**不等于**生成完整后端宿主 JAR。若本机 JDK 不是 17，先切换 JAVA_HOME，再执行。

### 5.3 构建 RuoYi 宿主中的 Java 17 兼容模块

CI 当前验证的宿主模块构建命令如下（仓库根目录执行）：

```powershell
cd framework/ruoyi-vue-plus
.\mvnw.cmd -B -Djava.version=17 -pl ruoyi-modules/ruoyi-system,ruoyi-modules/ruoyi-job,ruoyi-modules/ruoyi-workflow -am -DskipTests package
```

CI 在执行前还会运行仓库根目录的 `scripts/apply-java17-upstream-patches.sh`，并准备固定版本的 SnailJob 客户端依赖。Windows 环境如需复现完整 CI，应在 Git Bash/WSL 中按 CI workflow 执行脚本和依赖安装步骤。

### 5.4 Java 17 完整宿主构建

仓库脚本会对固定版本 RuoYi 子模块工作树应用可重复的 Java 17 兼容补丁，并将 Admin 的 `ruoyi-ai` 依赖替换为 MOM 运行时集成依赖。它不会删除或改写上游 Git 子模块提交，也不会移除上游 AI 源码；只影响当前 Java 17 运行包的依赖图。

在 Windows PowerShell（需安装 Git for Windows，确保 `bash` 可用）执行：

```powershell
.\scripts\windows\build-ruoyi-admin-java17.ps1
```

该脚本会在需要时检出固定 SHA 的 SnailJob 2.0.2 客户端源码并安装到本机 Maven 仓库，然后依次安装 RuoYi 依赖模块、MOM 运行集成模块，最后构建完整 `ruoyi-admin.jar`。构建后会检查包内含有 `mom-ruoyi-integration`，且不包含 `ruoyi-ai` / Snail AI 运行库。

**功能边界**：Java 17 运行包不提供上游 Snail AI Agent/聊天室能力；MOM 制造管理、登录、租户隔离、Swagger 和 RuoYi 其他模块不应依赖该 AI 模块。上游源码及子模块 SHA 保持不变。

### 5.5 宿主启动与运行验收

完整宿主 JAR 生成后，使用 MySQL 8、Redis 和外置安全配置启动，例如。CI 的 `Full RuoYi Admin package and login smoke test` 会先初始化空 MySQL 8 数据库和 MOM 迁移、启动 Redis，再启动 Java 17 Admin，检查 Actuator 健康状态，并使用上游测试账号完成真实密码登录。该检查通过后，才可认定宿主启动与登录链路在 CI 环境通过；生产环境仍需替换全部默认密钥、密码和数据库配置。

```powershell
java -jar <实际生成的宿主JAR文件名>.jar --spring.profiles.active=prod
```

生产配置建议通过外置配置文件或环境变量注入，具体配置位置以宿主 Spring Boot 配置加载规则为准。不要将占位符直接复制为真实文件名。

## 6. Nginx 前后端分离配置原则

Nginx 负责两件事：
- `/` 指向前端 `dist/` 静态文件目录，并配置 Vue Router history fallback；
- 前端 API 前缀（例如项目实际配置的 `/prod-api`）反向代理到后端宿主地址。

必须先从 `frontend/plus-ui` 的环境配置和请求封装中确认实际 API 前缀，再设置 Nginx，不能只凭示例猜测。反向代理需保留 Host、真实客户端 IP 和必要的转发协议头；上传接口还应配置合理的请求体大小和超时。生产环境应启用 HTTPS。

## 7. 数据库部署顺序

1. 准备 MySQL 8 数据库、字符集和最小权限业务账号。
2. 初始化固定 RuoYi 版本所需的基础 SQL（脚本位于 `framework/ruoyi-vue-plus/script/sql/`）。
3. 按 `db/migration/README.md` 中列出的顺序执行 MOM 版本迁移；不要简单按文件名盲目执行，因为历史版本存在跳号。
4. 集成 RuoYi 菜单时执行 `db/integration/V001__ruoyi_mom_api_docs_menu.sql`。
5. 仅在演示/测试环境执行 `db/demo/` 中的童车演示数据脚本；禁止在生产库导入演示租户数据。
6. 生产执行前先备份数据库，并在预生产环境验证迁移和回滚方案。

## 8. 发布检查清单

- [ ] 使用 `develop` 对应的已验收提交，递归子模块 SHA 与仓库记录一致
- [ ] Node.js 22.12.x / pnpm 10.34.5，`pnpm install --frozen-lockfile` 成功
- [ ] `pnpm build` 成功，静态产物已发布
- [ ] JDK 17，MOM 模块测试通过
- [ ] RuoYi Admin 完整宿主已在 JDK 17 成功 package，且 JAR 包含 MOM 集成、不含 Snail AI
- [ ] MySQL 8 迁移通过，已备份
- [ ] Redis、数据库、License、租户和密钥等生产配置已设置
- [ ] Nginx API 代理、HTTPS、前端路由刷新已验证
- [ ] CI 已完成 MySQL 8 + Redis + Java 17 Admin 启动和密码登录 smoke test
- [ ] 登录、权限、租户隔离、Swagger、核心制造业务 API 完成目标环境真实 HTTP 验收
- [ ] 日志、监控、备份恢复和升级方案已验证

## 9. CI 依据

当前构建基线以仓库 `.github/workflows/ci.yml` 为准。前端 CI 使用 Node 22.12.0 / pnpm 10.34.5；后端 CI 使用 Temurin JDK 17。CI 中模块测试通过并不代表完整 Admin 宿主或生产部署已通过验收。
