# MOM RuoYi Integration

This adapter targets the pinned RuoYi-Vue-Plus 6.1.0 / Sa-Token 1.46.0 baseline.

## What it provides

- `RuoYiAuthenticatedUserIdProvider` reads the authenticated user ID from
  `LoginHelper.getUserId()`, which reads Sa-Token's authenticated token extra.
- `MomRuoYiIntegrationConfiguration` explicitly imports MOM platform security
  configuration and supplies the RuoYi identity provider when the host has not
  supplied another provider.

## Host application wiring

Import `com.mom.platform.ruoyi.MomRuoYiIntegrationConfiguration` from the MOM
host configuration. It automatically registers `TenantContextInterceptor` on
`/mom/**` and `/workflow/**`. The RuoYi identity adapter calls
`StpUtil.checkLogin()` before reading the authenticated user ID, so membership
lookup cannot run for an unauthenticated request even if MVC configurer ordering
places the MOM interceptor before the global RuoYi interceptor. RuoYi's global
interceptor still performs its client-ID and client access-rule checks before
controller execution. Verify this chain with MockMvc in the host application.

The `X-MOM-Tenant-Id` header remains an untrusted tenant selector. The
membership repository must validate it against the authenticated user and
active tenant in the database before opening a context.

## Build

Install the pinned RuoYi reactor, then the MOM security module, then run this
module's tests. The repository CI has a dedicated integration build job.

This adapter does not itself make tenant isolation production-ready: the host
must import the configuration, register the request interceptor after Sa-Token,
and pass MySQL 8 cross-tenant integration tests.
