# MOM Platform Security Context

A small JDK 21 library providing explicit tenant identity scoping and safe propagation to asynchronous tasks.

## Security contract

- Create `TenantIdentity` only after the server has verified the authenticated user's active membership in the selected tenant and the selected organization grant.
- Never trust `tenantId` or `orgId` from request bodies, query parameters, or headers as authorization evidence.
- Wrap request handling in `try (var scope = TenantContext.open(identity)) { ... }`.
- Capture and propagate identity explicitly with `TenantContextSnapshot.capture().wrap(task)`; do not use `InheritableThreadLocal`.
- Every pooled-thread task must use a wrapper or start with a clean context. The wrapper restores the worker's previous context even when the task fails.
- This module does not implement SQL interception, membership lookup, organization-scope resolution, authentication, or audit logging. It is a foundation, not proof that tenant isolation is complete.

## Build

```bash
mvn -B test
```
