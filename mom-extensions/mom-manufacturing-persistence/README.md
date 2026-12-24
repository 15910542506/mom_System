# MOM Manufacturing Persistence (Java 17)

JDBC persistence adapter for the V009 manufacturing and inventory schema.

## Inventory reservation transaction

`JdbcInventoryReservationService` provides a single-warehouse, all-or-nothing reserve/release/consume flow:

- Tenant ID is explicit on every database predicate. The host must derive it from authenticated tenant context, never from request input.
- Balance and reservation rows are selected `FOR UPDATE` inside a Spring JDBC transaction.
- Balance updates use `row_version` compare-and-set as a second concurrency guard.
- Available stock is `max(on_hand - reserved - safety_stock, 0)`.
- A failed reservation insert rolls back the balance update.
- Consumption atomically decreases on-hand and reserved quantity, appends an ISSUE movement with a tenant-scoped idempotency key, and marks the reservation CONSUMED.
- Repeated consume of an already-consumed reservation is idempotent; release is likewise idempotent after RELEASED.

This adapter currently supports one material/warehouse line per call. A production host still needs authenticated tenant/organization authorization, request-level permission checks, batch reservation with deterministic lock ordering, integration with work-order state transitions, and MySQL 8 concurrency tests under parallel sessions. Do not expose it as a public API until those host controls are wired.

## Verify

`mvn -B test` (Java 17).
