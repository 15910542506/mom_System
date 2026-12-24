-- MOM consolidated MySQL 8 initialization. NEW DATABASE ONLY; backup first.
-- Pinned RuoYi-Vue-Plus: 835246ebeb7b70ee9b5c9b8dd20c935f736be4d2
-- Includes RuoYi base/job + Warm-Flow schema, MOM migrations, integration menus and demo fixtures.
-- AI schema omitted because Java 17 runtime profile excludes Snail AI.
-- Test-only db/test/V009 fixture omitted intentionally.
SET NAMES utf8mb4;

-- ===== RuoYi base =====
-- ----------------------------
-- 第三方平台授权表
-- ----------------------------
create table sys_social
(
    id                 bigint           not null        comment '主键',
    user_id            bigint           not null        comment '用户ID',
    auth_id            varchar(255)     not null        comment '平台+平台唯一id',
    source             varchar(255)     not null        comment '用户来源',
    open_id            varchar(255)     default null    comment '平台编号唯一id',
    user_name          varchar(30)      not null        comment '登录账号',
    nick_name          varchar(30)      default ''      comment '用户昵称',
    email              varchar(255)     default ''      comment '用户邮箱',
    avatar             varchar(500)     default ''      comment '头像地址',
    access_token       varchar(2000)     not null       comment '用户的授权令牌',
    expire_in          int              default null    comment '用户的授权令牌的有效期，部分平台可能没有',
    refresh_token      varchar(2000)     default null    comment '刷新令牌，部分平台可能没有',
    access_code        varchar(255)     default null    comment '平台的授权信息，部分平台可能没有',
    union_id           varchar(255)     default null    comment '用户的 unionid',
    scope              varchar(255)     default null    comment '授予的权限，部分平台可能没有',
    token_type         varchar(255)     default null    comment '个别平台的授权信息，部分平台可能没有',
    id_token           varchar(2000)    default null    comment 'id token，部分平台可能没有',
    mac_algorithm      varchar(255)     default null    comment '小米平台用户的附带属性，部分平台可能没有',
    mac_key            varchar(255)     default null    comment '小米平台用户的附带属性，部分平台可能没有',
    code               varchar(255)     default null    comment '用户的授权code，部分平台可能没有',
    oauth_token        varchar(255)     default null    comment 'Twitter平台用户的附带属性，部分平台可能没有',
    oauth_token_secret varchar(255)     default null    comment 'Twitter平台用户的附带属性，部分平台可能没有',
    create_dept        bigint(20)                       comment '创建部门',
    create_by          bigint(20)                       comment '创建者',
    create_time        datetime                         comment '创建时间',
    update_by          bigint(20)                       comment '更新者',
    update_time        datetime                         comment '更新时间',
    del_flag           char(1)          default '0'     comment '删除标志（0代表存在 1代表删除）',
    PRIMARY KEY (id)
) engine=innodb comment = '社会化关系表';

-- ----------------------------
-- 1、部门表
-- ----------------------------
create table sys_dept (
    dept_id           bigint(20)      not null                   comment '部门id',
    parent_id         bigint(20)      default 0                  comment '父部门id',
    ancestors         varchar(500)    default ''                 comment '祖级列表',
    dept_name         varchar(30)     default ''                 comment '部门名称',
    dept_category     varchar(100)    default null               comment '部门类别编码',
    order_num         int(4)          default 0                  comment '显示顺序',
    leader            bigint(20)      default null               comment '负责人',
    phone             varchar(11)     default null               comment '联系电话',
    email             varchar(50)     default null               comment '邮箱',
    status            char(1)         default '0'                comment '部门状态（0正常 1停用）',
    del_flag          char(1)         default '0'                comment '删除标志（0代表存在 1代表删除）',
    create_dept       bigint(20)      default null               comment '创建部门',
    create_by         bigint(20)      default null               comment '创建者',
    create_time       datetime                                   comment '创建时间',
    update_by         bigint(20)      default null               comment '更新者',
    update_time       datetime                                   comment '更新时间',
    primary key (dept_id),
    key idx_sys_dept_parent_id (parent_id)
) engine=innodb comment = '部门表';

-- ----------------------------
-- 初始化-部门表数据
-- ----------------------------


insert into sys_dept values(1761000000000000100, 0, '0', 'XXX科技', null, 0, null, '15888888888', 'xxx@qq.com', '0', '0', 1761000000000000103, 1761100000000000001, sysdate(), null, null);
insert into sys_dept values(1761000000000000101, 1761000000000000100, '0,1761000000000000100', '深圳总公司', null, 1, null, '15888888888', 'xxx@qq.com', '0', '0', 1761000000000000103, 1761100000000000001, sysdate(), null, null);
insert into sys_dept values(1761000000000000102, 1761000000000000100, '0,1761000000000000100', '长沙分公司', null, 2, null, '15888888888', 'xxx@qq.com', '0', '0', 1761000000000000103, 1761100000000000001, sysdate(), null, null);
insert into sys_dept values(1761000000000000103, 1761000000000000101, '0,1761000000000000100,1761000000000000101', '研发部门', null, 1, 1761100000000000001, '15888888888', 'xxx@qq.com', '0', '0', 1761000000000000103, 1761100000000000001, sysdate(), null, null);
insert into sys_dept values(1761000000000000104, 1761000000000000101, '0,1761000000000000100,1761000000000000101', '市场部门', null, 2, null, '15888888888', 'xxx@qq.com', '0', '0', 1761000000000000103, 1761100000000000001, sysdate(), null, null);
insert into sys_dept values(1761000000000000105, 1761000000000000101, '0,1761000000000000100,1761000000000000101', '测试部门', null, 3, null, '15888888888', 'xxx@qq.com', '0', '0', 1761000000000000103, 1761100000000000001, sysdate(), null, null);
insert into sys_dept values(1761000000000000106, 1761000000000000101, '0,1761000000000000100,1761000000000000101', '财务部门', null, 4, null, '15888888888', 'xxx@qq.com', '0', '0', 1761000000000000103, 1761100000000000001, sysdate(), null, null);
insert into sys_dept values(1761000000000000107, 1761000000000000101, '0,1761000000000000100,1761000000000000101', '运维部门', null, 5, null, '15888888888', 'xxx@qq.com', '0', '0', 1761000000000000103, 1761100000000000001, sysdate(), null, null);
insert into sys_dept values(1761000000000000108, 1761000000000000102, '0,1761000000000000100,1761000000000000102', '市场部门', null, 1, null, '15888888888', 'xxx@qq.com', '0', '0', 1761000000000000103, 1761100000000000001, sysdate(), null, null);
insert into sys_dept values(1761000000000000109, 1761000000000000102, '0,1761000000000000100,1761000000000000102', '财务部门', null, 2, null, '15888888888', 'xxx@qq.com', '0', '0', 1761000000000000103, 1761100000000000001, sysdate(), null, null);


-- ----------------------------
-- 2、用户信息表
-- ----------------------------
create table sys_user (
    user_id           bigint(20)      not null                   comment '用户ID',
    dept_id           bigint(20)      default null               comment '部门ID',
    user_name         varchar(30)     not null                   comment '用户账号',
    nick_name         varchar(30)     not null                   comment '用户昵称',
    user_type         varchar(10)     default 'sys_user'         comment '用户类型（sys_user系统用户）',
    email             varchar(50)     default ''                 comment '用户邮箱',
    phone_number      varchar(11)     default ''                 comment '手机号码',
    gender            char(1)         default '0'                comment '用户性别（0男 1女 2未知）',
    avatar            bigint(20)                                 comment '头像地址',
    password          varchar(100)    default ''                 comment '密码',
    status            char(1)         default '0'                comment '账号状态（0正常 1停用）',
    del_flag          char(1)         default '0'                comment '删除标志（0代表存在 1代表删除）',
    login_ip          varchar(128)    default ''                 comment '最后登录IP',
    login_date        datetime                                   comment '最后登录时间',
    create_dept       bigint(20)      default null               comment '创建部门',
    create_by         bigint(20)      default null               comment '创建者',
    create_time       datetime                                   comment '创建时间',
    update_by         bigint(20)      default null               comment '更新者',
    update_time       datetime                                   comment '更新时间',
    remark            varchar(500)    default null               comment '备注',
    primary key (user_id),
    key idx_sys_user_dept_id   (dept_id),
    key idx_sys_user_create_by (create_by),
    key idx_sys_user_user_name (user_name),
    key idx_sys_user_phone     (phone_number)
) engine=innodb comment = '用户信息表';

-- ----------------------------
-- 初始化-用户信息表数据
-- ----------------------------
insert into sys_user values(1761100000000000001, 1761000000000000103, 'admin', '疯狂的狮子Li', 'sys_user', 'crazyLionLi@163.com', '15888888888', '1', null, '$2a$10$7JB720yubVSZvUI0rEqK/.VqGOZTH.ulu33dHOiBE8ByOhJIrdAu2', '0', '0', '127.0.0.1', sysdate(), 1761000000000000103, 1761100000000000001, sysdate(), null, null, '管理员');
insert into sys_user values(1761100000000000003, 1761000000000000108, 'test', '本部门及以下 密码666666', 'sys_user', '', '', '0', null, '$2a$10$b8yUzN0C71sbz.PhNOCgJe.Tu1yWC3RNrTyjSQ8p1W0.aaUXUJ.Ne', '0', '0', '127.0.0.1', sysdate(), 1761000000000000103, 1761100000000000001, sysdate(), 1761100000000000003, sysdate(), null);
insert into sys_user values(1761100000000000004, 1761000000000000102, 'test1', '仅本人 密码666666', 'sys_user', '', '', '0', null, '$2a$10$b8yUzN0C71sbz.PhNOCgJe.Tu1yWC3RNrTyjSQ8p1W0.aaUXUJ.Ne', '0', '0', '127.0.0.1', sysdate(), 1761000000000000103, 1761100000000000001, sysdate(), 1761100000000000004, sysdate(), null);

-- ----------------------------
-- 3、岗位信息表
-- ----------------------------
create table sys_post
(
    post_id       bigint(20)      not null                   comment '岗位ID',
    dept_id       bigint(20)      not null                   comment '部门id',
    post_code     varchar(64)     not null                   comment '岗位编码',
    post_category varchar(100)    default null               comment '岗位类别编码',
    post_name     varchar(50)     not null                   comment '岗位名称',
    post_sort     int(4)          not null                   comment '显示顺序',
    status        char(1)         not null                   comment '状态（0正常 1停用）',
    del_flag      char(1)         default '0'                comment '删除标志（0代表存在 1代表删除）',
    create_dept   bigint(20)      default null               comment '创建部门',
    create_by     bigint(20)      default null               comment '创建者',
    create_time   datetime                                   comment '创建时间',
    update_by     bigint(20)      default null               comment '更新者',
    update_time   datetime                                   comment '更新时间',
    remark        varchar(500)    default null               comment '备注',
    primary key (post_id),
    key idx_sys_post_dept_id (dept_id)
) engine=innodb comment = '岗位信息表';

