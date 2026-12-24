# Manufacturing API integration boundary

## Scope

The Java 17 Spring MVC API exposes authenticated tenant-scoped material and warehouse master CRUD, supplier/purchase order lifecycle, purchase receiving with atomic inventory posting, inventory receipts/issues/returns/adjustments and reservations, routing lifecycle, BOM authoring/release, and BOM substitute rules. Enable it only through explicit host configuration.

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

- GET `/mom/api/v1/materials?keyword=...&type=...&status=...&pageNum=1&pageSize=20` and GET `/mom/api/v1/materials/{materialCode}`, POST `/mom/api/v1/materials`, PUT `/mom/api/v1/materials/{materialCode}`, PATCH `/mom/api/v1/materials/{materialCode}/status` — tenant-scoped material search/detail/create/update/enable-disable.
- GET `/mom/api/v1/warehouses?keyword=...&status=...&pageNum=1&pageSize=20` and GET `/mom/api/v1/warehouses/{warehouseCode}`, POST `/mom/api/v1/warehouses`, PUT `/mom/api/v1/warehouses/{warehouseCode}`, PATCH `/mom/api/v1/warehouses/{warehouseCode}/status` — tenant-scoped warehouse search/detail/create/update/enable-disable.
- GET `/mom/api/v1/inventory/balances/{materialCode}/{warehouseCode}` — tenant-scoped on-hand, reserved, safety-stock and available quantities.
- GET `/mom/api/v1/inventory/transactions?materialCode=...&warehouseCode=...&from=...&to=...&limit=50` — tenant-scoped movement ledger, newest first; limit is 1–200 and time bounds are inclusive.
- GET `/mom/api/v1/customers?keyword=...&status=...&pageNum=1&pageSize=20`, GET `/customers/{customerCode}`, POST `/customers`, PUT `/customers/{customerCode}`, PATCH `/customers/{customerCode}/status` — tenant-scoped customer master search/detail/create/update/enable-disable.
- GET `/mom/api/v1/suppliers?keyword=...&status=...&pageNum=1&pageSize=20`, GET `/suppliers/{supplierCode}`, POST `/suppliers`, PUT `/suppliers/{supplierCode}`, PATCH `/suppliers/{supplierCode}/status` — tenant-scoped supplier master search/detail/create/update/enable-disable.
- GET `/mom/api/v1/purchase-orders?keyword=...&status=...&from=YYYY-MM-DD&to=YYYY-MM-DD&pageNum=1&pageSize=20` — tenant-scoped purchase-order search with status/date filters and stable pagination.
- POST `/mom/api/v1/purchase-orders/drafts` — create a purchase-order draft with validated supplier, enabled material/warehouse, base-unit matching and calculated totals; POST `/purchase-orders/{purchaseOrderNo}/release` — lock and release a non-empty draft with approver/time audit; GET `/purchase-orders/{purchaseOrderNo}` — tenant-scoped order and lines.
- GET `/mom/api/v1/purchase-receipts?purchaseOrderNo=...&status=POSTED&from=...&to=...&pageNum=1&pageSize=20` — tenant-scoped receipt search with order/status/time filters and stable pagination.
- POST `/mom/api/v1/purchase-receipts` — post a receipt with accepted/rejected quantities. It locks the purchase order and its lines, prevents over-receipt, posts accepted quantity to inventory, stores the linked immutable inventory transaction, updates partial/complete order status, and commits receipt + stock + order quantities in one database transaction. The request idempotency key is tenant-scoped; replays return the prior receipt and changed payload reuse is rejected.
- POST `/mom/api/v1/inventory/movements` — signed stock receipt, issue, return, or adjustment; optional `lotNo` creates/updates the lot balance in the same transaction and is required when a later work-order material request must consume that batch; POST `/mom/api/v1/inventory/reservations`; release/consume at `/{reservationNo}/{lineNo}/release|consume`.
- POST `/mom/api/v1/routings/drafts`; POST `/routings/{routingId}/release`; GET `/routings/effective`.
- POST `/mom/api/v1/boms/drafts`; POST `/boms/{bomId}/release`; GET `/boms/effective?parentMaterialCode=...&productionDate=YYYY-MM-DD`.
- POST `/mom/api/v1/boms/substitutes/drafts`; POST `/boms/substitutes/{substituteId}/release`; GET `/boms/lines/{bomLineId}/substitutes/effective`.

