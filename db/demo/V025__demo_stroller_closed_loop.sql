-- Complete disposable stroller business-chain fixture.
-- Applies posted material issue/return/supplement, shop-floor/WIP genealogy,
-- NCR rework, finished-goods receipt and customer shipment to the V008-V024 demo tenant.
-- This is deterministic test data, not a production migration or a substitute for API service tests.
START TRANSACTION;

-- Finished-goods warehouse and opening lot/aggregate location.
INSERT INTO mom_warehouse(id,tenant_id,warehouse_code,warehouse_name,warehouse_status,org_id,deleted)
VALUES(990000000000001090,990000000000000001,'WH-FG','成品仓','ENABLED',990000000000000012,0)
ON DUPLICATE KEY UPDATE warehouse_name=VALUES(warehouse_name),warehouse_status='ENABLED',deleted=0;

-- Production material issue, return and approved supplement for WO-20261224-001.
INSERT INTO mom_work_order_material_request
(id,tenant_id,request_no,request_type,request_status,work_order_id,work_order_operation_id,
 requested_by,approved_by,approved_at,approval_reason,posted_at,remark)
VALUES
(990000000000001100,990000000000000001,'MR-ISSUE-DEMO-001','ISSUE','POSTED',990000000000000841,990000000000000851,
 1761100000000000001,NULL,NULL,NULL,'2026-12-24 11:00:00','童车首批工单BOM领料'),
(990000000000001101,990000000000000001,'MR-RETURN-DEMO-001','RETURN','POSTED',990000000000000841,990000000000000851,
 1761100000000000001,NULL,NULL,NULL,'2026-12-24 12:00:00','线边余料退回'),
(990000000000001102,990000000000000001,'MR-SUP-DEMO-001','SUPPLEMENT','POSTED',990000000000000841,990000000000000854,
 1761100000000000001,1761100000000000001,'2026-12-24 14:00:00','经生产主管批准的追加铝材','2026-12-24 14:05:00','装配补料审批通过')
ON DUPLICATE KEY UPDATE request_status=VALUES(request_status),approved_by=VALUES(approved_by),
 approved_at=VALUES(approved_at),approval_reason=VALUES(approval_reason),posted_at=VALUES(posted_at),remark=VALUES(remark);

INSERT INTO mom_inventory_idempotency_lock(id,tenant_id,idempotency_key)
VALUES
(990000000000001120,990000000000000001,'DEMO-MR-ISSUE-10'),
(990000000000001121,990000000000000001,'DEMO-MR-ISSUE-20'),
(990000000000001122,990000000000000001,'DEMO-MR-ISSUE-30'),
(990000000000001123,990000000000000001,'DEMO-MR-ISSUE-40'),
(990000000000001124,990000000000000001,'DEMO-MR-ISSUE-50'),
(990000000000001125,990000000000000001,'DEMO-MR-RETURN-10'),
(990000000000001126,990000000000000001,'DEMO-MR-RETURN-20'),
(990000000000001127,990000000000000001,'DEMO-MR-RETURN-30'),
(990000000000001128,990000000000000001,'DEMO-MR-RETURN-40'),
(990000000000001129,990000000000000001,'DEMO-MR-RETURN-50'),
(990000000000001130,990000000000000001,'DEMO-MR-SUP-10'),
(990000000000001131,990000000000000001,'FG:FG-R-DEMO-001'),
(990000000000001132,990000000000000001,'SH-DEMO-001:10')
ON DUPLICATE KEY UPDATE id=id;

INSERT INTO mom_inventory_transaction
(id,tenant_id,transaction_no,idempotency_key,material_code,warehouse_code,lot_no,transaction_type,quantity_delta,
 source_document_type,source_document_no,work_order_no,operation_no,occurred_at,actor_user_id,remark)
