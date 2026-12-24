# Windows 本地构建脚本

在仓库根目录使用 PowerShell 运行。建议使用 Windows PowerShell 5.1 或 PowerShell 7。

## 1. 环境要求

- Git for Windows（提供 Git 和 Bash；完整宿主构建脚本需要 Bash 执行 Java 17 上游补丁）
- Python 3.11+（确保 `python3` 命令可用，用于安全、可重复地修改固定上游子模块工作树）
- JDK 17
- Node.js 22.12.0（包含 Corepack）
- pnpm 10.34.5（由 Corepack 固定）
- Apache Maven 3.9.x
- MySQL 8 客户端（仅用于数据库导入/检查）

先执行：

```powershell
Set-ExecutionPolicy -Scope Process Bypass
.\scripts\windows\verify-environment.ps1
```

如果使用 Git clone 而不是完整源码 Artifact，必须递归初始化子模块：

```powershell
git submodule update --init --recursive
```

## 2. 前端独立构建

```powershell
.\scripts\windows\build-frontend.ps1
```

成功后检查 `frontend\plus-ui\dist\index.html`。

## 3. MOM 后端模块构建

```powershell
.\scripts\windows\build-backend-modules.ps1
```

脚本按依赖顺序执行 License、安全、制造领域、持久化和 API 模块的测试/安装，并对 Maven 仓库临时限流进行有限重试。

**模块构建与完整宿主构建是两项不同验收。** 上面的脚本只验证 MOM 独立模块，不生成 Admin JAR。若要构建完整 Java 17 宿主，继续执行：

```powershell
.\scripts\windows\build-ruoyi-admin-java17.ps1
```

该脚本要求 Git for Windows（提供 Bash）、JDK 17、Maven、Python 3.11+、Git for Windows Bash 和完整递归源码。脚本会检出固定 SHA 的 SnailJob 2.0.2 客户端源码并安装到本机 Maven 仓库；对 RuoYi 子模块应用可重复的 Java 17 兼容补丁；安装 MOM 运行时集成；最后构建并检查 `framework\ruoyi-vue-plus\ruoyi-admin\target\ruoyi-admin.jar`。

**Java 17 功能边界：** 只从 Admin 运行依赖中排除上游 `ruoyi-ai` / Snail AI 应用模块，保留上游 AI 源码和 Git 子模块提交不变。MOM 制造运行不依赖 Snail AI；AI Agent/聊天室功能不可用。

## 4. 数据库

数据库脚本必须按 `db/migration/README.md` 的指定顺序执行。先在本地 MySQL 8 的空测试库验证；不要把 `db/demo/` 中的童车演示数据导入生产库。不要将真实密码写进脚本或提交到 Git。

## 5. 当前验收状态

- 完整源码 ZIP：由 Actions 自动递归检出子模块并打包；下载 Artifact 后解压一次即可得到项目目录。
- 前端：CI 和本地脚本执行生产构建。
- MOM 后端模块：CI 和本地脚本执行模块级测试/构建。
- 完整 RuoYi Admin Java 17 宿主：由 `build-ruoyi-admin-java17.ps1` 构建；启动、数据库连接后的登录与 REST 业务 E2E 仍需在目标环境验收。
