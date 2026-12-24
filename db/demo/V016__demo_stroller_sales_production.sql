-- End-to-end customer demand and shop-floor execution seed for the disposable stroller demo tenant.
-- Apply after V015__sales_production_work_execution.sql and V014__demo_stroller_bom_routing.sql.
START TRANSACTION;

INSERT INTO mom_customer
(id,tenant_id,customer_code,customer_name,customer_status,region,credit_days,contact_name,contact_phone,email,address,remark,deleted)
VALUES
(990000000000000801,990000000000000001,'CUS-001','阳光母婴连锁','ENABLED','华东',30,'采购部','021-55500001','buying1@example.test','上海市','演示客户',0),
(990000000000000802,990000000000000001,'CUS-002','优童用品贸易','ENABLED','华南',45,'采购部','020-55500002','buying2@example.test','广州市','演示客户',0)
ON DUPLICATE KEY UPDATE customer_name=VALUES(customer_name),customer_status='ENABLED',
 region=VALUES(region),credit_days=VALUES(credit_days),deleted=0;

INSERT INTO mom_sales_order
(id,tenant_id,sales_order_no,customer_code,order_date,requested_delivery_date,order_status,currency_code,total_amount,remark,deleted)
VALUES
(990000000000000811,990000000000000001,'SO-202612-001','CUS-001','2026-12-24','2027-01-15','RELEASED','CNY',204000.0000,'悦行轻便婴儿推车年度订单',0),
(990000000000000812,990000000000000001,'SO-202612-002','CUS-002','2026-12-24','2027-01-20','CONFIRMED','CNY',117600.0000,'悦享高景观婴儿推车订单',0)
ON DUPLICATE KEY UPDATE customer_code=VALUES(customer_code),requested_delivery_date=VALUES(requested_delivery_date),
 order_status=VALUES(order_status),total_amount=VALUES(total_amount),remark=VALUES(remark),deleted=0;

INSERT INTO mom_sales_order_line
(id,tenant_id,sales_order_id,line_no,material_code,ordered_quantity,shipped_quantity,unit_code,unit_price,line_amount,requested_delivery_date,line_status,remark)
VALUES
(990000000000000821,990000000000000001,990000000000000811,10,'FG-ST-001',300,0,'件',680,204000,'2027-01-15','OPEN','YX-01订单行'),
(990000000000000822,990000000000000001,990000000000000812,10,'FG-ST-002',120,0,'件',980,117600,'2027-01-20','OPEN','YX-02订单行')
ON DUPLICATE KEY UPDATE material_code=VALUES(material_code),ordered_quantity=VALUES(ordered_quantity),
 unit_code=VALUES(unit_code),unit_price=VALUES(unit_price),line_amount=VALUES(line_amount),
 requested_delivery_date=VALUES(requested_delivery_date),line_status='OPEN';

INSERT INTO mom_production_order
(id,tenant_id,production_order_no,source_sales_order_id,source_sales_order_line_id,product_material_code,
 planned_quantity,completed_quantity,scrapped_quantity,production_status,planned_start_date,due_date,
 bom_id,routing_id,lot_no,priority_no,remark,released_by,released_at,started_at,deleted)
VALUES
(990000000000000831,990000000000000001,'MO-202612-001',990000000000000811,990000000000000821,'FG-ST-001',
 300,42,2,'IN_PROGRESS','2026-12-24','2027-01-15',990000000000000601,990000000000000701,
 'LOT-ST-001',2,'YX-01销售订单驱动生产',1761100000000000001,'2026-12-24 08:00:00','2026-12-24 08:30:00',0),
(990000000000000832,990000000000000001,'MO-202612-002',990000000000000812,990000000000000822,'FG-ST-002',
 120,0,0,'RELEASED','2026-12-25','2027-01-20',990000000000000602,990000000000000702,
 'LOT-ST-002',3,'YX-02销售订单驱动生产',1761100000000000001,'2026-12-24 09:00:00',NULL,0)
ON DUPLICATE KEY UPDATE planned_quantity=VALUES(planned_quantity),completed_quantity=VALUES(completed_quantity),
 scrapped_quantity=VALUES(scrapped_quantity),production_status=VALUES(production_status),due_date=VALUES(due_date),
 bom_id=VALUES(bom_id),routing_id=VALUES(routing_id),lot_no=VALUES(lot_no),deleted=0;

INSERT INTO mom_work_order
(id,tenant_id,work_order_no,production_order_id,product_material_code,planned_quantity,completed_quantity,
 scrapped_quantity,work_order_status,lot_no,planned_start_at,planned_end_at,started_at,assigned_team_code,remark,deleted)
VALUES
(990000000000000841,990000000000000001,'WO-20261224-001',990000000000000831,'FG-ST-001',100,42,2,
 'IN_PROGRESS','LOT-ST-001','2026-12-24 08:00:00','2026-12-30 18:00:00','2026-12-24 08:30:00','TEAM-FRAME','YX-01第一批工单',0),
