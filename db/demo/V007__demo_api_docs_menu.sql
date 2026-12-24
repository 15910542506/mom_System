-- Add the API documentation entry to the platform menu.
-- Run only after verifying Swagger UI is actually served at /swagger-ui/index.html.
-- The menu is granted only to the platform superadmin role below; the MOM integration also enforces mom:api-docs:query on OpenAPI JSON and Swagger UI.

INSERT INTO sys_menu
(menu_id,menu_name,parent_id,order_num,path,component,query_param,is_frame,is_cache,
 menu_type,visible,status,perms,icon,active_menu,ext,create_dept,create_by,create_time,
 update_by,update_time,remark)
VALUES
(990000000000000201,'接口文档',0,99,'/swagger-ui/index.html',NULL,'','Y','N',
 'C','0','0','mom:api-docs:query', 'documentation', '', '', NULL, NULL, NOW(), NULL, NULL,
 'Swagger UI / OpenAPI；仅授权开发与平台管理员访问')
ON DUPLICATE KEY UPDATE
 menu_name=VALUES(menu_name), path=VALUES(path), is_frame=VALUES(is_frame),
 is_cache=VALUES(is_cache), menu_type=VALUES(menu_type), visible=VALUES(visible), perms=VALUES(perms),
 status=VALUES(status), icon=VALUES(icon), remark=VALUES(remark);

-- Assign this menu only to the platform superadmin role if that role exists.
INSERT INTO sys_role_menu (role_id, menu_id)
SELECT 1761300000000000001, 990000000000000201
WHERE EXISTS (SELECT 1 FROM sys_role WHERE role_id=1761300000000000001)
ON DUPLICATE KEY UPDATE role_id=VALUES(role_id);
