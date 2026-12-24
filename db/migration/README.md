# MOM MySQL migrations

These migrations extend the pinned RuoYi-Vue-Plus 6.1.0 / Warm-Flow 2.1.1 baseline. Back up the target database and rehearse on a disposable MySQL 8 database before production.

## Apply order

1. Apply the pinned RuoYi system/base SQL.
2. Apply `framework/ruoyi-vue-plus/script/sql/ry_workflow.sql` to create the eight Warm-Flow core tables.
3. Apply `V001__mom_platform_base.sql`.
4. Apply `V002__warm_flow_tenant_extension.sql`.
5. Apply `V003__warm_flow_global_catalogs.sql`.
6. Apply `V004__workflow_action_audit.sql`, `V005__workflow_instance_action_audit.sql` and `V006__workflow_start_action_audit.sql`.
7. Apply `V009__manufacturing_inventory_foundation.sql`.
8. Apply `V010__inventory_movement_idempotency_lock.sql`.
9. Apply `V011__supplier_purchase_order_receiving.sql`.
10. Apply `V015__sales_production_work_execution.sql`.
11. Apply `V017__quality_inspection_and_nonconformance.sql`.
12. Apply `V019__manufacturing_execution_trace.sql`.
13. Apply `V020__work_order_material_issue_return_lot.sql`.
14. Apply `V021__work_order_wip_transfer.sql`.
15. Apply `V022__quality_rework_work_order_link.sql`.
16. Apply `V023__finished_goods_receipt_and_sales_shipment.sql`.
After all schema migrations above, load demo-only fixtures from `db/demo/` only when preparing a disposable demo database. `db/demo/V018__demo_stroller_quality_inspection.sql` is demo data, not a schema migration; its version-like filename does not participate in the schema migration sequence.

Do not run V002 before `flow_instance` exists. V002 creates `flow_instance_biz_ext` if absent, conditionally adds `tenant_id` for an older existing table, backfills it from the owning `flow_instance`, and creates a tenant/instance index. Orphan rows remain NULL for explicit review.

## Tenant data audit before enabling MOM workflow APIs

The upstream Warm-Flow core schema declares tenant_id nullable. Before enabling `/workflow/**`, verify and resolve all NULL tenant keys using an approved business ownership mapping. Do not assign all historical rows to one tenant by default.

```sql
SELECT 'flow_definition' AS table_name, COUNT(*) AS null_rows FROM flow_definition WHERE tenant_id IS NULL
UNION ALL SELECT 'flow_node', COUNT(*) FROM flow_node WHERE tenant_id IS NULL
UNION ALL SELECT 'flow_skip', COUNT(*) FROM flow_skip WHERE tenant_id IS NULL
UNION ALL SELECT 'flow_instance', COUNT(*) FROM flow_instance WHERE tenant_id IS NULL
UNION ALL SELECT 'flow_task', COUNT(*) FROM flow_task WHERE tenant_id IS NULL
UNION ALL SELECT 'flow_his_task', COUNT(*) FROM flow_his_task WHERE tenant_id IS NULL
UNION ALL SELECT 'flow_user', COUNT(*) FROM flow_user WHERE tenant_id IS NULL
UNION ALL SELECT 'flow_event_wait', COUNT(*) FROM flow_event_wait WHERE tenant_id IS NULL
UNION ALL SELECT 'flow_instance_biz_ext', COUNT(*) FROM flow_instance_biz_ext WHERE tenant_id IS NULL;
```

The release gate is zero unresolved NULL tenant keys in all tenant-owned workflow tables, validated against source business records. Then add/verify indexes appropriate to the actual workload and execution plan.

## Global catalogs and demo endpoints

`flow_category` and `flow_spel` are shared global catalogs. Tenant-context requests may read them but the MOM write guard rejects INSERT/UPDATE/DELETE. A dedicated platform-administrator maintenance API and audit path are not yet implemented.

