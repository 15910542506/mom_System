# RuoYi-Vue-Plus 认证与 MyBatis 租户隔离接入记录

> 状态：适配设计已根据固定上游源码核查；生产接入尚未完成。本文不代表租户隔离已经启用。

## 1. 固定基线与核查范围

- 上游仓库：`dromara/RuoYi-Vue-Plus`
- 固定提交：`835246ebeb7b70ee9b5c9b8dd20c935f736be4d2`
- 版本：根 POM 声明 RuoYi-Vue-Plus 6.1.0、JDK 21、Spring Boot 4.1.2、MyBatis-Plus 3.5.18、Sa-Token 1.46.0。
- MOM 后端以 Git 子模块固定该提交，不直接修改上游子模块文件。

## 2. 已核实的接入点

### 2.1 登录态

上游登录用户对象：`ruoyi-api/src/main/java/org/dromara/system/api/model/LoginUser.java`。

当前对象包含 `userId`、`deptId`、角色、岗位和权限等字段，但没有 MOM 的 `tenantId`、租户成员状态或当前组织授权集合。不能把 `deptId` 当作租户 ID，也不能把部门数据权限直接当作 MOM 组织授权。

登录用户组装入口：`ruoyi-admin/src/main/java/org/dromara/web/service/SysLoginService.java` 的 `buildLoginUser(SysUserVo)`。后续应通过 MOM 租户成员服务验证用户可进入的租户，并建立独立的租户选择/切换流程。租户选择值即使来自 Header，也必须在服务端查询并验证 `userId + tenantId + membership status`，不能直接信任客户端值。

### 2.2 请求认证

上游认证入口：`ruoyi-common/ruoyi-common-security/src/main/java/org/dromara/common/security/config/SecurityConfig.java`。

其 Sa-Token MVC 拦截器执行 `StpUtil.checkLogin()`、校验 clientId 与 token 扩展信息。MOM 租户上下文必须在认证成功后建立，并在请求结束时关闭；未认证请求、健康检查、登录/租户选择等排除路径不得意外获得租户业务上下文。

实施时应使用独立适配配置，明确与 SaInterceptor 的执行顺序，并用 MockMvc 集成测试证明：无登录态、无租户、租户成员无效、租户停用均不能进入租户业务服务。不得在静态工具类中读取未经验证的 Header 来创建上下文。

### 2.3 MyBatis-Plus

上游配置：`ruoyi-common/ruoyi-common-mybatis/src/main/java/org/dromara/common/mybatis/config/MybatisPlusConfig.java`。

固定提交当前 `MybatisPlusInterceptor` 顺序为：
1. `PlusDataPermissionInterceptor`
2. `PaginationInnerInterceptor`
3. `OptimisticLockerInnerInterceptor`

实际没有注册 `TenantLineInnerInterceptor`。源码注释中提到插件能力不等于已经启用。

MOM 集成应由受控配置扩展拦截器链，租户过滤先于组织数据权限与分页执行。租户条件必须从已验证的 `TenantContext` 取得；缺少上下文时租户业务 SQL 应失败关闭，而不是退化为不过滤。插入操作必须校验/注入当前 tenant_id。全局表白名单必须极少、显式、可审计。

## 3. 建议的集成边界

保持 `mom-platform-security` 为不依赖 RuoYi 的纯 Java 安全核心；另建 MOM 适配层承接框架耦合：

- Sa-Token / Spring MVC 适配：解析登录用户、验证租户成员、建立和关闭 TenantContext。
- MyBatis-Plus 适配：TenantLineHandler、租户字段注入与全局表策略。
- 组织范围适配：从可信组织表与授权表加载数据，调用 OrganizationScopeResolver。
- 异步适配：线程池、定时任务、消息消费者、导出任务显式传递 TenantContextSnapshot。
- 审计适配：记录用户、租户、组织、操作、对象与跨租户运维原因。

不得把 MOM 适配代码直接提交到上游子模块；通过 MOM 自有模块和受控配置扩展。

## 4. 必须完成的集成测试

| 范围 | 用例 | 预期 |
|---|---|---|
| 请求认证 | 未登录访问租户 API | 401/拒绝，无 TenantContext |
| 租户成员 | 用户选择非成员租户 | 拒绝 |
| 租户状态 | 租户停用或成员禁用 | 拒绝 |
| 请求清理 | 请求成功、异常、超时 | ThreadLocal 均清理 |
| SQL 查询 | A 租户查询 B 租户记录 | 无数据 |
| SQL 写入 | A 租户更新/删除 B 记录 | 拒绝或影响 0 行 |
| SQL 插入 | 请求体伪造 tenant_id | 服务端覆盖或拒绝 |
| SQL 组合 | JOIN、子查询、分页、批量、XML、原生 SQL | 不得跨租户 |
| 组织范围 | 租户内未授权工厂 | 无数据/拒绝 |
| 异步 | 线程池任务执行后复用线程 | 不发生上下文泄漏 |
| 全局表 | 访问全局字典/配置表 | 仅显式白名单允许 |

