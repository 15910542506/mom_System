-- Disposable/test database only. Requires V001..V011 and V008 demo tenant.
START TRANSACTION;
INSERT INTO mom_material(id,tenant_id,material_code,material_name,material_type,base_unit,material_status,specification,deleted) VALUES
(990000000000000201,990000000000000001,'MAT-AL-001','6061铝合金管','RAW','kg','ENABLED','外径25mm，壁厚1.5mm',0),
(990000000000000202,990000000000000001,'MAT-TX-001','婴儿座椅环保面料','RAW','m','ENABLED','OEKO-TEX环保面料',0),
(990000000000000203,990000000000000001,'MAT-WH-001','静音万向轮组件','AUXILIARY','套','ENABLED','360度静音轮组',0),
(990000000000000204,990000000000000001,'MAT-BK-001','刹车总成','AUXILIARY','套','ENABLED','双侧联动刹车',0),
(990000000000000205,990000000000000001,'MAT-PK-001','彩盒包装组件','AUXILIARY','套','ENABLED','五层瓦楞彩盒',0),
(990000000000000206,990000000000000001,'FG-ST-001','悦行轻便婴儿推车','FINISHED','件','ENABLED','型号YX-01',0),
(990000000000000207,990000000000000001,'FG-ST-002','悦享高景观婴儿推车','FINISHED','件','ENABLED','型号YX-02',0)
ON DUPLICATE KEY UPDATE material_name=VALUES(material_name),material_type=VALUES(material_type),base_unit=VALUES(base_unit),material_status='ENABLED',specification=VALUES(specification),deleted=0;

INSERT INTO mom_warehouse(id,tenant_id,warehouse_code,warehouse_name,warehouse_status,org_id,deleted) VALUES
(990000000000000211,990000000000000001,'WH-RAW','原材料仓','ENABLED',990000000000000012,0),
(990000000000000212,990000000000000001,'WH-PART','外购件仓','ENABLED',990000000000000012,0),
(990000000000000213,990000000000000001,'WH-PACK','包装材料仓','ENABLED',990000000000000012,0)
ON DUPLICATE KEY UPDATE warehouse_name=VALUES(warehouse_name),warehouse_status='ENABLED',org_id=VALUES(org_id),deleted=0;

INSERT INTO mom_supplier(id,tenant_id,supplier_code,supplier_name,supplier_status,contact_name,contact_phone,email,address,payment_terms_days,currency_code,remark,deleted) VALUES
(990000000000000301,990000000000000001,'SUP-001','华东铝材供应商','ENABLED','王经理','13800001001','sales@demo-al.example','浙江省杭州市',30,'CNY','铝合金管材主供',0),
(990000000000000302,990000000000000001,'SUP-002','安全织物供应商','ENABLED','陈经理','13800001002','sales@demo-textile.example','江苏省苏州市',45,'CNY','婴童环保面料',0),
(990000000000000303,990000000000000001,'SUP-003','童车轮组供应商','ENABLED','刘经理','13800001003','sales@demo-wheel.example','广东省东莞市',30,'CNY','静音轮组及刹车总成',0)
ON DUPLICATE KEY UPDATE supplier_name=VALUES(supplier_name),supplier_status='ENABLED',contact_name=VALUES(contact_name),contact_phone=VALUES(contact_phone),email=VALUES(email),address=VALUES(address),payment_terms_days=VALUES(payment_terms_days),deleted=0;

INSERT INTO mom_purchase_order(id,tenant_id,purchase_order_no,supplier_code,order_date,expected_date,order_status,currency_code,exchange_rate,total_amount,buyer_user_id,remark,deleted) VALUES
(990000000000000401,990000000000000001,'PO-202612-001','SUP-001','2026-12-20','2026-12-29','RELEASED','CNY',1,63000,1761100000000000001,'车架铝材补货采购',0),
(990000000000000402,990000000000000001,'PO-202612-002','SUP-002','2026-12-21','2026-12-30','RELEASED','CNY',1,14400,1761100000000000001,'婴儿座椅面料采购',0)
ON DUPLICATE KEY UPDATE supplier_code=VALUES(supplier_code),expected_date=VALUES(expected_date),order_status='RELEASED',total_amount=VALUES(total_amount),remark=VALUES(remark),deleted=0;

INSERT INTO mom_purchase_order_line(id,tenant_id,purchase_order_id,line_no,material_code,warehouse_code,ordered_quantity,received_quantity,rejected_quantity,unit_code,unit_price,line_amount,expected_date,line_status,remark) VALUES
(990000000000000411,990000000000000001,990000000000000401,10,'MAT-AL-001','WH-RAW',3000,0,0,'kg',21,63000,'2026-12-29','OPEN','6061铝合金管'),
(990000000000000412,990000000000000001,990000000000000402,10,'MAT-TX-001','WH-RAW',1200,0,0,'m',12,14400,'2026-12-30','OPEN','环保面料' )
ON DUPLICATE KEY UPDATE material_code=VALUES(material_code),warehouse_code=VALUES(warehouse_code),
  ordered_quantity=VALUES(ordered_quantity),received_quantity=VALUES(received_quantity),
  rejected_quantity=VALUES(rejected_quantity),unit_code=VALUES(unit_code),unit_price=VALUES(unit_price),
  line_amount=VALUES(line_amount),expected_date=VALUES(expected_date),line_status=VALUES(line_status),remark=VALUES(remark);
COMMIT;
