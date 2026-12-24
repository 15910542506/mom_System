# MOM Manufacturing Persistence (Java 17)

JDBC persistence adapter for V009 manufacturing/inventory, V011 purchasing and V015 sales/production execution schemas. Tenant-scoped customer master CRUD and pagination are now implemented.

## Supplier and purchasing (V011)

- \`mom_supplier\`: tenant-scoped supplier master, status, contacts, payment terms and currency.
- \`mom_purchase_order\` / \`mom_purchase_order_line\`: order lifecycle, supplier/material/warehouse tenant-composite foreign keys, ordered/received/rejected quantities and amount constraints.
- \`mom_purchase_receipt\` / \`mom_purchase_receipt_line\`: receiving evidence, accepted/rejected split, tenant-scoped idempotency key, and optional unique link to the immutable inventory transaction.
- Accepted receiving quantity is designed to post a \`RECEIPT\` inventory movement in the same host transaction. The schema does not post stock itself. Production APIs must lock order and line rows, validate remaining quantity, post inventory movement, and update receipt/order statuses atomically.

`JdbcSupplierMasterService` implements tenant-scoped supplier lookup, create/update, enable/disable and escaped keyword pagination. Its H2 suite covers tenant isolation, deleted rows, validation and pagination. `JdbcPurchaseOrderService` now creates tenant-scoped drafts with validated supplier/material/warehouse references, calculates line/header totals, releases only non-empty drafts, locks the order row, and records approver/time. H2 tests cover totals, state transitions, disabled master data, tenant scoping and invalid inputs. `JdbcPurchaseReceiptService` posts tenant-scoped receipts atomically with purchase-order line quantities and the existing inventory movement service. It locks the order and order lines, prevents over-receipt, writes accepted quantities to stock and rejected quantities to receipt evidence, updates partial/complete order state, stores the inventory transaction ID, and supports idempotent replay. H2 tests cover partial receipts, rejected quantities, replay, over-receipt rollback and stock balances; a MySQL 8 concurrency test races two receipts against the same remaining order-line quantity. Tenant-scoped supplier CRUD and paginated query are exposed by the host API. Purchase-order draft/release/detail and receipt-post APIs are also exposed; update/cancel/list and receipt query/cancel/return endpoints remain separate work items.

## Demo data (V012)

After V008 creates the demo tenant, V012 seeds seven stroller materials, three warehouses, three suppliers, two released purchase orders and two order lines. V013 adds a coherent posted partial receipt for the aluminum frame material, including 990kg accepted stock, 10kg rejected quantity, linked inventory transaction and updated partial-receipt order state, plus opening stock and safety-stock levels for the remaining four components. V014 seeds released BOM revisions and six-step routing revisions for both stroller models. These deterministic seeds are intended only for disposable/test databases.

## Inventory reservation

The current adapter supports single-warehouse reserve/release/consume with row locks, optimistic versioning and idempotent consumption. Batch reservation, authenticated host API integration, production workflow transitions and multi-warehouse allocation remain open. Supplier master APIs, purchase-order draft/release/detail APIs and atomic purchase receipt posting are exposed by the host manufacturing API module.

## Verify

Run \`mvn -B test\` with Java 17.

## Sales and production execution schema (V015)

V015 introduces customer and sales-order demand, production-order snapshots tied to effective BOM/routing revisions, work orders, routing-operation snapshots, and idempotent shop-floor reports. V016 seeds two stroller customers, two sales orders, two production orders, two work orders, twelve operations and three reports for the demo tenant. This is currently schema/demo-data coverage only: no production-order, dispatch or reporting REST lifecycle is claimed complete yet.


## Sales order persistence

Tenant-scoped sales order draft creation, amount calculation, detail/search pagination, and guarded DRAFT -> CONFIRMED -> RELEASED / cancellable DRAFT-or-CONFIRMED transitions are implemented in `sales/JdbcSalesOrderService`. Customer/material status and base-unit checks are enforced before persistence and again at confirmation/release. Shipping/fulfillment and production order lifecycle remain separate work.


## Production execution persistence

Production order creation validates source sales demand and released/effective BOM/routing revisions; release, work-order allocation, routing-operation snapshots, sequential dispatch, and immutable idempotent work reports are transactional. Final-operation reports roll up completed/scrapped quantities to work and production orders. Quality, WIP transfer, material consumption/backflush and finished-goods inventory posting are not yet part of this service.


## MRP calculation

Tenant-scoped MRP preview now uses released/effective multi-level BOM revisions, applies effective substitute ratios per parent/component, nets on-hand less reservations and safety stock across tenant warehouses, and returns shortages and purchase suggestions without mutating inventory or creating purchase orders.


## Quality inspection persistence

Quality plans/characteristics, tenant-scoped inspection lots, immutable sample results, acceptance-number evaluation, automatic NCR creation, disposition history and closure are implemented. Disposition decisions are recorded only; stock quarantine/release, supplier returns and rework work-order integration remain separate workflows.