## 5. 上线门槛

在上述适配代码、集成测试、迁移脚本与审计链路合并并通过 CI 之前，MOM 仍处于“租户安全基础构件已开发、框架隔离尚未接通”的状态。不得把当前进度标记为多租户生产可用。


## 6. 已实现的 MyBatis 租户策略组件（待框架挂载）

在 MOM 自有模块 `mom-platform-security` 中新增：

- `TenantMembership` 与 `TenantMembershipValidator`：将用户-租户成员状态和租户状态作为独立可信查询结果；只有成员 `ENABLED` 且租户 `ENABLED` 才能生成 `TenantIdentity`。待加入数据库服务层，在创建请求上下文前调用；客户端传入的 tenantId 不能直接构造身份。

- `MomTenantLineHandler`：基于 MyBatis-Plus 3.5.18 的 `TenantLineHandler`，租户 ID 只从 `TenantContext.require()` 读取；无上下文时抛出异常，失败关闭。
- 仅对 `mom_*` 表启用租户谓词；`mom_tenant` 是当前唯一全局 MOM 表，因为它是租户目录且本身没有 `tenant_id`。上游 `sys_*` 等表暂不纳入此处理器，避免在未完成用户/角色迁移前破坏既有平台数据。
- 新增测试覆盖 MOM 表范围、全局租户目录、从可信上下文取租户 ID、缺少上下文时拒绝。

**挂载动作仍未完成**：固定上游的 `MybatisPlusConfig` 仍需在 MOM 维护的集成分支/配置中将 `new TenantLineInnerInterceptor(new MomTenantLineHandler())` 放在数据权限拦截器之前。不能仅凭 Handler 类存在就宣称 SQL 隔离已经生效。

表命名约束：所有新增租户业务表必须使用 `mom_` 前缀并具有非空 `tenant_id`；任何新增全局表都必须经过安全评审并显式加入白名单。禁止在业务代码中通过 `@InterceptorIgnore(tenantLine = "true")` 绕过隔离。原生 SQL、XML、动态表名和多表 JOIN 必须纳入集成测试。

当前状态：策略组件已提交；CI 尚待针对该提交执行。请求级租户身份建立、成员状态验证、拦截器挂载与端到端隔离仍是未完成项。


## 7. 请求级租户适配构件（待宿主应用注册）

在 `mom-platform-security` 中新增了可供宿主应用装配的请求适配构件：

- `JdbcTenantMembershipRepository`：通过服务端 `JdbcTemplate` 联查 `mom_user_tenant` 与 `mom_tenant`，以已认证 userId 和请求租户选择值为查询条件；租户有效期不满足时映射为 `EXPIRED`。客户端租户 Header 仅用于选择，不作为授权凭据。
- `AuthenticatedUserIdProvider`：由宿主 IAM 适配实现，必须从 Sa-Token/RuoYi 已认证会话获取用户 ID，不得从请求参数或 Header 获取。
- `TenantContextInterceptor`：在宿主认证拦截器之后，对指定 MOM 租户业务 API 读取 `X-MOM-Tenant-Id`，执行数据库成员校验后才打开 TenantContext；在正常结束、异常结束及 Servlet 异步处理切换时关闭上下文。

宿主装配示意（仅对租户业务 API 注册，且顺序必须在 Sa-Token 登录认证之后）：

```java
registry.addInterceptor(tenantContextInterceptor)
    .addPathPatterns("/mom/**")
    .order(/* after the Sa-Token authentication interceptor */);
```

当前请求适配层不负责组织授权计算；创建上下文时 orgId 暂置为 0，业务服务仍必须在访问组织资源前调用可信组织授权解析器并校验目标组织。租户 Header 不得被用于绕过组织授权。

