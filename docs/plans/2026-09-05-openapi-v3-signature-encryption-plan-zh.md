# OpenAPI V3 签名与加密实施计划

> **文档定位**　类型：实施计划 · 受众：后端、SDK、前端配置页与测试维护者 · 状态：阶段 1-7 已实施，阶段 8 发布物料与指标已具备、灰度退役待推进，响应签名为非目标
> **协议原则**　签名协议放 Header；请求体只保留业务字段；签名覆盖最终发送的完整 body 字节；签名与解密职责分离。

## 1. 背景

当前 `/openapi/pushData` 与 `/openapi/V2/pushData` 的请求 DTO 中存在 `timestamp`、`nonce`、`sign`：

```text
OpenApiDataSignRequest.timestamp
OpenApiDataSignRequest.nonce
OpenApiDataSignRequest.sign
```

这些字段仅从 Controller 透传到 `RequestDataParam`，没有任何签名计算、验签、时间窗口校验或防重放逻辑。SDK 中的 `OpenApiSignRequest` 也只是把这些字段序列化到 body，当前同样是伪协议字段。

现有服务端已经有独立的请求解密链路：

```text
RequestApplicationApiFilter
  -> RequestDataDecryptApiFilter
  -> RequestDataSchemaMappingApiFilter
```

`RequestDataDecryptApiFilter` 根据 `Api.requestIsEncrypted` 与 `ApplicationData` 的加密配置解密 `param`，这条职责边界是正确的。V3 不应把签名逻辑混入该过滤器，而应新增独立的签名校验过滤器。

## 2. 目标

1. 新增 `/openapi/V3/pushData` 协议。
2. V3 请求体只包含 `code` 与 `param`，移除 body 内的 `timestamp`、`nonce`、`sign`、`verifySign`、`addSign`。
3. 签名材料全部放 HTTP Header。
4. 签名覆盖实际发送的完整最终 body 字节，而不是 DTO 重新序列化后的字节。
5. 签名校验独立为 `RequestSignatureVerifyApiFilter`。
6. `RequestDataDecryptApiFilter` 保持只负责解密，不感知签名。
7. SDK 自动完成加密、body 序列化、摘要计算和签名，不要求业务代码手工拼 Header。
8. 服务端应用只需配置签名相关信息，不再依赖请求里的 `verifySign/addSign` 过渡字段。
9. 支持时间窗口校验、nonce 防重放、密钥版本和后续密钥轮换。
10. 保持 V1/V2 兼容，旧接口不强制升级签名协议。

## 3. 非目标

第一阶段不做以下内容：

1. 不修改 V1/V2 的业务语义和解密语义。
2. 不把签名逻辑并入 `RequestDataDecryptApiFilter`。
3. 不支持 multipart、文件流或超大请求体的全 body 签名。
4. 不在第一期实现所有非对称算法，可先落地 `HMAC-SHA256`，再按算法注册表扩展 `HMAC-SM3`、`SM2`、`RSA`。
5. 不把应用密钥写入请求体或 URL Query。
6. 不通过客户端传入的开关决定服务端是否验签。
7. 不做跨进程本地 nonce 去重，防重放必须使用 Redis 原子操作。
8. 不对响应加签，SDK 不校验响应签名；响应传输完整性由 HTTPS 保障，除非未来出现明确的端到端防篡改或抗抵赖诉求再重新评审。

## 4. 关键设计决策

### ADR-001：V3 使用新端点，不改变旧协议语义

新增：

```text
POST /openapi/V3/pushData
```

原因：

- V1/V2 已有外部调用方，直接改变签名语义会造成兼容风险。
- V3 可以要求 fail closed，签名配置缺失或校验失败即拒绝。
- 旧接口可以安全清理无效字段，但不会突然要求 Header 签名。

### ADR-002：签名协议全部放 Header

V3 Header：

```http
POST /openapi/V3/pushData
appId: external-app
Content-Type: application/json
X-Gateway-Timestamp: 1789000000000
X-Gateway-Nonce: 0123456789abcdef0123456789abcdef
X-Gateway-Key-Version: 1
X-Gateway-Signature-Algorithm: HMAC-SHA256
Content-Digest: sha-256=:Base64(bodyBytes)=:
X-Gateway-Signature: Base64(signature)
```

请求体：

```json
{
  "code": "xe_push_enterprise",
  "param": "明文参数或加密参数"
}
```

`timestamp`、`nonce`、`sign`、`verifySign`、`addSign` 均不出现在 body。

### ADR-003：签名覆盖完整最终 body 字节

SDK 必须序列化一次、签名一次、发送同一份字节：

```text
业务数据
  -> 根据 API 安全策略加密 param
  -> 组装 OpenApiDataRequest
  -> 序列化得到最终 body bytes
  -> 计算 Content-Digest
  -> 构造 canonical request
  -> 计算 signature
  -> 发送同一份 body bytes
```

禁止以下流程：

```text
序列化 body
  -> 签名
  -> 再重新序列化 body
  -> 发送第二次序列化结果
```

原因：JSON 字段顺序、转义、空格或字符集差异都会导致服务端摘要不一致。

### ADR-004：签名 canonical request 必须固定

