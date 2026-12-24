# Manufacturing closed-loop implementation contract

> Status: database contract baseline only. Controllers, services, frontend pages, Swagger UI
> and host application integration are not yet certified complete.

## Delivery order

1. Work-order reporting, operation progress and genealogy.
2. Material issue, return and supplement with inventory ledger posting.
3. Inter-operation WIP dispatch and receipt.
4. Quality inspection, defect disposition and linked rework orders.
5. Finished-goods receipt, sales shipment and stock deduction.
6. Stroller manufacturer end-to-end fixture and acceptance.
7. OpenAPI/Swagger documentation, platform menu entry and host-runtime API acceptance.

## Transaction invariants

- All writes require verified tenant context and factory/organization authorization.
- Request DTOs never expose tenant_id. The tenant interceptor supplies it.
- Reports reconcile reported = good + scrap + rework; confirmed reports are immutable.
- Material issue/supplement are stock OUT; returns are stock IN and cannot exceed the
  unreturned issued quantity for the same work order, item and lot.
- Inventory posting locks the tenant/warehouse/item/lot balance row, validates available
  quantity, appends an immutable ledger transaction, updates the balance and posts the
  source document in one database transaction.
- Corrections use compensating transactions, never updates/deletes of posted ledger rows.
- WIP receipt is one-time, sequence-valid and bounded by the sent quantity.
- Failed inspection quantity requires explicit disposition. REWORK creates a linked rework
  order and preserves original genealogy; rework must pass reinspection before acceptance.
- Finished-goods receipt is bounded by accepted work-order quantity. Shipment posting
  deducts the exact warehouse/product/lot stock exactly once.
- Trace events are append-only and written in the same transaction as the business event.

## API namespace to implement

Base path: /mom

- GET /production/work-orders/{id}/reports
- GET /production/work-orders/{id}/progress
- GET /production/trace/{objectType}/{objectId}
- POST /production/reports
- POST /inventory/material-requests
- POST /inventory/material-requests/{id}/post
- POST /production/wip-transfers
- POST /production/wip-transfers/{id}/receive
- POST /quality/inspections
- POST /quality/inspections/{id}/disposition
- POST /quality/rework-orders
- POST /warehouse/finished-goods-receipts/{id}/post
- POST /sales/shipments
- POST /sales/shipments/{id}/post

Write APIs must return document number, status and generated inventory/trace references.
OpenAPI must describe DTO validation, pagination, tenant/factory authorization, idempotency,
state conflicts and business error codes. Generate OpenAPI from actual controller
annotations; do not publish imaginary endpoints.

## State transitions

- Work order: DRAFT -> RELEASED -> IN_PROGRESS -> COMPLETED.
- Report: SUBMITTED -> CONFIRMED or REJECTED; confirmed records are immutable.
- Material request: DRAFT -> POSTED.
- WIP transfer: PENDING -> SENT -> RECEIVED.
- Inspection: PENDING -> PASSED / FAILED / PARTIAL; failed quantity needs disposition.
- Rework: DRAFT -> RELEASED -> IN_PROGRESS -> PENDING_REINSPECTION -> COMPLETED.
- Finished receipt and shipment: DRAFT -> POSTED; posting is idempotent.

## Stroller manufacturer acceptance fixture

Create an isolated non-production tenant named 童车制造示范企业, with its own factory,
workshop, assembly line and work center. Seed a stroller product, multi-level BOM, routing
operations (frame welding, surface treatment, wheel assembly, final assembly, final
inspection), component lots, warehouse balances, customer order and worker/team accounts.
End-to-end tests assert document state transitions, genealogy links, ledger entries and
balance deltas, and prove a second tenant cannot read fixture data. Use synthetic data only.

## Swagger and host acceptance

The platform menu entry is accepted only when an authenticated authorized user opens
Swagger UI through the host application and executes at least one real read and one real
write API using the same login session and tenant context. A static document or an
unprotected direct Swagger URL is not sufficient.
