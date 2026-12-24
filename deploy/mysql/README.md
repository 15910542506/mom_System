# 本地/测试环境 MySQL

本目录提供与 CI 一致的 MySQL 8.4.4 本地数据库服务。它只启动数据库，不代表 MOM 后端宿主已可运行。

## 启动

```powershell
Copy-Item .env.example .env
# 编辑 .env，设置强密码；不要提交 .env
docker compose up -d
docker compose ps
docker compose logs -f mysql
```

服务仅绑定到本机 `127.0.0.1`，避免默认暴露到局域网。数据保存在 Docker 命名卷 `mom_mysql_data` 中。

## 连接参数

- Host: `127.0.0.1`
- Port: `.env` 中的 `MYSQL_PORT`（默认 3306）
- Database: `MYSQL_DATABASE`（默认 mom）
- User: `MYSQL_USER`（默认 mom_app）

应用连接串示例：

```
jdbc:mysql://127.0.0.1:3306/mom?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai
```

## 初始化约束

1. 先按 `db/migration/README.md` 应用固定版本的 RuoYi 基础 SQL 和 Warm-Flow 核心 SQL。
2. 再严格按该文档的顺序执行 MOM schema migrations。
3. 确认 schema 正确后，才按文档顺序导入 `db/demo/` 中的童车演示数据。
4. 不要在生产库运行 demo fixtures；执行前备份数据库。
5. 生产环境必须使用独立密钥管理、备份策略、网络隔离和 TLS；不要直接复用本地 .env。

停止服务但保留数据：

```powershell
docker compose down
```

销毁容器和数据卷（不可恢复，谨慎执行）：

```powershell
docker compose down -v
```

当前交付边界：此 Compose 仅负责 MySQL。完整 RuoYi Admin 可执行 JAR、真实认证登录及 HTTP 端到端业务验收仍是独立发布门禁。