初始版本使用换行符拼接，所有字段值去除首尾空白，Header 名称统一小写：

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
/openapi/V3/pushData
application/json
sha-256=:Base64(bodyBytes)=:
1789000000000
0123456789abcdef0123456789abcdef
1
HMAC-SHA256
```

规范化规则：

1. HTTP Method 使用大写。
2. Path 保留实际请求 path。
3. Query 必须按参数名字典序排序，键值使用 RFC 3986 percent-encoding。
4. `appId` 使用现有 Header，不重复放入 `X-Gateway-*`。
5. `Content-Type` 使用客户端实际发送值，服务端原样读取。
6. `Content-Digest` 使用 RFC 9530 风格：`算法=:Base64摘要:=`。
7. 签名字段本身不参与 canonical request。
8. 所有文本使用 UTF-8。
9. 值内部换行必须转义，避免 canonical string 结构被破坏。

### ADR-005：签名校验是独立 ApiFilter

目标链路：

```text
CachingRequestBodyFilter
  -> DispatcherServlet / DataController
  -> IpAccessValidationApiFilter
  -> RequestApplicationApiFilter
  -> RequestSignatureVerifyApiFilter
  -> RequestDataDecryptApiFilter
  -> RequestDataSchemaMappingApiFilter
  -> WorkflowTriggerResolveApiFilter
  -> TransformTaskInstanceCreateApiFilter
  -> TransformTaskInstanceRpcApiFilter
  -> TransformTaskInstancePersistApiFilter
  -> TransformTaskInstanceRpcResponseDataFilter
  -> TransformTaskInstanceRpcResponseHandleApiFilter
```

过滤器职责：

| 过滤器 | 职责 |
| --- | --- |
| `CachingRequestBodyFilter` | Servlet 层缓存原始 body bytes，供签名校验使用 |
| `RequestApplicationApiFilter` | 根据 `appId` 加载应用、API 和签名配置 |
| `RequestSignatureVerifyApiFilter` | 校验 Header、时间窗口、body 摘要、签名和 nonce |
| `RequestDataDecryptApiFilter` | 保持现状，只根据 API 加密配置解密 `param` |

顺序必须满足：

1. 签名过滤器在应用过滤器之后，因为要先拿到服务端签名配置。
2. 签名过滤器在解密过滤器之前，因为 V3 签名对象是密文 body。
3. 签名失败直接中断，不进入解密和业务链路。

### ADR-006：`RequestDataDecryptApiFilter` 不承担签名职责

该过滤器继续只处理：

```text
Api.requestIsEncrypted + ApplicationData 加密配置 + param
```

不得引入：

```text
timestamp
nonce
sign
verifySign
addSign
```

加密与签名正交：

```text
param 加密：由 API 加密配置决定
请求签名：由应用签名配置决定
```

两者可以同时启用，也可以单独启用。

### ADR-007：服务端配置存在即启用签名，fail closed

应用签名配置不再通过请求里的 `verifySign/addSign` 表达方向。

V3 语义：

```text
应用存在有效签名配置 -> 请求必须验签
应用不存在签名配置 -> 兼容模式，不验签
```

启用签名后，以下情况直接拒绝：

1. 缺少任一签名 Header。
2. 算法不支持。
3. key version 不存在或已撤销。
4. 时间戳格式错误。
5. 时间戳超出允许窗口。
6. nonce 格式错误。
7. Content-Digest 不匹配。
8. 签名不匹配。
9. nonce 已使用。
10. 应用签名配置不完整。

错误响应不暴露密钥、canonical string 明文或服务端内部异常细节。

### ADR-008：加密只作用于 `param`，签名作用于完整外层 body

如果 API 配置了请求加密：

```text
业务参数
  -> 加密为 param
  -> 组装 { code, param }
  -> 序列化完整 body
  -> 签名完整 body
```

服务端：

```text
先验签
  -> 再解密 param
  -> 再做 Schema 映射和业务转换
```

不要加密完整外层 JSON，否则服务端无法读取 `code` 进行路由，也无法进入现有解密链路。

## 5. 协议设计

### 5.1 请求体

新增 DTO：

```text
data-gateway-server/src/main/java/org/apollo/data/gateway/domain/model/dto/openapi/OpenApiDataRequest.java
```

字段：

```java
private String code;
private String param;
```

SDK API 模块新增同名契约。

### 5.2 Header 定义

建议新增常量类：

```text
data-gateway-common/src/main/java/org/apollo/gateway/common/constant/GatewaySignatureConstant.java
```

常量：

```java
String APP_ID = "appId";
String CONTENT_DIGEST = "Content-Digest";
String SIGNATURE = "X-Gateway-Signature";
String SIGNATURE_ALGORITHM = "X-Gateway-Signature-Algorithm";
String TIMESTAMP = "X-Gateway-Timestamp";
String NONCE = "X-Gateway-Nonce";
String KEY_VERSION = "X-Gateway-Key-Version";
```

### 5.3 时间戳

格式：十进制毫秒时间戳字符串。

允许窗口：

```text
默认 ±5 分钟
```

配置项：

```yaml
apollo:
  data-gateway:
    signature:
      timestamp-skew-seconds: 300
