# 离线 License 格式与验签规范

## 1. 信任边界

- 独立签发工具持有 Ed25519 私钥，私钥不进入 MOM 仓库、客户部署包、数据库或日志。
- MOM 运行端只持有 Ed25519 X.509 编码公钥。
- 签名覆盖 payload 的原始 UTF-8 字节。运行端先验签，再解析 JSON；禁止先解析再重新序列化后验签。
- 算法固定为 Ed25519，不接受 License 自行声明或降级签名算法。

## 2. Envelope

```json
{
  "payload": "<Base64 exact UTF-8 JSON bytes>",
  "signature": "<Base64 Ed25519 signature over decoded payload bytes>"
}
```

## 3. Payload 字段

| 字段 | 含义 |
|---|---|
| schemaVersion | 许可格式版本，当前为 1 |
| licenseNo | 唯一授权编号 |
| customerCode | 客户代码 |
| productCode | 产品代码 |
| issuedAt / notBefore / expiresAt | 签发、生效、到期时间（UTC ISO-8601） |
| modules | 授权模块集合 |
| maxUsers | 用户数上限 |
| maxFactories | 工厂数上限 |
| maxDevices | 设备数上限 |
| minClientBuild / maxClientBuild | 允许运行的客户端构建号范围 |
| machineFingerprint | 可选机器指纹绑定 |

## 4. 校验顺序

1. 检查 envelope 格式与 Base64。
2. 使用固定 Ed25519 公钥对原始 payload 字节验签。
3. 解析 payload，校验 schema 和必填字段。
4. 校验产品、客户、生效时间、到期时间、客户端构建号。
5. 如配置机器绑定，校验机器指纹。
6. 运行时配额（用户、工厂、设备）在业务服务层按实际有效资源数执行，不以签名验证代替配额检查。
7. 记录 License 编号、摘要、校验结果与审计信息，不记录私钥。

## 5. 时钟回拨与离线边界

纯离线客户端无法获得绝对可信的外部时间。应在后续持久化层实现最近可信时间水位、启动时间与状态完整性校验，并对异常回拨进入受控宽限/人工恢复流程。该机制提高篡改成本，但不能承诺绝对防破解。不能因为验签通过就跳过期限和配额检查。

## 6. 当前代码范围

`mom-extensions/mom-license` 提供 Java 21 Ed25519 验签和基础声明校验。签发端、机器指纹采集、时钟水位持久化、数据库配额执行及系统启动门禁仍是后续工作。当前模块尚未接入上游 Maven 聚合工程，需在本地递归检出上游后完成构建和集成测试。
