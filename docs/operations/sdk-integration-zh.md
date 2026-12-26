# Data Gateway SDK 接入与配置指南

> **文档定位**　类型：操作指南 · 受众：后端开发 / 外部消费方 · 状态：活文档 · 真相源：代码（冲突时以代码为准）
>
> 本文维护 `data-gateway-sdk` 的依赖、配置、调用示例和 Apollo 消费方迁移边界。V3 协议细节见 [`../contract/openapi-v3-signature-encryption-protocol-zh.md`](../contract/openapi-v3-signature-encryption-protocol-zh.md)。

## 1. 能力与发布矩阵

SDK 提供协议无关的 `DataGatewayOperations` 和 `DataSmsOperations`，分别承载数据推送与短信调用：

- 数据交换：`/openapi/V3/exchangeData`（签名入口）、`/openapi/V2/exchangeData`、`/openapi/exchangeData`
- 短信发送：`/sms/sendVerificationCode`、`/sms/sendMessage`、`/sms/sendBatchMessage`

| 消费方 | artifact | bytecode |
| --- | --- | --- |
| Spring Boot 2 / Java 8 | `org.apollo.gateway:data-gateway-sdk-spring-boot-starter` | Java 8 |
| Spring Boot 3 / Java 21 | `org.apollo.gateway:data-gateway-sdk-spring-boot3-starter` | Java 21 |
| 非 Boot 应用 | `org.apollo.gateway:data-gateway-sdk-core` | Java 8 |

`data-gateway-sdk-api` 和 `data-gateway-sdk-core` 都是 Java 8 字节码，Java 21 可直接消费。core 通过 `RestOperations` 发起 HTTP 调用；直用 core 时需自行提供 `org.springframework:spring-web`。

## 2. 依赖引入

### Spring Boot 2 / Java 8

```xml
<dependency>
    <groupId>org.apollo.gateway</groupId>
    <artifactId>data-gateway-sdk-spring-boot-starter</artifactId>
    <version>1.0-SNAPSHOT</version>
</dependency>
```

### Spring Boot 3 / Java 21

```xml
<dependency>
    <groupId>org.apollo.gateway</groupId>
    <artifactId>data-gateway-sdk-spring-boot3-starter</artifactId>
    <version>1.0-SNAPSHOT</version>
</dependency>
```

## 3. 配置选择

`registered-clients` 服务于 V3 数据推送签名和参数加密；短信签名使用独立的 `registered-tenants`，凭据按租户登记，不绑定应用或短信业务。V3 通过 `appId` Header 绑定应用，短信通过 `X-Data-Gateway-Tenant-Id` Header 绑定租户。

| 调用场景 | 必填地址 | `registered-clients` | `apis` |
| --- | --- | --- | --- |
| V1/V2 数据推送 | `apollo.data-gateway.url` | 不需要 | 不需要 |
| 短信发送（无签名） | `apollo.data-sms.url` | 不需要 | 不需要 |
| 短信发送（签名） | `apollo.data-sms.url` | `registered-tenants` 中目标 `tenant-id` 必须有 `signature` | 不需要 |
| V3 仅请求签名 | `apollo.data-gateway.url` | 需要，至少配置签名 | 不需要 |
| V3 签名 + 参数加密 | `apollo.data-gateway.url` | 需要 | 只配置需要加密的 API `code` |

短信地址和 `registered-clients` 相互独立。`apollo.data-sms.url` 未配置时，Starter 不会创建 `DataSmsOperations`；仅为短信签名时不需要 `apollo.data-gateway.url`，Starter 会单独装载 `registered-tenants` 上下文。

V3 的 SDK 查找键是 `app-id`，并写入 `appId` Header；短信的 SDK 查找键是 `tenant-id`，并写入 `X-Data-Gateway-Tenant-Id` Header。专用 Header 可避免和网关通用租户上下文或 V3 `appId` 冲突。

## 4. 配置示例

### 4.1 V1/V2 数据推送

```yaml
apollo:
  data-gateway:
    url: https://data-gateway.example.com
    connect-timeout: 15000
    read-timeout: 15000
```

对应调用 `exchangeDataV1(appId, OpenApiBasicRequest)` 或 `exchangeDataV2(appId, OpenApiBasicRequest)`；签名入口调用 `exchangeData(appId, OpenApiV3DataRequest)`（`/openapi/V3/exchangeData`，Spark Signature v1）。

### 4.2 短信发送

```yaml
apollo:
  data-sms:
    url: https://data-gateway.example.com
    connect-timeout: 15000
    read-timeout: 15000
```

短信服务独立部署时，把 URL 改成短信服务地址。此时不需要 `registered-clients`。