## Security contract

Every endpoint checks a dedicated permission before persistence. Keys: `mom:api-docs:query` (Swagger UI 与 OpenAPI JSON，仅平台管理员/受控开发角色), `mom:customer:query|add|edit|status`, `mom:supplier:query|add|edit|status`, `mom:purchase-order:query|add|release`, `mom:purchase-receipt:query|add`, `mom:material:query|add|edit|status`, `mom:warehouse:query|add|edit|status`, `mom:inventory:balance:query|transaction:query|receipt:add|issue:add|return:add|adjustment:add|reservation:add|release|consume`, `mom:routing:add|release|query`, `mom:bom:add|release|query`, and `mom:bom:substitute:add|release|query`, `mom:work-order-material:add|supplement:approve|post`, `mom:wip:transfer`, `mom:finished-goods:receipt:add`, and `mom:sales-shipment:add`. Tenant and actor IDs are never accepted in request DTOs; they come only from authenticated TenantContext. Missing context fails closed.

## Limitations

Purchase-order update/cancel endpoints, receipt cancel/return workflows, multi-line atomic reservations, transfers/counting, and plant/work-center scoped authorization are not exposed. V015/V016 provide tenant-safe customer, sales-order, production-order, work-order, operation and shop-floor report schema/demo fixtures. Authenticated production-order, work-order, reporting, material issue/return/supplement, and WIP transfer services are implemented. The new purchase persistence services have H2 coverage, and a MySQL 8 concurrent receiving test is included in CI. Authenticated host MockMvc end-to-end tests, IAM permission provisioning and full host startup verification remain release gates. Production enablement still requires authenticated MockMvc tests against MySQL 8, IAM permission provisioning, and complete host startup verification.


## Sales order lifecycle

- `GET /mom/api/v1/sales-orders?keyword=...&status=...&from=YYYY-MM-DD&to=YYYY-MM-DD&pageNum=1&pageSize=20`: tenant-scoped pagination and filters.
- `GET /mom/api/v1/sales-orders/{salesOrderNo}`: detail.
- `POST /mom/api/v1/sales-orders/drafts`: create draft with lines; server derives tenant and buyer identity from the authenticated context.
- `POST /mom/api/v1/sales-orders/{salesOrderNo}/confirm`: DRAFT -> CONFIRMED.
- `POST /mom/api/v1/sales-orders/{salesOrderNo}/release`: CONFIRMED -> RELEASED.
- `POST /mom/api/v1/sales-orders/{salesOrderNo}/cancel`: cancel DRAFT or CONFIRMED only.
- `POST /mom/api/v1/sales-shipments`: post one or more shipment lines against released sales-order lines; each line specifies the order-line ID, warehouse, lot and quantity. Shipment posting atomically deducts aggregate/lot stock, appends ISSUE ledger entries, updates shipped quantities and transitions the sales order to PARTIAL_SHIPPED or SHIPPED. Tenant-scoped idempotency prevents duplicate shipping.
- Permissions: `mom:sales-order:add`, `mom:sales-order:query`, `mom:sales-order:confirm`, `mom:sales-order:release`, `mom:sales-order:cancel`.
- Draft creation validates enabled tenant customer/material, material base unit, date range, quantity/price precision and totals in a database transaction. Confirm/release lock the order and revalidate customer/material state. Shipped quantities are writable only through the transactional sales shipment endpoint.


## Production order, work order and shop-floor reporting

