# MOM Platform Security Context

A small JDK 21 library providing explicit tenant identity scoping and safe propagation to asynchronous tasks.

## Security contract

- Create `TenantIdentity` only after the server has verified the authenticated user's active membership in the selected tenant and the selected organization grant.
- Never trust `tenantId` or `orgId` from request bodies, query parameters, or headers as authorization evidence.
- Wrap request handling in `try (var scope = TenantContext.open(identity)) { ... }`.
- Capture and propagate identity explicitly with `TenantContextSnapshot.capture().wrap(task)`; do not use `InheritableThreadLocal`.
- Every pooled-thread task must use a wrapper or start with a clean context. The wrapper restores the worker's previous context even when the task fails.
- Organization grants are resolved by `OrganizationScopeResolver` using trusted tenant-local organization nodes and SELF/SUBTREE grants. No grant means no organization access; missing/disabled grant targets and broken/cyclic trees fail closed.
- The module now includes a MOM-table `TenantLineHandler`, an installer that places it first in the existing MyBatis-Plus chain, Spring configuration for that installer, JDBC membership lookup, and request-interceptor beans. The host must explicitly import the configurations, provide an `AuthenticatedUserIdProvider` backed by its authenticated IAM session, and register the request interceptor after Sa-Token authentication on MOM tenant API paths. Organization grant enforcement and audit logging remain host/service responsibilities. These adapter classes do not prove that the host has activated tenant isolation.

## Build

```bash
mvn -B test
```


## SQL 写入租户字段约束

MyBatis-Plus 的租户插件默认会在 INSERT 已包含 `tenant_id` 时跳过追加，因此平台安全模块额外提供 `MomTenantInsertGuardInterceptor`。安装器保证该 Guard 位于租户插件之前：MOM 业务 INSERT 必须显式列出字段且不能由 SQL/调用方提供 `tenant_id`，随后由租户插件注入可信上下文中的租户 ID。MOM 业务实体不得把请求 DTO 中的租户 ID 映射进 INSERT 列表；自定义 XML/原生 SQL 同样必须遵守该契约。该 Guard 同时拒绝 MOM 业务 UPDATE 修改 `tenant_id`，并要求 INSERT/UPDATE 执行时存在可信租户上下文。

当前 Guard 只解析 MyBatis `StatementHandler` 中可由 JSQLParser 识别的单条 INSERT/UPDATE。它不等于对所有 SQL 通道的完整保护：多语句、部分方言语法、批量导入、存储过程、数据库触发器、直接 JDBC、绕过 MyBatis 的任务，以及被显式忽略租户插件的 Mapper 均需额外审计与集成测试。DELETE/SELECT 的实际租户谓词仍依赖租户插件挂载成功；JOIN/子查询、动态表名和原生 SQL 仍需真实 MySQL 测试。禁止业务 Mapper 使用 `@InterceptorIgnore(tenantLine = "true")`，除非经安全评审的专用平台运维路径。
