# Spark Signature 消费方安全修复记录（2026-11-12）

范围：data-gateway 的 SMS 验签入口、OpenAPI V3 验签路径判定、Redis nonce 适配和 SDK 默认 HTTP redirect 策略。协议算法与 wire 仍由 `spark-signature` 的 `PROTOCOL.md` 与 `1.0.0` 构件拥有。

## 1. 修复项

| 项 | 修复 | 边界 |
| --- | --- | --- |
| SMS 租户头缺失 | 缺失或空白 `X-Data-Gateway-Tenant-Id` 时直接跳过并调用下游；不再重复调用 chain | 用户确认这是历史对接兼容策略；未登记租户的迁移放行策略保持不变 |
| V3 路径别名 | 同时匹配 raw path 与 MVC 路由解析路径，覆盖 matrix parameter 和 encoded slash 变体 | 协议验证仍使用 `ServerHttpRequest#getURI()` 的原始 path/query |
| Redis nonce 空结果 | `SET NX EX` 返回 `null` 时抛出依赖故障，不再误判为 replay | Redis 认证、超时和集群可用性仍由部署配置负责 |
| SDK redirect | 默认 `SimpleClientHttpRequestFactory` 子类关闭 `HttpURLConnection#instanceFollowRedirects` | 调用方自带 `RestTemplate` 仍需自行配置安全边界 |
| SDK 坐标 | `spark-signature-core` 从 `1.0.0-SNAPSHOT` 切换到已发布 `1.0.0` | 后续 spark-signature 发布 `1.0.1` 时需再次同步 |

## 2. 验证

```bash
mvn -B \
  -Dtest='SmsRequestSignatureVerifyFilterTest,RequestSignatureVerifyApiFilterTest,RedisNonceStoreTest,HttpDataGatewayOperationsTest' \
  -Dsurefire.failIfNoSpecifiedTests=false \
  -pl data-gateway-server,data-gateway-sdk/data-gateway-sdk-core -am test
```

结果：`BUILD SUCCESS`；`data-gateway-sdk-core` 9 项，`data-gateway-server` 16 项，共 25 项通过。

本记录只覆盖本地单元与契约测试，不代表目标环境签名流量、外部调用方迁移或生产验收完成。