- `POST /mom/api/v1/production-orders`: create a draft production order tied to a tenant-owned confirmed/released sales order line and released effective BOM/routing revisions.
- `GET /mom/api/v1/production-orders`, `GET /production-orders/{productionOrderNo}`: tenant-scoped search/detail.
- `POST /mom/api/v1/production-orders/{productionOrderNo}/release`: release the production order.
- `POST /mom/api/v1/work-orders`: create a work order; routing operations are snapshotted into work-order operations and allocated quantity cannot exceed remaining production quantity.
- `GET /mom/api/v1/work-orders?keyword=...&status=...&productionOrderNo=...&pageNum=1&pageSize=20`: tenant-scoped work-order search with status/source production order filters and stable pagination.
- `GET /mom/api/v1/work-orders/{workOrderNo}`, `POST /work-orders/{workOrderNo}/release`: detail and release.
- `POST /mom/api/v1/work-orders/{workOrderNo}/operations/{operationNo}/dispatch`: dispatch in routing sequence; prior operations must be completed or skipped.
- `POST /mom/api/v1/work-reports`: append an immutable report. Operator identity is taken from authenticated context, not request payload. Tenant-scoped idempotency key rejects reuse with different report content. Operation, work-order and production-order quantities are updated transactionally; order completion is driven by final-operation reports.
- `GET /mom/api/v1/work-orders/{workOrderNo}/reports?operationNo=...&limit=50`: tenant-scoped immutable report history, optionally filtered by operation; limit is 1–200 and results are newest first.
- `GET /mom/api/v1/work-orders/{workOrderNo}/progress`: tenant-scoped work-order totals plus operation-level planned/good/scrap quantities, status and report counts. Values are read from persisted work-order snapshots and report records.
- `GET /mom/api/v1/production-trace/work-orders/{workOrderNo}?limit=50`: append-only operation dispatch/report genealogy, newest first, limited to 1–200 events. Dispatch and report events are written in the same transaction as their source business mutation.
- Trace query permission: `mom:production-trace:query`. Trace event actor identity is taken from the authenticated user; tenant and source references are checked by tenant-composite foreign keys.
- Query permissions: `mom:work-report:query` for report history and `mom:work-order:query` for progress. Both derive tenant identity from the authenticated request; no tenant ID is accepted from query parameters.
- Permissions: `mom:production-order:add|query|release`, `mom:work-order:add|query|release|dispatch`, `mom:work-report:add`.
- Scope note: work-order material issue/return/supplement, WIP transfer, finished-goods receipt and sales shipment endpoints are implemented. Work-center capacity scheduling and host-level authenticated end-to-end verification remain separate release gates.


## Material requirements planning (MRP)

- `POST /mom/api/v1/mrp/material-requirements/calculate` accepts `parentMaterialCode`, `productionQuantity`, `productionDate`, and `scale`.
- The calculation selects released/effective BOM revisions, recursively explodes multi-level demand, applies effective per-parent component substitutions and conversion ratios, then nets tenant stock after reservations and safety stock.
- The response includes gross material requirements, substitution trace, net shortages, and read-only purchase suggestions with required dates.
- Permission: `mom:mrp:calculate`.
- This endpoint is a calculation preview only: it does not create purchase orders, reserve stock, or run time-phased lead-time/capacity scheduling.


## Quality inspection and nonconformance

