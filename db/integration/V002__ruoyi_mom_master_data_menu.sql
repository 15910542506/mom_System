-- MOM master-data navigation entries for the pinned RuoYi-Vue-Plus menu model.
-- Apply after the RuoYi base schema and MOM integration menu prerequisites.
-- This script creates menu metadata only. Grant the query permissions to approved roles
-- in System Management -> Role Management; do not grant MOM permissions globally.

INSERT INTO sys_menu
(menu_id,menu_name,parent_id,order_num,path,component,query_param,is_frame,is_cache,
 menu_type,visible,status,perms,icon,active_menu,ext,create_dept,create_by,create_time,
 update_by,update_time,remark)
VALUES
(990000000000000300,'制造管理',0,30,'mom','Layout','','N','0','M','0','0','','box','','',NULL,NULL,NOW(),NULL,NULL,'MOM制造业务菜单')
ON DUPLICATE KEY UPDATE
 menu_name=VALUES(menu_name),parent_id=VALUES(parent_id),path=VALUES(path),component=VALUES(component),
 menu_type=VALUES(menu_type),visible=VALUES(visible),status=VALUES(status),remark=VALUES(remark);

INSERT INTO sys_menu
(menu_id,menu_name,parent_id,order_num,path,component,query_param,is_frame,is_cache,
 menu_type,visible,status,perms,icon,active_menu,ext,create_dept,create_by,create_time,
 update_by,update_time,remark)
VALUES
(990000000000000301,'物料档案',990000000000000300,1,'material','mom/material/index','','N','0','C','0','0','mom:material:query','list','','',NULL,NULL,NOW(),NULL,NULL,'MOM物料主数据'),
(990000000000000302,'仓库档案',990000000000000300,2,'warehouse','mom/warehouse/index','','N','0','C','0','0','mom:warehouse:query','home','','',NULL,NULL,NOW(),NULL,NULL,'MOM仓库主数据'),
(990000000000000303,'供应商档案',990000000000000300,3,'supplier','mom/supplier/index','','N','0','C','0','0','mom:supplier:query','peoples','','',NULL,NULL,NOW(),NULL,NULL,'MOM供应商主数据'),
(990000000000000304,'客户档案',990000000000000300,4,'customer','mom/customer/index','','N','0','C','0','0','mom:customer:query','user','','',NULL,NULL,NOW(),NULL,NULL,'MOM客户主数据'),
(990000000000000305,'库存查询',990000000000000300,5,'inventory','mom/inventory/index','','N','0','C','0','0','mom:inventory:balance:query','coin','','',NULL,NULL,NOW(),NULL,NULL,'MOM库存余额与事务流水查询'),
(990000000000000315,'采购订单',990000000000000300,6,'purchase-order','mom/purchase-order/index','','N','0','C','0','0','mom:purchase-order:query','shopping-cart','','',NULL,NULL,NOW(),NULL,NULL,'MOM采购订单管理'),
(990000000000000318,'采购收货',990000000000000300,7,'purchase-receipt','mom/purchase-receipt/index','','N','0','C','0','0','mom:purchase-receipt:query','truck','','',NULL,NULL,NOW(),NULL,NULL,'MOM采购收货与入库过账'),
(990000000000000323,'BOM管理',990000000000000300,8,'bom','mom/bom/index','','N','0','C','0','0','mom:bom:query','list','','',NULL,NULL,NOW(),NULL,NULL,'MOM物料清单版本管理'),
(990000000000000324,'工艺路线',990000000000000300,9,'routing','mom/routing/index','','N','0','C','0','0','mom:routing:query','operation','','',NULL,NULL,NOW(),NULL,NULL,'MOM工艺路线版本管理'),
(990000000000000325,'MRP计划',990000000000000300,10,'mrp','mom/mrp/index','','N','0','C','0','0','mom:mrp:calculate','trend-charts','','',NULL,NULL,NOW(),NULL,NULL,'MOM物料需求计划计算'),
(990000000000000330,'生产执行',990000000000000300,11,'production','mom/production/index','','N','0','C','0','0','mom:production-order:query','operation','','',NULL,NULL,NOW(),NULL,NULL,'MOM生产订单与车间执行'),
(990000000000000338,'质量管理',990000000000000300,12,'quality','mom/quality/index','','N','0','C','0','0','mom:quality:lot:query','checked','','',NULL,NULL,NOW(),NULL,NULL,'MOM检验批与NCR质量闭环'),
(990000000000000345,'完工入库与销售发货',990000000000000300,13,'shipping','mom/shipping/index','','N','0','C','0','0','mom:sales-order:query','truck','','',NULL,NULL,NOW(),NULL,NULL,'MOM成品完工入库与销售发货')
ON DUPLICATE KEY UPDATE
 menu_name=VALUES(menu_name),parent_id=VALUES(parent_id),order_num=VALUES(order_num),path=VALUES(path),
 component=VALUES(component),menu_type=VALUES(menu_type),visible=VALUES(visible),status=VALUES(status),
 perms=VALUES(perms),icon=VALUES(icon),remark=VALUES(remark);