`test_leave` is a demo table/controller, not one of the eight core tables in the pinned upstream SQL. Keep its demo endpoint disabled until a tenant-aware production replacement is designed and tested.

## Timer and asynchronous processing

Do not enable `warm-flow.timer-enabled` until scheduled callbacks restore a verified tenant context, enforce idempotency, record audit events, and have retry/dead-letter behavior. The Spring `TenantContextTaskDecorator` applies only to executors explicitly configured with it; it does not automatically cover third-party schedulers or message consumers.


## V006 workflow start audit

V006 creates `mom_wf_start_action_log` for start requests, which occur before an instance/task identifier exists. It records tenant/actor, definition, business identity, initial assignee count, outcome and trace ID. The tenant-scoped trace key is unique; keep the start mutation and audit insert in the same transaction. Hosts must provide `WorkflowStartPolicy` and validate definition, business ownership and initial assignee scope before invoking the engine.

## V009 manufacturing and inventory foundation

V009 adds tenant-scoped material and warehouse masters, effective-dated BOM/routing revisions and lines, BOM substitute rules, inventory balances, append-only inventory movement records, and reservation request records. Composite tenant foreign keys prevent cross-tenant references at the database layer. Quantity and revision checks are enforced by MySQL 8 constraints; inventory balance carries a row version for optimistic locking, and movement idempotency keys are unique within a tenant.

V009 is the inventory/master-data schema foundation. Inventory mutation services and APIs must preserve tenant scope, serialize balance changes, and post append-only transactions atomically. MySQL does not provide an exclusion constraint for overlapping effective date ranges; release services must serialize and validate publication per tenant/material.


## V015 sales demand and production execution

V015 adds tenant-composite customer and sales-order master/line tables, production orders linked to source sales-order lines and released BOM/routing revisions, work orders, operation snapshots, and immutable shop-floor work reports. Composite foreign keys preserve tenant boundaries and bind a production order to a sales-order line belonging to the same sales order. V015 is the schema foundation for work-order material and WIP execution; operation dispatch/report transactions and inventory linkage are implemented in separate service layers.


## V017 quality inspection and nonconformance

V017 creates tenant-composite quality plans and characteristics, inspection lots, immutable sample results, nonconformance records and append-only disposition history. The demo fixture `db/demo/V018__demo_stroller_quality_inspection.sql` seeds two stroller final-inspection plans, five characteristics, one failed lot with 15 samples and an open NCR, plus one open lot for the second stroller model. Sample-result acceptance is evaluated by the quality service; the demo seed represents a historical failed inspection.

## Migration versioning rule

Do not reuse an existing version prefix. V002 is reserved for `V002__warm_flow_tenant_extension.sql`; all schema additions after V017 must use the next unused version (V018 is already occupied by the demo fixture filename but is outside the schema migration directory; verify both directories before selecting a new version). The retired duplicate `V002__mom_manufacturing_execution.sql` was removed before any database application. V019 adds append-only operation/report trace events. V020 adds lot-level inventory balances, tenant-scoped work-order material request headers/lines, and lot/work-order/operation columns on the inventory ledger. V021 adds an idempotent work-order operation WIP transfer ledger. V022 adds NCR-linked rework work-order classification and parent/NCR relationships. V023 adds finished-goods receipts and sales shipment ledgers linked to stock transactions and sales-order lines. These migrations must be applied in order and validated against MySQL 8 before production.

## Stroller demo closed-loop fixtures

After applying the MOM schema migrations, load the demo scripts in order: V008, V012, V013, V014, V016, V018, V024 and V025. V024 creates lot balances that reconcile to the V013 aggregate opening/purchase-receipt balances. V025 adds a deterministic test scenario with production issue, return and approved supplement, operation reports and WIP transfers, NCR-linked rework, a passed rework final inspection, finished-goods receipt and sales shipment. The MySQL 8 migration-smoke job asserts the cross-document links and final aggregate/lot balances. These are disposable demo records; runtime service behavior remains covered by persistence tests, and a live authenticated host/API scenario remains a separate release gate.