VALUES
(990000000000001140,990000000000000001,'MR-ISSUE-DEMO-001-10','DEMO-MR-ISSUE-10','MAT-AL-001','WH-RAW','AL-20261201-01','ISSUE',-411.6,'WORK_ORDER_MATERIAL','MR-ISSUE-DEMO-001','WO-20261224-001',10,'2026-12-24 11:00:00',1761100000000000001,'BOM领料'),
(990000000000001141,990000000000000001,'MR-ISSUE-DEMO-001-20','DEMO-MR-ISSUE-20','MAT-TX-001','WH-RAW','TX-20261203-01','ISSUE',-176.4,'WORK_ORDER_MATERIAL','MR-ISSUE-DEMO-001','WO-20261224-001',10,'2026-12-24 11:00:00',1761100000000000001,'BOM领料'),
(990000000000001142,990000000000000001,'MR-ISSUE-DEMO-001-30','DEMO-MR-ISSUE-30','MAT-WH-001','WH-PART','WH-20261202-01','ISSUE',-98,'WORK_ORDER_MATERIAL','MR-ISSUE-DEMO-001','WO-20261224-001',10,'2026-12-24 11:00:00',1761100000000000001,'BOM领料'),
(990000000000001143,990000000000000001,'MR-ISSUE-DEMO-001-40','DEMO-MR-ISSUE-40','MAT-BK-001','WH-PART','BK-20261202-01','ISSUE',-42,'WORK_ORDER_MATERIAL','MR-ISSUE-DEMO-001','WO-20261224-001',10,'2026-12-24 11:00:00',1761100000000000001,'BOM领料'),
(990000000000001144,990000000000000001,'MR-ISSUE-DEMO-001-50','DEMO-MR-ISSUE-50','MAT-PK-001','WH-PACK','PK-20261205-01','ISSUE',-42,'WORK_ORDER_MATERIAL','MR-ISSUE-DEMO-001','WO-20261224-001',10,'2026-12-24 11:00:00',1761100000000000001,'BOM领料'),
(990000000000001145,990000000000000001,'MR-RETURN-DEMO-001-10','DEMO-MR-RETURN-10','MAT-AL-001','WH-RAW','AL-20261201-01','RETURN',10,'WORK_ORDER_MATERIAL','MR-RETURN-DEMO-001','WO-20261224-001',10,'2026-12-24 12:00:00',1761100000000000001,'线边余料退料'),
(990000000000001146,990000000000000001,'MR-RETURN-DEMO-001-20','DEMO-MR-RETURN-20','MAT-TX-001','WH-RAW','TX-20261203-01','RETURN',5,'WORK_ORDER_MATERIAL','MR-RETURN-DEMO-001','WO-20261224-001',10,'2026-12-24 12:00:00',1761100000000000001,'线边余料退料'),
(990000000000001147,990000000000000001,'MR-RETURN-DEMO-001-30','DEMO-MR-RETURN-30','MAT-WH-001','WH-PART','WH-20261202-01','RETURN',2,'WORK_ORDER_MATERIAL','MR-RETURN-DEMO-001','WO-20261224-001',10,'2026-12-24 12:00:00',1761100000000000001,'线边余料退料'),
(990000000000001148,990000000000000001,'MR-RETURN-DEMO-001-40','DEMO-MR-RETURN-40','MAT-BK-001','WH-PART','BK-20261202-01','RETURN',1,'WORK_ORDER_MATERIAL','MR-RETURN-DEMO-001','WO-20261224-001',10,'2026-12-24 12:00:00',1761100000000000001,'线边余料退料'),
(990000000000001149,990000000000000001,'MR-RETURN-DEMO-001-50','DEMO-MR-RETURN-50','MAT-PK-001','WH-PACK','PK-20261205-01','RETURN',1,'WORK_ORDER_MATERIAL','MR-RETURN-DEMO-001','WO-20261224-001',10,'2026-12-24 12:00:00',1761100000000000001,'线边余料退料'),
(990000000000001150,990000000000000001,'MR-SUP-DEMO-001-10','DEMO-MR-SUP-10','MAT-AL-001','WH-RAW','AL-20261201-01','ISSUE',-4.2,'WORK_ORDER_MATERIAL','MR-SUP-DEMO-001','WO-20261224-001',40,'2026-12-24 14:05:00',1761100000000000001,'审批后追加领料')
ON DUPLICATE KEY UPDATE quantity_delta=VALUES(quantity_delta),remark=VALUES(remark);

