# Manufacturing API integration boundary

## Scope

The `mom-manufacturing-api` module exposes a narrow Spring MVC application boundary for inventory reservation and manufacturing routing. It targets Java 17 and is enabled only through explicit host configuration.

## Explicit host wiring

Import both configurations from the host application:

```java
@Import({
    com.mom.platform.ruoyi.MomRuoYiIntegrationConfiguration.class,
    com.mom.manufacturing.api.ManufacturingApiConfiguration.class
})
```

Before enabling the manufacturing API configuration, the host must provide:

- The production `DataSource` used by the V009 manufacturing schema.
- A bean named `momManufacturingIdSupplier` of type `LongSupplier`, backed by the host's durable, collision-safe ID strategy. Do not use an in-memory counter.
- A `Clock` bean (normally UTC).
- The RuoYi integration supplies `ManufacturingPermissionChecker` through `StpUtil.checkPermission`; do not replace it with an allow-all implementation.

There is deliberately no fallback ID generator, default DataSource, or permissive permission checker. Missing dependencies prevent application startup rather than silently weakening persistence or authorization. Ensure component scanning does not register duplicate controller instances.

## Endpoints

- `POST /mom/api/v1/inventory/reservations` — reserve inventory for one material and warehouse.
- `POST /mom/api/v1/inventory/reservations/{reservationNo}/{lineNo}/release` — release a reservation.
- `POST /mom/api/v1/inventory/reservations/{reservationNo}/{lineNo}/consume` — consume a reservation and write its issue transaction.
- `POST /mom/api/v1/routings/drafts` — create a routing revision draft and operations.
- `POST /mom/api/v1/routings/{routingId}/release` — release a routing revision.
- `GET /mom/api/v1/routings/effective?parentMaterialCode=...&productionDate=YYYY-MM-DD` — resolve released routing revisions.

## Security contract

Each endpoint calls a mandatory `ManufacturingPermissionChecker` before persistence. The RuoYi adapter uses `StpUtil.checkPermission`; permission keys are `mom:inventory:reservation:add`, `mom:inventory:reservation:release`, `mom:inventory:reservation:consume`, `mom:routing:add`, `mom:routing:release`, and `mom:routing:query`. The host IAM must assign these permissions deliberately.

Tenant ID and actor user ID are never accepted from request DTOs. They are derived exclusively from authenticated `TenantContext`. Calls without context fail closed. RuoYi registers `TenantContextInterceptor` on `/mom/**` and `/workflow/**`.

## Limitations

This API slice covers single-line, single-warehouse reservations and routing revision lifecycle only. It does not expose BOM authoring, substitute management, material master, warehouse, inventory receipt/issue/transfer/counting, batch reservation, work-order dispatch, or organization-scoped plant/work-center authorization. Do not expose these endpoints in production until permissions are provisioned and authenticated MockMvc/MySQL integration tests pass.
