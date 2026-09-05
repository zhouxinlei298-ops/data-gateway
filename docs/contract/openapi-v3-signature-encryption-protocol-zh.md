# OpenAPI V3 请求签名与加密协议

> **文档定位**　类型：对外接口契约 · 适用版本：Data Gateway OpenAPI V3 · 状态：可发布
>
> 本协议只保护请求方向。服务端验证调用方身份、完整 body 完整性和防重放；响应不加签，SDK 也不校验响应签名，响应传输完整性依赖 HTTPS。

## 1. 接口定义

```http
POST /openapi/V3/pushData
appId: {appId}
Content-Type: application/json
```

请求 body 只允许业务路由字段：

```json
{
  "code": "api-code",
  "param": "业务参数明文或按 API 策略加密后的参数"
}
```

`param` 的加密策略由服务端按 `appId + code` 对应的 API 配置决定。签名始终覆盖外层完整 JSON 的最终序列化字节；即使 `param` 已加密，签名对象也是包含密文 `param` 的完整 body，而不是加密前业务参数。

以下字段不属于 V3 协议，即使旧客户端发送也会被忽略：

```text
timestamp
nonce
sign
verifySign
addSign
```

## 2. 请求 Header

| Header | 必填 | 说明 |
| --- | --- | --- |
| `appId` | 是 | 网关分配的应用标识 |
| `Content-Type` | 是 | 实际发送值，参与签名 |
| `X-Gateway-Timestamp` | 是 | 十进制毫秒时间戳 |
| `X-Gateway-Nonce` | 是 | 32 至 64 位十六进制，或标准 UUID 字符串 |
| `X-Gateway-Key-Version` | 是 | 正整数密钥版本 |
| `X-Gateway-Signature-Algorithm` | 是 | 第一版固定为 `HMAC-SHA256` |
| `Content-Digest` | 是 | `sha-256=:Base64(SHA256(bodyBytes)):=` |
| `X-Gateway-Signature` | 是 | `Base64(HMAC-SHA256(canonicalRequest, secretKey))` |

Header 名称大小写不敏感，Header 值按本协议的原样语义参与签名。签名密钥绝不能放入 body、URL Query 或 Header。

## 3. Canonical Request

按以下顺序构造 9 行文本，使用 `\n` 换行，整体以 UTF-8 编码后计算 HMAC：

```text
appId
HTTP Method
Request Path With Query
Content-Type
Content-Digest
X-Gateway-Timestamp
X-Gateway-Nonce
X-Gateway-Key-Version
X-Gateway-Signature-Algorithm
```

示例：

```text
external-app
POST
/openapi/V3/pushData?alpha=1&beta=2
application/json
sha-256=:Base64(SHA256(bodyBytes)):=
1789000000000
0123456789abcdef0123456789abcdef
1
HMAC-SHA256
```

构造规则：

1. `appId` 使用认证 Header 的值。
2. HTTP Method 统一转为大写；本接口为 `POST`。
3. Path 使用实际请求 raw path；无 query 时不含 `?`。
4. Query 参数名与参数值先按 RFC 3986 解码，再使用未保留字符 `A-Z a-z 0-9 - . _ ~` 之外的字符百分号编码；参数按名称字典序排序，名称相同再按值排序。
5. `Content-Type` 使用实际发送的完整值；是否携带 `charset` 由调用方决定，但修改后必须重新签名。
6. `Content-Digest` 使用实际发送 Header 的完整值。
7. 每行文本值先去除首尾空白；值内部的反斜杠、回车和换行分别替换为字面量 `\\`、`\r`、`\n`。
8. `X-Gateway-Signature` 本身不参与 canonical request。

## 4. 摘要与签名

### 4.1 完整 body 摘要

调用方必须先完成最终 JSON 序列化，得到将要发送的 `bodyBytes`，再计算：

```text
Content-Digest: sha-256=:Base64(SHA256(bodyBytes)):=
```

禁止签名后重新序列化或修改任何空白、字段顺序、转义或字符集。服务端会缓存进入网关前的原始字节并验证同一份字节。

### 4.2 HMAC-SHA256 签名

```text
signature = HMAC-SHA256(secretKey, UTF8(canonicalRequest))
X-Gateway-Signature: Base64(signature)
```

密钥应为至少 32 字节的随机字符串，服务端按 `appId + keyVersion` 查找密钥。Base64 使用标准字母表，不使用 URL-safe 变体。

## 5. 时间窗口与防重放

1. `X-Gateway-Timestamp` 与服务端时间的默认允许偏差为 ±5 分钟，可在服务端按环境调整。
2. `X-Gateway-Nonce` 在同一 `appId` 下必须唯一。
3. 服务端仅在摘要与签名验证通过后，用 Redis `SET NX PX` 写入 nonce；默认保留 10 分钟。
4. 同一 nonce 的第二次请求会被拒绝。nonce 只用于一次请求，不能用于重试；调用方重试时必须生成新的 nonce 和签名。

## 6. 密钥状态与轮换

服务端密钥状态：

| 状态 | 说明 |
| --- | --- |
| `ACTIVE` | 当前密钥 |
| `ROTATING` | 轮换重叠窗口内的旧密钥，未过期时仍可验签 |
| `REVOKED` | 已撤销，立即失效 |

轮换时，调用方应切换到管理端指定的新的 `X-Gateway-Key-Version`。旧版本仅在重叠窗口内可用；过期或撤销后，使用旧版本的请求会失败。密钥泄露时先撤销旧版本，再分发新版本。

## 7. 服务端限制

| 项 | 默认值 |
| --- | --- |
| V3 原始 body 最大缓存 | 1MB |
| 时间偏差 | ±5 分钟 |
| nonce 保留时间 | 10 分钟 |
| 签名算法 | `HMAC-SHA256` |

超过 body 大小限制返回 `413`。签名材料缺失、格式错误、时间过期、摘要不匹配、签名不匹配、nonce 重放或密钥不可用时，请求会被拒绝，不会进入解密和业务处理链路。

## 8. SDK 接入

SDK 的 `pushDataV3(appId, OpenApiV3DataRequest)` 会自动完成参数加密、最终 body 单次序列化、摘要计算、签名生成和 Header 设置。推荐使用 SDK，避免手工实现字节一致性与 canonical 规则。

多版本密钥配置示例：

```yaml
apollo:
  data-gateway:
    url: https://gateway.example.com
    registered-clients:
      - app-id: external-app
        signature:
          algorithm: HMAC-SHA256
          active-key-version: 2
          keys:
            - key-version: 1
              secret: old-secret-at-least-32-bytes
            - key-version: 2
              secret: new-secret-at-least-32-bytes
```

未指定 `active-key-version` 时，SDK 选择配置中的最大版本。旧的单密钥 `key-version + secret` 配置仍可使用，但新接入应优先使用多版本配置。

## 9. 响应与兼容性

1. V3 只对请求加签；服务端响应不携带签名 Header。
2. SDK 不校验响应签名。如业务需要端到端防篡改或抗抵赖，应另行评审协议，不应复用当前请求签名语义。
3. V1 与 V2 保持既有业务和解密语义，不强制使用 V3 Header 签名。
4. 新应用接入应默认使用 V3；存量应用按灰度计划迁移。