INSERT INTO mom_work_order_material_request_line
(id,tenant_id,request_id,line_no,material_code,warehouse_code,lot_no,requested_quantity,posted_quantity,inventory_transaction_id,remark)
VALUES
(990000000000001160,990000000000000001,990000000000001100,10,'MAT-AL-001','WH-RAW','AL-20261201-01',411.6,411.6,990000000000001140,'铝管'),
(990000000000001161,990000000000000001,990000000000001100,20,'MAT-TX-001','WH-RAW','TX-20261203-01',176.4,176.4,990000000000001141,'座椅面料'),
(990000000000001162,990000000000000001,990000000000001100,30,'MAT-WH-001','WH-PART','WH-20261202-01',98,98,990000000000001142,'万向轮'),
(990000000000001163,990000000000000001,990000000000001100,40,'MAT-BK-001','WH-PART','BK-20261202-01',98,98,990000000000001143,'刹车总成'),
(990000000000001164,990000000000000001,990000000000001100,50,'MAT-PK-001','WH-PACK','PK-20261205-01',98,98,990000000000001144,'彩盒'),
(990000000000001165,990000000000000001,990000000000001101,10,'MAT-AL-001','WH-RAW','AL-20261201-01',10,10,990000000000001145,'铝管余料'),
(990000000000001166,990000000000000001,990000000000001101,20,'MAT-TX-001','WH-RAW','TX-20261203-01',5,5,990000000000001146,'面料余料'),
(990000000000001167,990000000000000001,990000000000001101,30,'MAT-WH-001','WH-PART','WH-20261202-01',2,2,990000000000001147,'轮组余料'),
(990000000000001168,990000000000000001,990000000000001101,40,'MAT-BK-001','WH-PART','BK-20261202-01',2,2,990000000000001148,'刹车余料'),
(990000000000001169,990000000000000001,990000000000001101,50,'MAT-PK-001','WH-PACK','PK-20261205-01',2,2,990000000000001149,'包装余料'),
(990000000000001170,990000000000000001,990000000000001102,10,'MAT-AL-001','WH-RAW','AL-20261201-01',4.2,4.2,990000000000001150,'追加铝材')
ON DUPLICATE KEY UPDATE requested_quantity=VALUES(requested_quantity),posted_quantity=VALUES(posted_quantity),
 inventory_transaction_id=VALUES(inventory_transaction_id),remark=VALUES(remark);

UPDATE mom_inventory_balance SET on_hand_quantity=584.2,row_version=row_version+1
 WHERE tenant_id=990000000000000001 AND material_code='MAT-AL-001' AND warehouse_code='WH-RAW';
UPDATE mom_inventory_balance SET on_hand_quantity=428.6,row_version=row_version+1
 WHERE tenant_id=990000000000000001 AND material_code='MAT-TX-001' AND warehouse_code='WH-RAW';
UPDATE mom_inventory_balance SET on_hand_quantity=224,row_version=row_version+1
 WHERE tenant_id=990000000000000001 AND material_code='MAT-WH-001' AND warehouse_code='WH-PART';
UPDATE mom_inventory_balance SET on_hand_quantity=164,row_version=row_version+1
 WHERE tenant_id=990000000000000001 AND material_code='MAT-BK-001' AND warehouse_code='WH-PART';
UPDATE mom_inventory_balance SET on_hand_quantity=84,row_version=row_version+1
 WHERE tenant_id=990000000000000001 AND material_code='MAT-PK-001' AND warehouse_code='WH-PACK';
UPDATE mom_inventory_lot_balance SET on_hand_quantity=811.4,row_version=row_version+1
 WHERE tenant_id=990000000000000001 AND material_code='MAT-AL-001' AND warehouse_code='WH-RAW' AND lot_no='AL-20261201-01';
UPDATE mom_inventory_lot_balance SET on_hand_quantity=525.4,row_version=row_version+1
 WHERE tenant_id=990000000000000001 AND material_code='MAT-TX-001' AND warehouse_code='WH-RAW' AND lot_no='TX-20261203-01';
UPDATE mom_inventory_lot_balance SET on_hand_quantity=279,row_version=row_version+1
 WHERE tenant_id=990000000000000001 AND material_code='MAT-WH-001' AND warehouse_code='WH-PART' AND lot_no='WH-20261202-01';
UPDATE mom_inventory_lot_balance SET on_hand_quantity=219,row_version=row_version+1
 WHERE tenant_id=990000000000000001 AND material_code='MAT-BK-001' AND warehouse_code='WH-PART' AND lot_no='BK-20261202-01';
UPDATE mom_inventory_lot_balance SET on_hand_quantity=139,row_version=row_version+1
 WHERE tenant_id=990000000000000001 AND material_code='MAT-PK-001' AND warehouse_code='WH-PACK' AND lot_no='PK-20261205-01';

