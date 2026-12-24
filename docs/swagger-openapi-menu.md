# Swagger / OpenAPI 接口文档与平台菜单接入

## 1. 当前基线核验

后端固定子模块为 RuoYi-Vue-Plus commit `835246ebeb7b70ee9b5c9b8dd20c935f736be4d2`。该版本的 `ruoyi-common-doc` 已依赖 `springdoc-openapi-starter-webmvc-api`，`application.yml` 中 `springdoc.api-docs.enabled=true`，并配置演示、通用、系统、代码生成、工作流五个分组。

- OpenAPI JSON：`/v3/api-docs`
- 分组 OpenAPI：`/v3/api-docs/{group}`（group 使用下表分组标识）
- Swagger UI：MOM RuoYi integration 已显式引入与宿主 BOM 对齐的 `springdoc-openapi-starter-webmvc-ui:3.1.1`，预期入口为 `/swagger-ui/index.html`；仍须在完整宿主启动后做 HTTP 实测。
- 不要在生产环境匿名开放文档；通过网关/安全配置限制访问，避免暴露内部接口结构。

## 2. 分组说明

| 分组显示名 | 扫描包 | 范围 |
|---|---|---|
| 1.演示模块 | `org.dromara.demo` | 示例接口 |
| 2.通用模块 | `org.dromara.web` | 通用 Web 接口 |
| 3.系统模块 | `org.dromara.system` | 用户、角色、部门、菜单等 |
| 4.代码生成模块 | `org.dromara.gen` | 代码生成 |
| 5.工作流模块 | `org.dromara.workflow` | Warm-Flow 接口 |

MOM Controller 的接口边界见 `docs/manufacturing-api-integration.md`。`MomRuoYiIntegrationConfiguration` 注册 `6.MOM制造模块` 分组，扫描 `com.mom.manufacturing.api` 并限定 `/mom/api/v1/**`；Controller 使用 `@Tag(name="MOM制造模块")`，完工入库与销售发货使用 `@Operation` 描述事务约束。API 模块使用与宿主固定版本一致的 Springdoc 3.1.1。

## 3. 菜单接入

执行 `db/demo/V007__demo_api_docs_menu.sql`。脚本在系统菜单表中新增“接口文档”外链菜单，指向同源 `/swagger-ui/index.html`。**执行前必须先验证宿主 Swagger UI 依赖和实际路径**；若宿主未引入 UI starter，应先在后端宿主模块增加 `springdoc-openapi-starter-webmvc-ui`（版本由 Springdoc BOM 管理，不要单独硬编码），并通过 Java 17 CI 验证。若采用反向代理 context-path，应同步调整菜单 URL。

菜单权限由现有角色授权机制管理；脚本不会给所有角色自动授权。请在系统管理→角色管理中仅给开发/平台管理员角色分配“接口文档”。

## 4. 发布门禁

1. 验证 `/v3/api-docs` 返回 200 且 JSON 可解析。
2. 验证 Swagger UI 静态资源与页面实际可加载；未引入 UI starter 时菜单不得上线。
3. 验证登录态/权限策略：未授权用户不能访问内部文档。
4. 对每个 MOM Controller 检查 tag、summary、request/response schema、错误码、租户/组织权限说明。
5. 对外接口不得在文档示例中包含真实 token、密码、License 私钥或客户数据。

## 5. 当前边界

当前 MOM 根仓库把 RuoYi 后端和 Vue 前端作为固定 Git 子模块；本轮在根仓库 MOM 扩展集成模块内完成 OpenAPI 分组、UI 依赖和文档权限拦截，不直接修改上游子模块。宿主只需将 `mom-ruoyi-integration` 模块加入 `ruoyi-admin` 的依赖。`AutoConfiguration.imports` 会自动注册 MOM 安全/文档分组；当宿主提供 `DataSource` 和 RuoYi MyBatis-Plus `IdentifierGenerator` 时，集成模块会将宿主 Snowflake 生成器适配为 `LongSupplier`（若宿主自定义了 `LongSupplier` 则优先使用），自动加载 `ManufacturingApiConfiguration` 与 MOM REST Controller；同时提供 UTC `Clock` 默认 Bean。CI 编译通过不等于宿主已启动验收；完整验收仍须对 `/v3/api-docs/6.MOM制造模块` 返回 200 且 JSON 可解析、Swagger UI 静态资源可加载、无权限用户返回 401/403、有权限用户可访问进行真实宿主 HTTP 测试。
