# Manufacturing API integration boundary

## Scope

The `mom-manufacturing-api` module exposes a narrow Spring MVC application boundary for inventory reservation and manufacturing routing. It is deliberately separate from the persistence and security cores and targets Java 17.

## Endpoints

- `POST /mom/api/v1/inventory/reservations` — reserve inventory for one material and warehouse.
- `POST /mom/api/v1/inventory/reservations/{reservationNo}/{lineNo}/release` — release a reservation.
- `POST /mom/api/v1/inventory/reservations/{reservationNo}/{lineNo}/consume` — consume a reservation and write its issue transaction.
- `POST /mom/api/v1/routings/drafts` — create a routing revision draft and operations.
- `POST /mom/api/v1/routings/{routingId}/release` — release a routing revision.
- `GET /mom/api/v1/routings/effective?parentMaterialCode=...&productionDate=YYYY-MM-DD` — resolve released routing revisions.

## Security contract

The application service never accepts tenant ID or actor user ID from request DTOs. It derives tenant and actor identity exclusively from the authenticated `TenantContext`. Calls without a context fail closed with a 403-class exception. The RuoYi integration module is expected to register `TenantContextInterceptor` on `/mom/**` and `/workflow/**` after authentication and membership validation.

The persistence adapter requires a host-supplied durable ID generator and `DataSource`; it does not invent IDs or silently select an in-memory generator. The host must instantiate `JdbcManufacturingPersistenceAdapter` and wire it as `ManufacturingPersistencePort`, then wire `ManufacturingApiService`. This module does not claim to be auto-registered by the upstream RuoYi application.

## Limitations

This first API slice covers single-line, single-warehouse reservations and routing revision lifecycle only. It does not yet expose BOM authoring, substitute management, material master, warehouse, inventory receipt/issue/transfer/counting, batch reservation, work-order dispatch, or organization-scoped plant/work-center authorization. Do not expose these endpoints in production until the host application has imported the RuoYi integration configuration, supplied a durable ID generator, run authenticated MockMvc/MySQL integration tests, and reviewed endpoint permissions.