-- Complete the source work-order route and preserve operation-to-operation WIP genealogy.
INSERT INTO mom_work_report
(id,tenant_id,report_no,work_order_id,work_order_operation_id,good_quantity,scrap_quantity,operator_user_id,shift_code,reported_at,idempotency_key,remark)
VALUES
(990000000000001180,990000000000000001,'WR-DEMO-OP30',990000000000000841,990000000000000853,42,0,1761100000000000001,'DAY','2026-12-24 15:00:00','DEMO-WR-OP30','表面处理报工'),
(990000000000001181,990000000000000001,'WR-DEMO-OP50',990000000000000841,990000000000000855,42,0,1761100000000000001,'DAY','2026-12-24 16:00:00','DEMO-WR-OP50','最终检验工序报工'),
(990000000000001182,990000000000000001,'WR-DEMO-OP60',990000000000000841,990000000000000856,42,0,1761100000000000001,'DAY','2026-12-24 17:00:00','DEMO-WR-OP60','包装工序报工')
ON DUPLICATE KEY UPDATE good_quantity=VALUES(good_quantity),remark=VALUES(remark);

UPDATE mom_work_order_operation SET completed_quantity=42,operation_status='COMPLETED',completed_at='2026-12-24 17:00:00'
 WHERE tenant_id=990000000000000001 AND work_order_id=990000000000000841 AND operation_no IN (30,40,50,60);
UPDATE mom_work_order SET work_order_status='COMPLETED',completed_at='2026-12-24 17:00:00'
 WHERE tenant_id=990000000000000001 AND id=990000000000000841;

INSERT INTO mom_work_order_wip_transfer
(id,tenant_id,transfer_no,idempotency_key,work_order_id,from_operation_id,to_operation_id,transfer_quantity,
 transfer_status,actor_user_id,transferred_at,remark)
VALUES
(990000000000001190,990000000000000001,'WIP-DEMO-001','WIP-DEMO-KEY-001',990000000000000841,990000000000000851,990000000000000852,98,'POSTED',1761100000000000001,'2026-12-24 12:30:00','下料至焊接'),
(990000000000001191,990000000000000001,'WIP-DEMO-002','WIP-DEMO-KEY-002',990000000000000841,990000000000000852,990000000000000853,42,'POSTED',1761100000000000001,'2026-12-24 13:30:00','焊接至表面处理'),
(990000000000001192,990000000000000001,'WIP-DEMO-003','WIP-DEMO-KEY-003',990000000000000841,990000000000000853,990000000000000854,42,'POSTED',1761100000000000001,'2026-12-24 14:30:00','表面处理至总装'),
(990000000000001193,990000000000000001,'WIP-DEMO-004','WIP-DEMO-KEY-004',990000000000000841,990000000000000854,990000000000000855,42,'POSTED',1761100000000000001,'2026-12-24 15:30:00','总装至最终检验'),
(990000000000001194,990000000000000001,'WIP-DEMO-005','WIP-DEMO-KEY-005',990000000000000841,990000000000000855,990000000000000856,42,'POSTED',1761100000000000001,'2026-12-24 16:30:00','最终检验至包装')
ON DUPLICATE KEY UPDATE transfer_quantity=VALUES(transfer_quantity),remark=VALUES(remark);

-- The failed final lot is dispositioned to rework; the rework work order snapshots the failed and downstream operations.
UPDATE mom_nonconformance SET disposition='REWORK',ncr_status='DISPOSITIONED',
 disposition_by=1761100000000000001,disposition_at='2026-12-24 17:10:00',remark='返工后复检合格'
 WHERE tenant_id=990000000000000001 AND id=990000000000000971;
INSERT INTO mom_quality_disposition_history
(id,tenant_id,nonconformance_id,previous_disposition,new_disposition,actor_user_id,action_at,reason)
VALUES
(990000000000001300,990000000000000001,990000000000000971,'PENDING','REWORK',1761100000000000001,'2026-12-24 17:10:00','返工车架并重新执行最终检验')
ON DUPLICATE KEY UPDATE new_disposition=VALUES(new_disposition),reason=VALUES(reason);

INSERT INTO mom_work_order
(id,tenant_id,work_order_no,work_order_type,production_order_id,parent_work_order_id,rework_source_ncr_id,
 product_material_code,planned_quantity,completed_quantity,scrapped_quantity,work_order_status,lot_no,
 planned_start_at,planned_end_at,started_at,completed_at,assigned_team_code,remark,deleted)