**尚未完成的宿主集成事项**：
1. 在 MOM 自有 Spring Boot 配置中提供 `AuthenticatedUserIdProvider`（通过固定版本 RuoYi 的 `LoginHelper` 获取已认证用户）。
2. 注册 `JdbcTenantMembershipRepository`、`TenantMembershipValidator` 与 `TenantContextInterceptor` Bean，并明确 Sa-Token 拦截器先执行。
3. 将 `TenantLineInnerInterceptor(new MomTenantLineHandler())` 实际加入 MyBatis-Plus 拦截器链，且置于数据权限与分页拦截器之前。
4. 增加基于真实 MySQL/Testcontainers 的端到端测试，覆盖 A/B 租户隔离、伪造 Header、停用成员、过期租户、异常清理、异步 dispatch、JOIN/子查询/原生 SQL。
5. 对登录、租户选择、健康检查等非租户业务路径显式排除；不允许这些路径隐式创建租户上下文。

因此本节是“请求适配代码已具备、宿主应用尚未装配”的状态，不等同于已经启用生产隔离。


## 8. Spring 装配实现进展

新增以下宿主适配构件（均位于 MOM 自有安全模块，不修改上游子模块）：

- `MomTenantMybatisInterceptorInstaller`：复制现有内部拦截器列表、确保只有一个租户拦截器，并将 `TenantLineInnerInterceptor` 放在第一个位置后通过 MyBatis-Plus setter 写回。不能直接修改 `getInterceptors()` 返回的只读列表。
- `MomTenantMybatisConfiguration`：宿主通过 `@Import(MomPlatformSecurityConfiguration.class)` 一次性引入请求与 MyBatis 配置（也可分别导入子配置）；对现有 `MybatisPlusInterceptor` Bean 执行安装，不替换上游数据权限、分页和乐观锁配置。
- `MomTenantRequestConfiguration`：提供 JDBC 成员仓储、成员验证器和请求拦截器 Bean。
- `LongSupplierAuthenticatedUserIdProvider`：将宿主 IAM 的用户 ID 读取函数适配为认证身份接口；必须传入服务端会话读取函数。

宿主集成示例（示意代码，需放入 MOM 自有 Spring 配置；RuoYi 的 `LoginHelper` 位于 `ruoyi-common-satoken` 模块）：

```java
@Bean
AuthenticatedUserIdProvider momAuthenticatedUserIdProvider() {
    return new LongSupplierAuthenticatedUserIdProvider(() -> {
        Long id = LoginHelper.getUserId();
        return id == null ? 0L : id;
    });
}

// 在 MOM WebMvcConfigurer 中注册；确保该配置器在 RuoYi SecurityConfig 的 SaInterceptor 之后执行。
@Override
public void addInterceptors(InterceptorRegistry registry) {
    registry.addInterceptor(momTenantContextInterceptor)
        .addPathPatterns("/mom/**");
}
```

MyBatis 配置引入：

```java
@Import(MomTenantMybatisConfiguration.class)
@Configuration
class MomPlatformIntegrationConfiguration {
}
```

注意：`@Import` 只有在 MOM 宿主应用实际加载该配置后才生效；当前仓库仍以固定上游源码子模块为基础，尚无独立 MOM Boot 启动模块，因此不能声称生产运行时已自动加载。请求拦截器注册顺序必须通过宿主 MockMvc 测试验证；仅凭配置类声明不能证明 Sa-Token 一定先执行。


统一引入入口：`MomPlatformSecurityConfiguration` 会导入 `MomTenantMybatisConfiguration` 和 `MomTenantRequestConfiguration`。宿主仍需提供 `AuthenticatedUserIdProvider`，并显式将 `TenantContextInterceptor` 注册到认证之后的 MOM API 路径。


## 9. 数据库组织授权查询

新增 `JdbcOrganizationAuthorizationService`，从 `mom_org` 与 `mom_user_org_grant` 读取当前租户、当前登录用户的组织树和授权，并调用 `OrganizationScopeResolver` 解析 SELF/SUBTREE 范围。对外方法只从 `TenantContext.require()` 取得身份，不接受调用方传入的 tenantId/userId；`requireAccess(targetOrgId)` 对无授权、禁用组织和无效组织树失败关闭。

已补充 H2/MySQL 模式测试：SELF 不包含子级、SUBTREE 只包含启用节点、无授权默认拒绝、其他租户授权不生效、授权指向禁用节点拒绝。H2 测试用于快速验证 SQL 映射和策略，不替代正式 MySQL 8 集成测试。

业务服务在读取/修改组织资源前必须调用 `requireAccess(targetOrgId)`，并在查询列表时使用 `accessibleOrganizationIds()` 限定组织范围。仅调用租户 SQL 拦截器并不能代替组织数据权限。


## 10. INSERT/UPDATE 租户字段防伪造

复核 MyBatis-Plus 3.5.x 租户插件的 INSERT 处理后发现：默认 `ignoreInsert` 在 SQL 已显式包含 `tenant_id` 时会跳过租户列改写。这意味着仅安装 `TenantLineInnerInterceptor` 并不足以阻止调用方提交伪造租户 ID。

