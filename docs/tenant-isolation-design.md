undefined

## 9. 已落地的上下文基础库

新增 `mom-extensions/mom-platform-security`，提供不可变 `TenantIdentity`、try-with-resources `TenantContext` 和显式 `TenantContextSnapshot`。当前测试覆盖无上下文拒绝、作用域恢复、嵌套跨租户切换阻断、逆序关闭保护、异步传播与线程上下文恢复。该库尚未接入 RuoYi 登录链、MyBatis SQL 拦截器或组织授权服务；在这些接入和集成测试完成前，不得宣称 P0 租户隔离验收通过。