VALUES
(990000000000001310,990000000000000001,'WO-20261224-001-RW1','REWORK',990000000000000831,
 990000000000000841,990000000000000971,'FG-ST-001',42,42,0,'COMPLETED','LOT-ST-001-RW1',
 '2026-12-24 17:15:00','2026-12-24 18:00:00','2026-12-24 17:15:00','2026-12-24 18:00:00',
 'TEAM_ASM_A','NCR-20261224-001返工工单',0)
ON DUPLICATE KEY UPDATE work_order_status=VALUES(work_order_status),completed_quantity=VALUES(completed_quantity),
 lot_no=VALUES(lot_no),remark=VALUES(remark);

INSERT INTO mom_work_order_operation
(id,tenant_id,work_order_id,routing_operation_id,operation_no,operation_code,operation_name,work_center_code,
 standard_setup_minutes,standard_run_minutes,planned_quantity,completed_quantity,scrapped_quantity,operation_status,
 started_at,completed_at)
VALUES
(990000000000001311,990000000000000001,990000000000001310,990000000000000715,50,'INSPECTION','返工后成品检验','WS_QA',0,6,42,42,0,'COMPLETED','2026-12-24 17:15:00','2026-12-24 17:40:00'),
(990000000000001312,990000000000000001,990000000000001310,990000000000000716,60,'PACK','返工后包装入库','LINE_PACK',0,5,42,42,0,'COMPLETED','2026-12-24 17:40:00','2026-12-24 18:00:00')
ON DUPLICATE KEY UPDATE completed_quantity=VALUES(completed_quantity),operation_status=VALUES(operation_status);

INSERT INTO mom_work_report
(id,tenant_id,report_no,work_order_id,work_order_operation_id,good_quantity,scrap_quantity,operator_user_id,shift_code,
 reported_at,idempotency_key,remark)
VALUES
(990000000000001313,990000000000000001,'WR-DEMO-REWORK-50',990000000000001310,990000000000001311,42,0,1761100000000000001,'DAY','2026-12-24 17:40:00','DEMO-WR-REWORK-50','返工检验报工'),
(990000000000001314,990000000000000001,'WR-DEMO-REWORK-60',990000000000001310,990000000000001312,42,0,1761100000000000001,'DAY','2026-12-24 18:00:00','DEMO-WR-REWORK-60','返工包装报工')
ON DUPLICATE KEY UPDATE good_quantity=VALUES(good_quantity),remark=VALUES(remark);

INSERT INTO mom_work_order_wip_transfer
(id,tenant_id,transfer_no,idempotency_key,work_order_id,from_operation_id,to_operation_id,transfer_quantity,
 transfer_status,actor_user_id,transferred_at,remark)
VALUES
(990000000000001315,990000000000000001,'WIP-DEMO-REWORK-001','WIP-DEMO-REWORK-KEY-001',990000000000001310,
 990000000000001311,990000000000001312,42,'POSTED',1761100000000000001,'2026-12-24 17:45:00','返工检验至包装')
ON DUPLICATE KEY UPDATE transfer_quantity=VALUES(transfer_quantity),remark=VALUES(remark);

INSERT INTO mom_inspection_lot
(id,tenant_id,lot_no,quality_plan_id,inspection_type,source_document_type,source_document_no,source_document_line_id,
 material_code,warehouse_code,batch_no,inspection_quantity,inspected_quantity,passed_quantity,failed_quantity,
 lot_status,opened_by,opened_at,closed_by,closed_at,remark)
VALUES
(990000000000001316,990000000000000001,'FQC-REWORK-DEMO-001',990000000000000901,'FINAL','WORK_ORDER_OPERATION',
 'WO-20261224-001-RW1',990000000000001312,'FG-ST-001','WH-FG','LOT-ST-001-RW1',
 42,15,42,0,'PASSED',1761100000000000001,'2026-12-24 17:45:00',
 1761100000000000001,'2026-12-24 17:55:00','返工后复检合格')
ON DUPLICATE KEY UPDATE inspection_quantity=VALUES(inspection_quantity),passed_quantity=VALUES(passed_quantity),
 failed_quantity=VALUES(failed_quantity),lot_status=VALUES(lot_status),remark=VALUES(remark);

-- Atomic finished-goods receipt and customer shipment ledger chain.
INSERT INTO mom_inventory_balance
(id,tenant_id,material_code,warehouse_code,on_hand_quantity,reserved_quantity,safety_stock_quantity,row_version)
VALUES(990000000000001320,990000000000000001,'FG-ST-001','WH-FG',0,0,0,0)
ON DUPLICATE KEY UPDATE id=id;
INSERT INTO mom_inventory_lot_balance
(id,tenant_id,material_code,warehouse_code,lot_no,on_hand_quantity,row_version)
VALUES(990000000000001321,990000000000000001,'FG-ST-001','WH-FG','LOT-ST-001-RW1',0,0)
ON DUPLICATE KEY UPDATE id=id;

