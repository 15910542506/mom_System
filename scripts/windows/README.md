# Windows 本地构建脚本

在仓库根目录使用 PowerShell 运行。建议使用 Windows PowerShell 5.1 或 PowerShell 7。

## 1. 环境要求

- Git for Windows（ZIP 源码包不需要 Git 子模块元数据，但需要 Git 执行环境检查时仍需安装）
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

**重要边界：** 这只是 MOM 模块级构建，不会生成完整 RuoYi Admin 可执行 JAR。完整宿主仍受上游 Snail AI 1.1.1 Java 字节码版本与 JDK 17 不兼容问题影响。不能据此声称后端已可启动或可登录。

## 4. 数据库

数据库脚本必须按 `db/migration/README.md` 的指定顺序执行。先在本地 MySQL 8 的空测试库验证；不要把 `db/demo/` 中的童车演示数据导入生产库。不要将真实密码写进脚本或提交到 Git。

## 5. 当前验收状态

- 完整源码 ZIP：由 Actions 自动递归检出子模块并打包；下载 Artifact 后解压一次即可得到项目目录。
- 前端：CI 和本地脚本执行生产构建。
- MOM 后端模块：CI 和本地脚本执行模块级测试/构建。
- 完整后端宿主、数据库连接后的登录与 REST 业务 E2E：尚未通过验收，不能视为已交付。