为此新增 `MomTenantInsertGuardInterceptor`，并由安装器确保顺序为：

1. `MomTenantInsertGuardInterceptor`：解析 INSERT/UPDATE；对 `mom_*` 租户业务表要求 INSERT 显式列清单并拒绝 SQL 自带 `tenant_id`，同时拒绝 UPDATE 修改 `tenant_id`；两类写操作均要求可信租户上下文。
2. `TenantLineInnerInterceptor`：仅在 SQL 未提供租户列时追加从 `TenantContext` 读取的可信租户 ID。
3. 上游数据权限、分页、乐观锁等既有拦截器。

全局租户目录 `mom_tenant` 和上游 `sys_*` 表不受该 INSERT Guard 约束。安装器重复调用保持幂等，并拒绝重复租户拦截器配置。

**实体映射约束**：MOM 业务实体的 `tenant_id` 不得由请求 DTO 直接绑定或进入 Mapper INSERT 列清单；推荐将该字段设为仅查询映射（例如 MyBatis-Plus `FieldStrategy.NEVER` 的 insert 策略），由租户插件补入可信值。任何自定义 XML/原生 SQL 都必须满足相同约束。

已增加 SQL 解析单元测试，覆盖显式伪造租户列拒绝、缺少租户列的 INSERT 放行、无列清单 INSERT 拒绝、UPDATE 租户字段篡改拒绝、正常 UPDATE 放行、缺少租户上下文拒绝，以及全局/非 MOM 表排除。提交 `2dcfc117bfab52a587162528ca472ae45f620978` 的四项 CI job 均成功。

**边界与未覆盖项**：当前 Guard 仅作用于经过 MyBatis `StatementHandler` 的、可由 JSQLParser 识别的单条 INSERT/UPDATE；不能覆盖直接 JDBC、存储过程、数据库触发器、外部批量导入、多语句/特殊方言 SQL 等通道。DELETE/SELECT 的租户条件依赖 `TenantLineInnerInterceptor` 在宿主应用实际挂载。JOIN、子查询、动态表名、XML Mapper、`@InterceptorIgnore` 与原生 SQL 必须通过真实 MySQL 8 集成测试；禁止业务 Mapper 无审批关闭租户插件。


## 11. RuoYi 认证适配模块

新增独立模块 `mom-ruoyi-integration`，不修改上游 Git 子模块：

- `RuoYiAuthenticatedUserIdProvider` 直接调用固定上游 `org.dromara.common.satoken.utils.LoginHelper.getUserId()`。已核对该方法返回 `Long`，从 Sa-Token token extra 读取用户 ID；未登录/缺失身份会失败关闭。
- `MomRuoYiIntegrationConfiguration` 提供明确的 `@Import` 入口，导入 MOM 平台安全配置，并在宿主未自定义时提供上述认证用户适配 Bean。
- 模块依赖固定 `ruoyi-common-satoken:6.1.0`，构建时先安装固定上游 Maven reactor，再安装 MOM 安全核心，最后编译本适配模块。

宿主仍必须把 `TenantContextInterceptor` 注册到 MOM 租户业务路径，并确保执行顺序晚于 RuoYi Sa-Token 认证拦截器。当前适配模块不擅自重排上游 MVC 拦截器，避免顺序猜测导致未认证请求打开租户上下文。该顺序必须由宿主 MockMvc 集成测试验证。

该模块只完成身份适配代码和显式装配入口，不代表宿主应用已经导入配置，也不代表 SQL 租户隔离已在运行时生效。


## 12. MOM RuoYi 适配器自动注册工作流租户请求上下文

适配器现在通过 WebMvcConfigurer 自动将 TenantContextInterceptor 注册到 /mom/** 和 /workflow/**。RuoYiAuthenticatedUserIdProvider 在读取 LoginHelper.getUserId() 前显式调用 StpUtil.checkLogin()，因此即使 MVC 拦截器配置器排序导致 MOM 拦截器先于全局 Sa-Token 拦截器执行，也会先完成登录检查再查询租户成员关系。RuoYi 全局拦截器仍负责 clientId、客户端访问路径和 IP 规则校验；所有拦截器通过后才会进入 Controller。

宿主必须在 MockMvc/集成测试中验证：未登录、clientId 不匹配、缺少/非法 X-MOM-Tenant-Id、非租户成员、停用成员、租户停用时均无法执行 /mom/** 或 /workflow/** 控制器；请求结束、异常和 Servlet 异步切换均清理上下文。