INSERT INTO mom_inventory_transaction
(id,tenant_id,transaction_no,idempotency_key,material_code,warehouse_code,lot_no,transaction_type,quantity_delta,
 source_document_type,source_document_no,work_order_no,operation_no,occurred_at,actor_user_id,remark)
VALUES
(990000000000001322,990000000000000001,'FG-R-DEMO-001','FG:FG-R-DEMO-001','FG-ST-001','WH-FG','LOT-ST-001-RW1',
 'RECEIPT',42,'WORK_ORDER_COMPLETION','WO-20261224-001-RW1','WO-20261224-001-RW1',60,
 '2026-12-24 18:05:00',1761100000000000001,'返工工单完工入库'),
(990000000000001323,990000000000000001,'SH-DEMO-001-10','SH-DEMO-001:10','FG-ST-001','WH-FG','LOT-ST-001-RW1',
 'ISSUE',-20,'SALES_SHIPMENT','SH-DEMO-001',NULL,NULL,
 '2026-12-24 18:10:00',1761100000000000001,'阳光母婴连锁销售发货')
ON DUPLICATE KEY UPDATE quantity_delta=VALUES(quantity_delta),source_document_no=VALUES(source_document_no),remark=VALUES(remark);

UPDATE mom_inventory_balance SET on_hand_quantity=22,row_version=row_version+2
 WHERE tenant_id=990000000000000001 AND material_code='FG-ST-001' AND warehouse_code='WH-FG';
UPDATE mom_inventory_lot_balance SET on_hand_quantity=22,row_version=row_version+2
 WHERE tenant_id=990000000000000001 AND material_code='FG-ST-001' AND warehouse_code='WH-FG' AND lot_no='LOT-ST-001-RW1';

INSERT INTO mom_finished_goods_receipt
(id,tenant_id,receipt_no,idempotency_key,work_order_id,work_order_operation_id,material_code,warehouse_code,lot_no,
 receipt_quantity,receipt_status,inventory_transaction_id,received_by,received_at,remark)
VALUES
(990000000000001324,990000000000000001,'FG-R-DEMO-001','FG-R-DEMO-KEY-001',990000000000001310,990000000000001312,
 'FG-ST-001','WH-FG','LOT-ST-001-RW1',42,'POSTED',990000000000001322,1761100000000000001,
 '2026-12-24 18:05:00','返工工单完工入库')
ON DUPLICATE KEY UPDATE receipt_quantity=VALUES(receipt_quantity),receipt_status='POSTED';

INSERT INTO mom_sales_shipment
(id,tenant_id,shipment_no,idempotency_key,sales_order_id,shipment_status,shipped_at,shipped_by,remark,posted_at)
VALUES
(990000000000001325,990000000000000001,'SH-DEMO-001','SH-DEMO-KEY-001',990000000000000811,'POSTED',
 '2026-12-24 18:10:00',1761100000000000001,'阳光母婴连锁首批发货', '2026-12-24 18:10:00')
ON DUPLICATE KEY UPDATE shipment_status='POSTED',remark=VALUES(remark),posted_at=VALUES(posted_at);

INSERT INTO mom_sales_shipment_line
(id,tenant_id,shipment_id,sales_order_id,sales_order_line_id,line_no,material_code,warehouse_code,lot_no,
 shipped_quantity,inventory_transaction_id,remark)
VALUES
(990000000000001326,990000000000000001,990000000000001325,990000000000000811,990000000000000821,10,
 'FG-ST-001','WH-FG','LOT-ST-001-RW1',20,990000000000001323,'成品批次追溯发货')
ON DUPLICATE KEY UPDATE shipped_quantity=VALUES(shipped_quantity),inventory_transaction_id=VALUES(inventory_transaction_id);

UPDATE mom_sales_order_line SET shipped_quantity=20,line_status='PARTIAL_SHIPPED'
 WHERE tenant_id=990000000000000001 AND id=990000000000000821;
UPDATE mom_sales_order SET order_status='PARTIAL_SHIPPED'
 WHERE tenant_id=990000000000000001 AND id=990000000000000811;

COMMIT;
