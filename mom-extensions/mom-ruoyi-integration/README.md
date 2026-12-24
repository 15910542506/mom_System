# MOM RuoYi Integration

This adapter targets the pinned RuoYi-Vue-Plus 6.1.0 / Sa-Token 1.46.0 baseline.

## What it provides

- RuoYiAuthenticatedUserIdProvider reads the authenticated user ID from LoginHelper.getUserId(), after calling StpUtil.checkLogin().
- MomRuoYiIntegrationConfiguration imports MOM platform security configuration and supplies the RuoYi identity provider unless the host provides its own.
- The adapter automatically registers TenantContextInterceptor on /mom/** and /workflow/**.

## Host application wiring

Import com.mom.platform.ruoyi.MomRuoYiIntegrationConfiguration from the MOM host configuration.

The identity adapter calls StpUtil.checkLogin() before reading the authenticated user ID. This protects membership lookup even if MVC configurer ordering places the MOM interceptor before RuoYi's global interceptor. RuoYi's global interceptor still performs its client-ID, client access-path and IP checks before controller execution. Verify the complete chain with MockMvc in the host application.

The X-MOM-Tenant-Id header is an untrusted tenant selector only. The membership repository validates it against the authenticated user and active tenant in the database before opening a tenant context.

## Build

Install the pinned RuoYi reactor, then the MOM security module, then run this module's tests. The repository CI has a dedicated integration build job.

This adapter does not itself make tenant isolation production-ready. The host must pass MockMvc authentication/tenant tests and MySQL 8 cross-tenant integration tests. Asynchronous jobs, message consumers and scheduled workflow events also need explicit tenant-context restoration.
