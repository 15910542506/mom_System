-- Seed one posted partial purchase receipt and matching immutable stock ledger entry.
-- Disposable/test tenant only; V008 and V012 must have run first.
START TRANSACTION;

INSERT INTO mom_inventory_idempotency_lock(id,tenant_id,idempotency_key)
VALUES (990000000000000502,990000000000000001,'PR:PR-202612-001:10')
ON DUPLICATE KEY UPDATE id=id;

INSERT INTO mom_inventory_balance
(id,tenant_id,material_code,warehouse_code,on_hand_quantity,reserved_quantity,safety_stock_quantity,row_version)
VALUES (990000000000000503,990000000000000001,'MAT-AL-001','WH-RAW',990,0,500,1)
ON DUPLICATE KEY UPDATE on_hand_quantity=990,reserved_quantity=0,safety_stock_quantity=500,row_version=1;

-- Opening stock for the remaining stroller components, matching the fixture's lot-level
-- stock totals. Lot genealogy is added by the later traceability module.
INSERT INTO mom_inventory_idempotency_lock(id,tenant_id,idempotency_key)
VALUES
(990000000000000506,990000000000000001,'OPENING:MAT-TX-001:WH-RAW'),
(990000000000000507,990000000000000001,'OPENING:MAT-WH-001:WH-PART'),
(990000000000000508,990000000000000001,'OPENING:MAT-BK-001:WH-PART'),
(990000000000000509,990000000000000001,'OPENING:MAT-PK-001:WH-PACK')
ON DUPLICATE KEY UPDATE id=id;

INSERT INTO mom_inventory_balance
(id,tenant_id,material_code,warehouse_code,on_hand_quantity,reserved_quantity,safety_stock_quantity,row_version)
VALUES
(990000000000000510,990000000000000001,'MAT-TX-001','WH-RAW',600,0,300,1),
(990000000000000511,990000000000000001,'MAT-WH-001','WH-PART',320,0,200,1),
(990000000000000512,990000000000000001,'MAT-BK-001','WH-PART',260,0,150,1),
(990000000000000513,990000000000000001,'MAT-PK-001','WH-PACK',180,0,100,1)
ON DUPLICATE KEY UPDATE on_hand_quantity=VALUES(on_hand_quantity),reserved_quantity=0,
 safety_stock_quantity=VALUES(safety_stock_quantity),row_version=1;

INSERT INTO mom_inventory_transaction
(id,tenant_id,transaction_no,idempotency_key,material_code,warehouse_code,transaction_type,quantity_delta,
 source_document_type,source_document_no,occurred_at,actor_user_id,remark)
VALUES
(990000000000000514,990000000000000001,'OPEN-TX-202612-001','OPENING:MAT-TX-001:WH-RAW',
 'MAT-TX-001','WH-RAW','RECEIPT',600,'OPENING_BALANCE','OPEN-202612-001','2026-12-24 08:00:00',
 1761100000000000001,'演示期初库存：婴儿座椅环保面料600m'),
(990000000000000515,990000000000000001,'OPEN-WH-202612-001','OPENING:MAT-WH-001:WH-PART',
 'MAT-WH-001','WH-PART','RECEIPT',320,'OPENING_BALANCE','OPEN-202612-001','2026-12-24 08:00:00',
 1761100000000000001,'演示期初库存：静音万向轮组件320套'),
(990000000000000516,990000000000000001,'OPEN-BK-202612-001','OPENING:MAT-BK-001:WH-PART',
 'MAT-BK-001','WH-PART','RECEIPT',260,'OPENING_BALANCE','OPEN-202612-001','2026-12-24 08:00:00',
 1761100000000000001,'演示期初库存：刹车总成260套'),
(990000000000000517,990000000000000001,'OPEN-PK-202612-001','OPENING:MAT-PK-001:WH-PACK',
 'MAT-PK-001','WH-PACK','RECEIPT',180,'OPENING_BALANCE','OPEN-202612-001','2026-12-24 08:00:00',
 1761100000000000001,'演示期初库存：彩盒包装组件180套')
ON DUPLICATE KEY UPDATE quantity_delta=VALUES(quantity_delta),source_document_type=VALUES(source_document_type),
 source_document_no=VALUES(source_document_no),remark=VALUES(remark);

INSERT INTO mom_inventory_transaction
(id,tenant_id,transaction_no,idempotency_key,material_code,warehouse_code,transaction_type,quantity_delta,
 source_document_type,source_document_no,occurred_at,actor_user_id,remark)
VALUES (990000000000000501,990000000000000001,'PR-PR-202612-001-10','PR:PR-202612-001:10',
 'MAT-AL-001','WH-RAW','RECEIPT',990,'PURCHASE_RECEIPT','PR-202612-001',
 '2026-12-24 08:00:00',1761100000000000001,'演示采购收货：合格990kg，不合格10kg')
ON DUPLICATE KEY UPDATE quantity_delta=VALUES(quantity_delta),source_document_type=VALUES(source_document_type),
 source_document_no=VALUES(source_document_no),remark=VALUES(remark);

INSERT INTO mom_purchase_receipt
(id,tenant_id,receipt_no,purchase_order_id,receipt_status,received_at,received_by,idempotency_key,remark,posted_at)
VALUES (990000000000000504,990000000000000001,'PR-202612-001',990000000000000401,'POSTED',
 '2026-12-24 08:00:00',1761100000000000001,'DEMO-PR-202612-001','铝合金管首批到货', '2026-12-24 08:00:00')
ON DUPLICATE KEY UPDATE receipt_status='POSTED',remark=VALUES(remark),posted_at=VALUES(posted_at);

INSERT INTO mom_purchase_receipt_line
(id,tenant_id,receipt_id,line_no,purchase_order_line_id,received_quantity,accepted_quantity,rejected_quantity,
 inventory_transaction_id,remark)
VALUES (990000000000000505,990000000000000001,990000000000000504,10,990000000000000411,
 1000,990,10,990000000000000501,'抽检不合格10kg，待供应商补货')
ON DUPLICATE KEY UPDATE received_quantity=VALUES(received_quantity),accepted_quantity=VALUES(accepted_quantity),
 rejected_quantity=VALUES(rejected_quantity),inventory_transaction_id=VALUES(inventory_transaction_id),remark=VALUES(remark);

UPDATE mom_purchase_order_line
SET received_quantity=990,rejected_quantity=10,line_status='PARTIAL'
WHERE tenant_id=990000000000000001 AND id=990000000000000411;

UPDATE mom_purchase_order
SET order_status='PARTIAL_RECEIVED'
WHERE tenant_id=990000000000000001 AND id=990000000000000401;

COMMIT;
