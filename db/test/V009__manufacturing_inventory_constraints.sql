-- Integration fixture for V009 constraints; run only against a disposable MySQL 8 database.
START TRANSACTION;

INSERT INTO mom_tenant
  (id, tenant_code, tenant_name, tenant_status, valid_from, valid_to, remark)
VALUES
  (990000000000000002, 'DEMO_STROLLER_002', 'MOM V009 constraint-test tenant',
   'ENABLED', '2026-01-01 00:00:00', '2030-12-31 23:59:59', 'CI-only fixture');

INSERT INTO mom_material
  (id, tenant_id, material_code, material_name, material_type, base_unit)
VALUES
  (991000000000000001, 990000000000000001, 'CI-FRAME', 'CI Frame', 'FINISHED', 'PCS'),
  (991000000000000002, 990000000000000001, 'CI-BOLT', 'CI Bolt', 'RAW', 'PCS'),
  (991000000000000003, 990000000000000001, 'CI-BOLT-ALT', 'CI Alternate Bolt', 'RAW', 'PCS'),
  (991000000000000004, 990000000000000002, 'CI-FRAME', 'Other Tenant Frame', 'FINISHED', 'PCS');

INSERT INTO mom_warehouse (id, tenant_id, warehouse_code, warehouse_name)
VALUES
  (991000000000000010, 990000000000000001, 'CI-WH', 'CI Warehouse'),
  (991000000000000011, 990000000000000002, 'CI-WH', 'Other Tenant Warehouse');

INSERT INTO mom_bom
  (id, tenant_id, bom_code, parent_material_code, revision_no, bom_status, effective_from)
VALUES
  (991000000000000020, 990000000000000001, 'CI-BOM-FRAME', 'CI-FRAME', 1, 'RELEASED', '2026-01-01');

INSERT INTO mom_bom_line
  (id, tenant_id, bom_id, line_no, component_material_code, required_quantity, unit_code, scrap_rate)
VALUES
  (991000000000000021, 990000000000000001, 991000000000000020, 10, 'CI-BOLT', 4, 'PCS', 0.02);

INSERT INTO mom_bom_substitute
  (id, tenant_id, bom_line_id, substitute_material_code, priority_no, conversion_ratio,
   substitute_status, effective_from)
VALUES
  (991000000000000022, 990000000000000001, 991000000000000021, 'CI-BOLT-ALT', 1, 1.5,
   'RELEASED', '2026-01-01');

INSERT INTO mom_routing
  (id, tenant_id, routing_code, parent_material_code, revision_no, routing_status, effective_from)
VALUES
  (991000000000000030, 990000000000000001, 'CI-ROUTE-FRAME', 'CI-FRAME', 1, 'RELEASED', '2026-01-01');

INSERT INTO mom_routing_operation
  (id, tenant_id, routing_id, operation_no, operation_code, operation_name,
   standard_setup_minutes, standard_run_minutes)
VALUES
  (991000000000000031, 990000000000000001, 991000000000000030, 10, 'CI-CUT', 'CI Cutting', 5, 1.25);

INSERT INTO mom_inventory_balance
  (id, tenant_id, material_code, warehouse_code, on_hand_quantity, reserved_quantity, safety_stock_quantity)
VALUES
  (991000000000000040, 990000000000000001, 'CI-BOLT', 'CI-WH', 100, 10, 5);

INSERT INTO mom_inventory_transaction
  (id, tenant_id, transaction_no, idempotency_key, material_code, warehouse_code,
   transaction_type, quantity_delta, occurred_at)
VALUES
  (991000000000000041, 990000000000000001, 'CI-TXN-OPENING', 'CI-IDEMPOTENCY-OPENING',
   'CI-BOLT', 'CI-WH', 'RECEIPT', 100, '2026-12-24 00:00:00');

INSERT INTO mom_inventory_reservation
  (id, tenant_id, reservation_no, reservation_line_no, source_document_type, source_document_no,
   material_code, warehouse_code, requested_quantity, reserved_quantity, reservation_status)
VALUES
  (991000000000000042, 990000000000000001, 'CI-RES-WO-1', 10, 'WORK_ORDER', 'CI-WO-1',
   'CI-BOLT', 'CI-WH', 10, 10, 'RESERVED');

COMMIT;