```

服务端使用统一 `Clock` 注入，禁止直接散落 `System.currentTimeMillis()`。

### 5.4 nonce

格式：

```text
32 到 64 位十六进制或 UUID 字符串
```

推荐 SDK 使用 16 字节 secure random 后转为 32 位 hex。

Redis key：

```text
data-gateway:signature:nonce:{appId}:{nonce}
```

写入方式：

```text
SET key 1 NX PX <ttl>
```

TTL：

```text
时间窗口 * 2 + 缓冲时间，默认 10 分钟
```

写入时机必须在签名校验成功之后，避免攻击者使用假签名消耗 Redis。

### 5.5 Content-Digest

第一版：

```text
sha-256=:Base64(SHA256(bodyBytes)):=
```

扩展算法：

```text
sm3=:Base64(SM3(bodyBytes)):=
```

服务端必须同时校验：

1. Header 存在。
2. 算法允许使用。
3. 格式正确。
4. 摘要与缓存的原始 body bytes 一致。

### 5.6 签名算法

第一版建议落地：

```text
HMAC-SHA256
```

原因：

- JDK 原生支持，服务端和 Java 8 SDK 都容易实现。
- 性能开销低。
- 适合应用方与网关共享密钥的初始场景。

后续通过算法注册表扩展：

| 算法 | 用途 | 阶段 |
| --- | --- | --- |
| `HMAC-SHA256` | 共享密钥认证与完整性 | 第一阶段 |
| `HMAC-SM3` | 国密共享密钥场景 | 第二阶段 |
| `SM2` | 不可抵赖场景 | 第三阶段 |
| `RSA-SHA256` | 兼容既有 RSA 密钥体系 | 第三阶段 |

## 6. 服务端实现设计

### 6.1 原始 body 缓存过滤器

新增 Servlet Filter：

```text
data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/filter/CachingRequestBodyFilter.java
```

建议继承 `OncePerRequestFilter`，只注册到：

```text
/openapi/V3/*
```

执行顺序：

```text
必须在 DispatcherServlet 之前
```

职责：

1. 校验 `Content-Length` 与最大 body 限制。
2. 读取完整原始 body bytes。
3. 将 bytes 放入 request attribute。
4. 包装 request，使 MVC 可以重复读取 body。
5. 继续过滤器链。

现有 `ServletServerHttpRequestAdapter#getAttributes()` 会创建独立 Map，不会自动继承 Servlet request attributes。因此 V3 还需要增加一个明确的属性桥接规则：

```text
CachingRequestBodyFilter:
    servletRequest.setAttribute(GATEWAY_RAW_REQUEST_BODY, bodyBytes)

DataController / RequestAPIServiceImpl:
    将 HttpServletRequest 中的 GATEWAY_RAW_REQUEST_BODY
    复制到 DefaultServerApiDataExchange.attributes

RequestSignatureVerifyApiFilter:
    从 exchange.getRequiredAttribute(GATEWAY_RAW_REQUEST_BODY) 读取 bytes
```

也可以改造 `ServletServerHttpRequestAdapter`，让 attributes 委托或快照 Servlet request attributes。无论选择哪种方式，都不能依赖当前“新建空 Map”的默认行为。

配置：

```yaml
apollo:
  data-gateway:
    signature:
      max-body-size: 1MB
```

超过限制直接返回：

```text
413 Request Entity Too Large
```

注意事项：

1. 不要全局开启，避免影响文件上传和流式接口。
2. 不要把 body 原文写入普通业务日志。
3. 请求完成后清理 attribute 引用，降低大对象驻留时间。
4. Content-Length 与实际读取长度必须一致。
5. 需要防止恶意超大 chunked body，读取时强制最大字节数。

### 6.2 V3 Controller

修改：

```text
data-gateway-server/src/main/java/org/apollo/data/gateway/interfaces/controller/openapi/DataController.java
```

新增：

```java
@PostMapping("/V3/pushData")
public Mono<R> pushDataV3(@RequestHeader(value = AppConstant.APP_ID) String appId,
                          @Valid @RequestBody OpenApiDataRequest dataRequest,
                          HttpServletRequest request,
                          HttpServletResponse response)
```

Controller 只做入口适配，不计算签名。

V3 不对响应加签，因此不需要引入响应缓存包装器或额外的 ASYNC dispatch 处理。

### 6.3 请求服务

修改：

```text
data-gateway-server/src/main/java/org/apollo/data/gateway/domain/service/openapi/RequestAPIServiceImpl.java
```

新增 V3 重载或统一方法：

```java
Mono<R> transformRequest(String appId, OpenApiDataRequest dataRequest,
                         ServerHttpRequest request,
                         ServerHttpResponse response);
```

组装 `RequestDataParam`：

```java
appId
code
param
```

不再设置：

```text
timestamp
nonce
sign
```

### 6.4 请求参数模型

调整：

```text
data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/entity/RequestDataParam.java
```

移除：

```text
timestamp
nonce
sign
```

如果 V1/V2 清理分阶段执行，可以先标记 `@Deprecated`，待旧客户端迁移后删除。

### 6.5 签名配置读取

现有 `ApplicationData` 已包含签名相关字段。第一阶段复用：

```text
signAlgorithm
appKey
appSecret
```

不再把以下字段作为 V3 运行时开关：

```text
verifySign
addSign
```

建议 `ApplicationData` 新增：

```java
private Integer keyVersion;
```

如果后续引入独立密钥表，再将 `appSecret` 迁移为密钥引用。

### 6.6 签名校验过滤器

新增：

```text
data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/filter/RequestSignatureVerifyApiFilter.java
```

实现：

```java
public class RequestSignatureVerifyApiFilter implements ApiFilter, Ordered
```

核心流程：

```text
1. 读取 GATEWAY_SOURCE_APPLICATION_API_DATA
2. 读取应用签名配置
3. 无签名配置 -> 直接 chain.filter
4. 读取签名 Header
5. 校验算法与 key version
6. 校验 timestamp
7. 读取缓存 body bytes
8. 校验 Content-Digest
9. 构造 canonical request
10. 校验 Signature
11. Redis SET NX PX 写入 appId + nonce
12. chain.filter
```

执行方式：

```text
摘要与签名计算使用 ApiFilterExecutionSupport.runBlocking
Redis 操作使用阻塞客户端时同样放入 boundedElastic
```

过滤器不修改：

```text
param
ApplicationData
Api
```

### 6.7 签名执行器

建议不要把所有逻辑塞进 Filter，新增领域组件：

```text
data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/signature/RequestSignatureVerifyExecutor.java
data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/signature/SignatureAlgorithm.java
data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/signature/SignatureAlgorithmFactory.java
data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/signature/CanonicalRequestBuilder.java
data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/signature/ContentDigestCalculator.java
data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/signature/NonceStore.java
```

职责：

| 组件 | 职责 |
| --- | --- |
| `RequestSignatureVerifyExecutor` | 编排验签流程 |
| `SignatureAlgorithm` | 按算法验签 |
| `SignatureAlgorithmFactory` | 根据算法名获取实现 |
| `CanonicalRequestBuilder` | 构造规范请求串 |
| `ContentDigestCalculator` | 计算 SHA-256 / SM3 摘要 |
| `NonceStore` | Redis 原子防重放 |

异常建议：

```text
DataGatewaySignatureException
```

错误码需要区分，但对外错误信息保持模糊：

```text
SIGNATURE_MISSING
SIGNATURE_INVALID
SIGNATURE_EXPIRED
SIGNATURE_REPLAYED
BODY_DIGEST_INVALID
KEY_INVALID
```

### 6.8 过滤器顺序

修改：

```text
data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/enums/SortedApiEnum.java
```

插入：

```java
REQUEST_SIGNATURE_VERIFY_FILTER(Integer.MIN_VALUE + 2, "请求签名校验过滤器")
```

后续过滤器顺序整体后移：

```java
REQUEST_DATA_DECRYPT_FILTER(Integer.MIN_VALUE + 3, ...)
```

同时更新注释和相关架构测试，明确：

```text
RequestApplicationApiFilter < RequestSignatureVerifyApiFilter < RequestDataDecryptApiFilter
```

### 6.9 响应签名边界

V3 只对请求做身份认证、完整性校验与防重放；服务端不生成响应签名，SDK 也不校验响应签名。请求签名解决的是服务端确认调用方身份和入站 body 完整性的问题，响应传输完整性依赖 HTTPS。

除非未来出现明确的端到端防篡改、代理不可信或响应抗抵赖诉求，否则不新增 `CachingResponseBodyFilter`、`ResponseSignatureFilter` 或 SDK 响应验签逻辑。

## 7. 应用签名配置与密钥设计

### 7.1 第一阶段最小模型

现有 `sys_application_signature` 已经包含：

```text
app_id
sign_algorithm
app_key
app_secret
verify_sign
add_sign
```

第一阶段改造：

1. 运行时忽略 `verify_sign/add_sign`。
2. V3 根据是否存在有效签名配置决定是否验签。
3. 增加 `key_version`：

```sql
ALTER TABLE sys_application_signature
    ADD COLUMN key_version INT NOT NULL DEFAULT 1 COMMENT '签名密钥版本';
```

4. 管理端保存签名配置时校验：
   - `appId` 存在。
   - `signAlgorithm` 受支持。
   - `appSecret` 非空且达到最小长度。
   - 同一应用只能有一组当前签名配置。
5. 页面不再展示 `verifySign/addSign`。

### 7.2 第二阶段密钥轮换

新增表：

```text
sys_application_signature_key
```

建议字段：

```text
id
tenant_id
app_id
key_version
algorithm
secret_key / public_key
key_type
status
activated_at
expired_at
created_at
created_by
updated_at
updated_by
```

状态：

```text
ACTIVE
ROTATING
REVOKED
```

轮换规则：

1. 同一应用同一版本唯一。
2. `ACTIVE` 只允许一把验签密钥。
3. `ROTATING` 只允许在重叠窗口内验签。
4. 新请求 SDK 使用新 key version。
5. 服务端可按 Header 的 key version 查找 `ACTIVE` 或 `ROTATING` 密钥。
6. 超过重叠窗口后将旧密钥标记为 `REVOKED`。
7. 撤销密钥立即失效，不接受过渡。

### 7.3 密钥安全

1. 密钥只保存在服务端配置或数据库加密字段中。
2. 管理端接口返回密钥时必须脱敏。
3. 日志禁止输出 `appSecret`、canonical string、body 原文和签名私钥。
4. SDK 本地配置建议引用环境变量或密钥管理系统，不提交仓库。
5. 对称密钥建议至少 32 字节。
6. 生产环境优先接入 KMS 或 Vault。

## 8. SDK 设计

### 8.1 模块边界

```text
data-gateway-sdk-api
    契约、DTO、异常、安全常量

data-gateway-sdk-core
    默认签名、摘要、加密、HttpDataGatewayOperations

data-gateway-sdk-spring-boot-starter
    Boot 2 / Java 8 自动装配

data-gateway-sdk-spring-boot3-starter
    Boot 3 / Java 21 自动装配
```

API 与 core 继续保持 Java 8 字节码。

### 8.2 新增契约

```text
DataGatewayOperations.pushDataV3(String appId, OpenApiDataRequest request)
```

或更贴近业务：

```text
DataGatewayOperations.pushDataV3(String appId, String code, Object param)
```

建议保留 DTO 方法，方便调用方构建和测试。

### 8.3 SDK 安全组件

```text
DataGatewaySecurityService
RequestSigner
ContentDigestCalculator
PayloadCipher
SignatureAlgorithm
CanonicalRequestBuilder
NonceGenerator
Clock
```

流程：

```text
1. 读取 appId 对应 RegisteredClient
2. 读取 code 对应 API 安全策略
3. 如需加密，加密 param
4. 组装 OpenApiDataRequest
5. objectMapper.writeValueAsBytes(request)
6. 计算 Content-Digest
7. 构造 canonical request
8. 生成 timestamp / nonce / signature
9. RestOperations 发送同一份 bytes
```

`HttpDataGatewayOperations` 是唯一发送入口，禁止业务代码重新序列化。

### 8.4 SDK 配置

示例：

```yaml
apollo:
  data-gateway:
    url: https://data-gateway.example.com
    signature:
      timestamp-skew-seconds: 300
    registered-clients:
      - app-id: external-app
        tenant-id: tenant-id
        signature:
          algorithm: HMAC-SHA256
          app-key: external-app
          active-key-version: 2
          keys:
            - key-version: 1
              secret: ${EXTERNAL_APP_V1_SECRET}
            - key-version: 2
              secret: ${EXTERNAL_APP_V2_SECRET}
        apis:
          - code: xe_push_enterprise
            encryption:
              enabled: true
              algorithm: SM4
          - code: other-api
            encryption:
              enabled: false
```

说明：

1. SDK 配置只决定客户端如何发请求。
2. 服务端仍然以数据库配置为准。
3. SDK 与服务端配置不一致时，请求会失败，失败信息以服务端为准。
4. `RegisteredClient` 中的 `verifySign/addSign` 删除，改为 `signature` 配置。
5. 现有 `sm4Key/sm4Iv` 保留为第一阶段兼容，后续替换为密文信封和随机 IV。
6. 多密钥配置通过 `active-key-version` 选择发送密钥；未配置时选择最大版本。
7. 仅配置 `key-version + secret` 的旧单密钥格式继续兼容，用于尚未进入轮换窗口的调用方。

### 8.5 V1/V2 SDK 兼容

处理方式：

1. `OpenApiSignRequest` 标记 `@Deprecated`。
2. 新增或复用只含 `code/param` 的请求对象。
3. 保留 `pushDataV2(String appId, OpenApiSignRequest request)` 方法，兼容已有调用方。
4. 新增 `pushDataV2(String appId, OpenApiBasicRequest request)` 重载。
5. V2 继续不生成签名。
6. 新业务默认使用 V3。

## 9. V1/V2 无效字段清理

### 9.1 服务端

修改：

```text
OpenApiDataSignRequest
RequestDataParam
RequestAPIServiceImpl
```

移除或废弃：

```text
timestamp
nonce
sign
```

建议分两步：

1. 第一步：DTO 字段标记 `@Deprecated`，运行时完全忽略，OpenAPI 文档不再作为有效输入展示。
2. 第二步：确认无调用方依赖后删除字段。

### 9.2 SDK

修改：

```text
OpenApiSignRequest
HttpDataGatewayOperationsTest
README.md
CLAUDE.md
```

清理：

```text
timestamp
nonce
sign
verifySign
addSign
```

当前 SDK 发布前可直接删除；若版本已经对外发布，则保留一个废弃版本，下个大版本删除。

### 9.3 兼容策略

Spring Boot 默认 Jackson 通常会忽略未知字段，但为了契约明确，建议 V1/V2 DTO 显式配置：

```java
@JsonIgnoreProperties(ignoreUnknown = true)
```

这样旧客户端如果仍发送无效字段，不会影响调用；服务端契约和文档则明确这些字段无效。

## 10. 测试计划

### 10.1 协议与序列化测试

用例：

1. V3 body 只包含 `code/param`。
2. V1/V2 body 不再输出签名字段。
3. SDK 序列化一次并发送同一份 bytes。
4. 中文、空格、引号、换行等场景摘要稳定。
5. `Content-Type` 变化会参与签名并被校验。

### 10.2 签名单元测试

用例：

1. 正确 HMAC-SHA256 签名通过。
2. 修改一个 body 字节后签名失败。
3. 修改 `appId` 后签名失败。
4. 修改 path 或 query 后签名失败。
5. 修改 timestamp 或 nonce 后签名失败。
6. 签名 Header 缺失失败。
7. 算法不支持失败。
8. key version 不存在失败。
9. canonical string 使用固定测试向量验证。
10. 常量时间比较签名结果。

### 10.3 时间与防重放测试

用例：

1. 当前时间通过。
2. 超过正向窗口失败。
3. 超过负向窗口失败。
4. 时间戳非数字失败。
5. nonce 首次写入成功。
6. 相同 `appId + nonce` 第二次失败。
7. 不同 appId 的相同 nonce 不互相影响。
8. Redis 写入失败时请求 fail closed。
9. 假签名请求不会写 Redis。

### 10.4 body 缓存测试

用例：

1. MVC 能正常反序列化包装后的 request。
2. 签名过滤器能读取原始 bytes。
3. body 超过限制返回 413。
4. Content-Length 与实际 bytes 不一致拒绝。
5. 只对 `/openapi/V3/*` 生效。
6. `/openapi/pushData` 与 `/openapi/V2/pushData` 不受影响。
7. 空 body 摘要按空字节数组处理。

### 10.5 过滤器链测试

用例：

1. `RequestApplicationApiFilter` 先于签名过滤器。
2. 签名过滤器先于解密过滤器。
3. 签名失败不调用解密。
4. 签名成功且 API 加密时调用解密。
5. 签名成功且 API 不加密时 `param` 原样进入映射。
6. `RequestDataDecryptApiFilter` 源码和架构测试均不依赖签名字段。

### 10.6 加密组合测试

用例：

| 签名 | 请求加密 | 预期 |
| --- | --- | --- |
| 关闭 | 关闭 | 明文 body 直接处理 |
| 开启 | 关闭 | 明文 body 签名后处理 |
| 开启 | 开启 | 密文 param 签名后解密 |
| 关闭 | 开启 | 兼容模式下仍解密 |

### 10.7 SDK 测试

用例：

1. 自动生成 timestamp 和 nonce。
2. Header 值与 canonical string 一致。
3. 加密后的 `param` 被完整 body 签名覆盖。
4. MockRestServiceServer 校验请求 body 字节与签名摘要一致。
5. 响应错误转换为 `DataGatewayHttpException`。
6. V3 方法在 Java 8 core 中编译。
7. Boot 2 / Java 8 starter 装配成功。
8. Boot 3 / Java 21 starter 装配成功。

### 10.8 回归与架构测试

命令：

```bash
mvn test -pl data-gateway-server -am
mvn test -f data-gateway-sdk/pom.xml
mvn package -P release -f data-gateway-sdk/pom.xml
```

Java 8 回归：

```bash
JAVA_HOME=/Library/Java/JavaVirtualMachines/zulu-8.jdk/Contents/Home \
PATH=/Library/Java/JavaVirtualMachines/zulu-8.jdk/Contents/Home/bin:$PATH \
mvn clean package -f data-gateway-sdk/pom.xml \
  -pl data-gateway-sdk-api,data-gateway-sdk-core,data-gateway-sdk-spring-boot-starter
```

字节码检查：

```text
api/core/Boot 2 starter: class version 52
Boot 3 starter: class version 65
```

## 11. 性能设计与验证

预期开销：

| 动作 | 预期 |
| --- | --- |
| SHA-256 body digest | 小 JSON 请求通常小于 0.1ms |
| HMAC-SHA256 验签 | 微秒级到 0.1ms |
| body bytes 缓存 | 小请求通常小于 1ms |
| Redis nonce 写入 | 常见内网 0.5ms 到 3ms |

优化要求：

1. `CachingRequestBodyFilter` 只挂 `/openapi/V3/*`。
2. 默认最大 body 1MB，可按环境调整。
3. 应用与签名配置增加本地缓存，避免每请求查库。
4. 摘要只计算一次，不在多个组件重复计算。
5. nonce Redis 操作必须在验签成功后执行。
6. signature filter 中不做业务查库。
7. 记录以下指标（由 `SignatureMetricsService` 输出，标签只包含固定结果值，不包含 appId、nonce、body 或密钥）：
   - `data_gateway_signature_body_cache_duration`
   - `data_gateway_signature_digest_duration`
   - `data_gateway_signature_signature_duration`
   - `data_gateway_signature_nonce_duration`
   - `data_gateway_signature_verify_duration`
   - `data_gateway_signature_failures_total`
8. 压测对比 V2 与 V3 的 P95/P99 和吞吐。

验收建议：

```text
普通 JSON 请求 P99 增加小于 5ms
无 Redis 场景纯 CPU 开销小于 1ms
1MB body 超时或内存异常不得影响其他接口
```

## 12. 实施阶段

### 阶段 0：协议评审与基线固定

产出：

1. 确认 Header 名称。
2. 确认 canonical string。
3. 确认时间窗口。
4. 确认第一版算法。
5. 确认错误码。
6. 确认 body 大小限制。
7. 编写协议测试向量。

完成标准：

- 评审通过。
- 测试向量写入文档或测试代码。
- V1/V2 兼容策略确认。

### 阶段 1：契约清理与 V3 入口

改造：

1. 新增 `OpenApiDataRequest`。
2. `DataController` 新增 V3 endpoint。
3. `RequestAPIService` 支持 V3 入参。
4. V1/V2 无效字段标记废弃或删除。
5. 补齐中文注释与 OpenAPI 说明。

完成标准：

- V3 可无签名透传调用。
- V3 body 不含签名字段。
- V1/V2 现有测试通过。

### 阶段 2：原始 body 缓存与配置模型

改造：

1. 新增 `CachingRequestBodyFilter`。
2. 增加 body 大小限制配置。
3. `ApplicationData` 增加签名所需运行时字段。
4. 应用签名配置加载逻辑补齐。
5. 增加 key version 字段或密钥表。

完成标准：

- MVC 能正常反序列化。
- 原始 bytes 可进入 request attribute。
- 超限请求被拒绝。
- 旧接口不受缓存过滤器影响。

### 阶段 3：请求签名校验链路

改造：

1. 新增签名算法、canonical builder、digest calculator。
2. 新增 `NonceStore`。
3. 新增 `RequestSignatureVerifyApiFilter`。
4. 修改 `SortedApiEnum`。
5. 新增签名错误处理。
6. 补齐单元测试、过滤链测试和架构测试。

完成标准：

- 有效签名通过。
- 任一签名材料被篡改即失败。
- replay 被拒绝。
- 解密过滤器保持独立且顺序正确。

### 阶段 4：SDK V3 支持

改造：

1. 新增 SDK V3 DTO 与方法。
2. 新增安全组件和 HMAC-SHA256 实现。
3. 实现最终 body 单次序列化与单次签名。
4. 接入 `RestOperations`。
5. 调整 starter 配置绑定。
6. 删除或废弃 `verifySign/addSign` 配置。
7. 补齐 Java 8 与 Java 21 测试。

完成标准：

- SDK 自动发送正确 V3 签名请求。
- 双版本构建与测试通过。
- 字节码版本符合发布矩阵。

### 阶段 5：加密协同增强

改造：

1. SDK 根据 `appId + code` 读取 API 加密策略。
2. 加密 `param` 后再组装最终 body。
3. 与服务端解密过滤器做组合回归。
4. 后续将固定 IV 改造为密文信封与随机 IV。

完成标准：

- 签名 + 加密组合场景通过。
- 服务端先验签后解密。
- `RequestDataDecryptApiFilter` 无签名相关改动。

### 阶段 6：响应签名与验签（非目标）

本阶段从实施范围移除。V3 仅保护请求方向：服务端验证调用方身份、请求完整性与防重放；响应不加签，SDK 不验签，传输层继续依赖 HTTPS。

### 阶段 7：密钥轮换与管理端完善（已实施）

改造：

1. 引入签名密钥表。
2. 管理端支持新增版本、轮换、撤销。
3. SDK 支持配置多个 key version。
4. 配置导出时密钥脱敏。
5. 增加轮换集成测试。

完成标准：

- 新旧密钥重叠窗口可验证。
- 撤销立即生效。
- 管理端不再展示 `verifySign/addSign`。

当前落地方式：`sys_application_signature_key` 保存多版本密钥；管理端提供 `/application-signature-key/rotate` 与 `/application-signature-key/revoke`；运行时按 Header 密钥版本查询 `ACTIVE` 或重叠窗口内的 `ROTATING` 密钥，`REVOKED` 与已过期版本立即失效。轮换通过签名配置行锁串行化，新旧密钥重叠窗口由旧密钥 `expired_at` 控制。

### 阶段 8：上线与旧协议退役

步骤：

1. 发布 V3 协议文档。
2. 内部应用先切换 V3。
3. 灰度外部应用。
4. 观察签名失败、replay、性能指标。
5. 稳定后默认新应用启用签名。
6. V1/V2 标记废弃。
7. 最后删除 body 中无效签名字段和相关兼容代码。

当前状态：对外协议文档已发布至 `docs/contract/openapi-v3-signature-encryption-protocol-zh.md`，签名失败原因与各阶段耗时指标已接入。内部应用切换、外部灰度、默认启用策略、V1/V2 废弃标记和兼容代码删除仍需按发布窗口执行。

## 13. 主要改动文件清单

### 服务端

```text
data-gateway-common/src/main/java/org/apollo/gateway/common/constant/GatewaySignatureConstant.java
data-gateway-common/src/main/java/org/apollo/gateway/common/entity/ApplicationData.java

data-gateway-server/src/main/java/org/apollo/data/gateway/domain/model/dto/openapi/OpenApiDataRequest.java
data-gateway-server/src/main/java/org/apollo/data/gateway/domain/model/dto/openapi/OpenApiDataSignRequest.java
data-gateway-server/src/main/java/org/apollo/data/gateway/domain/service/openapi/RequestAPIService.java
data-gateway-server/src/main/java/org/apollo/data/gateway/domain/service/openapi/RequestAPIServiceImpl.java
data-gateway-server/src/main/java/org/apollo/data/gateway/interfaces/controller/openapi/DataController.java

data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/filter/CachingRequestBodyFilter.java
data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/filter/RequestSignatureVerifyApiFilter.java
data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/filter/RequestDataDecryptApiFilter.java

data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/signature/
data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/entity/RequestDataParam.java
data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/enums/SortedApiEnum.java
```

说明：`RequestDataDecryptApiFilter` 仅更新顺序注释或相关测试，不加入签名逻辑。

### SDK

```text
data-gateway-sdk/data-gateway-sdk-api/src/main/java/org/apollo/open/docking/client/DataGatewayOperations.java
data-gateway-sdk/data-gateway-sdk-api/src/main/java/org/apollo/open/docking/entity/OpenApiDataRequest.java
data-gateway-sdk/data-gateway-sdk-api/src/main/java/org/apollo/open/docking/entity/OpenApiSignRequest.java
data-gateway-sdk/data-gateway-sdk-api/src/main/java/org/apollo/open/docking/config/RegisteredClient.java

data-gateway-sdk/data-gateway-sdk-core/src/main/java/org/apollo/open/docking/security/
data-gateway-sdk/data-gateway-sdk-core/src/main/java/org/apollo/open/docking/client/HttpDataGatewayOperations.java

data-gateway-sdk/data-gateway-sdk-spring-boot-starter/src/main/java/org/apollo/open/docking/autoconfigure/DataGatewayOperationsProperties.java
data-gateway-sdk/data-gateway-sdk-spring-boot3-starter/src/main/java/org/apollo/open/docking/autoconfigure/boot3/DataGatewayOperationsProperties.java
```

### SQL

```text
sql/{branch}-mysql-ddl.sql
sql/{branch}-mysql-dml.sql
```

内容：

1. `sys_application_signature` 增加 `key_version`。
2. 阶段 7 增加 `sys_application_signature_key`。
3. `sdk-sign-mysql-dml.sql` 将既有合法 HMAC-SHA256 配置初始化为新表的 `ACTIVE` 首版本密钥。
4. 如确认字段未对外发布，直接删除 `verify_sign/add_sign`。
5. 如已对外发布，先保留数据库字段并在代码层废弃。

## 14. 风险与应对

| 风险 | 影响 | 应对 |
| --- | --- | --- |
| 客户端重新序列化导致摘要不一致 | 验签随机失败 | SDK 单次序列化并复用 bytes |
| 服务端 DTO 重新序列化计算摘要 | 无法稳定验签 | Servlet 层缓存原始 body |
| 全局缓存 body | 内存压力、影响上传流式接口 | 只挂 `/openapi/V3/*` 并限制大小 |
| Redis 故障 | V3 请求不可用 | fail closed，监控告警，Redis 高可用 |
| nonce 先写 Redis | 假签名可消耗 Redis | 验签成功后再原子写入 |
| 密钥泄露 | 身份伪造 | 密钥脱敏、KMS、轮换和审计 |
| 旧客户端发送 body 签名字段 | 字段成为未知字段 | 显式 ignore unknown，文档标记无效 |
| 签名与加密耦合 | 后续难扩展 | 独立 Filter 与独立组件 |
| 时间不同步 | 误拒绝 | ±5 分钟窗口、监控客户端偏移 |
| 调用方误期待响应防篡改能力 | 协议理解偏差 | 文档明确响应签名为非目标，传输完整性依赖 HTTPS |

## 15. 上线检查清单

上线前必须确认：

1. V3 Header 常量与 SDK 完全一致。
2. canonical string 测试向量一致。
3. `HMAC-SHA256` 测试向量一致。
4. 服务端只信任数据库签名配置。
5. 请求 body 无签名相关字段。
6. 签名过滤器先于解密过滤器。
7. 签名失败不调用解密。
8. replay 场景被拒绝。
9. `CachingRequestBodyFilter` 只覆盖 V3。
10. body 超限返回 413。
11. 日志无密钥和 body 明文。
12. Java 8 SDK 构建通过。
13. Java 21 服务端构建通过。
14. V1/V2 回归通过。
15. 压测满足性能验收。

## 16. 推荐验收顺序

每个阶段合入前执行：

```bash
mvn test -pl data-gateway-server -am
```

SDK 相关阶段执行：

```bash
mvn test -f data-gateway-sdk/pom.xml
mvn package -P release -f data-gateway-sdk/pom.xml
```

最终验收：

1. 使用 SDK 调用 V3 成功。
2. 修改 body 任一字节后请求失败。
3. 修改 timestamp、nonce、signature 任一 Header 后请求失败。
4. 重放请求失败。
5. API 开启加密时，服务端先验签后解密。
6. V1/V2 旧调用回归成功。
7. P99 性能满足预算。
8. 管理端无 `verifySign/addSign` 配置入口。
