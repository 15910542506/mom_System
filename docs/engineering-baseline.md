# 工程基线与上游接入记录

## 已确认的上游项目

- 项目：Dromara RuoYi-Vue-Plus
- GitHub：https://github.com/dromara/RuoYi-Vue-Plus
- 分支：`6.X`
- 基线提交：`835246ebeb7b70ee9b5c9b8dd20c935f736be4d2`
- 版本：`6.1.0`（上游根 POM 的 `revision`）
- License：MIT；保留上游版权与许可声明，不删除或改写上游 LICENSE。
- 官方 Vue 前端： https://github.com/CrazyLionCat/plus-ui

## 关键版本（来自该基线根 pom.xml）

| 项目 | 版本 |
|---|---|
| Java | 21 |
| Spring Boot | 4.1.2 |
| MyBatis-Plus | 3.5.18 |
| Sa-Token | 1.46.0 |
| Redisson | 4.8.0 |
| Vue | 3 + TypeScript + Element Plus（官方前端） |

## 接入原则

1. 以固定上游提交为准，不直接依赖可变的 `6.X` 分支。
2. 接入时保留上游 LICENSE、NOTICE（如有）、版权声明与必要的源文件头。
3. 优先保持上游核心框架最小改动；MOM 业务放在独立业务模块。
4. 将上游框架升级与 MOM 业务开发分开提交，记录每次上游同步的提交 SHA。
5. 任何第三方依赖必须核验许可证、漏洞状态、离线仓库可获取性。
6. 私有化交付必须提供 Maven/npm 依赖缓存或内网制品库方案。

## 兼容性门禁（上游完整源码导入后执行）

- [ ] JDK 21 编译通过
- [ ] Maven Wrapper 可在干净环境运行
- [ ] 前端锁文件依赖安装成功
- [ ] 前后端生产构建通过
- [ ] MySQL 8 初始化与升级迁移通过
- [ ] Redis 连接、缓存与会话验证通过
- [ ] 多租户基础登录、租户切换和隔离测试通过
- [ ] 私有化 Docker 部署与离线依赖验证通过

> 说明：本仓库当前先提交 MOM 规范和数据模型草案。尚未把上游全部源码导入，也尚未执行上述构建门禁；不能将其描述为已集成或已验证。
