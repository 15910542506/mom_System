# 工程基线与上游接入记录

## 后端框架

- 项目：Dromara RuoYi-Vue-Plus
- GitHub：https://github.com/dromara/RuoYi-Vue-Plus
- 固定分支来源：`6.X`
- 固定提交：`835246ebeb7b70ee9b5c9b8dd20c935f736be4d2`
- 版本：`6.1.0`（根 POM 的 `revision`）
- MOM 仓库路径：`framework/ruoyi-vue-plus`
- 获取方式：Git Submodule；提交 SHA 固定，不跟随浮动分支自动更新。

## 前端工程

- 项目：RuoYi-Vue-Plus 官方统一 UI
- GitHub：https://github.com/CrazyLionCat/plus-ui
- 固定分支：`6.X-Vue`
- 固定提交：`8f681f3c758cb0fdaaab13f8ba8d51b50c8acfe1`
- MOM 仓库路径：`frontend/plus-ui`
- 许可证：上游仓库标注 MIT；接入时保留原始许可文件和版权声明。

## 后端关键版本（来自固定提交根 pom.xml）

| 项目 | 版本 |
|---|---|
| Java（MOM 目标运行/编译版本） | 17 |
| 上游根 POM 默认 Java 属性 | 21（MOM CI 通过 `-Djava.version=17` 覆盖） |
| Spring Boot | 4.1.2 |
| MyBatis-Plus | 3.5.18 |
| Sa-Token | 1.46.0 |
| Redisson | 4.8.0 |

## 子模块管理

`.gitmodules` 将后端、前端仓库映射为子模块。首次检出使用 `git clone --recurse-submodules`。更新上游版本必须先评估兼容性，再显式更新子模块指针并记录新 SHA；禁止无审查地跟随 `6.X`、`master` 或开发分支。

## 集成原则

1. 保留上游独立历史、LICENSE、NOTICE（如有）、版权声明与源文件头。
2. MOM 业务功能在上游框架之外独立组织，优先避免直接修改上游核心代码。
3. 将上游同步与 MOM 业务开发分开提交，记录每次同步的 SHA。
4. 第三方依赖必须核验许可证、漏洞状态和离线可获取性。
5. 私有化交付提供 Maven/npm 依赖缓存或内网制品库方案。

## 构建与验收门禁（尚未执行）

- [ ] JDK 17 编译通过（含固定 RuoYi 上游 reactor）
- [ ] Maven Wrapper 在干净环境运行
- [ ] 前端锁文件依赖安装成功
- [ ] 前后端生产构建通过
- [ ] MySQL 8 初始化与升级迁移通过
- [ ] Redis 连接、缓存与会话验证通过
- [ ] 多租户基础登录、租户切换和隔离测试通过
- [ ] 私有化 Docker 部署与离线依赖验证通过

> 当前已完成源码版本固定（子模块指针），尚未在目标环境拉取子模块或执行构建；不得将其描述为已集成验证或可运行产品。