-- ----------------------------
-- 初始化-岗位信息表数据
-- ----------------------------
insert into sys_post values(1761200000000000001, 1761000000000000103, 'ceo', null, '董事长', 1, '0', '0', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_post values(1761200000000000002, 1761000000000000100, 'se', null, '项目经理', 2, '0', '0', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_post values(1761200000000000003, 1761000000000000100, 'hr', null, '人力资源', 3, '0', '0', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_post values(1761200000000000004, 1761000000000000100, 'user', null, '普通员工', 4, '0', '0', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');


-- ----------------------------
-- 4、角色信息表
-- ----------------------------
create table sys_role (
    role_id              bigint(20)      not null                   comment '角色ID',
    role_name            varchar(30)     not null                   comment '角色名称',
    role_key             varchar(100)    not null                   comment '角色权限字符串',
    role_sort            int(4)          not null                   comment '显示顺序',
    data_scope           char(1)         default '1'                comment '数据范围（1：全部数据权限 2：自定数据权限 3：本部门数据权限 4：本部门及以下数据权限 5：仅本人数据权限 6：部门及以下或本人数据权限）',
    menu_check_strictly  tinyint(1)      default 1                  comment '菜单树选择项是否关联显示',
    dept_check_strictly  tinyint(1)      default 1                  comment '部门树选择项是否关联显示',
    status               char(1)         not null                   comment '角色状态（0正常 1停用）',
    del_flag             char(1)         default '0'                comment '删除标志（0代表存在 1代表删除）',
    create_dept          bigint(20)      default null               comment '创建部门',
    create_by            bigint(20)      default null               comment '创建者',
    create_time          datetime                                   comment '创建时间',
    update_by            bigint(20)      default null               comment '更新者',
    update_time          datetime                                   comment '更新时间',
    remark               varchar(500)    default null               comment '备注',
    primary key (role_id),
    key idx_sys_role_create_dept (create_dept),
    key idx_sys_role_create_by   (create_by)
) engine=innodb comment = '角色信息表';

-- ----------------------------
-- 初始化-角色信息表数据
-- ----------------------------
insert into sys_role values(1761300000000000001, '超级管理员', 'superadmin', 1, 1, 1, 1, '0', '0', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '超级管理员');
insert into sys_role values(1761300000000000003, '本部门及以下', 'test1', 3, 4, 1, 1, '0', '0', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_role values(1761300000000000004, '仅本人', 'test2', 4, 5, 1, 1, '0', '0', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');

-- ----------------------------
-- 5、菜单权限表
-- ----------------------------
create table sys_menu (
    menu_id           bigint(20)      not null                   comment '菜单ID',
    menu_name         varchar(50)     not null                   comment '菜单名称',
    parent_id         bigint(20)      default 0                  comment '父菜单ID',
    order_num         int(4)          default 0                  comment '显示顺序',
    path              varchar(200)    default ''                 comment '路由地址',
    component         varchar(255)    default null               comment '组件路径',
    query_param       varchar(255)    default null               comment '路由参数',
    is_frame          char(1)         default 'N'                comment '是否为外链（Y是 N否）',
    is_cache          char(1)         default 'Y'                comment '是否缓存（Y缓存 N不缓存）',
    menu_type         char(1)         default ''                 comment '菜单类型（M目录 C菜单 F按钮）',
    visible           char(1)         default 0                  comment '显示状态（0显示 1隐藏）',
    status            char(1)         default 0                  comment '菜单状态（0正常 1停用）',
    perms             varchar(100)    default null               comment '权限标识',
    icon              varchar(100)    default '#'                comment '菜单图标',
    active_menu       varchar(255)    default ''                 comment '激活菜单路径',
    ext               varchar(2000)   default ''                 comment '扩展字段',
    create_dept       bigint(20)      default null               comment '创建部门',
    create_by         bigint(20)      default null               comment '创建者',
    create_time       datetime                                   comment '创建时间',
    update_by         bigint(20)      default null               comment '更新者',
    update_time       datetime                                   comment '更新时间',
    remark            varchar(500)    default ''                 comment '备注',
    primary key (menu_id)
) engine=innodb comment = '菜单权限表';

-- ----------------------------
-- 初始化-菜单信息表数据
-- ----------------------------
-- 一级菜单
insert into sys_menu values(1761400000000000001, '系统管理', 0, 1, 'system', null, '', 'N', 'Y', 'M', '0', '0', '', 'system', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '系统管理目录');
insert into sys_menu values(1761400000000000002, '系统监控', 0, 3, 'monitor', null, '', 'N', 'Y', 'M', '0', '0', '', 'monitor', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '系统监控目录');
insert into sys_menu values(1761400000000000003, '系统工具', 0, 4, 'tool', null, '', 'N', 'Y', 'M', '0', '0', '', 'tool', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '系统工具目录');
insert into sys_menu values(1761400000000000005, '测试菜单', 0, 5, 'demo', null, '', 'N', 'Y', 'M', '0', '0', '', 'star', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '测试菜单');
insert into sys_menu values(1761400000000000008, 'AI会话',  0, 8, 'aichat', 'ai/chat/index', '', 'N', 'Y', 'C', '0', '0', '', 'checkbox', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'AI聊天菜单');
insert into sys_menu values(1761400000000000004, 'PLUS官网', 0, 9, 'https://gitee.com/dromara/RuoYi-Vue-Plus', null, '', 'Y', 'Y', 'M', '0', '0', '', 'guide', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'RuoYi-Vue-Plus官网地址');
-- 二级菜单
insert into sys_menu values(1761400000000000100, '用户管理', 1761400000000000001, 1, 'user', 'system/user/index', '', 'N', 'Y', 'C', '0', '0', 'system:user:list', 'user', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '用户管理菜单');
insert into sys_menu values(1761400000000000101, '角色管理', 1761400000000000001, 2, 'role', 'system/role/index', '', 'N', 'Y', 'C', '0', '0', 'system:role:list', 'peoples', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '角色管理菜单');
insert into sys_menu values(1761400000000000102, '菜单管理', 1761400000000000001, 3, 'menu', 'system/menu/index', '', 'N', 'Y', 'C', '0', '0', 'system:menu:list', 'tree-table', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '菜单管理菜单');
insert into sys_menu values(1761400000000000103, '部门管理', 1761400000000000001, 4, 'dept', 'system/dept/index', '', 'N', 'Y', 'C', '0', '0', 'system:dept:list', 'tree', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '部门管理菜单');
insert into sys_menu values(1761400000000000104, '岗位管理', 1761400000000000001, 5, 'post', 'system/post/index', '', 'N', 'Y', 'C', '0', '0', 'system:post:list', 'post', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '岗位管理菜单');
insert into sys_menu values(1761400000000000105, '字典管理', 1761400000000000001, 6, 'dict', 'system/dict/index', '', 'N', 'Y', 'C', '0', '0', 'system:dict:list', 'dict', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '字典管理菜单');
insert into sys_menu values(1761400000000000106, '参数设置', 1761400000000000001, 7, 'config', 'system/config/index', '', 'N', 'Y', 'C', '0', '0', 'system:config:list', 'edit', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '参数设置菜单');
insert into sys_menu values(1761400000000000107, '通知公告', 1761400000000000001, 8, 'notice', 'system/notice/index', '', 'N', 'Y', 'C', '0', '0', 'system:notice:list', 'message', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '通知公告菜单');
insert into sys_menu values(1761400000000000108, '日志管理', 1761400000000000001, 9, 'log', '', '', 'N', 'Y', 'M', '0', '0', '', 'log', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '日志管理菜单');
insert into sys_menu values(1761400000000000109, '在线用户', 1761400000000000002, 1, 'online', 'monitor/online/index', '', 'N', 'Y', 'C', '0', '0', 'monitor:online:list', 'online', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '在线用户菜单');
insert into sys_menu values(1761400000000000113, '缓存监控', 1761400000000000002, 5, 'cache', 'monitor/cache/index', '', 'N', 'Y', 'C', '0', '0', 'monitor:cache:list', 'redis', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '缓存监控菜单');
insert into sys_menu values(1761400000000000115, '代码生成', 1761400000000000003, 2, 'gen', 'tool/gen/index', '', 'N', 'Y', 'C', '0', '0', 'tool:gen:list', 'code', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '代码生成菜单');
insert into sys_menu values(1761400000000000123, '客户端管理', 1761400000000000001, 11, 'client', 'system/client/index', '', 'N', 'Y', 'C', '0', '0', 'system:client:list', 'international', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '客户端管理菜单');
insert into sys_menu values(1761400000000000116, '修改生成配置', 1761400000000000003, 2, 'gen-edit/index/:tableId', 'tool/gen/editTable', '', 'N', 'N', 'C', '1', '0', 'tool:gen:edit', '#', '/tool/gen', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1761400000000000130, '分配用户', 1761400000000000001, 2, 'role-auth/user/:roleId', 'system/role/authUser', '', 'N', 'N', 'C', '1', '0', 'system:role:edit', '#', '/system/role', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1761400000000000131, '分配角色', 1761400000000000001, 1, 'user-auth/role/:userId', 'system/user/authRole', '', 'N', 'N', 'C', '1', '0', 'system:user:edit', '#', '/system/user', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1761400000000000133, '文件配置管理', 1761400000000000001, 10, 'oss-config/index', 'system/oss/config', '', 'N', 'N', 'C', '1', '0', 'system:ossConfig:list', '#', '/system/oss', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');

-- springboot-admin监控
insert into sys_menu values(1761400000000000117, 'Admin监控', 1761400000000000002, 5, 'Admin', 'monitor/admin/index', '', 'N', 'Y', 'C', '0', '0', 'monitor:admin:list', 'dashboard', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'Admin监控菜单');
-- oss菜单
insert into sys_menu values(1761400000000000118, '文件管理', 1761400000000000001, 10, 'oss', 'system/oss/index', '', 'N', 'Y', 'C', '0', '0', 'system:oss:list', 'upload', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '文件管理菜单');
-- snail-job server控制台
insert into sys_menu values(1761400000000000120, '任务调度中心', 1761400000000000002, 6, 'snailjob', 'monitor/snailjob/index', '', 'N', 'Y', 'C', '0', '0', 'monitor:snailjob:list', 'job', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'SnailJob控制台菜单');
-- snail-ai server控制台
insert into sys_menu values(1761400000000000121, 'AI控制台', 1761400000000000002, 7, 'snailai', 'monitor/snailai/index', '', 'N', 'Y', 'C', '0', '0', 'monitor:snailai:list', 'checkbox', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'AI控制台菜单');

-- 三级菜单
insert into sys_menu values(1761400000000000500, '操作日志', 1761400000000000108, 1, 'operlog', 'monitor/operlog/index', '', 'N', 'Y', 'C', '0', '0', 'monitor:operlog:list', 'form', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '操作日志菜单');
insert into sys_menu values(1761400000000000501, '登录日志', 1761400000000000108, 2, 'logininfo', 'monitor/logininfo/index', '', 'N', 'Y', 'C', '0', '0', 'monitor:logininfo:list', 'logininfo', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '登录日志菜单');
-- 用户管理按钮
insert into sys_menu values(1761400000000001001, '用户查询', 1761400000000000100, 1, '', '', '', 'N', 'Y', 'F', '0', '0', 'system:user:query', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1761400000000001002, '用户新增', 1761400000000000100, 2, '', '', '', 'N', 'Y', 'F', '0', '0', 'system:user:add', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1761400000000001003, '用户修改', 1761400000000000100, 3, '', '', '', 'N', 'Y', 'F', '0', '0', 'system:user:edit', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1761400000000001004, '用户删除', 1761400000000000100, 4, '', '', '', 'N', 'Y', 'F', '0', '0', 'system:user:remove', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1761400000000001005, '用户导出', 1761400000000000100, 5, '', '', '', 'N', 'Y', 'F', '0', '0', 'system:user:export', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1761400000000001006, '用户导入', 1761400000000000100, 6, '', '', '', 'N', 'Y', 'F', '0', '0', 'system:user:import', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1761400000000001007, '重置密码', 1761400000000000100, 7, '', '', '', 'N', 'Y', 'F', '0', '0', 'system:user:resetPwd', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
-- 角色管理按钮
insert into sys_menu values(1761400000000001008, '角色查询', 1761400000000000101, 1, '', '', '', 'N', 'Y', 'F', '0', '0', 'system:role:query', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1761400000000001009, '角色新增', 1761400000000000101, 2, '', '', '', 'N', 'Y', 'F', '0', '0', 'system:role:add', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1761400000000001010, '角色修改', 1761400000000000101, 3, '', '', '', 'N', 'Y', 'F', '0', '0', 'system:role:edit', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1761400000000001011, '角色删除', 1761400000000000101, 4, '', '', '', 'N', 'Y', 'F', '0', '0', 'system:role:remove', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1761400000000001012, '角色导出', 1761400000000000101, 5, '', '', '', 'N', 'Y', 'F', '0', '0', 'system:role:export', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
-- 菜单管理按钮
insert into sys_menu values(1761400000000001013, '菜单查询', 1761400000000000102, 1, '', '', '', 'N', 'Y', 'F', '0', '0', 'system:menu:query', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1761400000000001014, '菜单新增', 1761400000000000102, 2, '', '', '', 'N', 'Y', 'F', '0', '0', 'system:menu:add', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1761400000000001015, '菜单修改', 1761400000000000102, 3, '', '', '', 'N', 'Y', 'F', '0', '0', 'system:menu:edit', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1761400000000001016, '菜单删除', 1761400000000000102, 4, '', '', '', 'N', 'Y', 'F', '0', '0', 'system:menu:remove', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
-- 部门管理按钮
insert into sys_menu values(1761400000000001017, '部门查询', 1761400000000000103, 1, '', '', '', 'N', 'Y', 'F', '0', '0', 'system:dept:query', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1761400000000001018, '部门新增', 1761400000000000103, 2, '', '', '', 'N', 'Y', 'F', '0', '0', 'system:dept:add', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1761400000000001019, '部门修改', 1761400000000000103, 3, '', '', '', 'N', 'Y', 'F', '0', '0', 'system:dept:edit', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1761400000000001020, '部门删除', 1761400000000000103, 4, '', '', '', 'N', 'Y', 'F', '0', '0', 'system:dept:remove', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
-- 岗位管理按钮
insert into sys_menu values(1761400000000001021, '岗位查询', 1761400000000000104, 1, '', '', '', 'N', 'Y', 'F', '0', '0', 'system:post:query', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1761400000000001022, '岗位新增', 1761400000000000104, 2, '', '', '', 'N', 'Y', 'F', '0', '0', 'system:post:add', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1761400000000001023, '岗位修改', 1761400000000000104, 3, '', '', '', 'N', 'Y', 'F', '0', '0', 'system:post:edit', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1761400000000001024, '岗位删除', 1761400000000000104, 4, '', '', '', 'N', 'Y', 'F', '0', '0', 'system:post:remove', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1761400000000001025, '岗位导出', 1761400000000000104, 5, '', '', '', 'N', 'Y', 'F', '0', '0', 'system:post:export', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
-- 字典管理按钮
insert into sys_menu values(1761400000000001026, '字典查询', 1761400000000000105, 1, '#', '', '', 'N', 'Y', 'F', '0', '0', 'system:dict:query', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1761400000000001027, '字典新增', 1761400000000000105, 2, '#', '', '', 'N', 'Y', 'F', '0', '0', 'system:dict:add', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1761400000000001028, '字典修改', 1761400000000000105, 3, '#', '', '', 'N', 'Y', 'F', '0', '0', 'system:dict:edit', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1761400000000001029, '字典删除', 1761400000000000105, 4, '#', '', '', 'N', 'Y', 'F', '0', '0', 'system:dict:remove', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1761400000000001030, '字典导出', 1761400000000000105, 5, '#', '', '', 'N', 'Y', 'F', '0', '0', 'system:dict:export', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
-- 参数设置按钮
insert into sys_menu values(1761400000000001031, '参数查询', 1761400000000000106, 1, '#', '', '', 'N', 'Y', 'F', '0', '0', 'system:config:query', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1761400000000001032, '参数新增', 1761400000000000106, 2, '#', '', '', 'N', 'Y', 'F', '0', '0', 'system:config:add', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1761400000000001033, '参数修改', 1761400000000000106, 3, '#', '', '', 'N', 'Y', 'F', '0', '0', 'system:config:edit', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1761400000000001034, '参数删除', 1761400000000000106, 4, '#', '', '', 'N', 'Y', 'F', '0', '0', 'system:config:remove', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1761400000000001035, '参数导出', 1761400000000000106, 5, '#', '', '', 'N', 'Y', 'F', '0', '0', 'system:config:export', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
-- 通知公告按钮
insert into sys_menu values(1761400000000001036, '公告查询', 1761400000000000107, 1, '#', '', '', 'N', 'Y', 'F', '0', '0', 'system:notice:query', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1761400000000001037, '公告新增', 1761400000000000107, 2, '#', '', '', 'N', 'Y', 'F', '0', '0', 'system:notice:add', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1761400000000001038, '公告修改', 1761400000000000107, 3, '#', '', '', 'N', 'Y', 'F', '0', '0', 'system:notice:edit', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1761400000000001039, '公告删除', 1761400000000000107, 4, '#', '', '', 'N', 'Y', 'F', '0', '0', 'system:notice:remove', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
-- 操作日志按钮
insert into sys_menu values(1761400000000001040, '操作查询', 1761400000000000500, 1, '#', '', '', 'N', 'Y', 'F', '0', '0', 'monitor:operlog:query', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1761400000000001041, '操作删除', 1761400000000000500, 2, '#', '', '', 'N', 'Y', 'F', '0', '0', 'monitor:operlog:remove', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1761400000000001042, '日志导出', 1761400000000000500, 4, '#', '', '', 'N', 'Y', 'F', '0', '0', 'monitor:operlog:export', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
-- 登录日志按钮
insert into sys_menu values(1761400000000001043, '登录查询', 1761400000000000501, 1, '#', '', '', 'N', 'Y', 'F', '0', '0', 'monitor:logininfo:query', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1761400000000001044, '登录删除', 1761400000000000501, 2, '#', '', '', 'N', 'Y', 'F', '0', '0', 'monitor:logininfo:remove', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1761400000000001045, '日志导出', 1761400000000000501, 3, '#', '', '', 'N', 'Y', 'F', '0', '0', 'monitor:logininfo:export', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1761400000000001050, '账户解锁', 1761400000000000501, 4, '#', '', '', 'N', 'Y', 'F', '0', '0', 'monitor:logininfo:unlock', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
-- 在线用户按钮
insert into sys_menu values(1761400000000001046, '在线查询', 1761400000000000109, 1, '#', '', '', 'N', 'Y', 'F', '0', '0', 'monitor:online:query', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1761400000000001047, '批量强退', 1761400000000000109, 2, '#', '', '', 'N', 'Y', 'F', '0', '0', 'monitor:online:batchLogout', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1761400000000001048, '单条强退', 1761400000000000109, 3, '#', '', '', 'N', 'Y', 'F', '0', '0', 'monitor:online:forceLogout', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
-- 代码生成按钮
insert into sys_menu values(1761400000000001055, '生成查询', 1761400000000000115, 1, '#', '', '', 'N', 'Y', 'F', '0', '0', 'tool:gen:query', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1761400000000001056, '生成修改', 1761400000000000115, 2, '#', '', '', 'N', 'Y', 'F', '0', '0', 'tool:gen:edit', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1761400000000001057, '生成删除', 1761400000000000115, 3, '#', '', '', 'N', 'Y', 'F', '0', '0', 'tool:gen:remove', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1761400000000001058, '导入代码', 1761400000000000115, 2, '#', '', '', 'N', 'Y', 'F', '0', '0', 'tool:gen:import', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1761400000000001059, '预览代码', 1761400000000000115, 4, '#', '', '', 'N', 'Y', 'F', '0', '0', 'tool:gen:preview', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1761400000000001060, '生成代码', 1761400000000000115, 5, '#', '', '', 'N', 'Y', 'F', '0', '0', 'tool:gen:code', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
-- oss相关按钮
insert into sys_menu values(1761400000000001600, '文件查询', 1761400000000000118, 1, '#', '', '', 'N', 'Y', 'F', '0', '0', 'system:oss:query', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1761400000000001601, '文件上传', 1761400000000000118, 2, '#', '', '', 'N', 'Y', 'F', '0', '0', 'system:oss:upload', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1761400000000001602, '文件下载', 1761400000000000118, 3, '#', '', '', 'N', 'Y', 'F', '0', '0', 'system:oss:download', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1761400000000001603, '文件删除', 1761400000000000118, 4, '#', '', '', 'N', 'Y', 'F', '0', '0', 'system:oss:remove', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1761400000000001620, '配置列表', 1761400000000000118, 5, '#', '', '', 'N', 'Y', 'F', '0', '0', 'system:ossConfig:list', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1761400000000001621, '配置添加', 1761400000000000118, 6, '#', '', '', 'N', 'Y', 'F', '0', '0', 'system:ossConfig:add', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1761400000000001622, '配置编辑', 1761400000000000118, 6, '#', '', '', 'N', 'Y', 'F', '0', '0', 'system:ossConfig:edit', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1761400000000001623, '配置删除', 1761400000000000118, 6, '#', '', '', 'N', 'Y', 'F', '0', '0', 'system:ossConfig:remove', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');

-- 客户端管理按钮
insert into sys_menu values(1761400000000001061, '客户端管理查询', 1761400000000000123, 1, '#', '', '', 'N', 'Y', 'F', '0', '0', 'system:client:query', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1761400000000001062, '客户端管理新增', 1761400000000000123, 2, '#', '', '', 'N', 'Y', 'F', '0', '0', 'system:client:add', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1761400000000001063, '客户端管理修改', 1761400000000000123, 3, '#', '', '', 'N', 'Y', 'F', '0', '0', 'system:client:edit', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1761400000000001064, '客户端管理删除', 1761400000000000123, 4, '#', '', '', 'N', 'Y', 'F', '0', '0', 'system:client:remove', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1761400000000001065, '客户端管理导出', 1761400000000000123, 5, '#', '', '', 'N', 'Y', 'F', '0', '0', 'system:client:export', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
-- 测试菜单
insert into sys_menu values(1761400000000001500, '测试单表', 1761400000000000005, 1, 'demo', 'demo/demo/index', '', 'N', 'Y', 'C', '0', '0', 'demo:demo:list', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '测试单表菜单');
insert into sys_menu values(1761400000000001501, '测试单表查询', 1761400000000001500, 1, '#', '', '', 'N', 'Y', 'F', '0', '0', 'demo:demo:query', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1761400000000001502, '测试单表新增', 1761400000000001500, 2, '#', '', '', 'N', 'Y', 'F', '0', '0', 'demo:demo:add', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1761400000000001503, '测试单表修改', 1761400000000001500, 3, '#', '', '', 'N', 'Y', 'F', '0', '0', 'demo:demo:edit', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1761400000000001504, '测试单表删除', 1761400000000001500, 4, '#', '', '', 'N', 'Y', 'F', '0', '0', 'demo:demo:remove', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1761400000000001505, '测试单表导出', 1761400000000001500, 5, '#', '', '', 'N', 'Y', 'F', '0', '0', 'demo:demo:export', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1761400000000001506, '测试树表', 1761400000000000005, 1, 'tree', 'demo/tree/index', '', 'N', 'Y', 'C', '0', '0', 'demo:tree:list', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '测试树表菜单');
insert into sys_menu values(1761400000000001507, '测试树表查询', 1761400000000001506, 1, '#', '', '', 'N', 'Y', 'F', '0', '0', 'demo:tree:query', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1761400000000001508, '测试树表新增', 1761400000000001506, 2, '#', '', '', 'N', 'Y', 'F', '0', '0', 'demo:tree:add', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1761400000000001509, '测试树表修改', 1761400000000001506, 3, '#', '', '', 'N', 'Y', 'F', '0', '0', 'demo:tree:edit', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1761400000000001510, '测试树表删除', 1761400000000001506, 4, '#', '', '', 'N', 'Y', 'F', '0', '0', 'demo:tree:remove', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1761400000000001511, '测试树表导出', 1761400000000001506, 5, '#', '', '', 'N', 'Y', 'F', '0', '0', 'demo:tree:export', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');

-- ----------------------------
-- 6、用户和角色关联表  用户N-1角色
-- ----------------------------
create table sys_user_role (
    user_id   bigint(20) not null comment '用户ID',
    role_id   bigint(20) not null comment '角色ID',
    primary key(user_id, role_id),
    key idx_sys_user_role_rid (role_id)
) engine=innodb comment = '用户和角色关联表';

-- ----------------------------
-- 初始化-用户和角色关联表数据
-- ----------------------------
insert into sys_user_role values (1761100000000000001, 1761300000000000001);
insert into sys_user_role values (1761100000000000003, 1761300000000000003);
insert into sys_user_role values (1761100000000000004, 1761300000000000004);

-- ----------------------------
-- 7、角色和菜单关联表  角色1-N菜单
-- ----------------------------
create table sys_role_menu (
    role_id   bigint(20) not null comment '角色ID',
    menu_id   bigint(20) not null comment '菜单ID',
    primary key(role_id, menu_id)
) engine=innodb comment = '角色和菜单关联表';

-- ----------------------------
-- 初始化-角色和菜单关联表数据
-- ----------------------------
insert into sys_role_menu values (1761300000000000003, 1761400000000000001);
insert into sys_role_menu values (1761300000000000003, 1761400000000000005);
insert into sys_role_menu values (1761300000000000003, 1761400000000000100);
insert into sys_role_menu values (1761300000000000003, 1761400000000000101);
insert into sys_role_menu values (1761300000000000003, 1761400000000000102);
insert into sys_role_menu values (1761300000000000003, 1761400000000000103);
insert into sys_role_menu values (1761300000000000003, 1761400000000000104);
insert into sys_role_menu values (1761300000000000003, 1761400000000000105);
insert into sys_role_menu values (1761300000000000003, 1761400000000000106);
insert into sys_role_menu values (1761300000000000003, 1761400000000000107);
insert into sys_role_menu values (1761300000000000003, 1761400000000000108);
insert into sys_role_menu values (1761300000000000003, 1761400000000000118);
insert into sys_role_menu values (1761300000000000003, 1761400000000000123);
insert into sys_role_menu values (1761300000000000003, 1761400000000000130);
insert into sys_role_menu values (1761300000000000003, 1761400000000000131);
insert into sys_role_menu values (1761300000000000003, 1761400000000000133);
insert into sys_role_menu values (1761300000000000003, 1761400000000000500);
insert into sys_role_menu values (1761300000000000003, 1761400000000000501);
insert into sys_role_menu values (1761300000000000003, 1761400000000001001);
insert into sys_role_menu values (1761300000000000003, 1761400000000001002);
insert into sys_role_menu values (1761300000000000003, 1761400000000001003);
insert into sys_role_menu values (1761300000000000003, 1761400000000001004);
insert into sys_role_menu values (1761300000000000003, 1761400000000001005);
insert into sys_role_menu values (1761300000000000003, 1761400000000001006);
insert into sys_role_menu values (1761300000000000003, 1761400000000001007);
insert into sys_role_menu values (1761300000000000003, 1761400000000001008);
insert into sys_role_menu values (1761300000000000003, 1761400000000001009);
insert into sys_role_menu values (1761300000000000003, 1761400000000001010);
insert into sys_role_menu values (1761300000000000003, 1761400000000001011);
insert into sys_role_menu values (1761300000000000003, 1761400000000001012);
insert into sys_role_menu values (1761300000000000003, 1761400000000001013);
insert into sys_role_menu values (1761300000000000003, 1761400000000001014);
insert into sys_role_menu values (1761300000000000003, 1761400000000001015);
insert into sys_role_menu values (1761300000000000003, 1761400000000001016);
insert into sys_role_menu values (1761300000000000003, 1761400000000001017);
insert into sys_role_menu values (1761300000000000003, 1761400000000001018);
insert into sys_role_menu values (1761300000000000003, 1761400000000001019);
insert into sys_role_menu values (1761300000000000003, 1761400000000001020);
insert into sys_role_menu values (1761300000000000003, 1761400000000001021);
insert into sys_role_menu values (1761300000000000003, 1761400000000001022);
insert into sys_role_menu values (1761300000000000003, 1761400000000001023);
insert into sys_role_menu values (1761300000000000003, 1761400000000001024);
insert into sys_role_menu values (1761300000000000003, 1761400000000001025);
insert into sys_role_menu values (1761300000000000003, 1761400000000001026);
insert into sys_role_menu values (1761300000000000003, 1761400000000001027);
insert into sys_role_menu values (1761300000000000003, 1761400000000001028);
insert into sys_role_menu values (1761300000000000003, 1761400000000001029);
insert into sys_role_menu values (1761300000000000003, 1761400000000001030);
insert into sys_role_menu values (1761300000000000003, 1761400000000001031);
insert into sys_role_menu values (1761300000000000003, 1761400000000001032);
insert into sys_role_menu values (1761300000000000003, 1761400000000001033);
insert into sys_role_menu values (1761300000000000003, 1761400000000001034);
insert into sys_role_menu values (1761300000000000003, 1761400000000001035);
insert into sys_role_menu values (1761300000000000003, 1761400000000001036);
insert into sys_role_menu values (1761300000000000003, 1761400000000001037);
insert into sys_role_menu values (1761300000000000003, 1761400000000001038);
insert into sys_role_menu values (1761300000000000003, 1761400000000001039);
insert into sys_role_menu values (1761300000000000003, 1761400000000001040);
insert into sys_role_menu values (1761300000000000003, 1761400000000001041);
insert into sys_role_menu values (1761300000000000003, 1761400000000001042);
insert into sys_role_menu values (1761300000000000003, 1761400000000001043);
insert into sys_role_menu values (1761300000000000003, 1761400000000001044);
insert into sys_role_menu values (1761300000000000003, 1761400000000001045);
insert into sys_role_menu values (1761300000000000003, 1761400000000001050);
insert into sys_role_menu values (1761300000000000003, 1761400000000001061);
insert into sys_role_menu values (1761300000000000003, 1761400000000001062);
insert into sys_role_menu values (1761300000000000003, 1761400000000001063);
insert into sys_role_menu values (1761300000000000003, 1761400000000001064);
insert into sys_role_menu values (1761300000000000003, 1761400000000001065);
insert into sys_role_menu values (1761300000000000003, 1761400000000001500);
insert into sys_role_menu values (1761300000000000003, 1761400000000001501);
insert into sys_role_menu values (1761300000000000003, 1761400000000001502);
insert into sys_role_menu values (1761300000000000003, 1761400000000001503);
insert into sys_role_menu values (1761300000000000003, 1761400000000001504);
insert into sys_role_menu values (1761300000000000003, 1761400000000001505);
insert into sys_role_menu values (1761300000000000003, 1761400000000001506);
insert into sys_role_menu values (1761300000000000003, 1761400000000001507);
insert into sys_role_menu values (1761300000000000003, 1761400000000001508);
insert into sys_role_menu values (1761300000000000003, 1761400000000001509);
insert into sys_role_menu values (1761300000000000003, 1761400000000001510);
insert into sys_role_menu values (1761300000000000003, 1761400000000001511);
insert into sys_role_menu values (1761300000000000003, 1761400000000001600);
insert into sys_role_menu values (1761300000000000003, 1761400000000001601);
insert into sys_role_menu values (1761300000000000003, 1761400000000001602);
insert into sys_role_menu values (1761300000000000003, 1761400000000001603);
insert into sys_role_menu values (1761300000000000003, 1761400000000001620);
insert into sys_role_menu values (1761300000000000003, 1761400000000001621);
insert into sys_role_menu values (1761300000000000003, 1761400000000001622);
insert into sys_role_menu values (1761300000000000003, 1761400000000001623);
insert into sys_role_menu values (1761300000000000003, 1761400000000011616);
insert into sys_role_menu values (1761300000000000003, 1761400000000011618);
insert into sys_role_menu values (1761300000000000003, 1761400000000011619);
insert into sys_role_menu values (1761300000000000003, 1761400000000011622);
insert into sys_role_menu values (1761300000000000003, 1761400000000011623);
insert into sys_role_menu values (1761300000000000003, 1761400000000011629);
insert into sys_role_menu values (1761300000000000003, 1761400000000011632);
insert into sys_role_menu values (1761300000000000003, 1761400000000011633);
insert into sys_role_menu values (1761300000000000003, 1761400000000011638);
insert into sys_role_menu values (1761300000000000003, 1761400000000011639);
insert into sys_role_menu values (1761300000000000003, 1761400000000011640);
insert into sys_role_menu values (1761300000000000003, 1761400000000011641);
insert into sys_role_menu values (1761300000000000003, 1761400000000011642);
insert into sys_role_menu values (1761300000000000003, 1761400000000011643);
insert into sys_role_menu values (1761300000000000003, 1761400000000011701);
insert into sys_role_menu values (1761300000000000004, 1761400000000000005);
insert into sys_role_menu values (1761300000000000004, 1761400000000001500);
insert into sys_role_menu values (1761300000000000004, 1761400000000001501);
insert into sys_role_menu values (1761300000000000004, 1761400000000001502);
insert into sys_role_menu values (1761300000000000004, 1761400000000001503);
insert into sys_role_menu values (1761300000000000004, 1761400000000001504);
insert into sys_role_menu values (1761300000000000004, 1761400000000001505);
insert into sys_role_menu values (1761300000000000004, 1761400000000001506);
insert into sys_role_menu values (1761300000000000004, 1761400000000001507);
insert into sys_role_menu values (1761300000000000004, 1761400000000001508);
insert into sys_role_menu values (1761300000000000004, 1761400000000001509);
insert into sys_role_menu values (1761300000000000004, 1761400000000001510);
insert into sys_role_menu values (1761300000000000004, 1761400000000001511);

-- ----------------------------
-- 8、角色和部门关联表  角色1-N部门
-- ----------------------------
create table sys_role_dept (
    role_id   bigint(20) not null comment '角色ID',
    dept_id   bigint(20) not null comment '部门ID',
    primary key(role_id, dept_id)
) engine=innodb comment = '角色和部门关联表';

-- ----------------------------
-- 9、用户与岗位关联表  用户1-N岗位
-- ----------------------------
create table sys_user_post
(
    user_id   bigint(20) not null comment '用户ID',
    post_id   bigint(20) not null comment '岗位ID',
    primary key (user_id, post_id)
) engine=innodb comment = '用户与岗位关联表';

-- ----------------------------
-- 初始化-用户与岗位关联表数据
-- ----------------------------
insert into sys_user_post values (1761100000000000001, 1761200000000000001);

-- ----------------------------
-- 10、操作日志记录
-- ----------------------------
create table sys_oper_log (
    oper_id           bigint(20)      not null                   comment '日志主键',
    title             varchar(50)     default ''                 comment '模块标题',
    business_type     int(2)          default 0                  comment '业务类型（0其它 1新增 2修改 3删除）',
    method            varchar(100)    default ''                 comment '方法名称',
    request_method    varchar(10)     default ''                 comment '请求方式',
    operator_type     int(1)          default 0                  comment '操作类别（0其它 1后台用户 2手机端用户）',
    oper_name         varchar(50)     default ''                 comment '操作人员',
    user_id           bigint(20)      default null               comment '操作用户ID',
    dept_id           bigint(20)      default null               comment '操作部门ID',
    dept_name         varchar(50)     default ''                 comment '部门名称',
    client_key        varchar(32)     default ''                 comment '客户端',
    device_type       varchar(32)     default ''                 comment '设备类型',
    browser           varchar(50)     default ''                 comment '浏览器类型',
    os                varchar(50)     default ''                 comment '操作系统',
    oper_url          varchar(255)    default ''                 comment '请求URL',
    oper_ip           varchar(128)    default ''                 comment '主机地址',
    oper_location     varchar(255)    default ''                 comment '操作地点',
    oper_param        varchar(4000)   default ''                 comment '请求参数',
    json_result       varchar(4000)   default ''                 comment '返回参数',
    status            int(1)          default 0                  comment '操作状态（0正常 1异常）',
    error_msg         varchar(4000)   default ''                 comment '错误消息',
    oper_time         datetime                                   comment '操作时间',
    cost_time         bigint(20)      default 0                  comment '消耗时间',
    primary key (oper_id),
    key idx_sys_oper_log_bt (business_type),
    key idx_sys_oper_log_uid (user_id),
    key idx_sys_oper_log_s  (status),
    key idx_sys_oper_log_ot (oper_time)
) engine=innodb comment = '操作日志记录';


-- ----------------------------
-- 11、字典类型表
-- ----------------------------
create table sys_dict_type
(
    dict_id          bigint(20)      not null                   comment '字典主键',
    dict_name        varchar(100)    default ''                 comment '字典名称',
    dict_type        varchar(100)    default ''                 comment '字典类型',
    create_dept      bigint(20)      default null               comment '创建部门',
    create_by        bigint(20)      default null               comment '创建者',
    create_time      datetime                                   comment '创建时间',
    update_by        bigint(20)      default null               comment '更新者',
    update_time      datetime                                   comment '更新时间',
    remark           varchar(500)    default null               comment '备注',
    primary key (dict_id),
    unique (dict_type)
) engine=innodb comment = '字典类型表';

insert into sys_dict_type values(1761500000000000001, '用户性别', 'sys_user_gender', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '用户性别列表');
insert into sys_dict_type values(1761500000000000002, '菜单状态', 'sys_show_hide', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '菜单状态列表');
insert into sys_dict_type values(1761500000000000003, '系统开关', 'sys_normal_disable', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '系统开关列表');
insert into sys_dict_type values(1761500000000000006, '系统是否', 'sys_yes_no', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '系统是否列表');
insert into sys_dict_type values(1761500000000000007, '通知类型', 'sys_notice_type', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '通知类型列表');
insert into sys_dict_type values(1761500000000000008, '通知状态', 'sys_notice_status', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '通知状态列表');
insert into sys_dict_type values(1761500000000000009, '操作类型', 'sys_oper_type', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '操作类型列表');
insert into sys_dict_type values(1761500000000000010, '系统状态', 'sys_common_status', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '登录状态列表');
insert into sys_dict_type values(1761500000000000011, '授权类型', 'sys_grant_type', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '认证授权类型');
insert into sys_dict_type values(1761500000000000012, '设备类型', 'sys_device_type', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '客户端设备类型');


-- ----------------------------
-- 12、字典数据表
-- ----------------------------
create table sys_dict_data
(
    dict_code        bigint(20)      not null                   comment '字典编码',
    dict_sort        int(4)          default 0                  comment '字典排序',
    dict_label       varchar(100)    default ''                 comment '字典标签',
    dict_value       varchar(100)    default ''                 comment '字典键值',
    dict_type        varchar(100)    default ''                 comment '字典类型',
    css_class        varchar(100)    default null               comment '样式属性（其他样式扩展）',
    list_class       varchar(100)    default null               comment '表格回显样式',
    is_default       char(1)         default 'N'                comment '是否默认（Y是 N否）',
    create_dept      bigint(20)      default null               comment '创建部门',
    create_by        bigint(20)      default null               comment '创建者',
    create_time      datetime                                   comment '创建时间',
    update_by        bigint(20)      default null               comment '更新者',
    update_time      datetime                                   comment '更新时间',
    remark           varchar(500)    default null               comment '备注',
    primary key (dict_code),
    key idx_sys_dict_data_type (dict_type)
) engine=innodb comment = '字典数据表';

insert into sys_dict_data values(1761600000000000001, 1, '男', '0', 'sys_user_gender', '', '', 'Y', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '性别男');
insert into sys_dict_data values(1761600000000000002, 2, '女', '1', 'sys_user_gender', '', '', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '性别女');
insert into sys_dict_data values(1761600000000000003, 3, '未知', '2', 'sys_user_gender', '', '', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '性别未知');
insert into sys_dict_data values(1761600000000000004, 1, '显示', '0', 'sys_show_hide', '', 'primary', 'Y', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '显示菜单');
insert into sys_dict_data values(1761600000000000005, 2, '隐藏', '1', 'sys_show_hide', '', 'danger', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '隐藏菜单');
insert into sys_dict_data values(1761600000000000006, 1, '正常', '0', 'sys_normal_disable', '', 'primary', 'Y', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '正常状态');
insert into sys_dict_data values(1761600000000000007, 2, '停用', '1', 'sys_normal_disable', '', 'danger', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '停用状态');
insert into sys_dict_data values(1761600000000000012, 1, '是', 'Y', 'sys_yes_no', '', 'primary', 'Y', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '系统默认是');
insert into sys_dict_data values(1761600000000000013, 2, '否', 'N', 'sys_yes_no', '', 'danger', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '系统默认否');
insert into sys_dict_data values(1761600000000000014, 1, '通知', '1', 'sys_notice_type', '', 'warning', 'Y', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '通知');
insert into sys_dict_data values(1761600000000000015, 2, '公告', '2', 'sys_notice_type', '', 'success', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '公告');
insert into sys_dict_data values(1761600000000000016, 1, '正常', '0', 'sys_notice_status', '', 'primary', 'Y', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '正常状态');
insert into sys_dict_data values(1761600000000000017, 2, '关闭', '1', 'sys_notice_status', '', 'danger', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '关闭状态');
insert into sys_dict_data values(1761600000000000029, 99, '其他', '0', 'sys_oper_type', '', 'info', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '其他操作');
insert into sys_dict_data values(1761600000000000018, 1, '新增', '1', 'sys_oper_type', '', 'info', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '新增操作');
insert into sys_dict_data values(1761600000000000019, 2, '修改', '2', 'sys_oper_type', '', 'info', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '修改操作');
insert into sys_dict_data values(1761600000000000020, 3, '删除', '3', 'sys_oper_type', '', 'danger', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '删除操作');
insert into sys_dict_data values(1761600000000000021, 4, '授权', '4', 'sys_oper_type', '', 'primary', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '授权操作');
insert into sys_dict_data values(1761600000000000022, 5, '导出', '5', 'sys_oper_type', '', 'warning', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '导出操作');
insert into sys_dict_data values(1761600000000000023, 6, '导入', '6', 'sys_oper_type', '', 'warning', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '导入操作');
insert into sys_dict_data values(1761600000000000024, 7, '强退', '7', 'sys_oper_type', '', 'danger', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '强退操作');
insert into sys_dict_data values(1761600000000000025, 8, '生成代码', '8', 'sys_oper_type', '', 'warning', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '生成操作');
insert into sys_dict_data values(1761600000000000026, 9, '清空数据', '9', 'sys_oper_type', '', 'danger', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '清空操作');
insert into sys_dict_data values(1761600000000000027, 1, '成功', '0', 'sys_common_status', '', 'primary', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '正常状态');
insert into sys_dict_data values(1761600000000000028, 2, '失败', '1', 'sys_common_status', '', 'danger', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '停用状态');
insert into sys_dict_data values(1761600000000000030, 0, '密码认证', 'password', 'sys_grant_type', 'el-check-tag', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '密码认证');
insert into sys_dict_data values(1761600000000000031, 0, '短信认证', 'sms', 'sys_grant_type', 'el-check-tag', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '短信认证');
insert into sys_dict_data values(1761600000000000032, 0, '邮件认证', 'email', 'sys_grant_type', 'el-check-tag', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '邮件认证');
insert into sys_dict_data values(1761600000000000033, 0, '小程序认证', 'xcx', 'sys_grant_type', 'el-check-tag', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '小程序认证');
insert into sys_dict_data values(1761600000000000034, 0, '三方登录认证', 'social', 'sys_grant_type', 'el-check-tag', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '三方登录认证');
insert into sys_dict_data values(1761600000000000035, 0, 'PC', 'pc', 'sys_device_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'PC');
insert into sys_dict_data values(1761600000000000036, 0, '安卓', 'android', 'sys_device_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '安卓');
insert into sys_dict_data values(1761600000000000037, 0, 'iOS', 'ios', 'sys_device_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'iOS');
insert into sys_dict_data values(1761600000000000038, 0, '小程序', 'xcx', 'sys_device_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '小程序');


-- ----------------------------
-- 13、参数配置表
-- ----------------------------
create table sys_config (
    config_id         bigint(20)      not null                   comment '参数主键',
    config_name       varchar(100)    default ''                 comment '参数名称',
    config_key        varchar(100)    default ''                 comment '参数键名',
    config_value      varchar(500)    default ''                 comment '参数键值',
    config_type       char(1)         default 'N'                comment '系统内置（Y是 N否）',
    create_dept       bigint(20)      default null               comment '创建部门',
    create_by         bigint(20)      default null               comment '创建者',
    create_time       datetime                                   comment '创建时间',
    update_by         bigint(20)      default null               comment '更新者',
    update_time       datetime                                   comment '更新时间',
    remark            varchar(500)    default null               comment '备注',
    primary key (config_id)
) engine=innodb comment = '参数配置表';

insert into sys_config values(1761700000000000001, '用户管理-账号初始密码', 'sys.user.initPassword', '123456', 'Y', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '初始化密码 123456');
insert into sys_config values(1761700000000000002, '账号自助-是否开启用户注册功能', 'sys.account.registerUser', 'false', 'Y', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '是否开启注册用户功能（true开启，false关闭）');
insert into sys_config values(1761700000000000003, 'OSS预览列表资源开关', 'sys.oss.previewListResource', 'true', 'Y', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'true:开启, false:关闭');


-- ----------------------------
-- 14、系统访问记录
-- ----------------------------
create table sys_login_info (
    info_id        bigint(20)     not null                  comment '访问ID',
    user_name      varchar(50)    default ''                comment '用户账号',
    client_key     varchar(32)    default ''                comment '客户端',
    device_type    varchar(32)    default ''                comment '设备类型',
    ipaddr         varchar(128)   default ''                comment '登录IP地址',
    login_location varchar(255)   default ''                comment '登录地点',
    browser        varchar(50)    default ''                comment '浏览器类型',
    os             varchar(50)    default ''                comment '操作系统',
    status         char(1)        default '0'               comment '登录状态（0正常 1异常）',
    msg            varchar(255)   default ''                comment '提示消息',
    login_time     datetime                                 comment '访问时间',
    primary key (info_id),
    key idx_sys_login_info_s  (status),
    key idx_sys_login_info_lt (login_time)
) engine=innodb comment = '系统访问记录';


-- ----------------------------
-- 17、通知公告表
-- ----------------------------
create table sys_notice (
    notice_id         bigint(20)      not null                   comment '公告ID',
    notice_title      varchar(50)     not null                   comment '公告标题',
    notice_type       char(1)         not null                   comment '公告类型（1通知 2公告）',
    notice_content    longblob        default null               comment '公告内容',
    status            char(1)         default '0'                comment '公告状态（0正常 1关闭）',
    create_dept       bigint(20)      default null               comment '创建部门',
    create_by         bigint(20)      default null               comment '创建者',
    create_time       datetime                                   comment '创建时间',
    update_by         bigint(20)      default null               comment '更新者',
    update_time       datetime                                   comment '更新时间',
    remark            varchar(255)    default null               comment '备注',
    primary key (notice_id)
) engine=innodb comment = '通知公告表';

-- ----------------------------
-- 初始化-公告信息表数据
-- ----------------------------
insert into sys_notice values(1761800000000000001, '温馨提醒：2018-07-01 新版本发布啦', '2', '新版本内容', '0', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '管理员');
insert into sys_notice values(1761800000000000002, '维护通知：2018-07-01 系统凌晨维护', '1', '维护内容', '0', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '管理员');


-- ----------------------------
-- 18、消息记录表
-- ----------------------------
create table sys_message (
    message_id        bigint(20)      not null                   comment '消息ID',
    category          varchar(20)     not null                   comment '消息分组(system/notice/workflow)',
    type              varchar(20)     not null                   comment '消息类型',
    source            varchar(20)     not null                   comment '消息来源',
    title             varchar(100)    default ''                 comment '标题',
    message           varchar(500)    default ''                 comment '摘要消息',
    content           longtext                                   comment '详细内容',
    data_json         longtext                                   comment '扩展数据JSON',
    path              varchar(500)    default null               comment '前端跳转路径',
    send_user_ids     varchar(2000)   not null default '0'       comment '目标用户ID串，0表示全局',
    create_dept       bigint(20)      default null               comment '创建部门',
    create_by         bigint(20)      default null               comment '创建者',
    create_time       datetime                                   comment '创建时间',
    update_by         bigint(20)      default null               comment '更新者',
    update_time       datetime                                   comment '更新时间',
    primary key (message_id),
    key idx_sys_message_category_time (category, create_time)
) engine=innodb comment = '消息记录表';


-- ----------------------------
-- 19、代码生成业务表
-- ----------------------------
create table gen_table (
    table_id          bigint(20)      not null                   comment '编号',
    data_name         varchar(200)    default ''                 comment '数据源名称',
    table_name        varchar(200)    default ''                 comment '表名称',
    table_comment     varchar(500)    default ''                 comment '表描述',
    class_name        varchar(100)    default ''                 comment '实体类名称',
    tpl_category      varchar(200)    default 'crud'             comment '使用的模板（crud单表操作 tree树表操作）',
    frontend_type     varchar(50)     default 'vue'              comment '前端模板类型，对应 vm 下的模板目录',
    package_name      varchar(100)                               comment '生成包路径',
    module_name       varchar(30)                                comment '生成模块名',
    business_name     varchar(30)                                comment '生成业务名',
    function_name     varchar(50)                                comment '生成功能名',
    function_author   varchar(50)                                comment '生成功能作者',
    gen_type          char(1)         default '0'                comment '生成代码方式（0zip压缩包 1自定义路径）',
    gen_path          varchar(200)    default '/'                comment '生成路径（不填默认项目路径）',
    options           varchar(1000)                              comment '其它生成选项',
    create_dept       bigint(20)      default null               comment '创建部门',
    create_by         bigint(20)      default null               comment '创建者',
    create_time       datetime                                   comment '创建时间',
    update_by         bigint(20)      default null               comment '更新者',
    update_time       datetime                                   comment '更新时间',
    remark            varchar(500)    default null               comment '备注',
    primary key (table_id)
) engine=innodb comment = '代码生成业务表';


-- ----------------------------
-- 19、代码生成业务表字段
-- ----------------------------
create table gen_table_column (
    column_id         bigint(20)      not null                   comment '编号',
    table_id          bigint(20)                                 comment '归属表编号',
    column_name       varchar(200)                               comment '列名称',
    column_comment    varchar(500)                               comment '列描述',
    column_type       varchar(100)                               comment '列类型',
    java_type         varchar(500)                               comment 'JAVA类型',
    java_field        varchar(200)                               comment 'JAVA字段名',
    is_pk             char(1)                                    comment '是否主键（1是）',
    is_increment      char(1)                                    comment '是否自增（1是）',
    is_required       char(1)                                    comment '是否必填（1是）',
    is_insert         char(1)                                    comment '是否为插入字段（1是）',
    is_edit           char(1)                                    comment '是否编辑字段（1是）',
    is_list           char(1)                                    comment '是否列表字段（1是）',
    is_query          char(1)                                    comment '是否查询字段（1是）',
    query_type        varchar(200)    default 'EQ'               comment '查询方式（等于、不等于、大于、小于、范围）',
    html_type         varchar(200)                               comment '显示类型（文本框、文本域、下拉框、复选框、单选框、日期控件）',
    dict_type         varchar(200)    default ''                 comment '字典类型',
    sort              int                                        comment '排序',
    create_dept       bigint(20)      default null               comment '创建部门',
    create_by         bigint(20)      default null               comment '创建者',
    create_time       datetime                                   comment '创建时间',
    update_by         bigint(20)      default null               comment '更新者',
    update_time       datetime                                   comment '更新时间',
    primary key (column_id)
) engine=innodb comment = '代码生成业务表字段';

-- ----------------------------
-- OSS对象存储表
-- ----------------------------
create table sys_oss (
    oss_id          bigint(20)   not null                   comment '对象存储主键',
    file_name       varchar(255) not null default ''        comment '文件名',
    original_name   varchar(255) not null default ''        comment '原名',
    file_suffix     varchar(10)  not null default ''        comment '文件后缀名',
    url             varchar(500) not null                   comment 'URL地址',
    ext1            text                  default null      comment '扩展字段',
    create_dept     bigint(20)            default null      comment '创建部门',
    create_time     datetime              default null      comment '创建时间',
    create_by       bigint(20)            default null      comment '上传人',
    update_time     datetime              default null      comment '更新时间',
    update_by       bigint(20)            default null      comment '更新人',
    service         varchar(20)  not null default 'minio'   comment '服务商',
    primary key (oss_id)
) engine=innodb comment ='OSS对象存储表';

-- ----------------------------
-- OSS对象存储动态配置表
-- ----------------------------
create table sys_oss_config (
    oss_config_id   bigint(20)    not null                  comment '主键',
    config_key      varchar(20)   not null  default ''      comment '配置key',
    access_key      varchar(255)            default ''      comment 'accessKey',
    secret_key      varchar(255)            default ''      comment '秘钥',
    bucket_name     varchar(255)            default ''      comment '桶名称',
    prefix          varchar(255)            default ''      comment '前缀',
    endpoint        varchar(255)            default ''      comment '访问站点',
    domain_url      varchar(255)            default ''      comment '自定义域名',
    is_https        char(1)                 default 'N'     comment '是否https（Y=是,N=否）',
    region          varchar(255)            default ''      comment '域',
    access_policy   char(1)       not null  default '1'     comment '桶权限类型(0=private 1=public 2=custom)',
    status          char(1)                 default 'N'     comment '是否默认（Y=是,N=否）',
    ext1            varchar(255)            default ''      comment '扩展字段',
    create_dept     bigint(20)              default null    comment '创建部门',
    create_by       bigint(20)              default null    comment '创建者',
    create_time     datetime                default null    comment '创建时间',
    update_by       bigint(20)              default null    comment '更新者',
    update_time     datetime                default null    comment '更新时间',
    remark          varchar(500)            default null    comment '备注',
    primary key (oss_config_id)
) engine=innodb comment='对象存储配置表';

insert into sys_oss_config values (1761900000000000001, 'minio', 'ruoyi', 'ruoyi123', 'ruoyi', '', '127.0.0.1:9000', '', 'N', '', '1', 'Y', '', 1761000000000000103, 1761100000000000001, sysdate(), 1761100000000000001, sysdate(), null);
insert into sys_oss_config values (1761900000000000002, 'qiniu', 'XXXXXXXXXXXXXXX', 'XXXXXXXXXXXXXXX', 'ruoyi', '', 's3-cn-north-1.qiniucs.com', '', 'N', '', '1', 'N', '', 1761000000000000103, 1761100000000000001, sysdate(), 1761100000000000001, sysdate(), null);
insert into sys_oss_config values (1761900000000000003, 'aliyun', 'XXXXXXXXXXXXXXX', 'XXXXXXXXXXXXXXX', 'ruoyi', '', 'oss-cn-beijing.aliyuncs.com', '', 'N', '', '1', 'N', '', 1761000000000000103, 1761100000000000001, sysdate(), 1761100000000000001, sysdate(), null);
insert into sys_oss_config values (1761900000000000004, 'qcloud', 'XXXXXXXXXXXXXXX', 'XXXXXXXXXXXXXXX', 'ruoyi-1240000000', '', 'cos.ap-beijing.myqcloud.com', '', 'N', 'ap-beijing', '1', 'N', '', 1761000000000000103, 1761100000000000001, sysdate(), 1761100000000000001, sysdate(), null);
insert into sys_oss_config values (1761900000000000005, 'image', 'ruoyi', 'ruoyi123', 'ruoyi', 'image', '127.0.0.1:9000', '', 'N', '', '1', 'N', '', 1761000000000000103, 1761100000000000001, sysdate(), 1761100000000000001, sysdate(), null);

-- ----------------------------
-- 系统授权表
-- ----------------------------
create table sys_client (
    id                  bigint(20)    not null            comment 'id',
    client_id           varchar(64)   default null        comment '客户端id',
    client_key          varchar(32)   default null        comment '客户端key',
    client_secret       varchar(255)  default null        comment '客户端秘钥',
    grant_type          varchar(255)  default null        comment '授权类型',
    device_type         varchar(32)   default null        comment '设备类型',
    access_path         varchar(2000) default null        comment '允许访问路径',
    ip_whitelist        varchar(1000) default null        comment 'IP白名单',
    active_timeout      int(11)       default 1800        comment 'token活跃超时时间',
    timeout             int(11)       default 604800      comment 'token固定超时',
    status              char(1)       default '0'         comment '状态（0正常 1停用）',
    del_flag            char(1)       default '0'         comment '删除标志（0代表存在 1代表删除）',
    create_dept         bigint(20)    default null        comment '创建部门',
    create_by           bigint(20)    default null        comment '创建者',
    create_time         datetime      default null        comment '创建时间',
    update_by           bigint(20)    default null        comment '更新者',
    update_time         datetime      default null        comment '更新时间',
    primary key (id)
) engine=innodb comment='系统授权表';

insert into sys_client values (1762000000000000001, 'e5cd7e4891bf95d1d19206ce24a7b32e', 'pc', 'pc123', 'password,social', 'pc', null, null, 1800, 604800, 0, 0, 1761000000000000103, 1761100000000000001, sysdate(), 1761100000000000001, sysdate());
insert into sys_client values (1762000000000000002, '428a8310cd442757ae699df5d894f051', 'app', 'app123', 'password,sms,social', 'android', '/app/**', null, 1800, 604800, 0, 0, 1761000000000000103, 1761100000000000001, sysdate(), 1761100000000000001, sysdate());


CREATE TABLE test_demo
(
    id          bigint(0)    NOT NULL COMMENT '主键',
    dept_id     bigint(0)    NULL DEFAULT NULL COMMENT '部门id',
    user_id     bigint(0)    NULL DEFAULT NULL COMMENT '用户id',
    order_num   int(0)       NULL DEFAULT 0 COMMENT '排序号',
    test_key    varchar(255) NULL DEFAULT NULL COMMENT 'key键',
    value       varchar(255) NULL DEFAULT NULL COMMENT '值',
    version     int(0)       NULL DEFAULT 0 COMMENT '版本',
    create_dept bigint(0)    NULL DEFAULT NULL COMMENT '创建部门',
    create_time datetime(0)  NULL DEFAULT NULL COMMENT '创建时间',
    create_by   bigint(0)    NULL DEFAULT NULL COMMENT '创建人',
    update_time datetime(0)  NULL DEFAULT NULL COMMENT '更新时间',
    update_by   bigint(0)    NULL DEFAULT NULL COMMENT '更新人',
    del_flag    int(0)       NULL DEFAULT 0 COMMENT '删除标志',
    PRIMARY KEY (id) USING BTREE
) ENGINE = InnoDB COMMENT = '测试单表';

CREATE TABLE test_tree
(
    id          bigint(0)    NOT NULL COMMENT '主键',
    parent_id   bigint(0)    NULL DEFAULT 0 COMMENT '父id',
    dept_id     bigint(0)    NULL DEFAULT NULL COMMENT '部门id',
    user_id     bigint(0)    NULL DEFAULT NULL COMMENT '用户id',
    tree_name   varchar(255) NULL DEFAULT NULL COMMENT '值',
    version     int(0)       NULL DEFAULT 0 COMMENT '版本',
    create_dept bigint(0)    NULL DEFAULT NULL COMMENT '创建部门',
    create_time datetime(0)  NULL DEFAULT NULL COMMENT '创建时间',
    create_by   bigint(0)    NULL DEFAULT NULL COMMENT '创建人',
    update_time datetime(0)  NULL DEFAULT NULL COMMENT '更新时间',
    update_by   bigint(0)    NULL DEFAULT NULL COMMENT '更新人',
    del_flag    int(0)       NULL DEFAULT 0 COMMENT '删除标志',
    PRIMARY KEY (id) USING BTREE
) ENGINE = InnoDB COMMENT = '测试树表';

INSERT INTO test_demo VALUES (1762100000000000001, 1761000000000000102, 1761100000000000004, 1, '测试数据权限', '测试', 0, 1761000000000000103, sysdate(), 1761100000000000001, NULL, NULL, 0);
INSERT INTO test_demo VALUES (1762100000000000002, 1761000000000000102, 1761100000000000003, 2, '子节点1', '111', 0, 1761000000000000103, sysdate(), 1761100000000000001, NULL, NULL, 0);
INSERT INTO test_demo VALUES (1762100000000000003, 1761000000000000102, 1761100000000000003, 3, '子节点2', '222', 0, 1761000000000000103, sysdate(), 1761100000000000001, NULL, NULL, 0);
INSERT INTO test_demo VALUES (1762100000000000004, 1761000000000000108, 1761100000000000004, 4, '测试数据', 'demo', 0, 1761000000000000103, sysdate(), 1761100000000000001, NULL, NULL, 0);
INSERT INTO test_demo VALUES (1762100000000000005, 1761000000000000108, 1761100000000000003, 13, '子节点11', '1111', 0, 1761000000000000103, sysdate(), 1761100000000000001, NULL, NULL, 0);
INSERT INTO test_demo VALUES (1762100000000000006, 1761000000000000108, 1761100000000000003, 12, '子节点22', '2222', 0, 1761000000000000103, sysdate(), 1761100000000000001, NULL, NULL, 0);
INSERT INTO test_demo VALUES (1762100000000000007, 1761000000000000108, 1761100000000000003, 11, '子节点33', '3333', 0, 1761000000000000103, sysdate(), 1761100000000000001, NULL, NULL, 0);
INSERT INTO test_demo VALUES (1762100000000000008, 1761000000000000108, 1761100000000000003, 10, '子节点44', '4444', 0, 1761000000000000103, sysdate(), 1761100000000000001, NULL, NULL, 0);
INSERT INTO test_demo VALUES (1762100000000000009, 1761000000000000108, 1761100000000000003, 9, '子节点55', '5555', 0, 1761000000000000103, sysdate(), 1761100000000000001, NULL, NULL, 0);
INSERT INTO test_demo VALUES (1762100000000000010, 1761000000000000108, 1761100000000000003, 8, '子节点66', '6666', 0, 1761000000000000103, sysdate(), 1761100000000000001, NULL, NULL, 0);
INSERT INTO test_demo VALUES (1762100000000000011, 1761000000000000108, 1761100000000000003, 7, '子节点77', '7777', 0, 1761000000000000103, sysdate(), 1761100000000000001, NULL, NULL, 0);
INSERT INTO test_demo VALUES (1762100000000000012, 1761000000000000108, 1761100000000000003, 6, '子节点88', '8888', 0, 1761000000000000103, sysdate(), 1761100000000000001, NULL, NULL, 0);
INSERT INTO test_demo VALUES (1762100000000000013, 1761000000000000108, 1761100000000000003, 5, '子节点99', '9999', 0, 1761000000000000103, sysdate(), 1761100000000000001, NULL, NULL, 0);

INSERT INTO test_tree VALUES (1762200000000000001, 0, 1761000000000000102, 1761100000000000004, '测试数据权限', 0, 1761000000000000103, sysdate(), 1761100000000000001, NULL, NULL, 0);
INSERT INTO test_tree VALUES (1762200000000000002, 1762200000000000001, 1761000000000000102, 1761100000000000003, '子节点1', 0, 1761000000000000103, sysdate(), 1761100000000000001, NULL, NULL, 0);
INSERT INTO test_tree VALUES (1762200000000000003, 1762200000000000002, 1761000000000000102, 1761100000000000003, '子节点2', 0, 1761000000000000103, sysdate(), 1761100000000000001, NULL, NULL, 0);
INSERT INTO test_tree VALUES (1762200000000000004, 0, 1761000000000000108, 1761100000000000004, '测试树1', 0, 1761000000000000103, sysdate(), 1761100000000000001, NULL, NULL, 0);
INSERT INTO test_tree VALUES (1762200000000000005, 1762200000000000004, 1761000000000000108, 1761100000000000003, '子节点11', 0, 1761000000000000103, sysdate(), 1761100000000000001, NULL, NULL, 0);
INSERT INTO test_tree VALUES (1762200000000000006, 1762200000000000004, 1761000000000000108, 1761100000000000003, '子节点22', 0, 1761000000000000103, sysdate(), 1761100000000000001, NULL, NULL, 0);
INSERT INTO test_tree VALUES (1762200000000000007, 1762200000000000004, 1761000000000000108, 1761100000000000003, '子节点33', 0, 1761000000000000103, sysdate(), 1761100000000000001, NULL, NULL, 0);
INSERT INTO test_tree VALUES (1762200000000000008, 1762200000000000005, 1761000000000000108, 1761100000000000003, '子节点44', 0, 1761000000000000103, sysdate(), 1761100000000000001, NULL, NULL, 0);
INSERT INTO test_tree VALUES (1762200000000000009, 1762200000000000006, 1761000000000000108, 1761100000000000003, '子节点55', 0, 1761000000000000103, sysdate(), 1761100000000000001, NULL, NULL, 0);
INSERT INTO test_tree VALUES (1762200000000000010, 1762200000000000007, 1761000000000000108, 1761100000000000003, '子节点66', 0, 1761000000000000103, sysdate(), 1761100000000000001, NULL, NULL, 0);
INSERT INTO test_tree VALUES (1762200000000000011, 1762200000000000007, 1761000000000000108, 1761100000000000003, '子节点77', 0, 1761000000000000103, sysdate(), 1761100000000000001, NULL, NULL, 0);
INSERT INTO test_tree VALUES (1762200000000000012, 1762200000000000010, 1761000000000000108, 1761100000000000003, '子节点88', 0, 1761000000000000103, sysdate(), 1761100000000000001, NULL, NULL, 0);
INSERT INTO test_tree VALUES (1762200000000000013, 1762200000000000010, 1761000000000000108, 1761100000000000003, '子节点99', 0, 1761000000000000103, sysdate(), 1761100000000000001, NULL, NULL, 0);



-- ===== RuoYi jobs =====
SET NAMES utf8mb4;

CREATE TABLE `sj_namespace`
(
    `id`          bigint(20) unsigned NOT NULL AUTO_INCREMENT COMMENT '主键',
    `name`        varchar(64)         NOT NULL COMMENT '名称',
    `unique_id`   varchar(64)         NOT NULL COMMENT '唯一id',
    `description` varchar(256)        NOT NULL DEFAULT '' COMMENT '描述',
    `deleted`     tinyint(4)          NOT NULL DEFAULT 0 COMMENT '逻辑删除 1、删除',
    `create_dt`   datetime            NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_dt`   datetime            NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',
    PRIMARY KEY (`id`),
    KEY `idx_name` (`name`),
    UNIQUE KEY `uk_unique_id` (`unique_id`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='命名空间';

INSERT INTO `sj_namespace` VALUES (1, 'Development', 'dev', '', 0, now(), now());
INSERT INTO `sj_namespace` VALUES (2, 'Production', 'prod', '', 0, now(), now());

CREATE TABLE `sj_group_config`
(
    `id`                bigint(20) unsigned NOT NULL AUTO_INCREMENT COMMENT '主键',
    `namespace_id`      varchar(64)         NOT NULL DEFAULT '764d604ec6fc45f68cd92514c40e9e1a' COMMENT '命名空间id',
    `group_name`        varchar(64)         NOT NULL DEFAULT '' COMMENT '组名称',
    `description`       varchar(256)        NOT NULL DEFAULT '' COMMENT '组描述',
    `token`             varchar(64)         NOT NULL DEFAULT 'SJ_cKqBTPzCsWA3VyuCfFoccmuIEGXjr5KT' COMMENT 'token',
    `group_status`      tinyint(4)          NOT NULL DEFAULT 0 COMMENT '组状态 0、未启用 1、启用',
    `version`           int(11)             NOT NULL COMMENT '版本号',
    `group_partition`   int(11)             NOT NULL COMMENT '分区',
    `id_generator_mode` tinyint(4)          NOT NULL DEFAULT 1 COMMENT '唯一id生成模式 默认号段模式',
    `init_scene`        tinyint(4)          NOT NULL DEFAULT 0 COMMENT '是否初始化场景 0:否 1:是',
    `create_dt`         datetime            NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_dt`         datetime            NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_namespace_id_group_name` (`namespace_id`, `group_name`)
) ENGINE = InnoDB
  AUTO_INCREMENT = 0
  DEFAULT CHARSET = utf8mb4 COMMENT ='组配置';

INSERT INTO `sj_group_config` VALUES (1, 'dev', 'ruoyi_group', '', 'SJ_cKqBTPzCsWA3VyuCfFoccmuIEGXjr5KT', 1, 1, 0, 1, 1,  now(), now());
INSERT INTO `sj_group_config` VALUES (2, 'prod', 'ruoyi_group', '', 'SJ_cKqBTPzCsWA3VyuCfFoccmuIEGXjr5KT', 1, 1, 0, 1, 1,  now(), now());

CREATE TABLE `sj_notify_config`
(
    `id`                     bigint(20) unsigned NOT NULL AUTO_INCREMENT COMMENT '主键',
    `namespace_id`           varchar(64)         NOT NULL DEFAULT '764d604ec6fc45f68cd92514c40e9e1a' COMMENT '命名空间id',
    `group_name`             varchar(64)         NOT NULL COMMENT '组名称',
    `notify_name`            varchar(64)         NOT NULL DEFAULT '' COMMENT '通知名称',
    `system_task_type`       tinyint(4)          NOT NULL DEFAULT 3 COMMENT '任务类型 1. 重试任务 2. 重试回调 3、JOB任务 4、WORKFLOW任务',
    `notify_status`          tinyint(4)          NOT NULL DEFAULT 0 COMMENT '通知状态 0、未启用 1、启用',
    `recipient_ids`          varchar(128)        NOT NULL COMMENT '接收人id列表',
    `notify_threshold`       int(11)             NOT NULL DEFAULT 0 COMMENT '通知阈值',
    `notify_scene`           tinyint(4)          NOT NULL DEFAULT 0 COMMENT '通知场景',
    `rate_limiter_status`    tinyint(4)          NOT NULL DEFAULT 0 COMMENT '限流状态 0、未启用 1、启用',
    `rate_limiter_threshold` int(11)             NOT NULL DEFAULT 0 COMMENT '每秒限流阈值',
    `description`            varchar(256)        NOT NULL DEFAULT '' COMMENT '描述',
    `create_dt`              datetime            NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_dt`              datetime            NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',
    PRIMARY KEY (`id`),
    KEY `idx_namespace_id_group_name_scene_name` (`namespace_id`, `group_name`)
) ENGINE = InnoDB
  AUTO_INCREMENT = 0
  DEFAULT CHARSET = utf8mb4 COMMENT ='通知配置';

CREATE TABLE `sj_notify_recipient`
(
    `id`               bigint(20) unsigned NOT NULL AUTO_INCREMENT COMMENT '主键',
    `namespace_id`     varchar(64)         NOT NULL DEFAULT '764d604ec6fc45f68cd92514c40e9e1a' COMMENT '命名空间id',
    `recipient_name`   varchar(64)         NOT NULL COMMENT '接收人名称',
    `notify_type`      tinyint(4)          NOT NULL DEFAULT 0 COMMENT '通知类型 1、钉钉 2、邮件 3、企业微信 4 飞书 5 webhook',
    `notify_attribute` varchar(512)        NOT NULL COMMENT '配置属性',
    `description`      varchar(256)        NOT NULL DEFAULT '' COMMENT '描述',
    `create_dt`        datetime            NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_dt`        datetime            NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',
    PRIMARY KEY (`id`),
    KEY `idx_namespace_id` (`namespace_id`)
) ENGINE = InnoDB
  AUTO_INCREMENT = 0
  DEFAULT CHARSET = utf8mb4 COMMENT ='告警通知接收人';

CREATE TABLE `sj_retry_dead_letter`
(
    `id`              bigint(20) unsigned NOT NULL AUTO_INCREMENT COMMENT '主键',
    `namespace_id`    varchar(64)         NOT NULL DEFAULT '764d604ec6fc45f68cd92514c40e9e1a' COMMENT '命名空间id',
    `group_name`      varchar(64)         NOT NULL COMMENT '组名称',
    `group_id`        bigint(20)          NOT NULL COMMENT '组Id',
    `scene_name`      varchar(64)         NOT NULL COMMENT '场景名称',
    `scene_id`        bigint(20)          NOT NULL COMMENT '场景ID',
    `idempotent_id`   varchar(64)         NOT NULL COMMENT '幂等id',
    `biz_no`          varchar(64)         NOT NULL DEFAULT '' COMMENT '业务编号',
    `executor_name`   varchar(512)        NOT NULL DEFAULT '' COMMENT '执行器名称',
    -- jackson 兼容历史数据 预计1.8.0默认改为fury
    `serializer_name` varchar(32)         NOT NULL DEFAULT 'jackson' COMMENT '执行方法参数序列化器名称',
    `args_str`        text                NOT NULL COMMENT '执行方法参数',
    `ext_attrs`       text                NOT NULL COMMENT '扩展字段',
    `create_dt`       datetime            NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    KEY `idx_namespace_id_group_name_scene_name` (`namespace_id`, `group_name`, `scene_name`),
    KEY `idx_idempotent_id` (`idempotent_id`),
    KEY `idx_biz_no` (`biz_no`),
    KEY `idx_create_dt` (`create_dt`)
) ENGINE = InnoDB
  AUTO_INCREMENT = 0
  DEFAULT CHARSET = utf8mb4 COMMENT ='死信队列表';

CREATE TABLE `sj_retry`
(
    `id`              bigint(20) unsigned NOT NULL AUTO_INCREMENT COMMENT '主键',
    `namespace_id`    varchar(64)         NOT NULL DEFAULT '764d604ec6fc45f68cd92514c40e9e1a' COMMENT '命名空间id',
    `group_name`      varchar(64)         NOT NULL COMMENT '组名称',
    `group_id`        bigint(20)          NOT NULL COMMENT '组Id',
    `scene_name`      varchar(64)         NOT NULL COMMENT '场景名称',
    `scene_id`        bigint(20)          NOT NULL COMMENT '场景ID',
    `idempotent_id`   varchar(64)         NOT NULL COMMENT '幂等id',
    `biz_no`          varchar(64)         NOT NULL DEFAULT '' COMMENT '业务编号',
    `executor_name`   varchar(512)        NOT NULL DEFAULT '' COMMENT '执行器名称',
    `args_str`        text                NOT NULL COMMENT '执行方法参数',
    `ext_attrs`       text                NOT NULL COMMENT '扩展字段',
    -- jackson 兼容历史数据 预计1.8.0默认改为fury
    `serializer_name` varchar(32)         NOT NULL DEFAULT 'jackson' COMMENT '执行方法参数序列化器名称',
    `next_trigger_at` bigint(13)          NOT NULL COMMENT '下次触发时间',
    `retry_count`     int(11)             NOT NULL DEFAULT 0 COMMENT '重试次数',
    `retry_status`    tinyint(4)          NOT NULL DEFAULT 0 COMMENT '重试状态 0、重试中 1、成功 2、最大重试次数',
    `task_type`       tinyint(4)          NOT NULL DEFAULT 1 COMMENT '任务类型 1、重试数据 2、回调数据',
    `bucket_index`    int(11)             NOT NULL DEFAULT 0 COMMENT 'bucket',
    `parent_id`       bigint(20)          NOT NULL DEFAULT 0 COMMENT '父节点id',
    `deleted`         bigint(20)          NOT NULL DEFAULT 0 COMMENT '逻辑删除',
    `create_dt`       datetime            NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_dt`       datetime            NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',
    PRIMARY KEY (`id`),
    KEY `idx_biz_no` (`biz_no`),
    KEY `idx_idempotent_id` (`idempotent_id`),
    KEY `idx_retry_status_bucket_index` (`retry_status`, `bucket_index`),
    KEY `idx_parent_id` (`parent_id`),
    KEY `idx_create_dt` (`create_dt`),
    UNIQUE KEY `uk_scene_tasktype_idempotentid_deleted` (`scene_id`, `task_type`, `idempotent_id`, `deleted`)
) ENGINE = InnoDB
  AUTO_INCREMENT = 0
  DEFAULT CHARSET = utf8mb4 COMMENT ='重试信息表';

CREATE TABLE `sj_retry_task`
(
    `id`               bigint(20) unsigned NOT NULL AUTO_INCREMENT COMMENT '主键',
    `namespace_id`     varchar(64)         NOT NULL DEFAULT '764d604ec6fc45f68cd92514c40e9e1a' COMMENT '命名空间id',
    `group_name`       varchar(64)         NOT NULL COMMENT '组名称',
    `scene_name`       varchar(64)         NOT NULL COMMENT '场景名称',
    `retry_id`         bigint(20)          NOT NULL COMMENT '重试信息Id',
    `ext_attrs`        text                NOT NULL COMMENT '扩展字段',
    `task_status`      tinyint(4)          NOT NULL DEFAULT 1 COMMENT '重试状态',
    `task_type`        tinyint(4)          NOT NULL DEFAULT 1 COMMENT '任务类型 1、重试数据 2、回调数据',
    `operation_reason` tinyint(4)          NOT NULL DEFAULT 0 COMMENT '操作原因',
    `client_info`      varchar(128)        DEFAULT NULL COMMENT '客户端地址 clientId#ip:port',
    `create_dt`        datetime            NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_dt`        datetime            NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',
    PRIMARY KEY (`id`),
    KEY `idx_group_name_scene_name` (`namespace_id`, `group_name`, `scene_name`),
    KEY `task_status` (`task_status`),
    KEY `idx_create_dt` (`create_dt`),
    KEY `idx_retry_id` (`retry_id`)
) ENGINE = InnoDB
  AUTO_INCREMENT = 0
  DEFAULT CHARSET = utf8mb4 COMMENT ='重试任务表';

CREATE TABLE `sj_retry_task_log_message`
(
    `id`            bigint(20) unsigned NOT NULL AUTO_INCREMENT COMMENT '主键',
    `namespace_id`  varchar(64)         NOT NULL DEFAULT '764d604ec6fc45f68cd92514c40e9e1a' COMMENT '命名空间id',
    `group_name`    varchar(64)         NOT NULL COMMENT '组名称',
    `retry_id`      bigint(20)          NOT NULL COMMENT '重试信息Id',
    `retry_task_id` bigint(20)          NOT NULL COMMENT '重试任务Id',
    `message`       longtext            NOT NULL COMMENT '异常信息',
    `log_num`       int(11)             NOT NULL DEFAULT 1 COMMENT '日志数量',
    `real_time`     bigint(13)          NOT NULL DEFAULT 0 COMMENT '上报时间',
    `create_dt`     datetime            NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    KEY `idx_namespace_id_group_name_retry_task_id` (`namespace_id`, `group_name`, `retry_task_id`),
    KEY `idx_create_dt` (`create_dt`)
) ENGINE = InnoDB
  AUTO_INCREMENT = 0
  DEFAULT CHARSET = utf8mb4 COMMENT ='任务调度日志信息记录表';

CREATE TABLE `sj_retry_scene_config`
(
    `id`                  bigint(20) unsigned NOT NULL AUTO_INCREMENT COMMENT '主键',
    `namespace_id`        varchar(64)         NOT NULL DEFAULT '764d604ec6fc45f68cd92514c40e9e1a' COMMENT '命名空间id',
    `scene_name`          varchar(64)         NOT NULL COMMENT '场景名称',
    `group_name`          varchar(64)         NOT NULL COMMENT '组名称',
    `scene_status`        tinyint(4)          NOT NULL DEFAULT 0 COMMENT '组状态 0、未启用 1、启用',
    `max_retry_count`     int(11)             NOT NULL DEFAULT 5 COMMENT '最大重试次数',
    `back_off`            tinyint(4)          NOT NULL DEFAULT 1 COMMENT '1、默认等级 2、固定间隔时间 3、CRON 表达式',
    `trigger_interval`    varchar(16)         NOT NULL DEFAULT '' COMMENT '间隔时长',
    `notify_ids`          varchar(128)        NOT NULL DEFAULT '' COMMENT '通知告警场景配置id列表',
    `deadline_request`    bigint(20) unsigned NOT NULL DEFAULT 60000 COMMENT 'Deadline Request 调用链超时 单位毫秒',
    `executor_timeout`    int(11) unsigned    NOT NULL DEFAULT 5 COMMENT '任务执行超时时间，单位秒',
    `route_key`           tinyint(4)          NOT NULL DEFAULT 4 COMMENT '路由策略',
    `block_strategy`      tinyint(4)          NOT NULL DEFAULT 1 COMMENT '阻塞策略 1、丢弃 2、覆盖 3、并行',
    `cb_status`           tinyint(4)          NOT NULL DEFAULT 0 COMMENT '回调状态 0、不开启 1、开启',
    `cb_trigger_type`     tinyint(4)          NOT NULL DEFAULT 1 COMMENT '1、默认等级 2、固定间隔时间 3、CRON 表达式',
    `cb_max_count`        int(11)             NOT NULL DEFAULT 16 COMMENT '回调的最大执行次数',
    `cb_trigger_interval` varchar(16)         NOT NULL DEFAULT '' COMMENT '回调的最大执行次数',
    `owner_id`            bigint(20)          NULL     DEFAULT NULL COMMENT '负责人id',
    `labels`              varchar(512)        NULL     DEFAULT '' COMMENT '标签',
    `description`         varchar(256)        NOT NULL DEFAULT '' COMMENT '描述',
    `create_dt`           datetime            NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_dt`           datetime            NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_namespace_id_group_name_scene_name` (`namespace_id`, `group_name`, `scene_name`)
) ENGINE = InnoDB
  AUTO_INCREMENT = 0
  DEFAULT CHARSET = utf8mb4 COMMENT ='场景配置';

CREATE TABLE `sj_server_node`
(
    `id`           bigint(20) unsigned NOT NULL AUTO_INCREMENT COMMENT '主键',
    `namespace_id` varchar(64)         NOT NULL DEFAULT '764d604ec6fc45f68cd92514c40e9e1a' COMMENT '命名空间id',
    `group_name`   varchar(64)         NOT NULL COMMENT '组名称',
    `host_id`      varchar(64)         NOT NULL COMMENT '主机id',
    `host_ip`      varchar(64)         NOT NULL COMMENT '机器ip',
    `host_port`    int(16)             NOT NULL COMMENT '机器端口',
    `expire_at`    datetime            NOT NULL COMMENT '过期时间',
    `node_type`    tinyint(4)          NOT NULL COMMENT '节点类型 1、客户端 2、是服务端',
    `ext_attrs`    varchar(256)        NULL     DEFAULT '' COMMENT '扩展字段',
    `labels`       varchar(512)        NULL     DEFAULT '' COMMENT '标签',
    `create_dt`    datetime            NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_dt`    datetime            NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',
    PRIMARY KEY (`id`),
    KEY `idx_namespace_id_group_name` (`namespace_id`, `group_name`),
    KEY `idx_expire_at_node_type` (`expire_at`, `node_type`),
    UNIQUE KEY `uk_host_id_host_ip` (`host_id`, `host_ip`)
) ENGINE = InnoDB
  AUTO_INCREMENT = 0
  DEFAULT CHARSET = utf8mb4 COMMENT ='服务器节点';

CREATE TABLE `sj_distributed_lock`
(
    `name`       varchar(64)         NOT NULL COMMENT '锁名称',
    `lock_until` timestamp(3)        NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '锁定时长',
    `locked_at`  timestamp(3)        NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '锁定时间',
    `locked_by`  varchar(255)        NOT NULL COMMENT '锁定者',
    `create_dt`  datetime            NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_dt`  datetime            NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '修改时间',
    PRIMARY KEY (`name`)
) ENGINE = InnoDB
  AUTO_INCREMENT = 0
  DEFAULT CHARSET = utf8mb4 COMMENT ='锁定表';

CREATE TABLE `sj_system_user`
(
    `id`        bigint(20) unsigned NOT NULL AUTO_INCREMENT COMMENT '主键',
    `username`  varchar(64)         NOT NULL COMMENT '账号',
    `password`  varchar(128)        NOT NULL COMMENT '密码',
    `role`      tinyint(4)          NOT NULL DEFAULT 0 COMMENT '角色：1-普通用户、2-管理员',
    `create_dt` datetime            NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_dt` datetime            NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_username` (`username`) USING BTREE
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='系统用户表';

-- pwd: admin
INSERT INTO `sj_system_user` (username, password, role)
VALUES ('admin', '465c194afb65670f38322df087f0a9bb225cc257e43eb4ac5a0c98ef5b3173ac', 2);

CREATE TABLE `sj_system_user_permission`
(
    `id`             bigint(20) unsigned NOT NULL AUTO_INCREMENT COMMENT '主键',
    `group_name`     varchar(64)         NOT NULL COMMENT '组名称',
    `namespace_id`   varchar(64)         NOT NULL DEFAULT '764d604ec6fc45f68cd92514c40e9e1a' COMMENT '命名空间id',
    `system_user_id` bigint(20)          NOT NULL COMMENT '系统用户id',
    `create_dt`      datetime            NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_dt`      datetime            NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_namespace_id_group_name_system_user_id` (`namespace_id`, `group_name`, `system_user_id`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='系统用户权限表';

-- 分布式调度DDL
CREATE TABLE `sj_job`
(
    `id`               bigint(20) unsigned NOT NULL AUTO_INCREMENT COMMENT '主键',
    `namespace_id`     varchar(64)         NOT NULL DEFAULT '764d604ec6fc45f68cd92514c40e9e1a' COMMENT '命名空间id',
    `biz_id`           varchar(64)         NOT NULL COMMENT '业务ID',
    `group_name`       varchar(64)         NOT NULL COMMENT '组名称',
    `job_name`         varchar(64)         NOT NULL COMMENT '名称',
    `args_str`         text                         DEFAULT NULL COMMENT '执行方法参数',
    `args_type`        tinyint(4)          NOT NULL DEFAULT 1 COMMENT '参数类型 ',
    `next_trigger_at`  bigint(13)          NOT NULL COMMENT '下次触发时间',
    `job_status`       tinyint(4)          NOT NULL DEFAULT 1 COMMENT '任务状态 0、关闭、1、开启',
    `task_type`        tinyint(4)          NOT NULL DEFAULT 1 COMMENT '任务类型 1、集群 2、广播 3、切片',
    `route_key`        tinyint(4)          NOT NULL DEFAULT 4 COMMENT '路由策略',
    `executor_type`    tinyint(4)          NOT NULL DEFAULT 1 COMMENT '执行器类型',
    `executor_info`    varchar(255)                 DEFAULT NULL COMMENT '执行器名称',
    `trigger_type`     tinyint(4)          NOT NULL COMMENT '触发类型 1.CRON 表达式 2. 固定时间',
    `trigger_interval` varchar(255)        NOT NULL COMMENT '间隔时长',
    `block_strategy`   tinyint(4)          NOT NULL DEFAULT 1 COMMENT '阻塞策略 1、丢弃 2、覆盖 3、并行 4、恢复',
    `executor_timeout` int(11)             NOT NULL DEFAULT 0 COMMENT '任务执行超时时间，单位秒',
    `max_retry_times`  int(11)             NOT NULL DEFAULT 0 COMMENT '最大重试次数',
    `parallel_num`     int(11)             NOT NULL DEFAULT 1 COMMENT '并行数',
    `retry_interval`   int(11)             NOT NULL DEFAULT 0 COMMENT '重试间隔(s)',
    `bucket_index`     int(11)             NOT NULL DEFAULT 0 COMMENT 'bucket',
    `resident`         tinyint(4)          NOT NULL DEFAULT 0 COMMENT '是否是常驻任务',
    `notify_ids`       varchar(128)        NOT NULL DEFAULT '' COMMENT '通知告警场景配置id列表',
    `owner_id`         bigint(20)          NULL     DEFAULT NULL COMMENT '负责人id',
    `labels`           varchar(512)        NULL     DEFAULT '' COMMENT '标签',
    `description`      varchar(256)        NOT NULL DEFAULT '' COMMENT '描述',
    `ext_attrs`        varchar(256)        NULL     DEFAULT '' COMMENT '扩展字段',
    `deleted`          tinyint(4)          NOT NULL DEFAULT 0 COMMENT '逻辑删除 1、删除',
    `create_dt`        datetime            NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_dt`        datetime            NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',
    PRIMARY KEY (`id`),
    KEY `idx_namespace_id_group_name` (`namespace_id`, `group_name`),
    KEY `idx_job_status_bucket_index` (`job_status`, `bucket_index`),
    KEY `idx_create_dt` (`create_dt`),
    UNIQUE KEY `uk_sj_job_01` (`namespace_id`, `biz_id`)
) ENGINE = InnoDB
  AUTO_INCREMENT = 0
  DEFAULT CHARSET = utf8mb4 COMMENT ='任务信息';

INSERT INTO `sj_job` VALUES (1, 'dev', 'demo-job', 'ruoyi_group', 'demo-job', null, 1, 1710344035622, 1, 1, 4, 1, 'testJobExecutor', 2, '60', 1, 60, 3, 1, 1, 116, 0, '', 1, '','', '', 0 , now(), now());

CREATE TABLE `sj_job_log_message`
(
    `id`            bigint(20) unsigned NOT NULL AUTO_INCREMENT COMMENT '主键',
    `namespace_id`  varchar(64)         NOT NULL DEFAULT '764d604ec6fc45f68cd92514c40e9e1a' COMMENT '命名空间id',
    `group_name`    varchar(64)         NOT NULL COMMENT '组名称',
    `job_id`        bigint(20)          NOT NULL COMMENT '任务信息id',
    `task_batch_id` bigint(20)          NOT NULL COMMENT '任务批次id',
    `task_id`       bigint(20)          NOT NULL COMMENT '调度任务id',
    `message`       longtext            NOT NULL COMMENT '调度信息',
    `log_num`       int(11)             NOT NULL DEFAULT 1 COMMENT '日志数量',
    `real_time`     bigint(13)          NOT NULL DEFAULT 0 COMMENT '上报时间',
    `ext_attrs`     varchar(256)        NULL     DEFAULT '' COMMENT '扩展字段',
    `create_dt`     datetime            NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    KEY `idx_task_batch_id_task_id` (`task_batch_id`, `task_id`),
    KEY `idx_create_dt` (`create_dt`),
    KEY `idx_namespace_id_group_name` (`namespace_id`, `group_name`)
) ENGINE = InnoDB
  AUTO_INCREMENT = 0
  DEFAULT CHARSET = utf8mb4 COMMENT ='调度日志';

CREATE TABLE `sj_job_task`
(
    `id`             bigint(20) unsigned NOT NULL AUTO_INCREMENT COMMENT '主键',
    `namespace_id`   varchar(64)         NOT NULL DEFAULT '764d604ec6fc45f68cd92514c40e9e1a' COMMENT '命名空间id',
    `group_name`     varchar(64)         NOT NULL COMMENT '组名称',
    `job_id`         bigint(20)          NOT NULL COMMENT '任务信息id',
    `task_batch_id`  bigint(20)          NOT NULL COMMENT '调度任务id',
    `parent_id`      bigint(20)          NOT NULL DEFAULT 0 COMMENT '父执行器id',
    `task_status`    tinyint             NOT NULL DEFAULT 0 COMMENT '执行的状态 0、失败 1、成功',
    `retry_count`    int(11)             NOT NULL DEFAULT 0 COMMENT '重试次数',
    `mr_stage`       tinyint                      DEFAULT NULL COMMENT '动态分片所处阶段 1:map 2:reduce 3:mergeReduce',
    `leaf`           tinyint             NOT NULL DEFAULT '1' COMMENT '叶子节点',
    `task_name`      varchar(255)        NOT NULL DEFAULT '' COMMENT '任务名称',
    `client_info`    varchar(128)                 DEFAULT NULL COMMENT '客户端地址 clientId#ip:port',
    `wf_context`     text                         DEFAULT NULL COMMENT '工作流全局上下文',
    `result_message` text                NOT NULL COMMENT '执行结果',
    `args_str`       text                         DEFAULT NULL COMMENT '执行方法参数',
    `args_type`      tinyint             NOT NULL DEFAULT 1 COMMENT '参数类型 ',
    `ext_attrs`      varchar(256)        NULL     DEFAULT '' COMMENT '扩展字段',
    `create_dt`      datetime            NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_dt`      datetime            NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',
    PRIMARY KEY (`id`),
    KEY `idx_task_batch_id_task_status` (`task_batch_id`, `task_status`),
    KEY `idx_create_dt` (`create_dt`),
    KEY `idx_namespace_id_group_name` (`namespace_id`, `group_name`)
) ENGINE = InnoDB
  AUTO_INCREMENT = 0
  DEFAULT CHARSET = utf8mb4 COMMENT ='任务实例';

CREATE TABLE `sj_job_task_batch`
(
    `id`                      bigint(20) unsigned NOT NULL AUTO_INCREMENT COMMENT '主键',
    `namespace_id`            varchar(64)         NOT NULL DEFAULT '764d604ec6fc45f68cd92514c40e9e1a' COMMENT '命名空间id',
    `group_name`              varchar(64)         NOT NULL COMMENT '组名称',
    `job_id`                  bigint(20)          NOT NULL COMMENT '任务id',
    `workflow_node_id`        bigint(20)          NOT NULL DEFAULT 0 COMMENT '工作流节点id',
    `parent_workflow_node_id` bigint(20)          NOT NULL DEFAULT 0 COMMENT '工作流任务父批次id',
    `workflow_task_batch_id`  bigint(20)          NOT NULL DEFAULT 0 COMMENT '工作流任务批次id',
    `task_batch_status`       tinyint(4)          NOT NULL DEFAULT 0 COMMENT '任务批次状态 0、失败 1、成功',
    `operation_reason`        tinyint(4)          NOT NULL DEFAULT 0 COMMENT '操作原因',
    `execution_at`            bigint(13)          NOT NULL DEFAULT 0 COMMENT '任务执行时间',
    `system_task_type`        tinyint(4)          NOT NULL DEFAULT 3 COMMENT '任务类型 3、JOB任务 4、WORKFLOW任务',
    `parent_id`               varchar(64)         NOT NULL DEFAULT '' COMMENT '父节点',
    `ext_attrs`               varchar(256)        NULL     DEFAULT '' COMMENT '扩展字段',
    `deleted`                 tinyint(4)          NOT NULL DEFAULT 0 COMMENT '逻辑删除 1、删除',
    `create_dt`               datetime            NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_dt`               datetime            NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',
    PRIMARY KEY (`id`),
    KEY `idx_job_id_task_batch_status` (`job_id`, `task_batch_status`),
    KEY `idx_create_dt` (`create_dt`),
    KEY `idx_namespace_id_group_name` (`namespace_id`, `group_name`),
    KEY `idx_workflow_task_batch_id_workflow_node_id` (`workflow_task_batch_id`, `workflow_node_id`)
) ENGINE = InnoDB
  AUTO_INCREMENT = 0
  DEFAULT CHARSET = utf8mb4 COMMENT ='任务批次';

CREATE TABLE `sj_job_summary`
(
    `id`               bigint unsigned NOT NULL AUTO_INCREMENT COMMENT '主键',
    `namespace_id`     VARCHAR(64)     NOT NULL DEFAULT '764d604ec6fc45f68cd92514c40e9e1a' COMMENT '命名空间id',
    `group_name`       VARCHAR(64)     NOT NULL DEFAULT '' COMMENT '组名称',
    `business_id`      bigint          NOT NULL COMMENT '业务id (job_id或workflow_id)',
    `system_task_type` tinyint(4)      NOT NULL DEFAULT 3 COMMENT '任务类型 3、JOB任务 4、WORKFLOW任务',
    `trigger_at`       datetime        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '统计时间',
    `success_num`      int             NOT NULL DEFAULT 0 COMMENT '执行成功-日志数量',
    `fail_num`         int             NOT NULL DEFAULT 0 COMMENT '执行失败-日志数量',
    `fail_reason`      varchar(512)    NOT NULL DEFAULT '' COMMENT '失败原因',
    `stop_num`         int             NOT NULL DEFAULT 0 COMMENT '执行失败-日志数量',
    `stop_reason`      varchar(512)    NOT NULL DEFAULT '' COMMENT '失败原因',
    `cancel_num`       int             NOT NULL DEFAULT 0 COMMENT '执行失败-日志数量',
    `cancel_reason`    varchar(512)    NOT NULL DEFAULT '' COMMENT '失败原因',
    `create_dt`        datetime        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_dt`        datetime        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',
    PRIMARY KEY (`id`),
    KEY `idx_namespace_id_group_name_business_id` (`namespace_id`, `group_name`, business_id),
    UNIQUE KEY `uk_trigger_at_system_task_type_business_id` (`trigger_at`, `system_task_type`, `business_id`) USING BTREE
) ENGINE = InnoDB
  AUTO_INCREMENT = 1
  DEFAULT CHARSET = utf8mb4 COMMENT ='DashBoard_Job';

CREATE TABLE `sj_retry_summary`
(
    `id`            bigint unsigned NOT NULL AUTO_INCREMENT COMMENT '主键',
    `namespace_id`  VARCHAR(64)     NOT NULL DEFAULT '764d604ec6fc45f68cd92514c40e9e1a' COMMENT '命名空间id',
    `group_name`    VARCHAR(64)     NOT NULL DEFAULT '' COMMENT '组名称',
    `scene_name`    VARCHAR(64)     NOT NULL DEFAULT '' COMMENT '场景名称',
    `trigger_at`    datetime        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '统计时间',
    `running_num`   int             NOT NULL DEFAULT 0 COMMENT '重试中-日志数量',
    `finish_num`    int             NOT NULL DEFAULT 0 COMMENT '重试完成-日志数量',
    `max_count_num` int             NOT NULL DEFAULT 0 COMMENT '重试到达最大次数-日志数量',
    `suspend_num`   int             NOT NULL DEFAULT 0 COMMENT '暂停重试-日志数量',
    `create_dt`     datetime        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_dt`     datetime        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',
    PRIMARY KEY (`id`),
    KEY `idx_trigger_at` (`trigger_at`),
    UNIQUE KEY `uk_scene_name_trigger_at` (`namespace_id`, `group_name`, `scene_name`, `trigger_at`) USING BTREE
) ENGINE = InnoDB
  AUTO_INCREMENT = 1
  DEFAULT CHARSET = utf8mb4 COMMENT ='DashBoard_Retry';

CREATE TABLE `sj_workflow`
(
    `id`               bigint(20) unsigned NOT NULL AUTO_INCREMENT COMMENT '主键',
    `workflow_name`    varchar(64)         NOT NULL COMMENT '工作流名称',
    `namespace_id`     varchar(64)         NOT NULL DEFAULT '764d604ec6fc45f68cd92514c40e9e1a' COMMENT '命名空间id',
    `biz_id`           varchar(64)         NOT NULL COMMENT '业务ID',
    `group_name`       varchar(64)         NOT NULL COMMENT '组名称',
    `workflow_status`  tinyint(4)          NOT NULL DEFAULT 1 COMMENT '工作流状态 0、关闭、1、开启',
    `trigger_type`     tinyint(4)          NOT NULL COMMENT '触发类型 1.CRON 表达式 2. 固定时间',
    `trigger_interval` varchar(255)        NOT NULL COMMENT '间隔时长',
    `next_trigger_at`  bigint              NOT NULL COMMENT '下次触发时间',
    `block_strategy`   tinyint(4)          NOT NULL DEFAULT 1 COMMENT '阻塞策略 1、丢弃 2、覆盖 3、并行',
    `executor_timeout` int(11)             NOT NULL DEFAULT 0 COMMENT '任务执行超时时间，单位秒',
    `description`      varchar(256)        NOT NULL DEFAULT '' COMMENT '描述',
    `flow_info`        text                         DEFAULT NULL COMMENT '流程信息',
    `wf_context`       text                         DEFAULT NULL COMMENT '上下文',
    `notify_ids`       varchar(128)        NOT NULL DEFAULT '' COMMENT '通知告警场景配置id列表',
    `bucket_index`     int(11)             NOT NULL DEFAULT 0 COMMENT 'bucket',
    `version`          int(11)             NOT NULL COMMENT '版本号',
    `owner_id`         bigint(20)          NULL     DEFAULT NULL COMMENT '负责人id',
    `ext_attrs`        varchar(256)        NULL     DEFAULT '' COMMENT '扩展字段',
    `deleted`          tinyint(4)          NOT NULL DEFAULT 0 COMMENT '逻辑删除 1、删除',
    `create_dt`        datetime            NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_dt`        datetime            NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',
    PRIMARY KEY (`id`),
    KEY `idx_create_dt` (`create_dt`),
    KEY `idx_namespace_id_group_name` (`namespace_id`, `group_name`),
    UNIQUE KEY `uk_sj_workflow_01` (`namespace_id`, `biz_id`)
) ENGINE = InnoDB
  AUTO_INCREMENT = 0
  DEFAULT CHARSET = utf8mb4 COMMENT ='工作流';

CREATE TABLE `sj_workflow_node`
(
    `id`                   bigint(20) unsigned NOT NULL AUTO_INCREMENT COMMENT '主键',
    `namespace_id`         varchar(64)         NOT NULL DEFAULT '764d604ec6fc45f68cd92514c40e9e1a' COMMENT '命名空间id',
    `node_name`            varchar(64)         NOT NULL COMMENT '节点名称',
    `group_name`           varchar(64)         NOT NULL COMMENT '组名称',
    `job_id`               bigint(20)          NOT NULL COMMENT '任务信息id',
    `workflow_id`          bigint(20)          NOT NULL COMMENT '工作流ID',
    `node_type`            tinyint(4)          NOT NULL DEFAULT 1 COMMENT '1、任务节点 2、条件节点',
    `expression_type`      tinyint(4)          NOT NULL DEFAULT 0 COMMENT '1、SpEl、2、Aviator 3、QL',
    `fail_strategy`        tinyint(4)          NOT NULL DEFAULT 1 COMMENT '失败策略 1、跳过 2、阻塞',
    `workflow_node_status` tinyint(4)          NOT NULL DEFAULT 1 COMMENT '工作流节点状态 0、关闭、1、开启',
    `priority_level`       int(11)             NOT NULL DEFAULT 1 COMMENT '优先级',
    `node_info`            text                         DEFAULT NULL COMMENT '节点信息 ',
    `version`              int(11)             NOT NULL COMMENT '版本号',
    `ext_attrs`            varchar(256)        NULL     DEFAULT '' COMMENT '扩展字段',
    `deleted`              tinyint(4)          NOT NULL DEFAULT 0 COMMENT '逻辑删除 1、删除',
    `create_dt`            datetime            NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_dt`            datetime            NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',
    PRIMARY KEY (`id`),
    KEY `idx_create_dt` (`create_dt`),
    KEY `idx_namespace_id_group_name` (`namespace_id`, `group_name`)
) ENGINE = InnoDB
  AUTO_INCREMENT = 0
  DEFAULT CHARSET = utf8mb4 COMMENT ='工作流节点';

CREATE TABLE `sj_workflow_task_batch`
(
    `id`                bigint(20) unsigned NOT NULL AUTO_INCREMENT COMMENT '主键',
    `namespace_id`      varchar(64)         NOT NULL DEFAULT '764d604ec6fc45f68cd92514c40e9e1a' COMMENT '命名空间id',
    `group_name`        varchar(64)         NOT NULL COMMENT '组名称',
    `workflow_id`       bigint(20)          NOT NULL COMMENT '工作流任务id',
    `task_batch_status` tinyint(4)          NOT NULL DEFAULT 0 COMMENT '任务批次状态 0、失败 1、成功',
    `operation_reason`  tinyint(4)          NOT NULL DEFAULT 0 COMMENT '操作原因',
    `flow_info`         text                         DEFAULT NULL COMMENT '流程信息',
    `wf_context`        text                         DEFAULT NULL COMMENT '全局上下文',
    `execution_at`      bigint(13)          NOT NULL DEFAULT 0 COMMENT '任务执行时间',
    `ext_attrs`         varchar(256)        NULL     DEFAULT '' COMMENT '扩展字段',
    `version`           int(11)             NOT NULL DEFAULT 1 COMMENT '版本号',
    `deleted`           tinyint(4)          NOT NULL DEFAULT 0 COMMENT '逻辑删除 1、删除',
    `create_dt`         datetime            NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_dt`         datetime            NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',
    PRIMARY KEY (`id`),
    KEY `idx_job_id_task_batch_status` (`workflow_id`, `task_batch_status`),
    KEY `idx_create_dt` (`create_dt`),
    KEY `idx_namespace_id_group_name` (`namespace_id`, `group_name`)
) ENGINE = InnoDB
  AUTO_INCREMENT = 0
  DEFAULT CHARSET = utf8mb4 COMMENT ='工作流批次';

CREATE TABLE `sj_job_executor`
(
    `id`            bigint(20) unsigned NOT NULL AUTO_INCREMENT COMMENT '主键',
    `namespace_id`  varchar(64)         NOT NULL DEFAULT '764d604ec6fc45f68cd92514c40e9e1a' COMMENT '命名空间id',
    `group_name`    varchar(64)         NOT NULL COMMENT '组名称',
    `executor_info` varchar(256)        NOT NULL COMMENT '任务执行器名称',
    `executor_type` varchar(3)          NOT NULL COMMENT '1:java 2:python 3:go',
    `create_dt`     datetime            NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_dt`     datetime            NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',
    PRIMARY KEY (`id`),
    KEY `idx_namespace_id_group_name` (`namespace_id`, `group_name`),
    KEY `idx_create_dt` (`create_dt`)
) ENGINE = InnoDB
  AUTO_INCREMENT = 0
  DEFAULT CHARSET = utf8mb4 COMMENT ='任务执行器信息';


-- ===== Warm-Flow =====
-- ----------------------------
-- 0、warm-flow-all.sql，地址：https://gitee.com/dromara/warm-flow/blob/master/sql/mysql/warm-flow-all.sql
-- ----------------------------
CREATE TABLE `flow_definition`
(
    `id`              bigint          NOT NULL COMMENT '主键id',
    `flow_code`       varchar(40)     NOT NULL COMMENT '流程编码',
    `flow_name`       varchar(100)    NOT NULL COMMENT '流程名称',
    `model_value`     varchar(40)     NOT NULL DEFAULT 'CLASSICS' COMMENT '设计器模型（CLASSICS经典模型 MIMIC仿钉钉模型）',
    `category`        varchar(100)             DEFAULT NULL COMMENT '流程类别',
    `version`         varchar(20)     NOT NULL COMMENT '流程版本',
    `is_publish`      tinyint(1)      NOT NULL DEFAULT '0' COMMENT '是否发布（0未发布 1已发布 9失效）',
    `form_custom`     char(1)                  DEFAULT 'N' COMMENT '审批表单是否自定义（Y是 N否）',
    `form_path`       varchar(100)             DEFAULT NULL COMMENT '审批表单路径',
    `activity_status` tinyint(1)      NOT NULL DEFAULT '1' COMMENT '流程激活状态（0挂起 1激活）',
    `listener_type`   varchar(100)             DEFAULT NULL COMMENT '监听器类型',
    `listener_path`   varchar(400)             DEFAULT NULL COMMENT '监听器路径',
    `ext`             varchar(500)             DEFAULT NULL COMMENT '业务详情 存业务表对象json字符串',
    `def_config`      text                     COMMENT '流程定义配置（自动审批等引擎配置与自定义扩展属性json）',
    `create_time`     datetime                 DEFAULT NULL COMMENT '创建时间',
    `create_by`       varchar(64)          DEFAULT '' COMMENT '创建人',
    `update_time`     datetime                 DEFAULT NULL COMMENT '更新时间',
    `update_by`       varchar(64)          DEFAULT '' COMMENT '更新人',
    `del_flag`        char(1)                  DEFAULT '0' COMMENT '删除标志',
    `tenant_id`       varchar(40)              DEFAULT NULL COMMENT '租户id',
    PRIMARY KEY (`id`) USING BTREE
) ENGINE = InnoDB COMMENT ='流程定义表';

CREATE TABLE `flow_node`
(
    `id`              bigint        NOT NULL COMMENT '主键id',
    `node_type`       tinyint(1)      NOT NULL COMMENT '节点类型（0开始节点 1中间节点 2结束节点 3互斥网关 4并行网关）',
    `definition_id`   bigint          NOT NULL COMMENT '流程定义id',
    `node_code`       varchar(100)    NOT NULL COMMENT '流程节点编码',
    `node_name`       varchar(100)  DEFAULT NULL COMMENT '流程节点名称',
    `permission_flag` varchar(200)  DEFAULT NULL COMMENT '权限标识（权限类型:权限标识，可以多个，用@@隔开)',
    `node_ratio`      varchar(200)  DEFAULT NULL COMMENT '流程签署比例值',
    `coordinate`      varchar(100)  DEFAULT NULL COMMENT '坐标',
    `any_node_skip`   varchar(100)  DEFAULT NULL COMMENT '任意结点跳转',
    `listener_type`   varchar(100)  DEFAULT NULL COMMENT '监听器类型',
    `listener_path`   varchar(400)  DEFAULT NULL COMMENT '监听器路径',
    `form_custom`     char(1)       DEFAULT 'N' COMMENT '审批表单是否自定义（Y是 N否）',
    `form_path`       varchar(100)  DEFAULT NULL COMMENT '审批表单路径',
    `create_time`     datetime      DEFAULT NULL COMMENT '创建时间',
    `create_by`       varchar(64)          DEFAULT '' COMMENT '创建人',
    `update_time`     datetime      DEFAULT NULL COMMENT '更新时间',
    `update_by`       varchar(64)          DEFAULT '' COMMENT '更新人',
    `ext`             text          COMMENT '节点扩展属性',
    `node_config`     text          COMMENT '节点配置（服务任务、事件等引擎节点配置json）',
    `event_type`      varchar(40)   DEFAULT NULL COMMENT '事件类型（MESSAGE_START TIMER_START TIMER_CATCH MESSAGE_CATCH MESSAGE_THROW TIMER_BOUNDARY MESSAGE_BOUNDARY ERROR_CATCH ERROR_BOUNDARY TERMINATE_END MESSAGE_END）',
    `event_name`      varchar(100)  DEFAULT NULL COMMENT '事件名称（消息事件使用）',
    `attached_to_node_code` varchar(100) DEFAULT NULL COMMENT '边界事件附着的任务节点编码',
    `interrupting`    tinyint(1)    DEFAULT NULL COMMENT '边界事件是否中断型',
    `del_flag`        char(1)       DEFAULT '0' COMMENT '删除标志',
    `tenant_id`       varchar(40)   DEFAULT NULL COMMENT '租户id',
    PRIMARY KEY (`id`) USING BTREE
) ENGINE = InnoDB COMMENT ='流程节点表';

CREATE TABLE `flow_skip`
(
    `id`             bigint       NOT NULL COMMENT '主键id',
    `definition_id`  bigint          NOT NULL COMMENT '流程定义id',
    `now_node_code`  varchar(100)    NOT NULL COMMENT '当前流程节点的编码',
    `now_node_type`  tinyint(1)   DEFAULT NULL COMMENT '当前节点类型（0开始节点 1中间节点 2结束节点 3互斥网关 4并行网关）',
    `next_node_code` varchar(100)    NOT NULL COMMENT '下一个流程节点的编码',
    `next_node_type` tinyint(1)   DEFAULT NULL COMMENT '下一个节点类型（0开始节点 1中间节点 2结束节点 3互斥网关 4并行网关）',
    `skip_name`      varchar(100) DEFAULT NULL COMMENT '跳转名称',
    `skip_type`      varchar(40)  DEFAULT NULL COMMENT '跳转类型（PASS审批通过 REJECT退回）',
    `skip_condition` varchar(200) DEFAULT NULL COMMENT '跳转条件',
    `coordinate`     varchar(100) DEFAULT NULL COMMENT '坐标',
    `create_time`    datetime     DEFAULT NULL COMMENT '创建时间',
    `create_by`       varchar(64)          DEFAULT '' COMMENT '创建人',
    `update_time`    datetime     DEFAULT NULL COMMENT '更新时间',
    `update_by`       varchar(64)          DEFAULT '' COMMENT '更新人',
    `del_flag`       char(1)      DEFAULT '0' COMMENT '删除标志',
    `tenant_id`      varchar(40)  DEFAULT NULL COMMENT '租户id',
    PRIMARY KEY (`id`) USING BTREE
) ENGINE = InnoDB COMMENT ='节点跳转关联表';

CREATE TABLE `flow_instance`
(
    `id`              bigint      NOT NULL COMMENT '主键id',
    `definition_id`   bigint      NOT NULL COMMENT '对应flow_definition表的id',
    `business_id`     varchar(40) NOT NULL COMMENT '业务id',
    `node_type`       tinyint(1)  NOT NULL COMMENT '节点类型（0开始节点 1中间节点 2结束节点 3互斥网关 4并行网关）',
    `node_code`       varchar(100) NOT NULL COMMENT '流程节点编码',
    `node_name`       varchar(100)         DEFAULT NULL COMMENT '流程节点名称',
    `variable`        text COMMENT '任务变量',
    `flow_status`     varchar(20) NOT NULL COMMENT '实例状态（draft待提交 waiting审批中 termination终止 invalid作废 cancel撤销 finish已完成 back已退回 restart重启）',
    `activity_status` tinyint(1)  NOT NULL DEFAULT '1' COMMENT '流程激活状态（0挂起 1激活）',
    `def_json`        text COMMENT '流程定义json',
    `create_time`     datetime             DEFAULT NULL COMMENT '创建时间',
    `create_by`       varchar(64)          DEFAULT '' COMMENT '创建人',
    `update_time`     datetime             DEFAULT NULL COMMENT '更新时间',
    `update_by`       varchar(64)          DEFAULT '' COMMENT '更新人',
    `ext`             varchar(500)         DEFAULT NULL COMMENT '扩展字段，预留给业务系统使用',
    `del_flag`        char(1)              DEFAULT '0' COMMENT '删除标志',
    `tenant_id`       varchar(40)          DEFAULT NULL COMMENT '租户id',
    PRIMARY KEY (`id`) USING BTREE
) ENGINE = InnoDB COMMENT ='流程实例表';

CREATE TABLE `flow_task`
(
    `id`            bigint       NOT NULL COMMENT '主键id',
    `definition_id` bigint       NOT NULL COMMENT '对应flow_definition表的id',
    `instance_id`   bigint       NOT NULL COMMENT '对应flow_instance表的id',
    `node_code`     varchar(100) NOT NULL COMMENT '节点编码',
    `node_name`     varchar(100) DEFAULT NULL COMMENT '节点名称',
    `node_type`     tinyint(1)   NOT NULL COMMENT '节点类型（0开始节点 1中间节点 2结束节点 3互斥网关 4并行网关）',
    `flow_status`   varchar(20)  NOT NULL COMMENT '任务状态（pending待审批 pass通过 auto_pass自动审批 back退回 invalid失效 take_back拿回 copy抄送；任务结果，勿套用实例状态编码）',
    `form_custom`   char(1)      DEFAULT 'N' COMMENT '审批表单是否自定义（Y是 N否）',
    `form_path`     varchar(100) DEFAULT NULL COMMENT '审批表单路径',
    `create_time`   datetime     DEFAULT NULL COMMENT '创建时间',
    `create_by`       varchar(64)          DEFAULT '' COMMENT '创建人',
    `update_time`   datetime     DEFAULT NULL COMMENT '更新时间',
    `update_by`       varchar(64)          DEFAULT '' COMMENT '更新人',
    `del_flag`      char(1)      DEFAULT '0' COMMENT '删除标志',
    `tenant_id`     varchar(40)  DEFAULT NULL COMMENT '租户id',
    PRIMARY KEY (`id`) USING BTREE
) ENGINE = InnoDB COMMENT ='待办任务表';

CREATE TABLE `flow_his_task`
(
    `id`               bigint(20)                   NOT NULL COMMENT '主键id',
    `definition_id`    bigint(20)                   NOT NULL COMMENT '对应flow_definition表的id',
    `instance_id`      bigint(20)                   NOT NULL COMMENT '对应flow_instance表的id',
    `task_id`          bigint(20)                   NOT NULL COMMENT '对应flow_task表的id',
    `node_code`        varchar(100)                 DEFAULT NULL COMMENT '开始节点编码',
    `node_name`        varchar(100)                 DEFAULT NULL COMMENT '开始节点名称',
    `node_type`        tinyint(1)                   DEFAULT NULL COMMENT '开始节点类型（0开始节点 1中间节点 2结束节点 3互斥网关 4并行网关）',
    `target_node_code` varchar(200)                 DEFAULT NULL COMMENT '目标节点编码',
    `target_node_name` varchar(200)                 DEFAULT NULL COMMENT '结束节点名称',
    `approver`         varchar(40)                  DEFAULT NULL COMMENT '审批人',
    `cooperate_type`   varchar(20)                  NOT NULL DEFAULT 'none' COMMENT '协作方式（none无 transfer转办 delegate委派 add_signer加签 remove_signer减签；行为维度，抄送/会签/票签不落此列，结果见 flow_status）',
    `collaborator`     varchar(500)                 DEFAULT NULL COMMENT '协作人',
    `skip_type`        varchar(10)                  NOT NULL COMMENT '流转类型（PASS通过 REJECT退回 NONE无动作）',
    `flow_status`      varchar(20)                  NOT NULL COMMENT '任务状态（pending待审批 pass通过 auto_pass自动审批 back退回 invalid失效 take_back拿回 copy抄送；任务结果，勿套用实例状态编码，唯一例外是撤回归档写 cancel）',
    `form_custom`      char(1)                      DEFAULT 'N' COMMENT '审批表单是否自定义（Y是 N否）',
    `form_path`        varchar(100)                 DEFAULT NULL COMMENT '审批表单路径',
    `message`          varchar(500)                 DEFAULT NULL COMMENT '审批意见',
    `variable`         TEXT                         DEFAULT NULL COMMENT '任务变量',
    `ext`              TEXT                         DEFAULT NULL COMMENT '业务详情 存业务表对象json字符串',
    `node_config`      TEXT                         DEFAULT NULL COMMENT '节点配置（服务任务等引擎配置与自定义扩展属性json）',
    `create_time`      datetime                     DEFAULT NULL COMMENT '任务开始时间',
    `update_time`      datetime                     DEFAULT NULL COMMENT '审批完成时间',
    `del_flag`         char(1)                      DEFAULT '0' COMMENT '删除标志',
    `tenant_id`        varchar(40)                  DEFAULT NULL COMMENT '租户id',
    PRIMARY KEY (`id`) USING BTREE
) ENGINE = InnoDB COMMENT ='历史任务记录表';


CREATE TABLE `flow_user`
(
    `id`           bigint      NOT NULL COMMENT '主键id',
    `type`         char(1)         NOT NULL COMMENT '人员类型（1待办任务的审批人权限 2待办任务的转办人权限 3待办任务的委托人权限 4待办任务的抄送人）',
    `processed_by` varchar(80) DEFAULT NULL COMMENT '权限人',
    `associated`   bigint          NOT NULL COMMENT '关联id（待办任务id；抄送人记录为 flow_his_task.id）',
    `create_time`  datetime    DEFAULT NULL COMMENT '创建时间',
    `create_by`    varchar(80) DEFAULT NULL COMMENT '创建人',
    `update_time`  datetime    DEFAULT NULL COMMENT '更新时间',
    `update_by`       varchar(64)          DEFAULT '' COMMENT '创建人',
    `del_flag`     char(1)     DEFAULT '0' COMMENT '删除标志',
    `tenant_id`    varchar(40) DEFAULT NULL COMMENT '租户id',
    PRIMARY KEY (`id`) USING BTREE,
    KEY `user_processed_type` (`processed_by`, `type`),
    KEY `user_associated` (`associated`) USING BTREE
) ENGINE = InnoDB COMMENT ='流程用户表';

-- 事件等待表：定时 / 消息等需要“等待”的事件统一落在此表，状态独立于 flow_status。
-- 事件能力默认关闭（warm-flow.timer-enabled=false），未开启时引擎不扫描本表。
CREATE TABLE `flow_event_wait`
(
    `id`               bigint       NOT NULL COMMENT '主键id',
    `tenant_id`        varchar(40)  DEFAULT NULL COMMENT '租户id',
    `del_flag`         char(1)      DEFAULT '0' COMMENT '删除标志',
    `definition_id`    bigint       DEFAULT NULL COMMENT '流程定义id（定时启动事件必须有）',
    `instance_id`      bigint       DEFAULT NULL COMMENT '流程实例id（实例等待事件必须有）',
    `node_code`        varchar(100) DEFAULT NULL COMMENT '事件节点编码（定位沿用 definition_id + node_code）',
    `event_type`       varchar(40)  NOT NULL COMMENT '事件类型（MESSAGE_START TIMER_START TIMER_CATCH MESSAGE_CATCH MESSAGE_THROW TIMER_BOUNDARY MESSAGE_BOUNDARY ERROR_CATCH ERROR_BOUNDARY TERMINATE_END MESSAGE_END）',
    `event_name`       varchar(100) DEFAULT NULL COMMENT '事件名称（消息事件使用）',
    `attached_task_id` bigint       DEFAULT NULL COMMENT '边界事件关联的待办任务id',
    `trigger_type`     varchar(40)  DEFAULT NULL COMMENT '触发策略类型（AFTER FIXED POINT_IN_TIME）',
    `trigger_interval` varchar(100) DEFAULT NULL COMMENT '触发策略原始配置',
    `next_trigger_at`  datetime     DEFAULT NULL COMMENT '下次触发时间',
    `timezone`         varchar(40)  DEFAULT NULL COMMENT '定时触发使用的时区',
    `repeat_count`     int          DEFAULT NULL COMMENT '已触发次数',
    `max_repeat_count` int          DEFAULT NULL COMMENT '最大触发次数',
    `status`           varchar(20)  NOT NULL COMMENT '等待状态（WAITING RUNNING CANCELLED RETRY DEAD）',
    `retry_count`      int          DEFAULT NULL COMMENT '已重试次数',
    `max_retry_count`  int          DEFAULT NULL COMMENT '最大重试次数',
    `retry_at`         datetime     DEFAULT NULL COMMENT '下次重试时间',
    `lock_owner`       varchar(64)  DEFAULT NULL COMMENT '抢占持有者标识',
    `lock_until`       datetime     DEFAULT NULL COMMENT '抢占租约到期时间',
    `version`          int          DEFAULT NULL COMMENT '乐观锁版本号',
    `payload`          text         COMMENT '消息事件接收的业务载荷',
    `last_error`       varchar(500) DEFAULT NULL COMMENT '最近一次失败原因摘要',
    `create_time`      datetime     DEFAULT NULL COMMENT '创建时间',
    `update_time`      datetime     DEFAULT NULL COMMENT '更新时间',
    PRIMARY KEY (`id`) USING BTREE,
    KEY `event_wait_status_next` (`status`, `next_trigger_at`, `id`) USING BTREE,
    KEY `event_wait_status_retry` (`status`, `retry_at`, `id`) USING BTREE,
    KEY `event_wait_tenant_status_next` (`tenant_id`, `status`, `next_trigger_at`, `id`) USING BTREE,
    KEY `event_wait_tenant_status_retry` (`tenant_id`, `status`, `retry_at`, `id`) USING BTREE,
    KEY `event_wait_instance_task` (`instance_id`, `attached_task_id`) USING BTREE,
    KEY `event_wait_name_instance_status` (`event_name`, `instance_id`, `status`) USING BTREE,
    KEY `event_wait_def_node_status` (`definition_id`, `node_code`, `status`) USING BTREE
) ENGINE = InnoDB COMMENT ='事件等待表';

-- ----------------------------
-- 流程分类表
-- ----------------------------
create table flow_category
(
    category_id   bigint(20)  not null comment '流程分类ID',
    parent_id     bigint(20)   default 0 comment '父流程分类id',
    ancestors     varchar(500) default '' comment '祖级列表',
    category_name varchar(30) not null comment '流程分类名称',
    order_num     int(4)       default 0 comment '显示顺序',
    del_flag      char(1)      default '0' comment '删除标志（0代表存在 1代表删除）',
    create_dept   bigint(20)  null comment '创建部门',
    create_by     bigint(20)  null comment '创建者',
    create_time   datetime    null comment '创建时间',
    update_by     bigint(20)  null comment '更新者',
    update_time   datetime    null comment '更新时间',
    primary key (category_id)
) engine = innodb comment = '流程分类';

INSERT INTO flow_category values (1762300000000000100, 0, '0', 'OA审批', 0, '0', 1761000000000000103, 1761100000000000001, sysdate(), null, null);
INSERT INTO flow_category values (1762300000000000101, 1762300000000000100, '0,1762300000000000100', '假勤管理', 0, '0', 1761000000000000103, 1761100000000000001, sysdate(), null, null);
INSERT INTO flow_category values (1762300000000000102, 1762300000000000100, '0,1762300000000000100', '人事管理', 1, '0', 1761000000000000103, 1761100000000000001, sysdate(), null, null);
INSERT INTO flow_category values (1762300000000000103, 1762300000000000101, '0,1762300000000000100,1762300000000000101', '请假', 0, '0', 1761000000000000103, 1761100000000000001, sysdate(), null, null);
INSERT INTO flow_category values (1762300000000000104, 1762300000000000101, '0,1762300000000000100,1762300000000000101', '出差', 1, '0', 1761000000000000103, 1761100000000000001, sysdate(), null, null);
INSERT INTO flow_category values (1762300000000000105, 1762300000000000101, '0,1762300000000000100,1762300000000000101', '加班', 2, '0', 1761000000000000103, 1761100000000000001, sysdate(), null, null);
INSERT INTO flow_category values (1762300000000000106, 1762300000000000101, '0,1762300000000000100,1762300000000000101', '换班', 3, '0', 1761000000000000103, 1761100000000000001, sysdate(), null, null);
INSERT INTO flow_category values (1762300000000000107, 1762300000000000101, '0,1762300000000000100,1762300000000000101', '外出', 4, '0', 1761000000000000103, 1761100000000000001, sysdate(), null, null);
INSERT INTO flow_category values (1762300000000000108, 1762300000000000102, '0,1762300000000000100,1762300000000000102', '转正', 1, '0', 1761000000000000103, 1761100000000000001, sysdate(), null, null);
INSERT INTO flow_category values (1762300000000000109, 1762300000000000102, '0,1762300000000000100,1762300000000000102', '离职', 2, '0', 1761000000000000103, 1761100000000000001, sysdate(), null, null);

-- ----------------------------
-- 流程spel表达式定义表
-- ----------------------------

CREATE TABLE flow_spel (
    id bigint(20) NOT NULL COMMENT '主键id',
    component_name varchar(255) DEFAULT NULL COMMENT '组件名称',
    method_name varchar(255) DEFAULT NULL COMMENT '方法名',
    method_params varchar(255) DEFAULT NULL COMMENT '参数',
    view_spel varchar(255) DEFAULT NULL COMMENT '预览spel表达式',
    remark varchar(255) DEFAULT NULL COMMENT '备注',
    status char(1) DEFAULT '0' COMMENT '状态（0正常 1停用）',
    del_flag char(1) DEFAULT '0' COMMENT '删除标志',
    create_dept bigint(20) DEFAULT NULL COMMENT '创建部门',
    create_by bigint(20) DEFAULT NULL COMMENT '创建者',
    create_time datetime DEFAULT NULL COMMENT '创建时间',
    update_by bigint(20) DEFAULT NULL COMMENT '更新者',
    update_time datetime DEFAULT NULL COMMENT '更新时间',
    PRIMARY KEY (id)
) ENGINE = InnoDB COMMENT='流程spel表达式定义表';

INSERT INTO flow_spel VALUES (1762400000000000001, 'spelRuleComponent', 'selectDeptLeaderById', 'initiatorDeptId', '#{@spelRuleComponent.selectDeptLeaderById(#initiatorDeptId)}', '根据部门id获取部门负责人', '0', '0', 1761000000000000103, 1761100000000000001, sysdate(), 1761100000000000001, sysdate());
INSERT INTO flow_spel VALUES (1762400000000000002, NULL, NULL, 'initiator', '${initiator}', '流程发起人', '0', '0', 1761000000000000103, 1761100000000000001, sysdate(), 1761100000000000001, sysdate());

-- ----------------------------
-- 流程实例业务扩展表
-- ----------------------------

create table flow_instance_biz_ext (
    id             bigint                       not null comment '主键id',
    create_dept    bigint                       null comment '创建部门',
    create_by      bigint                       null comment '创建者',
    create_time    datetime                     null comment '创建时间',
    update_by      bigint                       null comment '更新者',
    update_time    datetime                     null comment '更新时间',
    business_code  varchar(255)                 null comment '业务编码',
    business_title varchar(1000)                null comment '业务标题',
    del_flag       char        default '0'      null comment '删除标志（0代表存在 1代表删除）',
    instance_id    bigint                       null comment '流程实例Id',
    business_id    varchar(255)                 null comment '业务Id',
    PRIMARY KEY (id)
)  ENGINE = InnoDB COMMENT '流程实例业务扩展表';

-- ----------------------------
-- 请假单信息
-- ----------------------------

create table test_leave
(
    id          bigint(20)   not null comment 'id',
    apply_code  varchar(50)  not null comment '申请编号',
    leave_type  varchar(255) not null comment '请假类型',
    start_date  datetime     not null comment '开始时间',
    end_date    datetime     not null comment '结束时间',
    leave_days  int(10)      not null comment '请假天数',
    remark      varchar(255) null comment '请假原因',
    status      varchar(255) null comment '状态',
    create_dept bigint       null comment '创建部门',
    create_by   bigint       null comment '创建者',
    create_time datetime     null comment '创建时间',
    update_by   bigint       null comment '更新者',
    update_time datetime     null comment '更新时间',
    PRIMARY KEY (id) USING BTREE
) ENGINE = InnoDB COMMENT = '请假申请表';

insert into sys_menu values (1761400000000011616, '工作流', 0, 6, 'workflow', '', '', 'N', 'Y', 'M', '0', '0', '', 'workflow', '', '', 1761000000000000103, 1761100000000000001, sysdate(), NULL, NULL, '');
insert into sys_menu values (1761400000000011618, '我的任务', 0, 7, 'task', '', '', 'N', 'Y', 'M', '0', '0', '', 'my-task', '', '', 1761000000000000103, 1761100000000000001, sysdate(), NULL, NULL, '');
insert into sys_menu values (1761400000000011619, '我的待办', 1761400000000011618, 2, 'taskWaiting', 'workflow/task/taskWaiting', '', 'N', 'N', 'C', '0', '0', '', 'waiting', '', '', 1761000000000000103, 1761100000000000001, sysdate(), NULL, NULL, '');
insert into sys_menu values (1761400000000011632, '我的已办', 1761400000000011618, 3, 'taskFinish', 'workflow/task/taskFinish', '', 'N', 'N', 'C', '0', '0', '', 'finish', '', '', 1761000000000000103, 1761100000000000001, sysdate(), NULL, NULL, '');
insert into sys_menu values (1761400000000011633, '我的抄送', 1761400000000011618, 4, 'taskCopyList', 'workflow/task/taskCopyList', '', 'N', 'N', 'C', '0', '0', '', 'my-copy', '', '', 1761000000000000103, 1761100000000000001, sysdate(), NULL, NULL, '');
insert into sys_menu values (1761400000000011620, '流程定义', 1761400000000011616, 3, 'processDefinition', 'workflow/processDefinition/index', '', 'N', 'N', 'C', '0', '0', 'workflow:definition:list', 'process-definition', '', '', 1761000000000000103, 1761100000000000001, sysdate(), NULL, NULL, '');
insert into sys_menu values (1761400000000011621, '流程实例', 1761400000000011630, 1, 'processInstance', 'workflow/processInstance/index', '', 'N', 'N', 'C', '0', '0', 'workflow:instance:list', 'tree-table', '', '', 1761000000000000103, 1761100000000000001, sysdate(), NULL, NULL, '');
insert into sys_menu values (1761400000000011622, '流程分类', 1761400000000011616, 1, 'category', 'workflow/category/index', '', 'N', 'Y', 'C', '0', '0', 'workflow:category:list', 'category', '', '', 1761000000000000103, 1761100000000000001, sysdate(), NULL, NULL, '');
INSERT INTO sys_menu VALUES (1761400000000011801, '流程表达式', 1761400000000011616, 2, 'spel', 'workflow/spel/index', '', 'N', 'Y', 'C', '0', '0', 'workflow:spel:list', 'input', '', '', 1761000000000000103, 1761100000000000001, sysdate(), 1761100000000000001, sysdate(), '流程达式定义菜单');
insert into sys_menu values (1761400000000011629, '我发起的', 1761400000000011618, 1, 'myDocument', 'workflow/task/myDocument', '', 'N', 'N', 'C', '0', '0', 'workflow:instance:currentList', 'guide', '', '', 1761000000000000103, 1761100000000000001, sysdate(), NULL, NULL, '');
insert into sys_menu values (1761400000000011630, '流程监控', 1761400000000011616, 4, 'processMonitor', '', '', 'N', 'Y', 'M', '0', '0', '', 'monitor', '', '', 1761000000000000103, 1761100000000000001, sysdate(), NULL, NULL, '');
insert into sys_menu values (1761400000000011631, '待办任务', 1761400000000011630, 2, 'allTaskWaiting', 'workflow/task/allTaskWaiting', '', 'N', 'N', 'C', '0', '0', 'workflow:task:list', 'waiting', '', '', 1761000000000000103, 1761100000000000001, sysdate(), NULL, NULL, '');
insert into sys_menu values (1761400000000011660, '待办任务修改', 1761400000000011631, 1, '#', '', '', 'N', 'Y', 'F', '0', '0', 'workflow:task:edit', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values (1761400000000011700, '流程设计', 1761400000000011616, 5, 'design/index', 'workflow/processDefinition/design', '', 'N', 'N', 'C', '1', '0', 'workflow:leave:edit', '#', '/workflow/processDefinition', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values (1761400000000011701, '请假申请', 1761400000000011616, 6, 'leaveEdit/index', 'workflow/leave/leaveEdit', '', 'N', 'N', 'C', '1', '0', 'workflow:leave:edit', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
-- 流程分类管理相关按钮
insert into sys_menu values (1761400000000011623, '流程分类查询', 1761400000000011622, 1, '#', '', '', 'N', 'Y', 'F', '0', '0', 'workflow:category:query', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values (1761400000000011624, '流程分类新增', 1761400000000011622, 2, '#', '', '', 'N', 'Y', 'F', '0', '0', 'workflow:category:add', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values (1761400000000011625, '流程分类修改', 1761400000000011622, 3, '#', '', '', 'N', 'Y', 'F', '0', '0', 'workflow:category:edit', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values (1761400000000011626, '流程分类删除', 1761400000000011622, 4, '#', '', '', 'N', 'Y', 'F', '0', '0', 'workflow:category:remove', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values (1761400000000011627, '流程分类导出', 1761400000000011622, 5, '#', '', '', 'N', 'Y', 'F', '0', '0', 'workflow:category:export', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');

-- 流程实例管理相关按钮
insert into sys_menu values (1761400000000011653, '流程实例查询', 1761400000000011621, 1, '#', '', '', 'N', 'Y', 'F', '0', '0', 'workflow:instance:query', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values (1761400000000011654, '流程变量查询', 1761400000000011621, 2, '#', '', '', 'N', 'Y', 'F', '0', '0', 'workflow:instance:variableQuery', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values (1761400000000011655, '流程变量修改', 1761400000000011621, 3, '#', '', '', 'N', 'Y', 'F', '0', '0', 'workflow:instance:variable', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values (1761400000000011656, '流程实例激活/挂起', 1761400000000011621, 4, '#', '', '', 'N', 'Y', 'F', '0', '0', 'workflow:instance:active', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values (1761400000000011657, '流程实例删除', 1761400000000011621, 5, '#', '', '', 'N', 'Y', 'F', '0', '0', 'workflow:instance:remove', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values (1761400000000011658, '流程实例作废', 1761400000000011621, 6, '#', '', '', 'N', 'Y', 'F', '0', '0', 'workflow:instance:invalid', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values (1761400000000011659, '流程实例撤销', 1761400000000011621, 7, '#', '', '', 'N', 'Y', 'F', '0', '0', 'workflow:instance:cancel', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');

-- 流程定义管理相关按钮
insert into sys_menu values (1761400000000011644, '流程定义查询', 1761400000000011620, 1, '#', '', '', 'N', 'Y', 'F', '0', '0', 'workflow:definition:query', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values (1761400000000011645, '流程定义新增', 1761400000000011620, 2, '#', '', '', 'N', 'Y', 'F', '0', '0', 'workflow:definition:add', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values (1761400000000011646, '流程定义修改', 1761400000000011620, 3, '#', '', '', 'N', 'Y', 'F', '0', '0', 'workflow:definition:edit', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values (1761400000000011647, '流程定义删除', 1761400000000011620, 4, '#', '', '', 'N', 'Y', 'F', '0', '0', 'workflow:definition:remove', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values (1761400000000011648, '流程定义导出', 1761400000000011620, 5, '#', '', '', 'N', 'Y', 'F', '0', '0', 'workflow:definition:export', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values (1761400000000011649, '流程定义导入', 1761400000000011620, 6, '#', '', '', 'N', 'Y', 'F', '0', '0', 'workflow:definition:import', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values (1761400000000011650, '流程定义发布/取消发布', 1761400000000011620, 7, '#', '', '', 'N', 'Y', 'F', '0', '0', 'workflow:definition:publish', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values (1761400000000011651, '流程定义复制', 1761400000000011620, 8, '#', '', '', 'N', 'Y', 'F', '0', '0', 'workflow:definition:copy', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values (1761400000000011652, '流程定义激活/挂起', 1761400000000011620, 9, '#', '', '', 'N', 'Y', 'F', '0', '0', 'workflow:definition:active', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');

-- 流程表达式管理相关按钮
INSERT INTO sys_menu VALUES (1761400000000011802, '流程达式定义查询', 1761400000000011801, 1, '#', '', NULL, 'N', 'Y', 'F', '0', '0', 'workflow:spel:query', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), NULL, NULL, '');
INSERT INTO sys_menu VALUES (1761400000000011803, '流程达式定义新增', 1761400000000011801, 2, '#', '', NULL, 'N', 'Y', 'F', '0', '0', 'workflow:spel:add', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), NULL, NULL, '');
INSERT INTO sys_menu VALUES (1761400000000011804, '流程达式定义修改', 1761400000000011801, 3, '#', '', NULL, 'N', 'Y', 'F', '0', '0', 'workflow:spel:edit', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), NULL, NULL, '');
INSERT INTO sys_menu VALUES (1761400000000011805, '流程达式定义删除', 1761400000000011801, 4, '#', '', NULL, 'N', 'Y', 'F', '0', '0', 'workflow:spel:remove', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), NULL, NULL, '');
INSERT INTO sys_menu VALUES (1761400000000011806, '流程达式定义导出', 1761400000000011801, 5, '#', '', NULL, 'N', 'Y', 'F', '0', '0', 'workflow:spel:export', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), NULL, NULL, '');

-- 定时任务（事件等待记录）菜单与按钮
insert into sys_menu values (1761400000000011901, '定时任务', 1761400000000011630, 3, 'timer', 'workflow/timer/index', '', 'N', 'N', 'C', '0', '0', 'workflow:eventWait:list', 'time', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '定时任务与事件等待监控菜单');
insert into sys_menu values (1761400000000011902, '定时任务查询', 1761400000000011901, 1, '#', '', '', 'N', 'Y', 'F', '0', '0', 'workflow:eventWait:query', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values (1761400000000011903, '定时任务手动补发', 1761400000000011901, 2, '#', '', '', 'N', 'Y', 'F', '0', '0', 'workflow:eventWait:trigger', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
-- 请假测试相关按钮
insert into sys_menu VALUES (1761400000000011638, '请假申请', 1761400000000000005, 1, 'leave', 'workflow/leave/index', '', 'N', 'Y', 'C', '0', '0', 'workflow:leave:list', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), NULL, NULL, '请假申请菜单');
insert into sys_menu VALUES (1761400000000011639, '请假申请查询', 1761400000000011638, 1, '#', '', '', 'N', 'Y', 'F', '0', '0', 'workflow:leave:query', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), NULL, NULL, '');
insert into sys_menu VALUES (1761400000000011640, '请假申请新增', 1761400000000011638, 2, '#', '', '', 'N', 'Y', 'F', '0', '0', 'workflow:leave:add', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), NULL, NULL, '');
insert into sys_menu VALUES (1761400000000011641, '请假申请修改', 1761400000000011638, 3, '#', '', '', 'N', 'Y', 'F', '0', '0', 'workflow:leave:edit', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), NULL, NULL, '');
insert into sys_menu VALUES (1761400000000011642, '请假申请删除', 1761400000000011638, 4, '#', '', '', 'N', 'Y', 'F', '0', '0', 'workflow:leave:remove', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), NULL, NULL, '');
insert into sys_menu VALUES (1761400000000011643, '请假申请导出', 1761400000000011638, 5, '#', '', '', 'N', 'Y', 'F', '0', '0', 'workflow:leave:export', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), NULL, NULL, '');

INSERT INTO sys_dict_type VALUES (1761500000000000013, '业务状态', 'wf_business_status', 1761000000000000103, 1761100000000000001, sysdate(), NULL, NULL, '业务状态列表');
INSERT INTO sys_dict_type VALUES (1761500000000000014, '表单类型', 'wf_form_type', 1761000000000000103, 1761100000000000001, sysdate(), NULL, NULL, '表单类型列表');
INSERT INTO sys_dict_type VALUES (1761500000000000015, '任务状态', 'wf_task_status', 1761000000000000103, 1761100000000000001, sysdate(), NULL, NULL, '任务状态');
INSERT INTO sys_dict_data VALUES (1761600000000000039, 1, '已撤销', 'cancel', 'wf_business_status', '', 'danger', 'N', 1761000000000000103, 1761100000000000001, sysdate(), NULL, NULL, '已撤销');
INSERT INTO sys_dict_data VALUES (1761600000000000040, 2, '草稿', 'draft', 'wf_business_status', '', 'info', 'N', 1761000000000000103, 1761100000000000001, sysdate(), NULL, NULL, '草稿');
INSERT INTO sys_dict_data VALUES (1761600000000000041, 3, '待审核', 'waiting', 'wf_business_status', '', 'primary', 'N', 1761000000000000103, 1761100000000000001, sysdate(), NULL, NULL, '待审核');
INSERT INTO sys_dict_data VALUES (1761600000000000042, 4, '已完成', 'finish', 'wf_business_status', '', 'success', 'N', 1761000000000000103, 1761100000000000001, sysdate(), NULL, NULL, '已完成');
INSERT INTO sys_dict_data VALUES (1761600000000000043, 5, '已作废', 'invalid', 'wf_business_status', '', 'danger', 'N', 1761000000000000103, 1761100000000000001, sysdate(), NULL, NULL, '已作废');
INSERT INTO sys_dict_data VALUES (1761600000000000044, 6, '已退回', 'back', 'wf_business_status', '', 'danger', 'N', 1761000000000000103, 1761100000000000001, sysdate(), NULL, NULL, '已退回');
INSERT INTO sys_dict_data VALUES (1761600000000000045, 7, '已终止', 'termination', 'wf_business_status', '', 'danger', 'N', 1761000000000000103, 1761100000000000001, sysdate(), NULL, NULL, '已终止');
INSERT INTO sys_dict_data VALUES (1761600000000000063, 8, '重启', 'restart', 'wf_business_status', '', 'info', 'N', 1761000000000000103, 1761100000000000001, sysdate(), NULL, NULL, '重启');
INSERT INTO sys_dict_data VALUES (1761600000000000046, 1, '自定义表单', 'static', 'wf_form_type', '', 'success', 'N', 1761000000000000103, 1761100000000000001, sysdate(), NULL, NULL, '自定义表单');
INSERT INTO sys_dict_data VALUES (1761600000000000047, 2, '动态表单', 'dynamic', 'wf_form_type', '', 'primary', 'N', 1761000000000000103, 1761100000000000001, sysdate(), NULL, NULL, '动态表单');
INSERT INTO sys_dict_data VALUES (1761600000000000060, 1, '待审批', 'pending', 'wf_task_status', '', 'primary', 'N', 1761000000000000103, 1761100000000000001, sysdate(), NULL, NULL, '待审批');
INSERT INTO sys_dict_data VALUES (1761600000000000049, 2, '通过', 'pass', 'wf_task_status', '', 'success', 'N', 1761000000000000103, 1761100000000000001, sysdate(), NULL, NULL, '通过');
INSERT INTO sys_dict_data VALUES (1761600000000000061, 3, '自动审批', 'auto_pass', 'wf_task_status', '', 'success', 'N', 1761000000000000103, 1761100000000000001, sysdate(), NULL, NULL, '自动审批');
INSERT INTO sys_dict_data VALUES (1761600000000000056, 4, '抄送', 'copy', 'wf_task_status', '', 'primary', 'N', 1761000000000000103, 1761100000000000001, sysdate(), NULL, NULL, '抄送');
INSERT INTO sys_dict_data VALUES (1761600000000000052, 5, '退回', 'back', 'wf_task_status', '', 'danger', 'N', 1761000000000000103, 1761100000000000001, sysdate(), NULL, NULL, '退回');
INSERT INTO sys_dict_data VALUES (1761600000000000062, 6, '拿回', 'take_back', 'wf_task_status', '', 'warning', 'N', 1761000000000000103, 1761100000000000001, sysdate(), NULL, NULL, '拿回');
INSERT INTO sys_dict_data VALUES (1761600000000000051, 7, '失效', 'invalid', 'wf_task_status', '', 'danger', 'N', 1761000000000000103, 1761100000000000001, sysdate(), NULL, NULL, '失效');
INSERT INTO sys_dict_data VALUES (1761600000000000048, 8, '撤销', 'cancel', 'wf_task_status', '', 'danger', 'N', 1761000000000000103, 1761100000000000001, sysdate(), NULL, NULL, '撤销');
INSERT INTO sys_dict_data VALUES (1761600000000000064, 9, '转办', 'transfer', 'wf_task_status', '', 'warning', 'N', 1761000000000000103, 1761100000000000001, sysdate(), NULL, NULL, '转办');
INSERT INTO sys_dict_data VALUES (1761600000000000065, 10, '委派', 'delegate', 'wf_task_status', '', 'warning', 'N', 1761000000000000103, 1761100000000000001, sysdate(), NULL, NULL, '委派');
INSERT INTO sys_dict_data VALUES (1761600000000000066, 11, '加签', 'add_signer', 'wf_task_status', '', 'warning', 'N', 1761000000000000103, 1761100000000000001, sysdate(), NULL, NULL, '加签');
INSERT INTO sys_dict_data VALUES (1761600000000000067, 12, '减签', 'remove_signer', 'wf_task_status', '', 'warning', 'N', 1761000000000000103, 1761100000000000001, sysdate(), NULL, NULL, '减签');
INSERT INTO sys_dict_data VALUES (1761600000000000068, 13, '已终止', 'termination', 'wf_task_status', '', 'danger', 'N', 1761000000000000103, 1761100000000000001, sysdate(), NULL, NULL, '终止归档留痕');



-- ===== db/migration/V001__mom_platform_base.sql =====
-- MOM platform base schema (MySQL 8.0)
-- Scope: tenant, organization hierarchy, user-organization grants, offline license registry.
-- All tenant-owned tables include tenant_id. Apply only after review in a disposable database.

CREATE TABLE IF NOT EXISTS mom_tenant (
  id BIGINT NOT NULL COMMENT 'Tenant ID',
  tenant_code VARCHAR(64) NOT NULL,
  tenant_name VARCHAR(160) NOT NULL,
  tenant_status VARCHAR(20) NOT NULL DEFAULT 'ENABLED',
  valid_from DATETIME NULL,
  valid_to DATETIME NULL,
  remark VARCHAR(500) NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_mom_tenant_code (tenant_code),
  UNIQUE KEY uk_mom_tenant_id (id),
  KEY idx_mom_tenant_status (tenant_status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='MOM tenant';

CREATE TABLE IF NOT EXISTS mom_org (
  id BIGINT NOT NULL COMMENT 'Organization ID',
  tenant_id BIGINT NOT NULL,
  parent_id BIGINT NOT NULL DEFAULT 0,
  org_code VARCHAR(64) NOT NULL,
  org_name VARCHAR(160) NOT NULL,
  org_type VARCHAR(24) NOT NULL COMMENT 'GROUP, COMPANY, FACTORY, WORKSHOP, LINE, WORK_CENTER, TEAM',
  ancestors VARCHAR(2000) NOT NULL DEFAULT '0',
  sort_no INT NOT NULL DEFAULT 0,
  org_status VARCHAR(20) NOT NULL DEFAULT 'ENABLED',
  address VARCHAR(500) NULL,
  contact_name VARCHAR(80) NULL,
  contact_phone VARCHAR(40) NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_mom_org_tenant_code (tenant_id, org_code),
  UNIQUE KEY uk_mom_org_tenant_id (tenant_id, id),
  KEY idx_mom_org_tenant_parent (tenant_id, parent_id),
  KEY idx_mom_org_tenant_type (tenant_id, org_type),
  CONSTRAINT fk_mom_org_tenant FOREIGN KEY (tenant_id) REFERENCES mom_tenant(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='Tenant organization tree';

CREATE TABLE IF NOT EXISTS mom_user_tenant (
  id BIGINT NOT NULL,
  tenant_id BIGINT NOT NULL,
  user_id BIGINT NOT NULL COMMENT 'RuoYi-Vue-Plus user ID',
  member_status VARCHAR(20) NOT NULL DEFAULT 'ENABLED',
  member_role VARCHAR(32) NOT NULL DEFAULT 'USER' COMMENT 'Tenant-local role; platform roles remain in upstream IAM',
  joined_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_mom_user_tenant (tenant_id, user_id),
  KEY idx_mom_user_tenant_user (user_id, member_status),
  CONSTRAINT fk_mom_user_tenant_tenant FOREIGN KEY (tenant_id) REFERENCES mom_tenant(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='Tenant membership';

CREATE TABLE IF NOT EXISTS mom_user_org_grant (
  id BIGINT NOT NULL,
  tenant_id BIGINT NOT NULL,
  user_id BIGINT NOT NULL COMMENT 'RuoYi-Vue-Plus user ID',
  org_id BIGINT NOT NULL,
  scope_type VARCHAR(20) NOT NULL DEFAULT 'SUBTREE' COMMENT 'SELF or SUBTREE',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_mom_user_org (tenant_id, user_id, org_id),
  KEY idx_mom_user_org_user (tenant_id, user_id),
  CONSTRAINT fk_mom_user_org_tenant FOREIGN KEY (tenant_id) REFERENCES mom_tenant(id),
  CONSTRAINT fk_mom_user_org_org FOREIGN KEY (tenant_id, org_id) REFERENCES mom_org(tenant_id, id),
  CONSTRAINT fk_mom_user_org_membership FOREIGN KEY (tenant_id, user_id) REFERENCES mom_user_tenant(tenant_id, user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='User organization grants';

CREATE TABLE IF NOT EXISTS mom_license_registry (
  id BIGINT NOT NULL,
  license_no VARCHAR(96) NOT NULL,
  tenant_id BIGINT NOT NULL,
  customer_name VARCHAR(160) NOT NULL,
  product_code VARCHAR(64) NOT NULL,
  license_version INT NOT NULL,
  issued_at DATETIME NOT NULL,
  not_before DATETIME NOT NULL,
  expires_at DATETIME NOT NULL,
  license_sha256 CHAR(64) NOT NULL,
  license_status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' COMMENT 'ACTIVE, EXPIRED, REVOKED, INVALID',
  last_verified_at DATETIME NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_mom_license_no (license_no),
  UNIQUE KEY uk_mom_license_sha (license_sha256),
  KEY idx_mom_license_tenant_status (tenant_id, license_status),
  CONSTRAINT fk_mom_license_tenant FOREIGN KEY (tenant_id) REFERENCES mom_tenant(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='Offline license registry';

-- License payload/signature and public-key material are intentionally not stored here.
-- Private signing keys must remain in the isolated license issuer, never in this repository.
-- Production migration must be reconciled with upstream tenant/user table conventions before deployment.


-- ===== db/migration/V002__warm_flow_tenant_extension.sql =====
-- Create the RuoYi workflow business extension table if the pinned upstream
-- distribution has not provisioned it yet. IDs are supplied by the host Snowflake generator.
CREATE TABLE IF NOT EXISTS flow_instance_biz_ext (
    id BIGINT NOT NULL COMMENT 'Primary key',
    instance_id BIGINT NOT NULL COMMENT 'Warm-Flow instance ID',
    business_id VARCHAR(40) DEFAULT NULL COMMENT 'Business record ID',
    business_code VARCHAR(80) DEFAULT NULL COMMENT 'Business record code',
    business_title VARCHAR(200) DEFAULT NULL COMMENT 'Business record title',
    create_dept BIGINT DEFAULT NULL,
    create_by BIGINT DEFAULT NULL,
    create_time DATETIME DEFAULT NULL,
    update_by BIGINT DEFAULT NULL,
    update_time DATETIME DEFAULT NULL,
    del_flag CHAR(1) NOT NULL DEFAULT '0',
    PRIMARY KEY (id),
    UNIQUE KEY uk_flow_biz_ext_instance (instance_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Workflow business extension';

-- Existing deployments may already have the table without a tenant key. Add it
-- conditionally so the migration is safe for both fresh and pre-existing schemas.
SET @mom_has_tenant_column = (
    SELECT COUNT(*)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'flow_instance_biz_ext'
      AND COLUMN_NAME = 'tenant_id'
);
SET @mom_add_tenant_sql = IF(
    @mom_has_tenant_column = 0,
    'ALTER TABLE flow_instance_biz_ext ADD COLUMN tenant_id VARCHAR(40) NULL COMMENT ''MOM tenant ID''',
    'SELECT 1'
);
PREPARE mom_add_tenant_stmt FROM @mom_add_tenant_sql;
EXECUTE mom_add_tenant_stmt;
DEALLOCATE PREPARE mom_add_tenant_stmt;

-- Backfill from the owning flow instance. Orphans stay NULL for explicit review.
UPDATE flow_instance_biz_ext ext
JOIN flow_instance ins ON ins.id = ext.instance_id
SET ext.tenant_id = ins.tenant_id
WHERE ext.tenant_id IS NULL;

-- Add the tenant/instance index only when it does not already exist.
SET @mom_has_tenant_index = (
    SELECT COUNT(*)
    FROM information_schema.STATISTICS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'flow_instance_biz_ext'
      AND INDEX_NAME = 'idx_flow_instance_biz_ext_tenant_instance'
);
SET @mom_add_index_sql = IF(
    @mom_has_tenant_index = 0,
    'CREATE INDEX idx_flow_instance_biz_ext_tenant_instance ON flow_instance_biz_ext (tenant_id, instance_id)',
    'SELECT 1'
);
PREPARE mom_add_index_stmt FROM @mom_add_index_sql;
EXECUTE mom_add_index_stmt;
DEALLOCATE PREPARE mom_add_index_stmt;

-- Before making tenant_id NOT NULL, resolve any orphan rows:
-- SELECT id, instance_id FROM flow_instance_biz_ext WHERE tenant_id IS NULL;


-- ===== db/migration/V003__warm_flow_global_catalogs.sql =====
-- RuoYi workflow module entities reference these global configuration tables,
-- but the pinned upstream MySQL workflow script does not create them.
-- They are global platform catalogs: MOM tenant-scoped requests may read them,
-- but the SQL write guard rejects tenant-context INSERT/UPDATE/DELETE.

CREATE TABLE IF NOT EXISTS flow_category (
    category_id BIGINT NOT NULL COMMENT 'Workflow category ID',
    parent_id BIGINT NOT NULL DEFAULT 0 COMMENT 'Parent category ID',
    ancestors VARCHAR(2000) NOT NULL DEFAULT '0' COMMENT 'Ancestor IDs',
    category_name VARCHAR(100) NOT NULL COMMENT 'Category name',
    order_num BIGINT NOT NULL DEFAULT 0 COMMENT 'Display order',
    create_dept BIGINT DEFAULT NULL,
    create_by BIGINT DEFAULT NULL,
    create_time DATETIME DEFAULT NULL,
    update_by BIGINT DEFAULT NULL,
    update_time DATETIME DEFAULT NULL,
    del_flag CHAR(1) NOT NULL DEFAULT '0',
    PRIMARY KEY (category_id),
    KEY idx_flow_category_parent_order (parent_id, order_num)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Global workflow category catalog';

CREATE TABLE IF NOT EXISTS flow_spel (
    id BIGINT NOT NULL COMMENT 'Primary key',
    component_name VARCHAR(160) NOT NULL COMMENT 'Component name',
    method_name VARCHAR(160) NOT NULL COMMENT 'Method name',
    method_params VARCHAR(1000) DEFAULT NULL COMMENT 'Method parameters',
    view_spel VARCHAR(1000) NOT NULL COMMENT 'SpEL expression preview',
    status CHAR(1) NOT NULL DEFAULT '0' COMMENT '0 enabled, 1 disabled',
    remark VARCHAR(500) DEFAULT NULL,
    create_dept BIGINT DEFAULT NULL,
    create_by BIGINT DEFAULT NULL,
    create_time DATETIME DEFAULT NULL,
    update_by BIGINT DEFAULT NULL,
    update_time DATETIME DEFAULT NULL,
    del_flag CHAR(1) NOT NULL DEFAULT '0',
    PRIMARY KEY (id),
    KEY idx_flow_spel_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Global workflow SpEL catalog';


-- ===== db/migration/V004__workflow_action_audit.sql =====
-- MOM workflow action audit. Append-only by application policy.
CREATE TABLE IF NOT EXISTS mom_wf_action_log (
    id BIGINT NOT NULL AUTO_INCREMENT,
    tenant_id BIGINT NOT NULL,
    task_id BIGINT NOT NULL,
    actor_user_id BIGINT NOT NULL,
    action_code VARCHAR(64) NOT NULL,
    outcome VARCHAR(24) NOT NULL,
    trace_id VARCHAR(64) NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_mom_wf_action_tenant_task_time (tenant_id, task_id, created_at),
    KEY idx_mom_wf_action_tenant_actor_time (tenant_id, actor_user_id, created_at),
    UNIQUE KEY uk_mom_wf_action_tenant_trace (tenant_id, trace_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='MOM workflow action audit';


-- ===== db/migration/V005__workflow_instance_action_audit.sql =====
-- Instance-level workflow actions must be auditable without a fabricated task_id.
ALTER TABLE mom_wf_action_log
    MODIFY COLUMN task_id BIGINT NULL,
    ADD COLUMN instance_id BIGINT NULL AFTER task_id,
    ADD KEY idx_mom_wf_action_tenant_instance_time (tenant_id, instance_id, created_at);

-- Existing V004 rows remain task-scoped (instance_id NULL). New instance-scoped rows
-- have task_id NULL and a positive instance_id populated by WorkflowActionAuditWriter.


-- ===== db/migration/V006__workflow_start_action_audit.sql =====
-- A workflow start has no instance/task identifier until the engine mutation completes.
-- Record the authorized creation intent by tenant, business identity and trace ID instead.
CREATE TABLE mom_wf_start_action_log (
    id BIGINT NOT NULL AUTO_INCREMENT,
    tenant_id BIGINT NOT NULL,
    actor_user_id BIGINT NOT NULL,
    definition_id BIGINT NOT NULL,
    business_key VARCHAR(128) NOT NULL,
    business_id VARCHAR(128) NOT NULL,
    initial_assignee_count INT NOT NULL,
    outcome VARCHAR(24) NOT NULL,
    trace_id VARCHAR(64) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_mom_wf_start_tenant_trace (tenant_id, trace_id),
    KEY idx_mom_wf_start_tenant_business (tenant_id, business_key, business_id, created_at),
    KEY idx_mom_wf_start_tenant_definition (tenant_id, definition_id, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;


-- ===== db/migration/V009__manufacturing_inventory_foundation.sql =====
-- MOM manufacturing master data and inventory foundation (MySQL 8.0)
-- Apply after V001..V006. This migration creates tenant-scoped persistence tables only;
-- service/API integration and transactional stock mutation remain separate release gates.

CREATE TABLE mom_material (
  id BIGINT NOT NULL,
  tenant_id BIGINT NOT NULL,
  material_code VARCHAR(64) NOT NULL,
  material_name VARCHAR(160) NOT NULL,
  material_type VARCHAR(24) NOT NULL COMMENT 'RAW, SEMI_FINISHED, FINISHED, AUXILIARY',
  base_unit VARCHAR(16) NOT NULL,
  material_status VARCHAR(20) NOT NULL DEFAULT 'ENABLED',
  specification VARCHAR(500) NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_mom_material_tenant_id (tenant_id, id),
  UNIQUE KEY uk_mom_material_code (tenant_id, material_code),
  KEY idx_mom_material_type (tenant_id, material_type, material_status),
  CONSTRAINT fk_mom_material_tenant FOREIGN KEY (tenant_id) REFERENCES mom_tenant(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='MOM material master';

CREATE TABLE mom_warehouse (
  id BIGINT NOT NULL,
  tenant_id BIGINT NOT NULL,
  warehouse_code VARCHAR(64) NOT NULL,
  warehouse_name VARCHAR(160) NOT NULL,
  warehouse_status VARCHAR(20) NOT NULL DEFAULT 'ENABLED',
  org_id BIGINT NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_mom_warehouse_tenant_id (tenant_id, id),
  UNIQUE KEY uk_mom_warehouse_code (tenant_id, warehouse_code),
  KEY idx_mom_warehouse_status (tenant_id, warehouse_status),
  CONSTRAINT fk_mom_warehouse_tenant FOREIGN KEY (tenant_id) REFERENCES mom_tenant(id),
  CONSTRAINT fk_mom_warehouse_org FOREIGN KEY (tenant_id, org_id) REFERENCES mom_org(tenant_id, id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='MOM warehouse';

CREATE TABLE mom_bom (
  id BIGINT NOT NULL,
  tenant_id BIGINT NOT NULL,
  bom_code VARCHAR(64) NOT NULL,
  parent_material_code VARCHAR(64) NOT NULL,
  revision_no INT NOT NULL,
  bom_status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' COMMENT 'DRAFT, RELEASED, OBSOLETE',
  effective_from DATE NOT NULL,
  effective_to DATE NULL,
  change_reason VARCHAR(500) NULL,
  released_by BIGINT NULL,
  released_at DATETIME NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_mom_bom_tenant_id (tenant_id, id),
  UNIQUE KEY uk_mom_bom_revision (tenant_id, bom_code, revision_no),
  KEY idx_mom_bom_material_effective (tenant_id, parent_material_code, bom_status, effective_from, effective_to),
  CONSTRAINT fk_mom_bom_tenant FOREIGN KEY (tenant_id) REFERENCES mom_tenant(id),
  CONSTRAINT fk_mom_bom_parent_material FOREIGN KEY (tenant_id, parent_material_code)
    REFERENCES mom_material(tenant_id, material_code),
  CONSTRAINT ck_mom_bom_revision CHECK (revision_no > 0),
  CONSTRAINT ck_mom_bom_effective_range CHECK (effective_to IS NULL OR effective_to >= effective_from)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='MOM bill of material revision';

CREATE TABLE mom_bom_line (
  id BIGINT NOT NULL,
  tenant_id BIGINT NOT NULL,
  bom_id BIGINT NOT NULL,
  line_no INT NOT NULL,
  component_material_code VARCHAR(64) NOT NULL,
  required_quantity DECIMAL(20,6) NOT NULL,
  unit_code VARCHAR(16) NOT NULL,
  scrap_rate DECIMAL(9,6) NOT NULL DEFAULT 0,
  issue_policy VARCHAR(20) NOT NULL DEFAULT 'PICK' COMMENT 'PICK, BACKFLUSH',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_mom_bom_line_tenant_id (tenant_id, id),
  UNIQUE KEY uk_mom_bom_line_no (tenant_id, bom_id, line_no),
  KEY idx_mom_bom_line_component (tenant_id, component_material_code),
  CONSTRAINT fk_mom_bom_line_bom FOREIGN KEY (tenant_id, bom_id) REFERENCES mom_bom(tenant_id, id),
  CONSTRAINT fk_mom_bom_line_material FOREIGN KEY (tenant_id, component_material_code)
    REFERENCES mom_material(tenant_id, material_code),
  CONSTRAINT ck_mom_bom_line_quantity CHECK (required_quantity > 0),
  CONSTRAINT ck_mom_bom_line_scrap CHECK (scrap_rate >= 0 AND scrap_rate < 1)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='MOM BOM component line';

CREATE TABLE mom_bom_substitute (
  id BIGINT NOT NULL,
  tenant_id BIGINT NOT NULL,
  bom_line_id BIGINT NOT NULL,
  substitute_material_code VARCHAR(64) NOT NULL,
  priority_no INT NOT NULL,
  conversion_ratio DECIMAL(20,8) NOT NULL,
  substitute_status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' COMMENT 'DRAFT, RELEASED, OBSOLETE',
  effective_from DATE NOT NULL,
  effective_to DATE NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_mom_bom_substitute_tenant_id (tenant_id, id),
  KEY idx_mom_bom_substitute_select (tenant_id, bom_line_id, substitute_status, effective_from, effective_to, priority_no),
  CONSTRAINT fk_mom_bom_substitute_line FOREIGN KEY (tenant_id, bom_line_id) REFERENCES mom_bom_line(tenant_id, id),
  CONSTRAINT fk_mom_bom_substitute_material FOREIGN KEY (tenant_id, substitute_material_code)
    REFERENCES mom_material(tenant_id, material_code),
  CONSTRAINT ck_mom_bom_substitute_priority CHECK (priority_no > 0),
  CONSTRAINT ck_mom_bom_substitute_ratio CHECK (conversion_ratio > 0),
  CONSTRAINT ck_mom_bom_substitute_range CHECK (effective_to IS NULL OR effective_to >= effective_from)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='MOM BOM substitute material rules';

CREATE TABLE mom_routing (
  id BIGINT NOT NULL,
  tenant_id BIGINT NOT NULL,
  routing_code VARCHAR(64) NOT NULL,
  parent_material_code VARCHAR(64) NOT NULL,
  revision_no INT NOT NULL,
  routing_status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' COMMENT 'DRAFT, RELEASED, OBSOLETE',
  effective_from DATE NOT NULL,
  effective_to DATE NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_mom_routing_tenant_id (tenant_id, id),
  UNIQUE KEY uk_mom_routing_revision (tenant_id, routing_code, revision_no),
  KEY idx_mom_routing_material_effective (tenant_id, parent_material_code, routing_status, effective_from, effective_to),
  CONSTRAINT fk_mom_routing_tenant FOREIGN KEY (tenant_id) REFERENCES mom_tenant(id),
  CONSTRAINT fk_mom_routing_material FOREIGN KEY (tenant_id, parent_material_code)
    REFERENCES mom_material(tenant_id, material_code),
  CONSTRAINT ck_mom_routing_revision CHECK (revision_no > 0),
  CONSTRAINT ck_mom_routing_range CHECK (effective_to IS NULL OR effective_to >= effective_from)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='MOM production routing revision';

CREATE TABLE mom_routing_operation (
  id BIGINT NOT NULL,
  tenant_id BIGINT NOT NULL,
  routing_id BIGINT NOT NULL,
  operation_no INT NOT NULL,
  operation_code VARCHAR(64) NOT NULL,
  operation_name VARCHAR(160) NOT NULL,
  work_center_code VARCHAR(64) NULL,
  standard_setup_minutes DECIMAL(12,3) NOT NULL DEFAULT 0,
  standard_run_minutes DECIMAL(12,3) NOT NULL DEFAULT 0,
  outsource_flag TINYINT NOT NULL DEFAULT 0,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_mom_routing_operation_tenant_id (tenant_id, id),
  UNIQUE KEY uk_mom_routing_operation_no (tenant_id, routing_id, operation_no),
  UNIQUE KEY uk_mom_routing_operation_code (tenant_id, routing_id, operation_code),
  KEY idx_mom_routing_operation_work_center (tenant_id, work_center_code),
  CONSTRAINT fk_mom_routing_operation_routing FOREIGN KEY (tenant_id, routing_id)
    REFERENCES mom_routing(tenant_id, id),
  CONSTRAINT ck_mom_routing_operation_minutes CHECK (standard_setup_minutes >= 0 AND standard_run_minutes >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='MOM routing operation';

CREATE TABLE mom_inventory_balance (
  id BIGINT NOT NULL,
  tenant_id BIGINT NOT NULL,
  material_code VARCHAR(64) NOT NULL,
  warehouse_code VARCHAR(64) NOT NULL,
  on_hand_quantity DECIMAL(20,6) NOT NULL DEFAULT 0,
  reserved_quantity DECIMAL(20,6) NOT NULL DEFAULT 0,
  safety_stock_quantity DECIMAL(20,6) NOT NULL DEFAULT 0,
  row_version BIGINT NOT NULL DEFAULT 0 COMMENT 'Optimistic locking version',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_mom_inventory_balance_tenant_id (tenant_id, id),
  UNIQUE KEY uk_mom_inventory_balance_location (tenant_id, material_code, warehouse_code),
  KEY idx_mom_inventory_balance_warehouse (tenant_id, warehouse_code, material_code),
  CONSTRAINT fk_mom_inventory_balance_material FOREIGN KEY (tenant_id, material_code)
    REFERENCES mom_material(tenant_id, material_code),
  CONSTRAINT fk_mom_inventory_balance_warehouse FOREIGN KEY (tenant_id, warehouse_code)
    REFERENCES mom_warehouse(tenant_id, warehouse_code),
  CONSTRAINT ck_mom_inventory_balance_nonnegative CHECK (
    on_hand_quantity >= 0 AND reserved_quantity >= 0 AND safety_stock_quantity >= 0
  ),
  CONSTRAINT ck_mom_inventory_balance_reservation CHECK (reserved_quantity <= on_hand_quantity),
  CONSTRAINT ck_mom_inventory_balance_version CHECK (row_version >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='MOM inventory balance by warehouse';

CREATE TABLE mom_inventory_transaction (
  id BIGINT NOT NULL,
  tenant_id BIGINT NOT NULL,
  transaction_no VARCHAR(96) NOT NULL,
  idempotency_key VARCHAR(128) NOT NULL,
  material_code VARCHAR(64) NOT NULL,
  warehouse_code VARCHAR(64) NOT NULL,
  transaction_type VARCHAR(24) NOT NULL COMMENT 'RECEIPT, ISSUE, RETURN, ADJUSTMENT, TRANSFER_IN, TRANSFER_OUT',
  quantity_delta DECIMAL(20,6) NOT NULL,
  source_document_type VARCHAR(32) NULL,
  source_document_no VARCHAR(96) NULL,
  occurred_at DATETIME NOT NULL,
  actor_user_id BIGINT NULL,
  remark VARCHAR(500) NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_mom_inventory_txn_tenant_id (tenant_id, id),
  UNIQUE KEY uk_mom_inventory_txn_no (tenant_id, transaction_no),
  UNIQUE KEY uk_mom_inventory_txn_idempotency (tenant_id, idempotency_key),
  KEY idx_mom_inventory_txn_material_time (tenant_id, material_code, occurred_at),
  KEY idx_mom_inventory_txn_source (tenant_id, source_document_type, source_document_no),
  CONSTRAINT fk_mom_inventory_txn_material FOREIGN KEY (tenant_id, material_code)
    REFERENCES mom_material(tenant_id, material_code),
  CONSTRAINT fk_mom_inventory_txn_warehouse FOREIGN KEY (tenant_id, warehouse_code)
    REFERENCES mom_warehouse(tenant_id, warehouse_code),
  CONSTRAINT ck_mom_inventory_txn_delta CHECK (quantity_delta <> 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='Append-only inventory movement ledger';

CREATE TABLE mom_inventory_reservation (
  id BIGINT NOT NULL,
  tenant_id BIGINT NOT NULL,
  reservation_no VARCHAR(96) NOT NULL,
  reservation_line_no INT NOT NULL,
  source_document_type VARCHAR(32) NOT NULL,
  source_document_no VARCHAR(96) NOT NULL,
  material_code VARCHAR(64) NOT NULL,
  warehouse_code VARCHAR(64) NOT NULL,
  requested_quantity DECIMAL(20,6) NOT NULL,
  reserved_quantity DECIMAL(20,6) NOT NULL DEFAULT 0,
  reservation_status VARCHAR(20) NOT NULL DEFAULT 'OPEN' COMMENT 'OPEN, PARTIAL, RESERVED, RELEASED, CONSUMED',
  row_version BIGINT NOT NULL DEFAULT 0,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_mom_inventory_reservation_tenant_id (tenant_id, id),
  UNIQUE KEY uk_mom_inventory_reservation_line (tenant_id, reservation_no, reservation_line_no),
  KEY idx_mom_inventory_reservation_source (tenant_id, source_document_type, source_document_no, reservation_status),
  KEY idx_mom_inventory_reservation_stock (tenant_id, material_code, warehouse_code, reservation_status),
  CONSTRAINT fk_mom_inventory_reservation_material FOREIGN KEY (tenant_id, material_code)
    REFERENCES mom_material(tenant_id, material_code),
  CONSTRAINT fk_mom_inventory_reservation_warehouse FOREIGN KEY (tenant_id, warehouse_code)
    REFERENCES mom_warehouse(tenant_id, warehouse_code),
  CONSTRAINT ck_mom_inventory_reservation_quantities CHECK (
    requested_quantity > 0 AND reserved_quantity >= 0 AND reserved_quantity <= requested_quantity
  ),
  CONSTRAINT ck_mom_inventory_reservation_version CHECK (row_version >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='MOM inventory reservation requests';


-- ===== db/migration/V010__inventory_movement_idempotency_lock.sql =====
-- Serialize requests that share a tenant-scoped inventory idempotency key.
-- The unique row lock is held until the stock update and transaction ledger insert commit.
CREATE TABLE mom_inventory_idempotency_lock (
  id BIGINT NOT NULL,
  tenant_id BIGINT NOT NULL,
  idempotency_key VARCHAR(128) NOT NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_mom_inventory_idempotency_lock (tenant_id, idempotency_key),
  CONSTRAINT fk_mom_inventory_idempotency_lock_tenant
    FOREIGN KEY (tenant_id) REFERENCES mom_tenant(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci
  COMMENT='MOM inventory movement idempotency serialization';



-- ===== db/migration/V011__supplier_purchase_order_receiving.sql =====
-- Supplier, purchase order and receiving schema. MySQL 8.0.
-- Tenant identity must be derived by the host from authenticated context.
CREATE TABLE mom_supplier (
 id BIGINT NOT NULL, tenant_id BIGINT NOT NULL, supplier_code VARCHAR(64) NOT NULL,
 supplier_name VARCHAR(160) NOT NULL, supplier_status VARCHAR(20) NOT NULL DEFAULT 'ENABLED',
 contact_name VARCHAR(80), contact_phone VARCHAR(40), email VARCHAR(160), address VARCHAR(500),
 tax_registration_no VARCHAR(64), payment_terms_days INT NOT NULL DEFAULT 0,
 currency_code CHAR(3) NOT NULL DEFAULT 'CNY', remark VARCHAR(500),
 created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
 deleted TINYINT NOT NULL DEFAULT 0, PRIMARY KEY(id),
 UNIQUE KEY uk_mom_supplier_tenant_id(tenant_id,id),
 UNIQUE KEY uk_mom_supplier_code(tenant_id,supplier_code),
 KEY idx_mom_supplier_status(tenant_id,supplier_status,supplier_name),
 CONSTRAINT fk_mom_supplier_tenant FOREIGN KEY(tenant_id) REFERENCES mom_tenant(id),
 CONSTRAINT ck_mom_supplier_status CHECK(supplier_status IN ('ENABLED','DISABLED')),
 CONSTRAINT ck_mom_supplier_terms CHECK(payment_terms_days>=0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='MOM supplier master';

CREATE TABLE mom_purchase_order (
 id BIGINT NOT NULL, tenant_id BIGINT NOT NULL, purchase_order_no VARCHAR(64) NOT NULL,
 supplier_code VARCHAR(64) NOT NULL, order_date DATE NOT NULL, expected_date DATE,
 order_status VARCHAR(24) NOT NULL DEFAULT 'DRAFT',
 currency_code CHAR(3) NOT NULL DEFAULT 'CNY', exchange_rate DECIMAL(18,8) NOT NULL DEFAULT 1,
 total_amount DECIMAL(20,4) NOT NULL DEFAULT 0, buyer_user_id BIGINT, approved_by BIGINT,
 approved_at DATETIME, remark VARCHAR(500), created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
 deleted TINYINT NOT NULL DEFAULT 0, PRIMARY KEY(id),
 UNIQUE KEY uk_mom_po_tenant_id(tenant_id,id),
 UNIQUE KEY uk_mom_po_no(tenant_id,purchase_order_no),
 KEY idx_mom_po_supplier_date(tenant_id,supplier_code,order_date),
 KEY idx_mom_po_status_date(tenant_id,order_status,order_date),
 CONSTRAINT fk_mom_po_tenant FOREIGN KEY(tenant_id) REFERENCES mom_tenant(id),
 CONSTRAINT fk_mom_po_supplier FOREIGN KEY(tenant_id,supplier_code) REFERENCES mom_supplier(tenant_id,supplier_code),
 CONSTRAINT ck_mom_po_status CHECK(order_status IN ('DRAFT','RELEASED','PARTIAL_RECEIVED','RECEIVED','CLOSED','CANCELLED')),
 CONSTRAINT ck_mom_po_amount CHECK(total_amount>=0),
 CONSTRAINT ck_mom_po_exchange CHECK(exchange_rate>0),
 CONSTRAINT ck_mom_po_dates CHECK(expected_date IS NULL OR expected_date>=order_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='MOM purchase order';

CREATE TABLE mom_purchase_order_line (
 id BIGINT NOT NULL, tenant_id BIGINT NOT NULL, purchase_order_id BIGINT NOT NULL,
 line_no INT NOT NULL, material_code VARCHAR(64) NOT NULL, warehouse_code VARCHAR(64) NOT NULL,
 ordered_quantity DECIMAL(20,6) NOT NULL, received_quantity DECIMAL(20,6) NOT NULL DEFAULT 0,
 rejected_quantity DECIMAL(20,6) NOT NULL DEFAULT 0, unit_code VARCHAR(16) NOT NULL,
 unit_price DECIMAL(20,6) NOT NULL, line_amount DECIMAL(20,4) NOT NULL,
 expected_date DATE, line_status VARCHAR(20) NOT NULL DEFAULT 'OPEN', remark VARCHAR(500),
 created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
 PRIMARY KEY(id), UNIQUE KEY uk_mom_po_line_tenant_id(tenant_id,id),
 UNIQUE KEY uk_mom_po_line_no(tenant_id,purchase_order_id,line_no),
 KEY idx_mom_po_line_material(tenant_id,material_code),
 CONSTRAINT fk_mom_po_line_header FOREIGN KEY(tenant_id,purchase_order_id) REFERENCES mom_purchase_order(tenant_id,id),
 CONSTRAINT fk_mom_po_line_material FOREIGN KEY(tenant_id,material_code) REFERENCES mom_material(tenant_id,material_code),
 CONSTRAINT fk_mom_po_line_warehouse FOREIGN KEY(tenant_id,warehouse_code) REFERENCES mom_warehouse(tenant_id,warehouse_code),
 CONSTRAINT ck_mom_po_line_qty CHECK(ordered_quantity>0 AND received_quantity>=0 AND rejected_quantity>=0 AND received_quantity+rejected_quantity<=ordered_quantity),
 CONSTRAINT ck_mom_po_line_price CHECK(unit_price>=0 AND line_amount>=0),
 CONSTRAINT ck_mom_po_line_status CHECK(line_status IN ('OPEN','PARTIAL','RECEIVED','CLOSED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='MOM purchase order lines';

CREATE TABLE mom_purchase_receipt (
 id BIGINT NOT NULL, tenant_id BIGINT NOT NULL, receipt_no VARCHAR(64) NOT NULL,
 purchase_order_id BIGINT NOT NULL, receipt_status VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
 received_at DATETIME NOT NULL, received_by BIGINT, idempotency_key VARCHAR(128) NOT NULL,
 remark VARCHAR(500), posted_at DATETIME, created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 PRIMARY KEY(id), UNIQUE KEY uk_mom_receipt_tenant_id(tenant_id,id),
 UNIQUE KEY uk_mom_receipt_no(tenant_id,receipt_no),
 UNIQUE KEY uk_mom_receipt_idempotency(tenant_id,idempotency_key),
 KEY idx_mom_receipt_order(tenant_id,purchase_order_id,received_at),
 CONSTRAINT fk_mom_receipt_order FOREIGN KEY(tenant_id,purchase_order_id) REFERENCES mom_purchase_order(tenant_id,id),
 CONSTRAINT ck_mom_receipt_status CHECK(receipt_status IN ('DRAFT','POSTED','CANCELLED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='MOM purchase receipt';

CREATE TABLE mom_purchase_receipt_line (
 id BIGINT NOT NULL, tenant_id BIGINT NOT NULL, receipt_id BIGINT NOT NULL,
 line_no INT NOT NULL, purchase_order_line_id BIGINT NOT NULL,
 received_quantity DECIMAL(20,6) NOT NULL, accepted_quantity DECIMAL(20,6) NOT NULL,
 rejected_quantity DECIMAL(20,6) NOT NULL DEFAULT 0, inventory_transaction_id BIGINT,
 remark VARCHAR(500), created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 PRIMARY KEY(id), UNIQUE KEY uk_mom_receipt_line_tenant_id(tenant_id,id),
 UNIQUE KEY uk_mom_receipt_line_no(tenant_id,receipt_id,line_no),
 UNIQUE KEY uk_mom_receipt_line_txn(tenant_id,inventory_transaction_id),
 CONSTRAINT fk_mom_receipt_line_header FOREIGN KEY(tenant_id,receipt_id) REFERENCES mom_purchase_receipt(tenant_id,id),
 CONSTRAINT fk_mom_receipt_line_po_line FOREIGN KEY(tenant_id,purchase_order_line_id) REFERENCES mom_purchase_order_line(tenant_id,id),
 CONSTRAINT fk_mom_receipt_line_inventory FOREIGN KEY(tenant_id,inventory_transaction_id) REFERENCES mom_inventory_transaction(tenant_id,id),
 CONSTRAINT ck_mom_receipt_line_qty CHECK(received_quantity>0 AND accepted_quantity>=0 AND rejected_quantity>=0 AND accepted_quantity+rejected_quantity=received_quantity)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='MOM purchase receipt lines linked to inventory ledger';



-- ===== db/migration/V015__sales_production_work_execution.sql =====
-- Tenant-scoped sales demand and production execution foundation (MySQL 8.0).
-- Apply after V011. The schema intentionally separates sales demand, production orders,
-- work orders, operation snapshots and immutable shop-floor reports.

CREATE TABLE mom_customer (
  id BIGINT NOT NULL,
  tenant_id BIGINT NOT NULL,
  customer_code VARCHAR(64) NOT NULL,
  customer_name VARCHAR(160) NOT NULL,
  customer_status VARCHAR(20) NOT NULL DEFAULT 'ENABLED',
  region VARCHAR(64) NULL,
  credit_days INT NOT NULL DEFAULT 0,
  contact_name VARCHAR(80) NULL,
  contact_phone VARCHAR(40) NULL,
  email VARCHAR(160) NULL,
  address VARCHAR(500) NULL,
  remark VARCHAR(500) NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_mom_customer_tenant_id (tenant_id,id),
  UNIQUE KEY uk_mom_customer_code (tenant_id,customer_code),
  KEY idx_mom_customer_status (tenant_id,customer_status,deleted),
  CONSTRAINT fk_mom_customer_tenant FOREIGN KEY (tenant_id) REFERENCES mom_tenant(id),
  CONSTRAINT ck_mom_customer_credit_days CHECK (credit_days >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='MOM customer master';

CREATE TABLE mom_sales_order (
  id BIGINT NOT NULL,
  tenant_id BIGINT NOT NULL,
  sales_order_no VARCHAR(64) NOT NULL,
  customer_code VARCHAR(64) NOT NULL,
  order_date DATE NOT NULL,
  requested_delivery_date DATE NULL,
  order_status VARCHAR(24) NOT NULL DEFAULT 'DRAFT' COMMENT 'DRAFT, CONFIRMED, RELEASED, PARTIAL_SHIPPED, SHIPPED, CANCELLED',
  currency_code CHAR(3) NOT NULL DEFAULT 'CNY',
  total_amount DECIMAL(20,4) NOT NULL DEFAULT 0,
  remark VARCHAR(500) NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_mom_sales_order_tenant_id (tenant_id,id),
  UNIQUE KEY uk_mom_sales_order_no (tenant_id,sales_order_no),
  KEY idx_mom_sales_order_customer_date (tenant_id,customer_code,order_date),
  KEY idx_mom_sales_order_status_due (tenant_id,order_status,requested_delivery_date),
  CONSTRAINT fk_mom_sales_order_tenant FOREIGN KEY (tenant_id) REFERENCES mom_tenant(id),
  CONSTRAINT fk_mom_sales_order_customer FOREIGN KEY (tenant_id,customer_code)
    REFERENCES mom_customer(tenant_id,customer_code),
  CONSTRAINT ck_mom_sales_order_amount CHECK (total_amount >= 0),
  CONSTRAINT ck_mom_sales_order_delivery CHECK (requested_delivery_date IS NULL OR requested_delivery_date >= order_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='MOM sales order header';

CREATE TABLE mom_sales_order_line (
  id BIGINT NOT NULL,
  tenant_id BIGINT NOT NULL,
  sales_order_id BIGINT NOT NULL,
  line_no INT NOT NULL,
  material_code VARCHAR(64) NOT NULL,
  ordered_quantity DECIMAL(20,6) NOT NULL,
  shipped_quantity DECIMAL(20,6) NOT NULL DEFAULT 0,
  unit_code VARCHAR(16) NOT NULL,
  unit_price DECIMAL(20,6) NOT NULL DEFAULT 0,
  line_amount DECIMAL(20,4) NOT NULL DEFAULT 0,
  requested_delivery_date DATE NULL,
  line_status VARCHAR(20) NOT NULL DEFAULT 'OPEN' COMMENT 'OPEN, PARTIAL_SHIPPED, SHIPPED, CLOSED',
  remark VARCHAR(500) NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_mom_sales_line_tenant_id (tenant_id,id),
  UNIQUE KEY uk_mom_sales_line_no (tenant_id,sales_order_id,line_no),
  UNIQUE KEY uk_mom_sales_line_order_line (tenant_id,sales_order_id,id),
  KEY idx_mom_sales_line_material (tenant_id,material_code),
  CONSTRAINT fk_mom_sales_line_order FOREIGN KEY (tenant_id,sales_order_id)
    REFERENCES mom_sales_order(tenant_id,id),
  CONSTRAINT fk_mom_sales_line_material FOREIGN KEY (tenant_id,material_code)
    REFERENCES mom_material(tenant_id,material_code),
  CONSTRAINT ck_mom_sales_line_quantity CHECK (ordered_quantity > 0 AND shipped_quantity >= 0 AND shipped_quantity <= ordered_quantity),
  CONSTRAINT ck_mom_sales_line_price CHECK (unit_price >= 0 AND line_amount >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='MOM sales order line';

CREATE TABLE mom_production_order (
  id BIGINT NOT NULL,
  tenant_id BIGINT NOT NULL,
  production_order_no VARCHAR(64) NOT NULL,
  source_sales_order_id BIGINT NULL,
  source_sales_order_line_id BIGINT NULL,
  product_material_code VARCHAR(64) NOT NULL,
  planned_quantity DECIMAL(20,6) NOT NULL,
  completed_quantity DECIMAL(20,6) NOT NULL DEFAULT 0,
  scrapped_quantity DECIMAL(20,6) NOT NULL DEFAULT 0,
  production_status VARCHAR(24) NOT NULL DEFAULT 'DRAFT' COMMENT 'DRAFT, RELEASED, IN_PROGRESS, COMPLETED, CANCELLED',
  planned_start_date DATE NULL,
  due_date DATE NOT NULL,
  bom_id BIGINT NULL,
  routing_id BIGINT NULL,
  lot_no VARCHAR(64) NULL,
  priority_no INT NOT NULL DEFAULT 5,
  remark VARCHAR(500) NULL,
  released_by BIGINT NULL,
  released_at DATETIME NULL,
  started_at DATETIME NULL,
  completed_at DATETIME NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_mom_production_order_tenant_id (tenant_id,id),
  UNIQUE KEY uk_mom_production_order_no (tenant_id,production_order_no),
  KEY idx_mom_production_order_status_due (tenant_id,production_status,due_date,priority_no),
  KEY idx_mom_production_order_sales (tenant_id,source_sales_order_id,source_sales_order_line_id),
  CONSTRAINT fk_mom_production_order_tenant FOREIGN KEY (tenant_id) REFERENCES mom_tenant(id),
  CONSTRAINT fk_mom_production_order_sales FOREIGN KEY (tenant_id,source_sales_order_id)
    REFERENCES mom_sales_order(tenant_id,id),
  CONSTRAINT fk_mom_production_order_sales_line FOREIGN KEY (tenant_id,source_sales_order_id,source_sales_order_line_id)
    REFERENCES mom_sales_order_line(tenant_id,sales_order_id,id),
  CONSTRAINT fk_mom_production_order_product FOREIGN KEY (tenant_id,product_material_code)
    REFERENCES mom_material(tenant_id,material_code),
  CONSTRAINT fk_mom_production_order_bom FOREIGN KEY (tenant_id,bom_id)
    REFERENCES mom_bom(tenant_id,id),
  CONSTRAINT fk_mom_production_order_routing FOREIGN KEY (tenant_id,routing_id)
    REFERENCES mom_routing(tenant_id,id),
  CONSTRAINT ck_mom_production_order_quantity CHECK (planned_quantity > 0 AND completed_quantity >= 0 AND scrapped_quantity >= 0 AND completed_quantity + scrapped_quantity <= planned_quantity),
  CONSTRAINT ck_mom_production_order_priority CHECK (priority_no BETWEEN 1 AND 9),
  CONSTRAINT ck_mom_production_order_sales_pair CHECK ((source_sales_order_id IS NULL AND source_sales_order_line_id IS NULL) OR (source_sales_order_id IS NOT NULL AND source_sales_order_line_id IS NOT NULL))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='MOM production order';

CREATE TABLE mom_work_order (
  id BIGINT NOT NULL,
  tenant_id BIGINT NOT NULL,
  work_order_no VARCHAR(64) NOT NULL,
  production_order_id BIGINT NOT NULL,
  product_material_code VARCHAR(64) NOT NULL,
  planned_quantity DECIMAL(20,6) NOT NULL,
  completed_quantity DECIMAL(20,6) NOT NULL DEFAULT 0,
  scrapped_quantity DECIMAL(20,6) NOT NULL DEFAULT 0,
  work_order_status VARCHAR(24) NOT NULL DEFAULT 'CREATED' COMMENT 'CREATED, RELEASED, IN_PROGRESS, ON_HOLD, COMPLETED, CANCELLED',
  lot_no VARCHAR(64) NULL,
  planned_start_at DATETIME NULL,
  planned_end_at DATETIME NULL,
  started_at DATETIME NULL,
  completed_at DATETIME NULL,
  assigned_team_code VARCHAR(64) NULL,
  remark VARCHAR(500) NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_mom_work_order_tenant_id (tenant_id,id),
  UNIQUE KEY uk_mom_work_order_no (tenant_id,work_order_no),
  KEY idx_mom_work_order_production (tenant_id,production_order_id),
  KEY idx_mom_work_order_status (tenant_id,work_order_status,planned_start_at),
  CONSTRAINT fk_mom_work_order_production FOREIGN KEY (tenant_id,production_order_id)
    REFERENCES mom_production_order(tenant_id,id),
  CONSTRAINT fk_mom_work_order_product FOREIGN KEY (tenant_id,product_material_code)
    REFERENCES mom_material(tenant_id,material_code),
  CONSTRAINT ck_mom_work_order_quantity CHECK (planned_quantity > 0 AND completed_quantity >= 0 AND scrapped_quantity >= 0 AND completed_quantity + scrapped_quantity <= planned_quantity)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='MOM work order';

CREATE TABLE mom_work_order_operation (
  id BIGINT NOT NULL,
  tenant_id BIGINT NOT NULL,
  work_order_id BIGINT NOT NULL,
  routing_operation_id BIGINT NULL,
  operation_no INT NOT NULL,
  operation_code VARCHAR(64) NOT NULL,
  operation_name VARCHAR(160) NOT NULL,
  work_center_code VARCHAR(64) NULL,
  standard_setup_minutes DECIMAL(12,3) NOT NULL DEFAULT 0,
  standard_run_minutes DECIMAL(12,3) NOT NULL DEFAULT 0,
  planned_quantity DECIMAL(20,6) NOT NULL,
  completed_quantity DECIMAL(20,6) NOT NULL DEFAULT 0,
  scrapped_quantity DECIMAL(20,6) NOT NULL DEFAULT 0,
  operation_status VARCHAR(24) NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING, DISPATCHED, IN_PROGRESS, COMPLETED, ON_HOLD, SKIPPED',
  started_at DATETIME NULL,
  completed_at DATETIME NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_mom_work_operation_tenant_id (tenant_id,id),
  UNIQUE KEY uk_mom_work_operation_no (tenant_id,work_order_id,operation_no),
  KEY idx_mom_work_operation_center (tenant_id,work_center_code,operation_status),
  CONSTRAINT fk_mom_work_operation_work FOREIGN KEY (tenant_id,work_order_id)
    REFERENCES mom_work_order(tenant_id,id),
  CONSTRAINT fk_mom_work_operation_routing FOREIGN KEY (tenant_id,routing_operation_id)
    REFERENCES mom_routing_operation(tenant_id,id),
  CONSTRAINT ck_mom_work_operation_minutes CHECK (standard_setup_minutes >= 0 AND standard_run_minutes >= 0),
  CONSTRAINT ck_mom_work_operation_quantity CHECK (planned_quantity > 0 AND completed_quantity >= 0 AND scrapped_quantity >= 0 AND completed_quantity + scrapped_quantity <= planned_quantity)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='MOM work order operation snapshot';

CREATE TABLE mom_work_report (
  id BIGINT NOT NULL,
  tenant_id BIGINT NOT NULL,
  report_no VARCHAR(64) NOT NULL,
  work_order_id BIGINT NOT NULL,
  work_order_operation_id BIGINT NOT NULL,
  good_quantity DECIMAL(20,6) NOT NULL,
  scrap_quantity DECIMAL(20,6) NOT NULL DEFAULT 0,
  operator_user_id BIGINT NOT NULL,
  shift_code VARCHAR(24) NOT NULL,
  reported_at DATETIME NOT NULL,
  idempotency_key VARCHAR(128) NOT NULL,
  remark VARCHAR(500) NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_mom_work_report_tenant_id (tenant_id,id),
  UNIQUE KEY uk_mom_work_report_no (tenant_id,report_no),
  UNIQUE KEY uk_mom_work_report_idempotency (tenant_id,idempotency_key),
  KEY idx_mom_work_report_operation_time (tenant_id,work_order_operation_id,reported_at),
  CONSTRAINT fk_mom_work_report_work FOREIGN KEY (tenant_id,work_order_id)
    REFERENCES mom_work_order(tenant_id,id),
  CONSTRAINT fk_mom_work_report_operation FOREIGN KEY (tenant_id,work_order_operation_id)
    REFERENCES mom_work_order_operation(tenant_id,id),
  CONSTRAINT ck_mom_work_report_quantity CHECK (good_quantity >= 0 AND scrap_quantity >= 0 AND good_quantity + scrap_quantity > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='MOM immutable shop-floor report';




-- ===== db/migration/V017__quality_inspection_and_nonconformance.sql =====
-- Tenant-scoped inspection plans, inspection lots, measured results and nonconformance disposition.
-- MySQL 8.0. Quality findings are append-only; stock/WIP disposition posting is performed by
-- a separate integration workflow and is deliberately not implied by these quality records.

CREATE TABLE mom_quality_plan (
  id BIGINT NOT NULL,
  tenant_id BIGINT NOT NULL,
  plan_code VARCHAR(64) NOT NULL,
  plan_name VARCHAR(160) NOT NULL,
  material_code VARCHAR(64) NOT NULL,
  inspection_type VARCHAR(24) NOT NULL COMMENT 'INCOMING, IN_PROCESS, FINAL',
  revision_no INT NOT NULL,
  plan_status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' COMMENT 'DRAFT, RELEASED, OBSOLETE',
  effective_from DATE NOT NULL,
  effective_to DATE NULL,
  sampling_method VARCHAR(32) NOT NULL DEFAULT 'FIXED_SAMPLE',
  remark VARCHAR(500) NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_mom_quality_plan_tenant_id (tenant_id,id),
  UNIQUE KEY uk_mom_quality_plan_revision (tenant_id,plan_code,revision_no),
  KEY idx_mom_quality_plan_effective (tenant_id,material_code,inspection_type,plan_status,effective_from,effective_to),
  CONSTRAINT fk_mom_quality_plan_tenant FOREIGN KEY (tenant_id) REFERENCES mom_tenant(id),
  CONSTRAINT fk_mom_quality_plan_material FOREIGN KEY (tenant_id,material_code) REFERENCES mom_material(tenant_id,material_code),
  CONSTRAINT ck_mom_quality_plan_revision CHECK (revision_no > 0),
  CONSTRAINT ck_mom_quality_plan_range CHECK (effective_to IS NULL OR effective_to >= effective_from)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='MOM quality inspection plan';

CREATE TABLE mom_quality_plan_characteristic (
  id BIGINT NOT NULL,
  tenant_id BIGINT NOT NULL,
  quality_plan_id BIGINT NOT NULL,
  characteristic_code VARCHAR(64) NOT NULL,
  characteristic_name VARCHAR(160) NOT NULL,
  characteristic_type VARCHAR(20) NOT NULL COMMENT 'VARIABLE, ATTRIBUTE',
  unit_code VARCHAR(16) NULL,
  lower_spec DECIMAL(20,6) NULL,
  upper_spec DECIMAL(20,6) NULL,
  sample_size INT NOT NULL,
  acceptance_number INT NOT NULL DEFAULT 0,
  sequence_no INT NOT NULL,
  inspection_method VARCHAR(160) NULL,
  required_flag TINYINT NOT NULL DEFAULT 1,
  remark VARCHAR(500) NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_mom_quality_characteristic_tenant_id (tenant_id,id),
  UNIQUE KEY uk_mom_quality_characteristic_code (tenant_id,quality_plan_id,characteristic_code),
  KEY idx_mom_quality_characteristic_sequence (tenant_id,quality_plan_id,sequence_no),
  CONSTRAINT fk_mom_quality_characteristic_plan FOREIGN KEY (tenant_id,quality_plan_id)
    REFERENCES mom_quality_plan(tenant_id,id),
  CONSTRAINT ck_mom_quality_characteristic_sample CHECK (sample_size > 0 AND acceptance_number >= 0 AND acceptance_number < sample_size),
  CONSTRAINT ck_mom_quality_characteristic_spec CHECK (lower_spec IS NULL OR upper_spec IS NULL OR lower_spec <= upper_spec),
  CONSTRAINT ck_mom_quality_characteristic_required CHECK (required_flag IN (0,1)),
  CONSTRAINT ck_mom_quality_characteristic_type CHECK (
    (characteristic_type='VARIABLE' AND unit_code IS NOT NULL AND (lower_spec IS NOT NULL OR upper_spec IS NOT NULL))
    OR (characteristic_type='ATTRIBUTE' AND lower_spec IS NULL AND upper_spec IS NULL)
  )
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='MOM inspection characteristics and acceptance criteria';

CREATE TABLE mom_inspection_lot (
  id BIGINT NOT NULL,
  tenant_id BIGINT NOT NULL,
  lot_no VARCHAR(64) NOT NULL,
  quality_plan_id BIGINT NOT NULL,
  inspection_type VARCHAR(24) NOT NULL,
  source_document_type VARCHAR(32) NOT NULL,
  source_document_no VARCHAR(64) NOT NULL,
  source_document_line_id BIGINT NULL,
  material_code VARCHAR(64) NOT NULL,
  warehouse_code VARCHAR(64) NULL,
  batch_no VARCHAR(64) NULL,
  inspection_quantity DECIMAL(20,6) NOT NULL,
  inspected_quantity INT NOT NULL DEFAULT 0 COMMENT 'Number of recorded samples',
  passed_quantity DECIMAL(20,6) NOT NULL DEFAULT 0,
  failed_quantity DECIMAL(20,6) NOT NULL DEFAULT 0,
  lot_status VARCHAR(24) NOT NULL DEFAULT 'OPEN' COMMENT 'OPEN, IN_PROGRESS, PASSED, FAILED, CLOSED',
  opened_by BIGINT NOT NULL,
  opened_at DATETIME NOT NULL,
  closed_by BIGINT NULL,
  closed_at DATETIME NULL,
  remark VARCHAR(500) NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_mom_inspection_lot_tenant_id (tenant_id,id),
  UNIQUE KEY uk_mom_inspection_lot_no (tenant_id,lot_no),
  KEY idx_mom_inspection_lot_source (tenant_id,source_document_type,source_document_no),
  KEY idx_mom_inspection_lot_status (tenant_id,lot_status,opened_at),
  CONSTRAINT fk_mom_inspection_lot_plan FOREIGN KEY (tenant_id,quality_plan_id)
    REFERENCES mom_quality_plan(tenant_id,id),
  CONSTRAINT fk_mom_inspection_lot_material FOREIGN KEY (tenant_id,material_code)
    REFERENCES mom_material(tenant_id,material_code),
  CONSTRAINT fk_mom_inspection_lot_warehouse FOREIGN KEY (tenant_id,warehouse_code)
    REFERENCES mom_warehouse(tenant_id,warehouse_code),
  CONSTRAINT ck_mom_inspection_lot_quantity CHECK (inspection_quantity > 0 AND inspected_quantity >= 0 AND passed_quantity >= 0 AND failed_quantity >= 0),
  CONSTRAINT ck_mom_inspection_lot_type CHECK (inspection_type IN ('INCOMING','IN_PROCESS','FINAL'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='MOM inspection lot';

CREATE TABLE mom_inspection_result (
  id BIGINT NOT NULL,
  tenant_id BIGINT NOT NULL,
  inspection_lot_id BIGINT NOT NULL,
  characteristic_id BIGINT NOT NULL,
  sample_no INT NOT NULL,
  measured_value DECIMAL(20,6) NULL,
  attribute_result VARCHAR(8) NULL COMMENT 'PASS, FAIL',
  result_status VARCHAR(8) NOT NULL COMMENT 'PASS, FAIL',
  inspector_user_id BIGINT NOT NULL,
  inspected_at DATETIME NOT NULL,
  remark VARCHAR(500) NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_mom_inspection_result_tenant_id (tenant_id,id),
  UNIQUE KEY uk_mom_inspection_result_sample (tenant_id,inspection_lot_id,characteristic_id,sample_no),
  KEY idx_mom_inspection_result_characteristic (tenant_id,characteristic_id,result_status),
  CONSTRAINT fk_mom_inspection_result_lot FOREIGN KEY (tenant_id,inspection_lot_id)
    REFERENCES mom_inspection_lot(tenant_id,id),
  CONSTRAINT fk_mom_inspection_result_characteristic FOREIGN KEY (tenant_id,characteristic_id)
    REFERENCES mom_quality_plan_characteristic(tenant_id,id),
  CONSTRAINT ck_mom_inspection_result_sample CHECK (sample_no > 0),
  CONSTRAINT ck_mom_inspection_result_status CHECK (result_status IN ('PASS','FAIL')),
  CONSTRAINT ck_mom_inspection_result_attribute CHECK (attribute_result IS NULL OR attribute_result IN ('PASS','FAIL'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='Immutable inspection sample result';

CREATE TABLE mom_nonconformance (
  id BIGINT NOT NULL,
  tenant_id BIGINT NOT NULL,
  ncr_no VARCHAR(64) NOT NULL,
  inspection_lot_id BIGINT NOT NULL,
  defect_code VARCHAR(64) NOT NULL,
  severity VARCHAR(16) NOT NULL COMMENT 'MINOR, MAJOR, CRITICAL',
  defect_quantity DECIMAL(20,6) NOT NULL,
  disposition VARCHAR(24) NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING, REWORK, USE_AS_IS, REJECT, RETURN_TO_SUPPLIER',
  ncr_status VARCHAR(20) NOT NULL DEFAULT 'OPEN' COMMENT 'OPEN, DISPOSITIONED, CLOSED',
  opened_by BIGINT NOT NULL,
  opened_at DATETIME NOT NULL,
  disposition_by BIGINT NULL,
  disposition_at DATETIME NULL,
  closed_by BIGINT NULL,
  closed_at DATETIME NULL,
  remark VARCHAR(500) NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_mom_nonconformance_tenant_id (tenant_id,id),
  UNIQUE KEY uk_mom_nonconformance_no (tenant_id,ncr_no),
  KEY idx_mom_nonconformance_lot (tenant_id,inspection_lot_id,ncr_status),
  CONSTRAINT fk_mom_nonconformance_lot FOREIGN KEY (tenant_id,inspection_lot_id)
    REFERENCES mom_inspection_lot(tenant_id,id),
  CONSTRAINT ck_mom_nonconformance_quantity CHECK (defect_quantity > 0),
  CONSTRAINT ck_mom_nonconformance_severity CHECK (severity IN ('MINOR','MAJOR','CRITICAL')),
  CONSTRAINT ck_mom_nonconformance_disposition CHECK (disposition IN ('PENDING','REWORK','USE_AS_IS','REJECT','RETURN_TO_SUPPLIER'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='MOM nonconformance record';

CREATE TABLE mom_quality_disposition_history (
  id BIGINT NOT NULL,
  tenant_id BIGINT NOT NULL,
  nonconformance_id BIGINT NOT NULL,
  previous_disposition VARCHAR(24) NOT NULL,
  new_disposition VARCHAR(24) NOT NULL,
  actor_user_id BIGINT NOT NULL,
  action_at DATETIME NOT NULL,
  reason VARCHAR(500) NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_mom_quality_disposition_tenant_id (tenant_id,id),
  KEY idx_mom_quality_disposition_ncr (tenant_id,nonconformance_id,action_at),
  CONSTRAINT fk_mom_quality_disposition_ncr FOREIGN KEY (tenant_id,nonconformance_id)
    REFERENCES mom_nonconformance(tenant_id,id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='Append-only quality disposition history';



-- ===== db/migration/V019__manufacturing_execution_trace.sql =====
-- Append-only production genealogy events. Apply after V017 on MySQL 8.0.
-- Work-order/report/operation references are tenant-composite to prevent cross-tenant links.
CREATE TABLE mom_production_trace_event (
  id BIGINT NOT NULL,
  tenant_id BIGINT NOT NULL,
  event_no VARCHAR(64) NOT NULL,
  event_type VARCHAR(32) NOT NULL COMMENT 'OPERATION_DISPATCHED, WORK_REPORTED',
  work_order_id BIGINT NOT NULL,
  work_order_operation_id BIGINT NOT NULL,
  work_report_id BIGINT NULL,
  actor_user_id BIGINT NOT NULL,
  event_at DATETIME NOT NULL,
  event_summary VARCHAR(500) NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_mom_trace_event_tenant_id (tenant_id,id),
  UNIQUE KEY uk_mom_trace_event_no (tenant_id,event_no),
  KEY idx_mom_trace_event_work_order (tenant_id,work_order_id,event_at,id),
  KEY idx_mom_trace_event_operation (tenant_id,work_order_operation_id,event_at,id),
  KEY idx_mom_trace_event_report (tenant_id,work_report_id),
  CONSTRAINT fk_mom_trace_event_work_order FOREIGN KEY (tenant_id,work_order_id)
    REFERENCES mom_work_order(tenant_id,id),
  CONSTRAINT fk_mom_trace_event_operation FOREIGN KEY (tenant_id,work_order_operation_id)
    REFERENCES mom_work_order_operation(tenant_id,id),
  CONSTRAINT fk_mom_trace_event_report FOREIGN KEY (tenant_id,work_report_id)
    REFERENCES mom_work_report(tenant_id,id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci
  COMMENT='Append-only work-order operation and reporting genealogy';



-- ===== db/migration/V020__work_order_material_issue_return_lot.sql =====
-- Production material issue/return/supplement requests and lot-level stock ledger.
-- Apply after V019. Aggregate inventory balances remain the source for available stock;
-- lot balances must reconcile to the aggregate by tenant/material/warehouse.
CREATE TABLE mom_inventory_lot_balance (
  id BIGINT NOT NULL,
  tenant_id BIGINT NOT NULL,
  material_code VARCHAR(64) NOT NULL,
  warehouse_code VARCHAR(64) NOT NULL,
  lot_no VARCHAR(64) NOT NULL,
  on_hand_quantity DECIMAL(20,6) NOT NULL DEFAULT 0,
  row_version BIGINT NOT NULL DEFAULT 0,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_mom_inventory_lot_tenant_id (tenant_id,id),
  UNIQUE KEY uk_mom_inventory_lot_location (tenant_id,material_code,warehouse_code,lot_no),
  KEY idx_mom_inventory_lot_lookup (tenant_id,material_code,lot_no,warehouse_code),
  CONSTRAINT fk_mom_inventory_lot_material FOREIGN KEY (tenant_id,material_code)
    REFERENCES mom_material(tenant_id,material_code),
  CONSTRAINT fk_mom_inventory_lot_warehouse FOREIGN KEY (tenant_id,warehouse_code)
    REFERENCES mom_warehouse(tenant_id,warehouse_code),
  CONSTRAINT ck_mom_inventory_lot_quantity CHECK (on_hand_quantity >= 0 AND row_version >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='Lot-level inventory balance';

ALTER TABLE mom_inventory_transaction
  ADD COLUMN lot_no VARCHAR(64) NULL AFTER warehouse_code,
  ADD COLUMN work_order_no VARCHAR(64) NULL AFTER source_document_no,
  ADD COLUMN operation_no INT NULL AFTER work_order_no,
  ADD KEY idx_mom_inventory_txn_work_order (tenant_id,work_order_no,operation_no,occurred_at);

ALTER TABLE mom_work_order_operation
  ADD UNIQUE KEY uk_mom_work_operation_work_id (tenant_id,work_order_id,id);

CREATE TABLE mom_work_order_material_request (
  id BIGINT NOT NULL,
  tenant_id BIGINT NOT NULL,
  request_no VARCHAR(64) NOT NULL,
  request_type VARCHAR(16) NOT NULL COMMENT 'ISSUE, RETURN, SUPPLEMENT',
  request_status VARCHAR(24) NOT NULL DEFAULT 'DRAFT' COMMENT 'DRAFT, PENDING_APPROVAL, APPROVED, REJECTED, POSTED',
  work_order_id BIGINT NOT NULL,
  work_order_operation_id BIGINT NULL,
  requested_by BIGINT NOT NULL,
  approved_by BIGINT NULL,
  approved_at DATETIME NULL,
  approval_reason VARCHAR(500) NULL,
  posted_at DATETIME NULL,
  remark VARCHAR(500) NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_mom_wo_material_request_tenant_id (tenant_id,id),
  UNIQUE KEY uk_mom_wo_material_request_no (tenant_id,request_no),
  KEY idx_mom_wo_material_request_work (tenant_id,work_order_id,request_status),
  CONSTRAINT fk_mom_wo_material_request_work FOREIGN KEY (tenant_id,work_order_id)
    REFERENCES mom_work_order(tenant_id,id),
  CONSTRAINT fk_mom_wo_material_request_operation FOREIGN KEY (tenant_id,work_order_id,work_order_operation_id)
    REFERENCES mom_work_order_operation(tenant_id,work_order_id,id),
  CONSTRAINT ck_mom_wo_material_request_type CHECK (request_type IN ('ISSUE','RETURN','SUPPLEMENT')),
  CONSTRAINT ck_mom_wo_material_request_status CHECK (request_status IN ('DRAFT','PENDING_APPROVAL','APPROVED','REJECTED','POSTED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='Work-order material issue, return and supplement request';

CREATE TABLE mom_work_order_material_request_line (
  id BIGINT NOT NULL,
  tenant_id BIGINT NOT NULL,
  request_id BIGINT NOT NULL,
  line_no INT NOT NULL,
  material_code VARCHAR(64) NOT NULL,
  warehouse_code VARCHAR(64) NOT NULL,
  lot_no VARCHAR(64) NOT NULL,
  requested_quantity DECIMAL(20,6) NOT NULL,
  posted_quantity DECIMAL(20,6) NOT NULL DEFAULT 0,
  inventory_transaction_id BIGINT NULL,
  remark VARCHAR(500) NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_mom_wo_material_line_tenant_id (tenant_id,id),
  UNIQUE KEY uk_mom_wo_material_line_no (tenant_id,request_id,line_no),
  KEY idx_mom_wo_material_line_material (tenant_id,material_code,warehouse_code,lot_no),
  KEY idx_mom_wo_material_line_txn (tenant_id,inventory_transaction_id),
  CONSTRAINT fk_mom_wo_material_line_request FOREIGN KEY (tenant_id,request_id)
    REFERENCES mom_work_order_material_request(tenant_id,id),
  CONSTRAINT fk_mom_wo_material_line_material FOREIGN KEY (tenant_id,material_code)
    REFERENCES mom_material(tenant_id,material_code),
  CONSTRAINT fk_mom_wo_material_line_warehouse FOREIGN KEY (tenant_id,warehouse_code)
    REFERENCES mom_warehouse(tenant_id,warehouse_code),
  CONSTRAINT fk_mom_wo_material_line_lot FOREIGN KEY (tenant_id,material_code,warehouse_code,lot_no)
    REFERENCES mom_inventory_lot_balance(tenant_id,material_code,warehouse_code,lot_no),
  CONSTRAINT fk_mom_wo_material_line_txn FOREIGN KEY (tenant_id,inventory_transaction_id)
    REFERENCES mom_inventory_transaction(tenant_id,id),
  CONSTRAINT ck_mom_wo_material_line_quantity CHECK (requested_quantity > 0 AND posted_quantity >= 0 AND posted_quantity <= requested_quantity)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='Work-order material request lines';



-- ===== db/migration/V021__work_order_wip_transfer.sql =====
-- Operation-to-operation WIP transfers. Posted transfers are immutable ledger events.
-- A source operation can only transfer quantity already reported good and not transferred before.
CREATE TABLE mom_work_order_wip_transfer (
  id BIGINT NOT NULL,
  tenant_id BIGINT NOT NULL,
  transfer_no VARCHAR(64) NOT NULL,
  idempotency_key VARCHAR(128) NOT NULL,
  work_order_id BIGINT NOT NULL,
  from_operation_id BIGINT NOT NULL,
  to_operation_id BIGINT NOT NULL,
  transfer_quantity DECIMAL(20,6) NOT NULL,
  transfer_status VARCHAR(16) NOT NULL DEFAULT 'POSTED' COMMENT 'POSTED, REVERSED',
  actor_user_id BIGINT NOT NULL,
  transferred_at DATETIME NOT NULL,
  remark VARCHAR(500) NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_mom_wip_transfer_tenant_id (tenant_id,id),
  UNIQUE KEY uk_mom_wip_transfer_no (tenant_id,transfer_no),
  UNIQUE KEY uk_mom_wip_transfer_idempotency (tenant_id,idempotency_key),
  KEY idx_mom_wip_transfer_source (tenant_id,work_order_id,from_operation_id,transferred_at),
  KEY idx_mom_wip_transfer_target (tenant_id,work_order_id,to_operation_id,transferred_at),
  CONSTRAINT fk_mom_wip_transfer_work FOREIGN KEY (tenant_id,work_order_id)
    REFERENCES mom_work_order(tenant_id,id),
  CONSTRAINT fk_mom_wip_transfer_from_operation FOREIGN KEY (tenant_id,work_order_id,from_operation_id)
    REFERENCES mom_work_order_operation(tenant_id,work_order_id,id),
  CONSTRAINT fk_mom_wip_transfer_to_operation FOREIGN KEY (tenant_id,work_order_id,to_operation_id)
    REFERENCES mom_work_order_operation(tenant_id,work_order_id,id),
  CONSTRAINT ck_mom_wip_transfer_distinct CHECK (from_operation_id <> to_operation_id),
  CONSTRAINT ck_mom_wip_transfer_quantity CHECK (transfer_quantity > 0),
  CONSTRAINT ck_mom_wip_transfer_status CHECK (transfer_status IN ('POSTED','REVERSED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='Work-in-process operation transfer ledger';



-- ===== db/migration/V022__quality_rework_work_order_link.sql =====
-- Rework work orders are tenant-linked to the source NCR and parent work order.
-- Rework orders copy the parent routing snapshot from the failed operation onward.
ALTER TABLE mom_work_order
  ADD COLUMN work_order_type VARCHAR(16) NOT NULL DEFAULT 'NORMAL' AFTER work_order_no,
  ADD COLUMN parent_work_order_id BIGINT NULL AFTER production_order_id,
  ADD COLUMN rework_source_ncr_id BIGINT NULL AFTER parent_work_order_id,
  ADD UNIQUE KEY uk_mom_work_order_rework_ncr (tenant_id,rework_source_ncr_id),
  ADD KEY idx_mom_work_order_parent (tenant_id,parent_work_order_id),
  ADD CONSTRAINT fk_mom_work_order_parent FOREIGN KEY (tenant_id,parent_work_order_id)
    REFERENCES mom_work_order(tenant_id,id),
  ADD CONSTRAINT fk_mom_work_order_rework_ncr FOREIGN KEY (tenant_id,rework_source_ncr_id)
    REFERENCES mom_nonconformance(tenant_id,id),
  ADD CONSTRAINT ck_mom_work_order_type CHECK (
    (work_order_type='NORMAL' AND rework_source_ncr_id IS NULL)
    OR (work_order_type='REWORK' AND rework_source_ncr_id IS NOT NULL)
  );



-- ===== db/migration/V023__finished_goods_receipt_and_sales_shipment.sql =====
-- Finished-goods receipts and sales shipment posting, both linked to immutable inventory movements.
CREATE TABLE mom_finished_goods_receipt (
  id BIGINT NOT NULL,
  tenant_id BIGINT NOT NULL,
  receipt_no VARCHAR(64) NOT NULL,
  idempotency_key VARCHAR(128) NOT NULL,
  work_order_id BIGINT NOT NULL,
  work_order_operation_id BIGINT NOT NULL,
  material_code VARCHAR(64) NOT NULL,
  warehouse_code VARCHAR(64) NOT NULL,
  lot_no VARCHAR(64) NOT NULL,
  receipt_quantity DECIMAL(20,6) NOT NULL,
  receipt_status VARCHAR(16) NOT NULL DEFAULT 'POSTED',
  inventory_transaction_id BIGINT NOT NULL,
  received_by BIGINT NOT NULL,
  received_at DATETIME NOT NULL,
  remark VARCHAR(500) NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_mom_fg_receipt_tenant_id (tenant_id,id),
  UNIQUE KEY uk_mom_fg_receipt_no (tenant_id,receipt_no),
  UNIQUE KEY uk_mom_fg_receipt_idempotency (tenant_id,idempotency_key),
  UNIQUE KEY uk_mom_fg_receipt_txn (tenant_id,inventory_transaction_id),
  KEY idx_mom_fg_receipt_work_order (tenant_id,work_order_id,received_at),
  CONSTRAINT fk_mom_fg_receipt_work FOREIGN KEY (tenant_id,work_order_id)
    REFERENCES mom_work_order(tenant_id,id),
  CONSTRAINT fk_mom_fg_receipt_operation FOREIGN KEY (tenant_id,work_order_id,work_order_operation_id)
    REFERENCES mom_work_order_operation(tenant_id,work_order_id,id),
  CONSTRAINT fk_mom_fg_receipt_material FOREIGN KEY (tenant_id,material_code)
    REFERENCES mom_material(tenant_id,material_code),
  CONSTRAINT fk_mom_fg_receipt_warehouse FOREIGN KEY (tenant_id,warehouse_code)
    REFERENCES mom_warehouse(tenant_id,warehouse_code),
  CONSTRAINT fk_mom_fg_receipt_lot FOREIGN KEY (tenant_id,material_code,warehouse_code,lot_no)
    REFERENCES mom_inventory_lot_balance(tenant_id,material_code,warehouse_code,lot_no),
  CONSTRAINT fk_mom_fg_receipt_txn FOREIGN KEY (tenant_id,inventory_transaction_id)
    REFERENCES mom_inventory_transaction(tenant_id,id),
  CONSTRAINT ck_mom_fg_receipt_quantity CHECK (receipt_quantity > 0),
  CONSTRAINT ck_mom_fg_receipt_status CHECK (receipt_status='POSTED')
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='Finished goods receipts from completed work orders';

CREATE TABLE mom_sales_shipment (
  id BIGINT NOT NULL,
  tenant_id BIGINT NOT NULL,
  shipment_no VARCHAR(64) NOT NULL,
  idempotency_key VARCHAR(128) NOT NULL,
  sales_order_id BIGINT NOT NULL,
  shipment_status VARCHAR(16) NOT NULL DEFAULT 'POSTED',
  shipped_at DATETIME NOT NULL,
  shipped_by BIGINT NOT NULL,
  remark VARCHAR(500) NULL,
  posted_at DATETIME NOT NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_mom_sales_shipment_tenant_id (tenant_id,id),
  UNIQUE KEY uk_mom_sales_shipment_no (tenant_id,shipment_no),
  UNIQUE KEY uk_mom_sales_shipment_idempotency (tenant_id,idempotency_key),
  KEY idx_mom_sales_shipment_order (tenant_id,sales_order_id,shipped_at),
  CONSTRAINT fk_mom_sales_shipment_order FOREIGN KEY (tenant_id,sales_order_id)
    REFERENCES mom_sales_order(tenant_id,id),
  CONSTRAINT ck_mom_sales_shipment_status CHECK (shipment_status='POSTED')
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='Posted customer sales shipment';

CREATE TABLE mom_sales_shipment_line (
  id BIGINT NOT NULL,
  tenant_id BIGINT NOT NULL,
  shipment_id BIGINT NOT NULL,
  sales_order_id BIGINT NOT NULL,
  sales_order_line_id BIGINT NOT NULL,
  line_no INT NOT NULL,
  material_code VARCHAR(64) NOT NULL,
  warehouse_code VARCHAR(64) NOT NULL,
  lot_no VARCHAR(64) NOT NULL,
  shipped_quantity DECIMAL(20,6) NOT NULL,
  inventory_transaction_id BIGINT NOT NULL,
  remark VARCHAR(500) NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_mom_sales_shipment_line_tenant_id (tenant_id,id),
  UNIQUE KEY uk_mom_sales_shipment_line_no (tenant_id,shipment_id,line_no),
  UNIQUE KEY uk_mom_sales_shipment_line_txn (tenant_id,inventory_transaction_id),
  KEY idx_mom_sales_shipment_line_order_line (tenant_id,sales_order_id,sales_order_line_id),
  CONSTRAINT fk_mom_sales_shipment_line_header FOREIGN KEY (tenant_id,shipment_id)
    REFERENCES mom_sales_shipment(tenant_id,id),
  CONSTRAINT fk_mom_sales_shipment_line_order FOREIGN KEY (tenant_id,sales_order_id)
    REFERENCES mom_sales_order(tenant_id,id),
  CONSTRAINT fk_mom_sales_shipment_line_order_line FOREIGN KEY (tenant_id,sales_order_id,sales_order_line_id)
    REFERENCES mom_sales_order_line(tenant_id,sales_order_id,id),
  CONSTRAINT fk_mom_sales_shipment_line_material FOREIGN KEY (tenant_id,material_code)
    REFERENCES mom_material(tenant_id,material_code),
  CONSTRAINT fk_mom_sales_shipment_line_warehouse FOREIGN KEY (tenant_id,warehouse_code)
    REFERENCES mom_warehouse(tenant_id,warehouse_code),
  CONSTRAINT fk_mom_sales_shipment_line_lot FOREIGN KEY (tenant_id,material_code,warehouse_code,lot_no)
    REFERENCES mom_inventory_lot_balance(tenant_id,material_code,warehouse_code,lot_no),
  CONSTRAINT fk_mom_sales_shipment_line_txn FOREIGN KEY (tenant_id,inventory_transaction_id)
    REFERENCES mom_inventory_transaction(tenant_id,id),
  CONSTRAINT ck_mom_sales_shipment_line_quantity CHECK (line_no > 0 AND shipped_quantity > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='Sales shipment line and stock ledger link';



-- ===== db/integration/V001__ruoyi_mom_api_docs_menu.sql =====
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



-- ===== db/integration/V002__ruoyi_mom_master_data_menu.sql =====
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



-- ===== db/demo/V007__demo_api_docs_menu.sql =====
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



-- ===== db/demo/V008__demo_stroller_manufacturer.sql =====
-- MOM demo tenant: children's bicycle / stroller manufacturer
-- MySQL 8.0; apply after upstream ry_vue.sql + MOM V001..V006 migrations.
-- Safe for a disposable/test database only. Does not create login credentials.
-- Re-runnable: deterministic IDs + ON DUPLICATE KEY UPDATE.
-- Demo tenant code: DEMO_STROLLER_001
-- Seed user is the upstream sample admin (1761100000000000001). Replace/map
-- user IDs to accounts created through the platform UI in non-upstream environments.

START TRANSACTION;

INSERT INTO mom_tenant
  (id, tenant_code, tenant_name, tenant_status, valid_from, valid_to, remark)
VALUES
  (990000000000000001, 'DEMO_STROLLER_001', '童悦童车制造有限公司（演示租户）',
   'ENABLED', '2026-01-01 00:00:00', '2030-12-31 23:59:59',
   '纯测试数据；覆盖童车/婴童推车离散装配业务，不代表真实企业')
ON DUPLICATE KEY UPDATE
  tenant_name=VALUES(tenant_name), tenant_status=VALUES(tenant_status),
  valid_from=VALUES(valid_from), valid_to=VALUES(valid_to), remark=VALUES(remark);

INSERT INTO mom_org
  (id, tenant_id, parent_id, org_code, org_name, org_type, ancestors, sort_no,
   org_status, address, contact_name, contact_phone)
VALUES
  (990000000000000010,990000000000000001,0,'GROUP','童悦制造集团','GROUP','0',1,'ENABLED','演示地址：浙江省某市','集团管理员','000-0000-0000'),
  (990000000000000011,990000000000000001,990000000000000010,'COMPANY','童悦童车制造有限公司','COMPANY','0,990000000000000010',1,'ENABLED','演示地址：浙江省某市制造园区','厂长','000-0000-0001'),
  (990000000000000012,990000000000000001,990000000000000011,'FACTORY_A','总装制造工厂','FACTORY','0,990000000000000010,990000000000000011',1,'ENABLED','制造园区A区','生产经理','000-0000-0002'),
  (990000000000000013,990000000000000001,990000000000000012,'WS_FRAME','车架加工车间','WORKSHOP','0,990000000000000010,990000000000000011,990000000000000012',1,'ENABLED','A1栋一层','车间主任','000-0000-0003'),
  (990000000000000014,990000000000000001,990000000000000012,'WS_ASSEMBLY','总装车间','WORKSHOP','0,990000000000000010,990000000000000011,990000000000000012',2,'ENABLED','A2栋一层','车间主任','000-0000-0004'),
  (990000000000000015,990000000000000001,990000000000000012,'WS_QA','质量检验中心','WORKSHOP','0,990000000000000010,990000000000000011,990000000000000012',3,'ENABLED','A2栋二层','质量主管','000-0000-0005'),
  (990000000000000016,990000000000000001,990000000000000013,'LINE_CUT','管材下料线','LINE','0,990000000000000010,990000000000000011,990000000000000012,990000000000000013',1,'ENABLED',NULL,NULL,NULL),
  (990000000000000017,990000000000000001,990000000000000013,'LINE_WELD','车架焊接线','LINE','0,990000000000000010,990000000000000011,990000000000000012,990000000000000013',2,'ENABLED',NULL,NULL,NULL),
  (990000000000000018,990000000000000001,990000000000000014,'LINE_ASSEMBLY','童车总装线','LINE','0,990000000000000010,990000000000000011,990000000000000012,990000000000000014',1,'ENABLED',NULL,NULL,NULL),
  (990000000000000019,990000000000000001,990000000000000014,'LINE_PACK','包装线','LINE','0,990000000000000010,990000000000000011,990000000000000012,990000000000000014',2,'ENABLED',NULL,NULL,NULL),
  (990000000000000020,990000000000000001,990000000000000016,'WC_CUT_01','数控切管工作中心','WORK_CENTER','0,990000000000000010,990000000000000011,990000000000000012,990000000000000013,990000000000000016',1,'ENABLED',NULL,NULL,NULL),
  (990000000000000021,990000000000000001,990000000000000017,'WC_WELD_01','车架焊接工作中心','WORK_CENTER','0,990000000000000010,990000000000000011,990000000000000012,990000000000000013,990000000000000017',1,'ENABLED',NULL,NULL,NULL),
  (990000000000000022,990000000000000001,990000000000000018,'TEAM_ASM_A','总装A班','TEAM','0,990000000000000010,990000000000000011,990000000000000012,990000000000000014,990000000000000018',1,'ENABLED',NULL,'班组长A','000-0000-0022'),
  (990000000000000023,990000000000000001,990000000000000018,'TEAM_ASM_B','总装B班','TEAM','0,990000000000000010,990000000000000011,990000000000000012,990000000000000014,990000000000000018',2,'ENABLED',NULL,'班组长B','000-0000-0023')
ON DUPLICATE KEY UPDATE
  parent_id=VALUES(parent_id), org_name=VALUES(org_name), org_type=VALUES(org_type),
  ancestors=VALUES(ancestors), sort_no=VALUES(sort_no), org_status=VALUES(org_status),
  address=VALUES(address), contact_name=VALUES(contact_name), contact_phone=VALUES(contact_phone);

INSERT INTO mom_user_tenant
  (id, tenant_id, user_id, member_status, member_role)
VALUES
  (990000000000000100,990000000000000001,1761100000000000001,'ENABLED','TENANT_ADMIN')
ON DUPLICATE KEY UPDATE member_status=VALUES(member_status), member_role=VALUES(member_role);

INSERT INTO mom_user_org_grant (id,tenant_id,user_id,org_id,scope_type)
VALUES (990000000000000101,990000000000000001,1761100000000000001,990000000000000011,'SUBTREE')
ON DUPLICATE KEY UPDATE org_id=VALUES(org_id), scope_type=VALUES(scope_type);

COMMIT;

-- Sanity checks: expected 1 tenant, 14 org nodes, 1 membership, 1 org grant.
SELECT tenant_code, tenant_name, tenant_status
  FROM mom_tenant WHERE id=990000000000000001;
SELECT org_type, COUNT(*) AS node_count
  FROM mom_org WHERE tenant_id=990000000000000001 AND deleted=0 GROUP BY org_type ORDER BY org_type;
SELECT COUNT(*) AS membership_count
  FROM mom_user_tenant WHERE tenant_id=990000000000000001 AND member_status='ENABLED';
SELECT COUNT(*) AS grant_count
  FROM mom_user_org_grant WHERE tenant_id=990000000000000001;



-- ===== db/demo/V012__demo_stroller_purchasing.sql =====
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



-- ===== db/demo/V013__demo_stroller_purchase_receipt.sql =====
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



-- ===== db/demo/V014__demo_stroller_bom_routing.sql =====
-- Deterministic stroller BOM and routing fixtures for the disposable demo tenant.
-- Apply after V008 tenant, V012 material master and V013 purchasing seeds.
START TRANSACTION;

INSERT INTO mom_bom
(id,tenant_id,bom_code,parent_material_code,revision_no,bom_status,effective_from,effective_to,change_reason,released_by,released_at,deleted)
VALUES
(990000000000000601,990000000000000001,'BOM-YX01','FG-ST-001',1,'RELEASED','2026-01-01',NULL,'演示版YX-01标准BOM',1761100000000000001,'2026-12-24 08:00:00',0),
(990000000000000602,990000000000000001,'BOM-YX02','FG-ST-002',1,'RELEASED','2026-01-01',NULL,'演示版YX-02标准BOM',1761100000000000001,'2026-12-24 08:00:00',0)
ON DUPLICATE KEY UPDATE bom_status='RELEASED',effective_from=VALUES(effective_from),
 effective_to=VALUES(effective_to),change_reason=VALUES(change_reason),released_by=VALUES(released_by),
 released_at=VALUES(released_at),deleted=0;

INSERT INTO mom_bom_line
(id,tenant_id,bom_id,line_no,component_material_code,required_quantity,unit_code,scrap_rate,issue_policy)
VALUES
(990000000000000611,990000000000000001,990000000000000601,10,'MAT-AL-001',4.200000,'kg',0.020000,'PICK'),
(990000000000000612,990000000000000001,990000000000000601,20,'MAT-TX-001',1.800000,'m',0.010000,'PICK'),
(990000000000000613,990000000000000001,990000000000000601,30,'MAT-WH-001',1.000000,'套',0.000000,'PICK'),
(990000000000000614,990000000000000001,990000000000000601,40,'MAT-BK-001',1.000000,'套',0.000000,'PICK'),
(990000000000000615,990000000000000001,990000000000000601,50,'MAT-PK-001',1.000000,'套',0.000000,'PICK'),
(990000000000000621,990000000000000001,990000000000000602,10,'MAT-AL-001',5.600000,'kg',0.020000,'PICK'),
(990000000000000622,990000000000000001,990000000000000602,20,'MAT-TX-001',2.400000,'m',0.010000,'PICK'),
(990000000000000623,990000000000000001,990000000000000602,30,'MAT-WH-001',1.000000,'套',0.000000,'PICK'),
(990000000000000624,990000000000000001,990000000000000602,40,'MAT-BK-001',1.000000,'套',0.000000,'PICK'),
(990000000000000625,990000000000000001,990000000000000602,50,'MAT-PK-001',1.000000,'套',0.000000,'PICK')
ON DUPLICATE KEY UPDATE component_material_code=VALUES(component_material_code),
 required_quantity=VALUES(required_quantity),unit_code=VALUES(unit_code),scrap_rate=VALUES(scrap_rate),issue_policy=VALUES(issue_policy);

INSERT INTO mom_routing
(id,tenant_id,routing_code,parent_material_code,revision_no,routing_status,effective_from,effective_to)
VALUES
(990000000000000701,990000000000000001,'RT-ST-01','FG-ST-001',1,'RELEASED','2026-01-01',NULL),
(990000000000000702,990000000000000001,'RT-ST-02','FG-ST-002',1,'RELEASED','2026-01-01',NULL)
ON DUPLICATE KEY UPDATE routing_status='RELEASED',effective_from=VALUES(effective_from),effective_to=VALUES(effective_to);

INSERT INTO mom_routing_operation
(id,tenant_id,routing_id,operation_no,operation_code,operation_name,work_center_code,
 standard_setup_minutes,standard_run_minutes,outsource_flag)
VALUES
(990000000000000711,990000000000000001,990000000000000701,10,'CUT','管材下料','WC_CUT_01',0.000,4.000,0),
(990000000000000712,990000000000000001,990000000000000701,20,'WELD','车架焊接','WC_WELD_01',0.000,12.000,0),
(990000000000000713,990000000000000001,990000000000000701,30,'PAINT','表面处理','OUTSOURCE-PAINT',0.000,8.000,1),
(990000000000000714,990000000000000001,990000000000000701,40,'ASSEMBLY','整车装配','LINE_ASSEMBLY',0.000,18.000,0),
(990000000000000715,990000000000000001,990000000000000701,50,'INSPECTION','成品检验','WS_QA',0.000,6.000,0),
(990000000000000716,990000000000000001,990000000000000701,60,'PACK','包装入库','LINE_PACK',0.000,5.000,0),
(990000000000000721,990000000000000001,990000000000000702,10,'CUT','管材下料','WC_CUT_01',0.000,5.000,0),
(990000000000000722,990000000000000001,990000000000000702,20,'WELD','车架焊接','WC_WELD_01',0.000,15.000,0),
(990000000000000723,990000000000000001,990000000000000702,30,'PAINT','表面处理','OUTSOURCE-PAINT',0.000,10.000,1),
(990000000000000724,990000000000000001,990000000000000702,40,'ASSEMBLY','整车装配','LINE_ASSEMBLY',0.000,25.000,0),
(990000000000000725,990000000000000001,990000000000000702,50,'INSPECTION','成品检验','WS_QA',0.000,8.000,0),
(990000000000000726,990000000000000001,990000000000000702,60,'PACK','包装入库','LINE_PACK',0.000,6.000,0)
ON DUPLICATE KEY UPDATE operation_code=VALUES(operation_code),operation_name=VALUES(operation_name),
 work_center_code=VALUES(work_center_code),standard_setup_minutes=VALUES(standard_setup_minutes),
 standard_run_minutes=VALUES(standard_run_minutes),outsource_flag=VALUES(outsource_flag);
COMMIT;



-- ===== db/demo/V016__demo_stroller_sales_production.sql =====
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



-- ===== db/demo/V018__demo_stroller_quality_inspection.sql =====
-- Quality inspection plans, sample results and nonconformance seed for the stroller demo tenant.
-- Apply after V017__quality_inspection_and_nonconformance.sql and V016 sales/production seed.
START TRANSACTION;

INSERT INTO mom_quality_plan
(id,tenant_id,plan_code,plan_name,material_code,inspection_type,revision_no,plan_status,effective_from,effective_to,sampling_method,remark,deleted)
VALUES
(990000000000000901,990000000000000001,'QP-FG-ST-001','悦行轻便推车成品检验计划','FG-ST-001','FINAL',1,'RELEASED','2026-01-01',NULL,'FIXED_SAMPLE','车架尺寸、车轮转动、外观',0),
(990000000000000902,990000000000000001,'QP-FG-ST-002','悦享高景观推车成品检验计划','FG-ST-002','FINAL',1,'RELEASED','2026-01-01',NULL,'FIXED_SAMPLE','车架高度、安全锁止',0)
ON DUPLICATE KEY UPDATE plan_name=VALUES(plan_name),plan_status='RELEASED',effective_from=VALUES(effective_from),
 effective_to=VALUES(effective_to),remark=VALUES(remark),deleted=0;

INSERT INTO mom_quality_plan_characteristic
(id,tenant_id,quality_plan_id,characteristic_code,characteristic_name,characteristic_type,unit_code,
 lower_spec,upper_spec,sample_size,acceptance_number,sequence_no,inspection_method,required_flag,remark)
VALUES
(990000000000000911,990000000000000001,990000000000000901,'FRAME_WIDTH','车架展开宽度','VARIABLE','mm',580,620,5,0,10,'卡尺测量',1,'标准范围580-620mm'),
(990000000000000912,990000000000000001,990000000000000901,'WHEEL_ROTATION','车轮转动顺畅','ATTRIBUTE',NULL,NULL,NULL,5,0,20,'手动旋转检查',1,'不得卡滞'),
(990000000000000913,990000000000000001,990000000000000901,'APPEARANCE','外观无明显划伤','ATTRIBUTE',NULL,NULL,NULL,5,1,30,'目视检查',1,'允许样本不合格数1'),
(990000000000000921,990000000000000001,990000000000000902,'HANDLE_HEIGHT','把手高度','VARIABLE','mm',980,1120,5,0,10,'高度尺测量',1,'标准范围980-1120mm'),
(990000000000000922,990000000000000001,990000000000000902,'LOCK_SAFETY','安全锁止可靠','ATTRIBUTE',NULL,NULL,NULL,5,0,20,'锁止功能检查',1,'锁止不得失效')
ON DUPLICATE KEY UPDATE characteristic_name=VALUES(characteristic_name),lower_spec=VALUES(lower_spec),
 upper_spec=VALUES(upper_spec),sample_size=VALUES(sample_size),acceptance_number=VALUES(acceptance_number),
 inspection_method=VALUES(inspection_method),required_flag=1;

INSERT INTO mom_inspection_lot
(id,tenant_id,lot_no,quality_plan_id,inspection_type,source_document_type,source_document_no,source_document_line_id,
 material_code,warehouse_code,batch_no,inspection_quantity,inspected_quantity,passed_quantity,failed_quantity,
 lot_status,opened_by,opened_at,remark)
VALUES
(990000000000000931,990000000000000001,'IQ-20261224-001',990000000000000901,'FINAL','WORK_ORDER_OPERATION',
 'WO-20261224-001',990000000000000855,'FG-ST-001',NULL,'LOT-ST-001',42,15,0,42,'FAILED',
 1761100000000000001,'2026-12-24 16:30:00','车架宽度抽样发现超差，已生成不合格单'),
(990000000000000932,990000000000000001,'IQ-20261225-002',990000000000000902,'FINAL','WORK_ORDER_OPERATION',
 'WO-20261224-002',990000000000000865,'FG-ST-002',NULL,'LOT-ST-002',60,0,0,0,'OPEN',
 1761100000000000001,'2026-12-24 17:00:00','待成品工序完工后检验')
ON DUPLICATE KEY UPDATE inspection_quantity=VALUES(inspection_quantity),inspected_quantity=VALUES(inspected_quantity),
 passed_quantity=VALUES(passed_quantity),failed_quantity=VALUES(failed_quantity),lot_status=VALUES(lot_status),remark=VALUES(remark);

INSERT INTO mom_inspection_result
(id,tenant_id,inspection_lot_id,characteristic_id,sample_no,measured_value,attribute_result,result_status,
 inspector_user_id,inspected_at,remark)
VALUES
(990000000000000951,990000000000000001,990000000000000931,990000000000000911,1,600,NULL,'PASS',1761100000000000001,'2026-12-24 16:35:00',NULL),
(990000000000000952,990000000000000001,990000000000000931,990000000000000911,2,602,NULL,'PASS',1761100000000000001,'2026-12-24 16:36:00',NULL),
(990000000000000953,990000000000000001,990000000000000931,990000000000000911,3,601,NULL,'PASS',1761100000000000001,'2026-12-24 16:37:00',NULL),
(990000000000000954,990000000000000001,990000000000000931,990000000000000911,4,625,NULL,'FAIL',1761100000000000001,'2026-12-24 16:38:00','超上限'),
(990000000000000955,990000000000000001,990000000000000931,990000000000000911,5,603,NULL,'PASS',1761100000000000001,'2026-12-24 16:39:00',NULL),
(990000000000000956,990000000000000001,990000000000000931,990000000000000912,1,NULL,'PASS','PASS',1761100000000000001,'2026-12-24 16:40:00',NULL),
(990000000000000957,990000000000000001,990000000000000931,990000000000000912,2,NULL,'PASS','PASS',1761100000000000001,'2026-12-24 16:41:00',NULL),
(990000000000000958,990000000000000001,990000000000000931,990000000000000912,3,NULL,'PASS','PASS',1761100000000000001,'2026-12-24 16:42:00',NULL),
(990000000000000959,990000000000000001,990000000000000931,990000000000000912,4,NULL,'PASS','PASS',1761100000000000001,'2026-12-24 16:43:00',NULL),
(990000000000000960,990000000000000001,990000000000000931,990000000000000912,5,NULL,'PASS','PASS',1761100000000000001,'2026-12-24 16:44:00',NULL),
(990000000000000961,990000000000000001,990000000000000931,990000000000000913,1,NULL,'PASS','PASS',1761100000000000001,'2026-12-24 16:45:00',NULL),
(990000000000000962,990000000000000001,990000000000000931,990000000000000913,2,NULL,'PASS','PASS',1761100000000000001,'2026-12-24 16:46:00',NULL),
(990000000000000963,990000000000000001,990000000000000931,990000000000000913,3,NULL,'FAIL','FAIL',1761100000000000001,'2026-12-24 16:47:00','轻微表面划伤'),
(990000000000000964,990000000000000001,990000000000000931,990000000000000913,4,NULL,'PASS','PASS',1761100000000000001,'2026-12-24 16:48:00',NULL),
(990000000000000965,990000000000000001,990000000000000931,990000000000000913,5,NULL,'PASS','PASS',1761100000000000001,'2026-12-24 16:49:00',NULL)
ON DUPLICATE KEY UPDATE measured_value=VALUES(measured_value),attribute_result=VALUES(attribute_result),
 result_status=VALUES(result_status),remark=VALUES(remark);

INSERT INTO mom_nonconformance
(id,tenant_id,ncr_no,inspection_lot_id,defect_code,severity,defect_quantity,disposition,ncr_status,
 opened_by,opened_at,remark)
VALUES
(990000000000000971,990000000000000001,'NCR-20261224-001',990000000000000931,'FRAME_WIDTH_OUT_OF_SPEC',
 'MAJOR',42,'PENDING','OPEN',1761100000000000001,'2026-12-24 16:50:00','车架宽度超出成品检验规范，待质量评审')
ON DUPLICATE KEY UPDATE defect_code=VALUES(defect_code),severity=VALUES(severity),
 defect_quantity=VALUES(defect_quantity),disposition='PENDING',ncr_status='OPEN',remark=VALUES(remark);

COMMIT;



-- ===== db/demo/V024__demo_stroller_lot_inventory.sql =====
-- Lot-level opening balances for the stroller demo tenant.
-- Apply after V008/V012/V013 and schema migrations V020+; balances reconcile to V013 aggregate stock.
-- Safe to re-run in the disposable demo tenant only.
START TRANSACTION;

INSERT INTO mom_inventory_lot_balance
(id,tenant_id,material_code,warehouse_code,lot_no,on_hand_quantity,row_version)
VALUES
(990000000000001001,990000000000000001,'MAT-AL-001','WH-RAW','AL-20261201-01',990,1),
(990000000000001002,990000000000000001,'MAT-TX-001','WH-RAW','TX-20261203-01',600,1),
(990000000000001003,990000000000000001,'MAT-WH-001','WH-PART','WH-20261202-01',320,1),
(990000000000001004,990000000000000001,'MAT-BK-001','WH-PART','BK-20261202-01',260,1),
(990000000000001005,990000000000000001,'MAT-PK-001','WH-PACK','PK-20261205-01',180,1)
ON DUPLICATE KEY UPDATE on_hand_quantity=VALUES(on_hand_quantity),row_version=VALUES(row_version);

UPDATE mom_inventory_transaction
SET lot_no=CASE transaction_no
  WHEN 'PR-PR-202612-001-10' THEN 'AL-20261201-01'
  WHEN 'OPEN-TX-202612-001' THEN 'TX-20261203-01'
  WHEN 'OPEN-WH-202612-001' THEN 'WH-20261202-01'
  WHEN 'OPEN-BK-202612-001' THEN 'BK-20261202-01'
  WHEN 'OPEN-PK-202612-001' THEN 'PK-20261205-01'
  ELSE lot_no END
WHERE tenant_id=990000000000000001
  AND transaction_no IN ('PR-PR-202612-001-10','OPEN-TX-202612-001','OPEN-WH-202612-001',
                         'OPEN-BK-202612-001','OPEN-PK-202612-001');

COMMIT;



-- ===== db/demo/V025__demo_stroller_closed_loop.sql =====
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
(990000000000001133,990000000000000001,'DEMO-MR-SUP-20'),
(990000000000001134,990000000000000001,'DEMO-MR-SUP-30'),
(990000000000001135,990000000000000001,'DEMO-MR-SUP-40'),
(990000000000001136,990000000000000001,'DEMO-MR-SUP-50'),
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
(990000000000001143,990000000000000001,'MR-ISSUE-DEMO-001-40','DEMO-MR-ISSUE-40','MAT-BK-001','WH-PART','BK-20261202-01','ISSUE',-98,'WORK_ORDER_MATERIAL','MR-ISSUE-DEMO-001','WO-20261224-001',10,'2026-12-24 11:00:00',1761100000000000001,'BOM领料'),
(990000000000001144,990000000000000001,'MR-ISSUE-DEMO-001-50','DEMO-MR-ISSUE-50','MAT-PK-001','WH-PACK','PK-20261205-01','ISSUE',-98,'WORK_ORDER_MATERIAL','MR-ISSUE-DEMO-001','WO-20261224-001',10,'2026-12-24 11:00:00',1761100000000000001,'BOM领料'),
(990000000000001145,990000000000000001,'MR-RETURN-DEMO-001-10','DEMO-MR-RETURN-10','MAT-AL-001','WH-RAW','AL-20261201-01','RETURN',10,'WORK_ORDER_MATERIAL','MR-RETURN-DEMO-001','WO-20261224-001',10,'2026-12-24 12:00:00',1761100000000000001,'线边余料退料'),
(990000000000001146,990000000000000001,'MR-RETURN-DEMO-001-20','DEMO-MR-RETURN-20','MAT-TX-001','WH-RAW','TX-20261203-01','RETURN',5,'WORK_ORDER_MATERIAL','MR-RETURN-DEMO-001','WO-20261224-001',10,'2026-12-24 12:00:00',1761100000000000001,'线边余料退料'),
(990000000000001147,990000000000000001,'MR-RETURN-DEMO-001-30','DEMO-MR-RETURN-30','MAT-WH-001','WH-PART','WH-20261202-01','RETURN',2,'WORK_ORDER_MATERIAL','MR-RETURN-DEMO-001','WO-20261224-001',10,'2026-12-24 12:00:00',1761100000000000001,'线边余料退料'),
(990000000000001148,990000000000000001,'MR-RETURN-DEMO-001-40','DEMO-MR-RETURN-40','MAT-BK-001','WH-PART','BK-20261202-01','RETURN',2,'WORK_ORDER_MATERIAL','MR-RETURN-DEMO-001','WO-20261224-001',10,'2026-12-24 12:00:00',1761100000000000001,'线边余料退料'),
(990000000000001149,990000000000000001,'MR-RETURN-DEMO-001-50','DEMO-MR-RETURN-50','MAT-PK-001','WH-PACK','PK-20261205-01','RETURN',2,'WORK_ORDER_MATERIAL','MR-RETURN-DEMO-001','WO-20261224-001',10,'2026-12-24 12:00:00',1761100000000000001,'线边余料退料'),
(990000000000001150,990000000000000001,'MR-SUP-DEMO-001-10','DEMO-MR-SUP-10','MAT-AL-001','WH-RAW','AL-20261201-01','ISSUE',-10,'WORK_ORDER_MATERIAL','MR-SUP-DEMO-001','WO-20261224-001',40,'2026-12-24 14:05:00',1761100000000000001,'审批后追加领料'),
(990000000000001151,990000000000000001,'MR-SUP-DEMO-001-20','DEMO-MR-SUP-20','MAT-TX-001','WH-RAW','TX-20261203-01','ISSUE',-5,'WORK_ORDER_MATERIAL','MR-SUP-DEMO-001','WO-20261224-001',40,'2026-12-24 14:05:00',1761100000000000001,'审批后追加领料'),
(990000000000001152,990000000000000001,'MR-SUP-DEMO-001-30','DEMO-MR-SUP-30','MAT-WH-001','WH-PART','WH-20261202-01','ISSUE',-2,'WORK_ORDER_MATERIAL','MR-SUP-DEMO-001','WO-20261224-001',40,'2026-12-24 14:05:00',1761100000000000001,'审批后追加领料'),
(990000000000001153,990000000000000001,'MR-SUP-DEMO-001-40','DEMO-MR-SUP-40','MAT-BK-001','WH-PART','BK-20261202-01','ISSUE',-2,'WORK_ORDER_MATERIAL','MR-SUP-DEMO-001','WO-20261224-001',40,'2026-12-24 14:05:00',1761100000000000001,'审批后追加领料'),
(990000000000001154,990000000000000001,'MR-SUP-DEMO-001-50','DEMO-MR-SUP-50','MAT-PK-001','WH-PACK','PK-20261205-01','ISSUE',-2,'WORK_ORDER_MATERIAL','MR-SUP-DEMO-001','WO-20261224-001',40,'2026-12-24 14:05:00',1761100000000000001,'审批后追加领料')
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
(990000000000001170,990000000000000001,990000000000001102,10,'MAT-AL-001','WH-RAW','AL-20261201-01',10,10,990000000000001150,'追加铝材'),
(990000000000001171,990000000000000001,990000000000001102,20,'MAT-TX-001','WH-RAW','TX-20261203-01',5,5,990000000000001151,'追加面料'),
(990000000000001172,990000000000000001,990000000000001102,30,'MAT-WH-001','WH-PART','WH-20261202-01',2,2,990000000000001152,'追加轮组'),
(990000000000001173,990000000000000001,990000000000001102,40,'MAT-BK-001','WH-PART','BK-20261202-01',2,2,990000000000001153,'追加刹车总成'),
(990000000000001174,990000000000000001,990000000000001102,50,'MAT-PK-001','WH-PACK','PK-20261205-01',2,2,990000000000001154,'追加彩盒')
ON DUPLICATE KEY UPDATE requested_quantity=VALUES(requested_quantity),posted_quantity=VALUES(posted_quantity),
 inventory_transaction_id=VALUES(inventory_transaction_id),remark=VALUES(remark);

UPDATE mom_inventory_balance SET on_hand_quantity=578.4,row_version=row_version+1
 WHERE tenant_id=990000000000000001 AND material_code='MAT-AL-001' AND warehouse_code='WH-RAW';
UPDATE mom_inventory_balance SET on_hand_quantity=423.6,row_version=row_version+1
 WHERE tenant_id=990000000000000001 AND material_code='MAT-TX-001' AND warehouse_code='WH-RAW';
UPDATE mom_inventory_balance SET on_hand_quantity=222,row_version=row_version+1
 WHERE tenant_id=990000000000000001 AND material_code='MAT-WH-001' AND warehouse_code='WH-PART';
UPDATE mom_inventory_balance SET on_hand_quantity=162,row_version=row_version+1
 WHERE tenant_id=990000000000000001 AND material_code='MAT-BK-001' AND warehouse_code='WH-PART';
UPDATE mom_inventory_balance SET on_hand_quantity=82,row_version=row_version+1
 WHERE tenant_id=990000000000000001 AND material_code='MAT-PK-001' AND warehouse_code='WH-PACK';
UPDATE mom_inventory_lot_balance SET on_hand_quantity=578.4,row_version=row_version+1
 WHERE tenant_id=990000000000000001 AND material_code='MAT-AL-001' AND warehouse_code='WH-RAW' AND lot_no='AL-20261201-01';
UPDATE mom_inventory_lot_balance SET on_hand_quantity=423.6,row_version=row_version+1
 WHERE tenant_id=990000000000000001 AND material_code='MAT-TX-001' AND warehouse_code='WH-RAW' AND lot_no='TX-20261203-01';
UPDATE mom_inventory_lot_balance SET on_hand_quantity=222,row_version=row_version+1
 WHERE tenant_id=990000000000000001 AND material_code='MAT-WH-001' AND warehouse_code='WH-PART' AND lot_no='WH-20261202-01';
UPDATE mom_inventory_lot_balance SET on_hand_quantity=162,row_version=row_version+1
 WHERE tenant_id=990000000000000001 AND material_code='MAT-BK-001' AND warehouse_code='WH-PART' AND lot_no='BK-20261202-01';
UPDATE mom_inventory_lot_balance SET on_hand_quantity=82,row_version=row_version+1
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

UPDATE mom_nonconformance SET ncr_status='CLOSED',closed_by=1761100000000000001,
 closed_at='2026-12-24 18:00:00',remark='返工复检合格，NCR关闭'
 WHERE tenant_id=990000000000000001 AND id=990000000000000971;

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


-- End of consolidated schema + menu + demo data script.