-- Button-level permissions make the create/edit actions assignable through RuoYi role management.
INSERT INTO sys_menu
(menu_id,menu_name,parent_id,order_num,path,component,query_param,is_frame,is_cache,
 menu_type,visible,status,perms,icon,active_menu,ext,create_dept,create_by,create_time,
 update_by,update_time,remark)
VALUES
(990000000000000306,'新增物料',990000000000000301,1,'','','','N','0','F','0','0','mom:material:add','#','','',NULL,NULL,NOW(),NULL,NULL,'MOM物料新增权限'),
(990000000000000307,'编辑物料',990000000000000301,2,'','','','N','0','F','0','0','mom:material:edit','#','','',NULL,NULL,NOW(),NULL,NULL,'MOM物料编辑权限'),
(990000000000000308,'新增仓库',990000000000000302,1,'','','','N','0','F','0','0','mom:warehouse:add','#','','',NULL,NULL,NOW(),NULL,NULL,'MOM仓库新增权限'),
(990000000000000309,'编辑仓库',990000000000000302,2,'','','','N','0','F','0','0','mom:warehouse:edit','#','','',NULL,NULL,NOW(),NULL,NULL,'MOM仓库编辑权限'),
(990000000000000310,'新增供应商',990000000000000303,1,'','','','N','0','F','0','0','mom:supplier:add','#','','',NULL,NULL,NOW(),NULL,NULL,'MOM供应商新增权限'),
(990000000000000311,'编辑供应商',990000000000000303,2,'','','','N','0','F','0','0','mom:supplier:edit','#','','',NULL,NULL,NOW(),NULL,NULL,'MOM供应商编辑权限'),
(990000000000000312,'新增客户',990000000000000304,1,'','','','N','0','F','0','0','mom:customer:add','#','','',NULL,NULL,NOW(),NULL,NULL,'MOM客户新增权限'),
(990000000000000313,'编辑客户',990000000000000304,2,'','','','N','0','F','0','0','mom:customer:edit','#','','',NULL,NULL,NOW(),NULL,NULL,'MOM客户编辑权限'),
(990000000000000314,'库存流水查询',990000000000000305,1,'','','','N','0','F','0','0','mom:inventory:transaction:query','#','','',NULL,NULL,NOW(),NULL,NULL,'MOM库存流水查询权限'),
(990000000000000316,'新增采购订单',990000000000000315,1,'','','','N','0','F','0','0','mom:purchase-order:add','#','','',NULL,NULL,NOW(),NULL,NULL,'MOM采购订单新增权限'),
(990000000000000317,'发布采购订单',990000000000000315,2,'','','','N','0','F','0','0','mom:purchase-order:release','#','','',NULL,NULL,NOW(),NULL,NULL,'MOM采购订单发布权限'),
(990000000000000319,'采购收货过账',990000000000000318,1,'','','','N','0','F','0','0','mom:purchase-receipt:post','#','','',NULL,NULL,NOW(),NULL,NULL,'MOM采购收货过账权限'),
(990000000000000320,'库存领用',990000000000000305,2,'','','','N','0','F','0','0','mom:inventory:issue:add','#','','',NULL,NULL,NOW(),NULL,NULL,'MOM手工库存领用权限'),
(990000000000000321,'库存退回',990000000000000305,3,'','','','N','0','F','0','0','mom:inventory:return:add','#','','',NULL,NULL,NOW(),NULL,NULL,'MOM手工库存退回权限'),
(990000000000000322,'库存调整',990000000000000305,4,'','','','N','0','F','0','0','mom:inventory:adjustment:add','#','','',NULL,NULL,NOW(),NULL,NULL,'MOM库存盘点调整权限'),
(990000000000000326,'新增BOM',990000000000000323,1,'','','','N','0','F','0','0','mom:bom:add','#','','',NULL,NULL,NOW(),NULL,NULL,'MOM新增BOM草稿权限'),
(990000000000000327,'发布BOM',990000000000000323,2,'','','','N','0','F','0','0','mom:bom:release','#','','',NULL,NULL,NOW(),NULL,NULL,'MOM发布BOM权限'),
(990000000000000328,'新增工艺路线',990000000000000324,1,'','','','N','0','F','0','0','mom:routing:add','#','','',NULL,NULL,NOW(),NULL,NULL,'MOM新增工艺路线草稿权限'),
(990000000000000329,'发布工艺路线',990000000000000324,2,'','','','N','0','F','0','0','mom:routing:release','#','','',NULL,NULL,NOW(),NULL,NULL,'MOM发布工艺路线权限'),
(990000000000000331,'发布生产订单',990000000000000330,1,'','','','N','0','F','0','0','mom:production-order:release','#','','',NULL,NULL,NOW(),NULL,NULL,'MOM生产订单发布权限'),
(990000000000000332,'新增生产订单',990000000000000330,2,'','','','N','0','F','0','0','mom:production-order:add','#','','',NULL,NULL,NOW(),NULL,NULL,'MOM新增生产订单权限'),
(990000000000000333,'查询车间工单',990000000000000330,3,'','','','N','0','F','0','0','mom:work-order:query','#','','',NULL,NULL,NOW(),NULL,NULL,'MOM车间工单查询权限'),
(990000000000000334,'新增车间工单',990000000000000330,4,'','','','N','0','F','0','0','mom:work-order:add','#','','',NULL,NULL,NOW(),NULL,NULL,'MOM新增车间工单权限'),
(990000000000000335,'发布车间工单',990000000000000330,5,'','','','N','0','F','0','0','mom:work-order:release','#','','',NULL,NULL,NOW(),NULL,NULL,'MOM车间工单发布权限'),
(990000000000000336,'工序派工',990000000000000330,6,'','','','N','0','F','0','0','mom:work-order:dispatch','#','','',NULL,NULL,NOW(),NULL,NULL,'MOM工序派工权限'),
(990000000000000337,'生产报工',990000000000000330,7,'','','','N','0','F','0','0','mom:work-report:add','#','','',NULL,NULL,NOW(),NULL,NULL,'MOM生产报工权限'),
(990000000000000348,'工单物料请求',990000000000000330,8,'','','','N','0','F','0','0','mom:work-order-material:add','#','','',NULL,NULL,NOW(),NULL,NULL,'MOM工单物料领退料请求权限'),
(990000000000000349,'补料审批',990000000000000330,9,'','','','N','0','F','0','0','mom:work-order-material:supplement:approve','#','','',NULL,NULL,NOW(),NULL,NULL,'MOM工单补料审批权限'),
(990000000000000350,'工单物料过账',990000000000000330,10,'','','','N','0','F','0','0','mom:work-order-material:post','#','','',NULL,NULL,NOW(),NULL,NULL,'MOM工单物料领退料过账权限'),
(990000000000000351,'工序WIP流转',990000000000000330,11,'','','','N','0','F','0','0','mom:wip:transfer','#','','',NULL,NULL,NOW(),NULL,NULL,'MOM工序在制品流转权限'),
(990000000000000339,'创建检验批',990000000000000338,1,'','','','N','0','F','0','0','mom:quality:lot:add','#','','',NULL,NULL,NOW(),NULL,NULL,'MOM检验批创建权限'),
(990000000000000340,'查询检验批',990000000000000338,2,'','','','N','0','F','0','0','mom:quality:lot:query','#','','',NULL,NULL,NOW(),NULL,NULL,'MOM检验批查询权限'),
(990000000000000341,'记录检验结果',990000000000000338,3,'','','','N','0','F','0','0','mom:quality:result:add','#','','',NULL,NULL,NOW(),NULL,NULL,'MOM质量检验结果录入权限'),
(990000000000000342,'NCR查询与处置',990000000000000338,4,'','','','N','0','F','0','0','mom:quality:ncr:query','#','','',NULL,NULL,NOW(),NULL,NULL,'MOM不合格品查询权限'),
(990000000000000343,'NCR处置与关闭',990000000000000338,5,'','','','N','0','F','0','0','mom:quality:ncr:disposition','#','','',NULL,NULL,NOW(),NULL,NULL,'MOM不合格品处置权限'),
(990000000000000344,'关闭NCR',990000000000000338,6,'','','','N','0','F','0','0','mom:quality:ncr:close','#','','',NULL,NULL,NOW(),NULL,NULL,'MOM不合格品关闭权限'),
(990000000000000346,'完工入库',990000000000000345,1,'','','','N','0','F','0','0','mom:finished-goods:receipt:add','#','','',NULL,NULL,NOW(),NULL,NULL,'MOM成品完工入库权限'),
(990000000000000347,'销售发货',990000000000000345,2,'','','','N','0','F','0','0','mom:sales-shipment:add','#','','',NULL,NULL,NOW(),NULL,NULL,'MOM销售发货过账权限'),
(990000000000000352,'新增质量计划',990000000000000338,7,'','','','N','0','F','0','0','mom:quality:plan:add','#','','',NULL,NULL,NOW(),NULL,NULL,'MOM质量计划新增权限'),
(990000000000000353,'查询质量计划',990000000000000338,8,'','','','N','0','F','0','0','mom:quality:plan:query','#','','',NULL,NULL,NOW(),NULL,NULL,'MOM质量计划查询权限'),
(990000000000000354,'发布质量计划',990000000000000338,9,'','','','N','0','F','0','0','mom:quality:plan:release','#','','',NULL,NULL,NOW(),NULL,NULL,'MOM质量计划发布权限'),
(990000000000000355,'生产追溯',990000000000000300,14,'trace','mom/trace/index','','N','0','C','0','0','mom:production-trace:query','share','','',NULL,NULL,NOW(),NULL,NULL,'MOM生产过程追溯查询'),
(990000000000000356,'生产追溯查询',990000000000000355,1,'','','','N','0','F','0','0','mom:production-trace:query','#','','',NULL,NULL,NOW(),NULL,NULL,'MOM生产追溯查询权限')
ON DUPLICATE KEY UPDATE
 menu_name=VALUES(menu_name),parent_id=VALUES(parent_id),order_num=VALUES(order_num),
 menu_type=VALUES(menu_type),visible=VALUES(visible),status=VALUES(status),perms=VALUES(perms),remark=VALUES(remark);

-- Status permissions are enforced by the REST API but the current first-wave UI does not
-- expose enable/disable actions. Provision mom:*:status only when those controls are enabled.