- `POST /mom/api/v1/quality/inspection-lots`: create an inspection lot tied to a released/effective quality plan and tenant-owned work-order operation.
- `GET /mom/api/v1/quality/inspection-lots/{lotNo}`: inspect lot and sample-result detail.
- `POST /mom/api/v1/quality/inspection-lots/{lotNo}/results`: record variable or attribute samples. The server evaluates specification limits, sample sizes and acceptance numbers; the last required sample moves the lot to PASSED or FAILED.
- Failed lots automatically create a nonconformance record.
- `GET /mom/api/v1/quality/nonconformances/{ncrNo}`, `POST /quality/nonconformances/{ncrNo}/disposition`, `POST /quality/nonconformances/{ncrNo}/close`: query, record disposition and close NCR with append-only disposition history.
- Permissions: `mom:quality:lot:add|query`, `mom:quality:result:add`, `mom:quality:ncr:query|disposition|close`.
- REWORK disposition creates a tenant-scoped rework work order in the same transaction as the NCR disposition/history update. The response includes `reworkWorkOrderNo`; the rework order links to the NCR and parent work order, uses the defective quantity, and snapshots the failed operation plus all downstream routing operations. Repeating the same disposition does not create duplicate rework orders.
- REJECT and RETURN_TO_SUPPLIER remain audited quality dispositions; automated scrap posting and supplier return posting are separate inventory/purchasing workflows and are not implied by changing the NCR disposition.
- V022 adds `work_order_type`, `parent_work_order_id` and `rework_source_ncr_id` to `mom_work_order`; a unique tenant/NCR key prevents duplicate rework work orders.


## Work-order material issue, return and supplement

- `POST /mom/api/v1/work-order-material-requests`: create a request with `requestNo`, `requestType` (`ISSUE`, `RETURN`, `SUPPLEMENT`), `workOrderNo`, `operationNo`, and `lines[]` containing `lineNo`, `materialCode`, `warehouseCode`, `lotNo`, positive `quantity` and optional `remark`. Tenant and requester identity are always taken from the authenticated context.
- `POST /mom/api/v1/work-order-material-requests/{requestNo}/approve-supplement`: approve the complete supplement request with a mandatory reason. Approval identity is server-derived.
- `POST /mom/api/v1/work-order-material-requests/{requestNo}/post`: atomically post all lines. ISSUE/SUPPLEMENT decrease aggregate and lot stock and append ISSUE ledger rows; RETURN increases both and appends RETURN ledger rows. Any line failure rolls back the entire request.
- ISSUE quantity is checked against the work order's BOM allowance and available stock after reservations/safety stock. SUPPLEMENT cannot post before approval. RETURN cannot exceed the net quantity issued for the same work order/material/warehouse/lot. Requests bind to a tenant-owned work order and operation; each ledger row records lot, work order and operation.
- Request line idempotency is tenant-scoped and derived from request number plus line number. A work-order row lock serializes material posting for that order, while inventory balance and lot rows are locked before mutation.
- Permissions: `mom:work-order-material:add`, `mom:work-order-material:supplement:approve`, `mom:work-order-material:post`.
- Prerequisite: lot balance must be initialized from a lot-aware receipt/opening balance before material can be issued or returned. The inventory movement endpoint accepts optional `lotNo` and updates aggregate plus lot balances atomically; aggregate-only movements do not implicitly invent a lot.

## WIP transfer between operations

- `POST /mom/api/v1/wip-transfers`: accepts `transferNo`, `idempotencyKey`, `workOrderNo`, `fromOperationNo`, `toOperationNo`, positive `quantity` and optional `remark`. Actor and tenant are server-derived.
- Transfers must move forward in routing sequence, cannot exceed untransferred good quantity reported at the source operation, and cannot exceed the target operation's remaining planned receipt capacity. The tenant-scoped transfer ledger is immutable and idempotent.
- Downstream operation reports are capped by WIP received from preceding operations; the first routing operation is not subject to an inbound-WIP gate.
- Permission: `mom:wip:transfer`.

## Finished goods receipt

- `POST /mom/api/v1/finished-goods/receipts`: post a receipt for a completed work order with `receiptNo`, `idempotencyKey`, `workOrderNo`, `warehouseCode`, `lotNo`, positive `quantity`, `receivedAt` and optional `remark`.
- The lot must match the work-order lot, the work order must be COMPLETED, and a PASSED FINAL inspection lot must exist for the final operation and batch. The quantity cannot exceed completed good quantity not already received.
- Posting updates aggregate and lot inventory, appends a RECEIPT ledger row linked to work order/final operation, and records the receipt in one transaction. Permission: `mom:finished-goods:receipt:add`.