### 4.3 短信发送 + Spark Signature v1

```yaml
apollo:
  data-sms:
    url: https://data-gateway.example.com
    connect-timeout: 15000
    read-timeout: 15000

    registered-tenants:
      - tenant-id: external-tenant
        signature:
          algorithm: SPARK1-HMAC-SHA256
          app-key: external-tenant-key
          secret: ${EXTERNAL_TENANT_SECRET}
```

SDK 按 `tenant-id` 查找目标租户的 `signature`：找到后对三个短信接口的最终 URI、租户 Header 和实际请求字节签名，并附加 `X-Spark-*` Header。目标租户未登记或没有 `signature` 时，SDK 回退无签名请求。不要为短信配置 `apis`。

### 4.4 V3 请求签名

```yaml
apollo:
  data-gateway:
    url: https://data-gateway.example.com
    connect-timeout: 15000
    read-timeout: 15000
    registered-clients:
      - app-id: external-app
        signature:
          algorithm: SPARK1-HMAC-SHA256
          app-key: external-app
          secret: ${EXTERNAL_APP_SECRET}
```

V3 签名密钥来自 `signature.secret`，SDK 按 `app-id` 查找配置并添加 `appId` Header。未配置 `apis` 时，V3 只加签，不加密请求参数。

### 4.5 V3 签名 + SM4 参数加密

只有服务端对指定 API 要求请求参数加密时，才配置对应的 `apis` 项：

```yaml
apollo:
  data-gateway:
    url: https://data-gateway.example.com
    connect-timeout: 15000
    read-timeout: 15000
    registered-clients:
      - app-id: external-app

        # 只有迁移期需要“租户 -> appId”映射时才保留；V3 本身不读取。
        tenant-id: tenant-a

        # 参数加密密钥；apis 中没有启用加密的 API 不会使用。
        sm4-key: ${DATA_GATEWAY_SM4_KEY}
        sm4-iv: ${DATA_GATEWAY_SM4_IV}

        # 只影响 code=xe_push_enterprise 的请求参数。
        apis:
          - code: xe_push_enterprise
            encryption:
              enabled: true
              type: SM4
              algorithm-name: SM4/CBC/PKCS5PADDING

        signature:
          algorithm: SPARK1-HMAC-SHA256
          app-key: external-app
          secret: ${EXTERNAL_APP_SECRET}
```

## 5. Java 使用示例

```java
import org.apollo.data.gateway.client.DataGatewayOperations;
import org.apollo.data.gateway.client.DataSmsOperations;
import org.apollo.data.gateway.entity.OpenApiV3DataRequest;
import org.springframework.stereotype.Service;

@Service
public class GatewayClientExample {

    private final DataGatewayOperations dataGatewayOperations;
    private final DataSmsOperations dataSmsOperations;

    public GatewayClientExample(DataGatewayOperations dataGatewayOperations,
                                DataSmsOperations dataSmsOperations) {
        this.dataGatewayOperations = dataGatewayOperations;
        this.dataSmsOperations = dataSmsOperations;
    }

    public void pushEnterprise(String jsonParam) {
        OpenApiV3DataRequest request = new OpenApiV3DataRequest();
        request.setCode("xe_push_enterprise");
        request.setParam(jsonParam);
        dataGatewayOperations.exchangeData("external-app", request);
    }

    public void sendRegisterCode(String tenantId, String mobile) {
        dataSmsOperations.sendVerificationCode(tenantId, mobile, "REGISTER");
    }
}
```

按需注入 `DataGatewayOperations` 和 `DataSmsOperations`。V3 调用 `exchangeData(appId, OpenApiV3DataRequest)`（走 `/openapi/V3/exchangeData`；原方法名 `pushDataV3` 已并入）时，SDK 按 `appId + code` 匹配 API 加密策略；命中策略时先加密 `param`，再把同一份最终 body bytes 交给 Spark Signature v1 签名。V1/V2 不使用 SDK 签名；V1 使用 `exchangeDataV1(appId, OpenApiBasicRequest)`，V2 使用 `exchangeDataV2(appId, OpenApiBasicRequest)`。`OpenApiSignRequest` 与 `verifySign/addSign` 仅为兼容保留。V3 只对请求加签，响应不加签且 SDK 不校验响应签名，响应传输完整性由 HTTPS 保障。

Starter 优先复用容器中的 `RestOperations` bean，否则按超时配置创建默认 `RestTemplate`。`registered-clients` 与 `registered-tenants` 只在启动时写入 `PlatformSecurityContextHolder`。非 Boot 应用可构造 `HttpDataGatewayOperations(baseUrl, objectMapper, restOperations)` 与 `HttpDataSmsOperations(baseUrl, objectMapper, restOperations)`；使用 V3 或签名短信时还须自行装载 `PlatformSecurityContextHolder`，签名短信可改用包含 `RequestSigner` 的 `HttpDataSmsOperations` 构造器。