(990000000000000842,990000000000000001,'WO-20261224-002',990000000000000832,'FG-ST-002',60,0,0,
 'RELEASED','LOT-ST-002','2026-12-25 08:00:00','2027-01-05 18:00:00',NULL,'TEAM-ASSEMBLY','YX-02首批工单',0)
ON DUPLICATE KEY UPDATE planned_quantity=VALUES(planned_quantity),completed_quantity=VALUES(completed_quantity),
 scrapped_quantity=VALUES(scrapped_quantity),work_order_status=VALUES(work_order_status),lot_no=VALUES(lot_no),
 planned_start_at=VALUES(planned_start_at),planned_end_at=VALUES(planned_end_at),deleted=0;

INSERT INTO mom_work_order_operation
(id,tenant_id,work_order_id,routing_operation_id,operation_no,operation_code,operation_name,work_center_code,
 standard_setup_minutes,standard_run_minutes,planned_quantity,completed_quantity,scrapped_quantity,operation_status)
VALUES
(990000000000000851,990000000000000001,990000000000000841,990000000000000711,10,'CUT','管材下料','WC_CUT_01',0,4,101,100,1,'COMPLETED'),
(990000000000000852,990000000000000001,990000000000000841,990000000000000712,20,'WELD','车架焊接','WC_WELD_01',0,12,100,98,1,'COMPLETED'),
(990000000000000853,990000000000000001,990000000000000841,990000000000000713,30,'PAINT','表面处理','OUTSOURCE-PAINT',0,8,100,0,0,'PENDING'),
(990000000000000854,990000000000000001,990000000000000841,990000000000000714,40,'ASSEMBLY','整车装配','LINE_ASSEMBLY',0,18,100,42,0,'IN_PROGRESS'),
(990000000000000855,990000000000000001,990000000000000841,990000000000000715,50,'INSPECTION','成品检验','WS_QA',0,6,100,0,0,'PENDING'),
(990000000000000856,990000000000000001,990000000000000841,990000000000000716,60,'PACK','包装入库','LINE_PACK',0,5,100,0,0,'PENDING'),
(990000000000000861,990000000000000001,990000000000000842,990000000000000721,10,'CUT','管材下料','WC_CUT_01',0,5,60,0,0,'PENDING'),
(990000000000000862,990000000000000001,990000000000000842,990000000000000722,20,'WELD','车架焊接','WC_WELD_01',0,15,60,0,0,'PENDING'),
(990000000000000863,990000000000000001,990000000000000842,990000000000000723,30,'PAINT','表面处理','OUTSOURCE-PAINT',0,10,60,0,0,'PENDING'),
(990000000000000864,990000000000000001,990000000000000842,990000000000000724,40,'ASSEMBLY','整车装配','LINE_ASSEMBLY',0,25,60,0,0,'PENDING'),
(990000000000000865,990000000000000001,990000000000000842,990000000000000725,50,'INSPECTION','成品检验','WS_QA',0,8,60,0,0,'PENDING'),
(990000000000000866,990000000000000001,990000000000000842,990000000000000726,60,'PACK','包装入库','LINE_PACK',0,6,60,0,0,'PENDING')
ON DUPLICATE KEY UPDATE operation_code=VALUES(operation_code),operation_name=VALUES(operation_name),
 work_center_code=VALUES(work_center_code),planned_quantity=VALUES(planned_quantity),
 completed_quantity=VALUES(completed_quantity),scrapped_quantity=VALUES(scrapped_quantity),
 operation_status=VALUES(operation_status);

INSERT INTO mom_work_report
(id,tenant_id,report_no,work_order_id,work_order_operation_id,good_quantity,scrap_quantity,
 operator_user_id,shift_code,reported_at,idempotency_key,remark)
VALUES
(990000000000000871,990000000000000001,'WR-20261224-001',990000000000000841,990000000000000851,100,1,
 1761100000000000001,'DAY','2026-12-24 10:00:00','DEMO-WR-001','下料工序首批报工'),
(990000000000000872,990000000000000001,'WR-20261224-002',990000000000000841,990000000000000852,98,1,
 1761100000000000001,'DAY','2026-12-24 13:00:00','DEMO-WR-002','焊接工序首批报工'),
(990000000000000873,990000000000000001,'WR-20261224-003',990000000000000841,990000000000000854,42,0,
 1761100000000000001,'DAY','2026-12-24 16:00:00','DEMO-WR-003','装配工序阶段报工')
ON DUPLICATE KEY UPDATE good_quantity=VALUES(good_quantity),scrap_quantity=VALUES(scrap_quantity),
 reported_at=VALUES(reported_at),remark=VALUES(remark);

COMMIT;
