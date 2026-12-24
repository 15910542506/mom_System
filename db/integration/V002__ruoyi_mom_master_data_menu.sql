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
(990000000000000305,'库存查询',990000000000000300,5,'inventory','mom/inventory/index','','N','0','C','0','0','mom:inventory:balance:query','coin','','',NULL,NULL,NOW(),NULL,NULL,'MOM库存余额与事务流水查询')
ON DUPLICATE KEY UPDATE
 menu_name=VALUES(menu_name),parent_id=VALUES(parent_id),order_num=VALUES(order_num),path=VALUES(path),
 component=VALUES(component),menu_type=VALUES(menu_type),visible=VALUES(visible),status=VALUES(status),
 perms=VALUES(perms),icon=VALUES(icon),remark=VALUES(remark);

-- Optional action permissions should be created as menu_type='F' children in the host's
-- normal menu administration flow. The REST service independently enforces these keys:
-- mom:material:add/edit/status, mom:warehouse:add/edit/status,
-- mom:supplier:add/edit/status, mom:customer:add/edit/status, mom:inventory:transaction:query.