## 6. Apollo 消费方迁移清单

目标消费方：

- `/Users/zhouxinlei/IdeaProjects/apollo-user-project/apollo-auth`
- `/Users/zhouxinlei/IdeaProjects/apollo-user-project/apollo-dataflow`

两个服务都是 Java 8 / Spring Boot 2 线，应替换为 `data-gateway-sdk-spring-boot-starter`。

### 6.1 已确认影响

| 项 | apollo-auth | apollo-dataflow |
| --- | --- | --- |
| 旧依赖 | `org.apollo.gateway:data-gateway-sdk` | 同左 |
| 旧客户端 | `org.apollo.open.docking.client.ApiDockingClient` | 同左 |
| 旧类型引用文件 | 7 个主源码文件 | 20+ 主源码/测试文件 |
| 数据推送 | V1 / V2 | V1 / V2 |
| 短信 | 验证码 | 单条、批量、验证码；本地消息内容使用旧 `SmsTemplateEnum.getTemplate()` |
| 旧配置 | `platform.url`、`platform.configs` | 同左，Nacos DataID 为 `api-docking-sdk.yaml` |

替换时必须同步修改包名：

| 旧类型 | 新类型 |
| --- | --- |
| `org.apollo.open.docking.client.ApiDockingClient` | `DataGatewayOperations` / `DataSmsOperations` |
| `org.apollo.open.docking.entity.*` | `org.apollo.data.gateway.entity.*` |
| `org.apollo.open.docking.config.*` | `org.apollo.data.gateway.config.*` |
| `org.apollo.open.docking.enums.ApiCodeEnum` | `org.apollo.data.gateway.enums.ApiCodeEnum` |
| `org.apollo.open.docking.enums.SmsTemplateEnum` | `org.apollo.data.gateway.enums.SmsTemplateEnum` |

### 6.2 兼容与配置策略

新版 `DataGatewayOperationsAutoConfiguration` 兼容读取旧 `platform.url` 和 `platform.configs`，因此第一阶段可以保留 Nacos 中现有 `platform` 配置，降低配置切换风险。数据推送改造优先替换类型和注入客户端，不改业务协议。

短信必须改用 `DataSmsOperations`，调用参数从“无租户”改为显式 `tenantId`。迁移前必须确定系统任务和消息表 `sys_message` 无租户字段时的默认租户来源；不能隐式猜租户，也不能继续用 `appId` 派生短信身份。

### 6.3 实施顺序

1. 发布并安装 `1.0-SNAPSHOT` 的 SDK 四个模块，或改用已发布版本。
2. 在 `apollo-auth` 替换依赖、包名和客户端注入；数据推送保持 V1/V2，验证码改用 `DataSmsOperations`。
3. 在 `apollo-dataflow` 替换依赖、包名和客户端注入；V1/V2 先保持调用方式，短信全部改为显式租户调用。
4. 处理 `SmsTemplateEnum` 差异：新版枚举只有业务名和说明，厂商模板 ID 与内容由 Data Gateway `sys_sms_template` 维护；`getTemplate()` 的本地预览内容必须改由业务侧消息模板、数据库配置或明确的展示兜底提供。
5. 为每个服务补充 `apollo.data-sms.url`、超时和目标租户签名凭据；如启用签名，密钥从环境变量或 Nacos 安全配置注入。
6. 分别执行受影响模块编译与定向测试；再按开发、测试环境联调 V1/V2 推送、无签名短信、签名短信。
7. 联调通过后从 Nacos 配置中退役旧 `ApiDockingClient` 专用配置；只保留新版 SDK 仍兼容读取的 `platform` 字段或迁移到 `apollo.data-gateway.registered-clients`。

### 6.4 验收边界

- 编译和测试只证明契约兼容，不代表目标环境验收。
- 必须验证旧 `platform.configs` 的 appId、tenantId、SM4 参数能被新版 Starter 正确装载。
- 签名短信必须验证：已登记租户带 `X-Spark-*`，未登记租户走无签名迁移，禁用/删除租户拒绝。
- 必须验证批量短信的 `requestId` 回写和发送状态，不因 SDK 替换导致消息表状态漂移。
- 云厂商真实下发、Nacos 生产配置和灰度发布必须在目标环境另行验收。

## 7. 发布产物验证

```bash
cd data-gateway-sdk-parent
mvn package -P release
```
