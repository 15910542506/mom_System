-- Install the MOM API documentation menu in a RuoYi-Vue-Plus host database.
-- Requires the host sys_menu/sys_role/sys_role_menu tables and the MOM integration jar.
-- Reserved MOM menu id: 990000000000009901. Re-runnable; does not grant ordinary business roles.
INSERT INTO sys_menu
(menu_id,menu_name,parent_id,order_num,path,component,query_param,is_frame,is_cache,
 menu_type,visible,status,perms,icon,active_menu,ext,create_dept,create_by,create_time,
 update_by,update_time,remark)
VALUES
(990000000000009901,'MOM接口文档',0,99,'/swagger-ui/index.html',NULL,'','Y','N',
 'C','0','0','mom:api-docs:query','documentation','','',NULL,NULL,NOW(),NULL,NULL,
 'MOM Swagger UI / OpenAPI；仅授权平台管理员与受控开发角色访问')
ON DUPLICATE KEY UPDATE
 menu_name=VALUES(menu_name),path=VALUES(path),is_frame=VALUES(is_frame),
 is_cache=VALUES(is_cache),menu_type=VALUES(menu_type),visible=VALUES(visible),
 perms=VALUES(perms),status=VALUES(status),icon=VALUES(icon),remark=VALUES(remark);

-- Grant only to the known platform superadmin role when it exists.
-- Other environments should grant mom:api-docs:query explicitly to a controlled role.
INSERT INTO sys_role_menu(role_id,menu_id)
SELECT 1761300000000000001,990000000000009901
WHERE EXISTS(SELECT 1 FROM sys_role WHERE role_id=1761300000000000001)
ON DUPLICATE KEY UPDATE role_id=VALUES(role_id);
