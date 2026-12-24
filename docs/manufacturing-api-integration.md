# Manufacturing API integration boundary

## Scope

The Java 17 Spring MVC API exposes authenticated tenant-scoped material and warehouse master lookup, inventory receipts/issues/returns/adjustments and reservations, routing lifecycle, BOM authoring/release, and BOM substitute rules. Inventory movement idempotency serialization is provisioned by `db/migration/V010__inventory_idempotency_lock.sql` and must be applied after V009. Enable it only through explicit host configuration.

## Explicit host wiring

Import both configurations from the host application:

```java
@Import({
    com.mom.platform.ruoyi.MomRuoYiIntegrationConfiguration.class,
    com.mom.manufacturing.api.ManufacturingApiConfiguration.class
})
```

The host must provide the production DataSource, a durable collision-safe LongSupplier bean named `momManufacturingIdSupplier`, and a Clock. The RuoYi integration supplies ManufacturingPermissionChecker through Sa-Token `StpUtil.checkPermission`. No fallback ID generator, DataSource, or permissive checker exists. Avoid duplicate controller component scanning.

## Endpoints

- GET `/mom/api/v1/materials/{materialCode}` — tenant-scoped material master detail.
- GET `/mom/api/v1/warehouses/{warehouseCode}` — tenant-scoped warehouse master detail.
- POST `/mom/api/v1/inventory/movements` — signed stock receipt, issue, return, or adjustment; POST `/mom/api/v1/inventory/reservations`; release/consume at `/{reservationNo}/{lineNo}/release|consume`.
- POST `/mom/api/v1/routings/drafts`; POST `/routings/{routingId}/release`; GET `/routings/effective`.
- POST `/mom/api/v1/boms/drafts`; POST `/boms/{bomId}/release`; GET `/boms/effective?parentMaterialCode=...&productionDate=YYYY-MM-DD`.
- POST `/mom/api/v1/boms/substitutes/drafts`; POST `/boms/substitutes/{substituteId}/release`; GET `/boms/lines/{bomLineId}/substitutes/effective`.

## Security contract

Every endpoint checks a dedicated permission before persistence. Keys: `mom:material:query`, `mom:warehouse:query`, `mom:inventory:receipt:add|issue:add|return:add|adjustment:add|reservation:add|release|consume`, `mom:routing:add|release|query`, `mom:bom:add|release|query`, and `mom:bom:substitute:add|release|query`. Tenant and actor IDs are never accepted in request DTOs; they come only from authenticated TenantContext. Missing context fails closed.

## Limitations

Material and warehouse create/update APIs, multi-line atomic reservations, transfers/counting, work orders, dispatch/reporting, and plant/work-center scoped authorization are not exposed. Production enablement still requires authenticated MockMvc tests against MySQL 8, IAM permission provisioning, and complete host startup verification.
