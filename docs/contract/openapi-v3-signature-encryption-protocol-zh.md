# OpenAPI V3 请求签名与加密协议

> **文档定位**　类型：对外接口契约 · 适用版本：Data Gateway OpenAPI V3 · 状态：V3 尚未接入外部项目
>
> V3 wire 协议使用 Spark Signature v1（`SPARK1-HMAC-SHA256`）。协议规范、规范化请求、密钥派生和错误模型由 `spark-signature` 拥有；本文只定义 Data Gateway 部署 profile、加密策略和兼容边界。V3 只保护请求方向，响应不加签，SDK 也不校验响应签名，响应传输完整性依赖 HTTPS。

## 1. 接口定义

> `POST /openapi/V3/exchangeData` 是唯一的签名数据交换入口；V4 入口 `/openapi/V4/exchangeData` 已撤销（见 docs/adr/0004）。

```http
POST /openapi/V3/exchangeData
appId: {appId}
Content-Type: application/json;charset=UTF-8
X-Spark-Authorization: SPARK1-HMAC-SHA256 ...
```

请求 body 只保留业务字段：

```json
{
  "code": "api-code",
  "param": "业务参数明文或按 API 策略加密后的参数"
}
```

`param` 的加密策略由服务端按 `appId + code` 对应的 API 配置决定。SDK 先完成 SM4 加密（如启用），再序列化外层完整 JSON。签名对象始终是包含密文 `param` 的最终 body bytes，而不是加密前业务参数。

旧请求对象中的 `timestamp`、`nonce`、`sign`、`verifySign`、`addSign` 不属于 V3 wire。这些字段和旧 `OpenApiSignRequest` 类型继续保留，但只服务于 V1/V2 兼容；V3 会忽略请求 body 中出现的这些字段。

## 2. Data Gateway 部署 profile

SDK 与服务端固定使用同一组 profile：

| 项                       | 值                      |
| ------------------------ | ----------------------- |
| 算法                     | `SPARK1-HMAC-SHA256`    |
| 认证载体                 | `X-Spark-Authorization` |
| metadata 前缀            | `X-Spark-`              |
| credential scope region  | `spark`                 |
| credential scope service | `data-gateway`          |

SDK 生成的协议 Header 包括：

| Header                   | 说明                                                              |
| ------------------------ | ----------------------------------------------------------------- |
| `X-Spark-Authorization`  | Spark v1 carrier，包含 AK、credential scope、SignedHeaders 和签名 |
| `X-Spark-Date`           | UTC 基础格式时间                                                  |
| `X-Spark-Content-Sha256` | 最终 body bytes 的 SHA-256                                        |
| `X-Spark-Nonce`          | 防重放随机值                                                      |

`appId` 是业务授权 Header，并且必须恰好出现一次；它由 Spark 框架纳入 SignedHeaders。服务端先完成 Spark 验签和 nonce 原子占用，再比较已认证 identity 的 `appId`、签名请求头 `appId` 和按业务路由加载的当前应用 `appId`。三者不一致时拒绝，不使用路径参数或 accessKeyId 推断授权身份。

`host`、`content-type`、`appid`、Spark metadata Header 和最终 URI、method、query、完整 body bytes 都在 Spark Signature v1 规范化请求内。不得在签名后改写 URI、压缩、重新序列化或修改参与签名的 Header。

## 3. 时间、防重放和依赖故障

| 项                    | 默认值  |
| --------------------- | ------- |
| 时间偏差              | ±5 分钟 |
| nonce 保留时间        | 10 分钟 |
| V3 原始 body 最大缓存 | 1MB     |

服务端仅在 Spark 验签通过后通过 Redis `SET NX EX` 原子占用 nonce。重试必须重新生成 date、nonce 和 signature。Redis 或其他验签依赖故障时 fail closed，不会降级为内存存储。

错误模型使用 `spark-signature-core` 的 Spark v1 错误码；Data Gateway 适配层对内保留失败原因指标，对外响应保持稳定模糊信息，不暴露 canonical request、密钥或凭据是否存在。

## 4. 密钥模型

| 系统   | 配置                                                                  |
| ------ | --------------------------------------------------------------------- |
| SDK    | `registered-clients[*].signature.app-key`、`secret`                   |
| 服务端 | `sys_application_signature.app_key`、`app_secret`、当前 `key_version` |

`app-key` 是 Spark accessKeyId，服务端只解析与当前应用登记一致的 AK。secret 的 UTF-8 字节至少 32 字节；服务端查询和导出始终脱敏。数据库中的 `key_version` 继续保留当前密钥版本事实，但 Spark v1 carrier 不传输独立 key-version Header；更换密钥时必须同步服务端当前登记和客户端 `app-key/secret`。

## 5. SDK 接入

通过 `exchangeData(appId, OpenApiV3DataRequest)` 调用（请求 `/openapi/V3/exchangeData`；原方法名 `pushDataV3` 已并入）。SDK 按 `appId + code` 匹配 SM4 策略、加密 `param`、单次序列化最终 body，并调用 `spark-signature-core` 生成 Header。

```yaml
apollo:
  data-gateway:
    url: https://gateway.example.com
    registered-clients:
      - app-id: external-app
        tenant-id: tenant-id
        signature:
          algorithm: SPARK1-HMAC-SHA256
          app-key: external-app-key
          secret: ${EXTERNAL_APP_SECRET}
```

Spring Boot 2 / Java 8 使用 `data-gateway-sdk-spring-boot-starter`；Spring Boot 3 / Java 21 使用 `data-gateway-sdk-spring-boot3-starter`；非 Boot 应用可使用 `data-gateway-sdk-core` 并自行注册 `PlatformSecurityContextHolder`。

## 6. 兼容性

1. V1、V2 入口统一更名为 `/openapi/exchangeData` 与 `/openapi/V2/exchangeData`，原 `/openapi/pushData`、`/openapi/V2/pushData` 路径已下线且不再兼容，body 与业务语义不变；V4 `/openapi/V4/exchangeData` 已撤销，V3 `/openapi/V3/exchangeData` 是唯一的签名入口（见 docs/adr/0004）。
2. 旧单模块坐标 `org.apollo.gateway:data-gateway-sdk` 与 `ApiDockingClient` 已废弃移除；消费方迁移到 `DataGatewayOperations`。
3. `OpenApiSignRequest`、`verifySign`、`addSign` 和旧 `X-Gateway-*` 常量保留但废弃；旧签名值不再被 V3 接受。
4. V3 尚未接入外部项目，因此本次 wire 切换不提供旧 V3 `X-Gateway-*` 协议兼容。
5. 新应用接入默认使用 V3；存量 V1/V2 应用按发布窗口另行迁移。
