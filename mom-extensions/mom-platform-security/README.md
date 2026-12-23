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
