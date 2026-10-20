# Data Gateway 服务端

> **📌 文档定位**　类型：总览导航（后端）· 受众：全体开发者 · 状态：活文档 · 真相源：代码（冲突时以代码为准）
> 权威开发约定见 [`CLAUDE.md`](./CLAUDE.md)；文档索引见 [`docs/README.md`](./docs/README.md)。

基于 **Spring Boot 3.5.13 + Java 21** 构建的多租户数据交换中枢。其核心是一套**共享的规则映射引擎**：把外部系统各异的请求清洗为标准数据后，通过**可插拔执行器**分叉发往不同去向，由此支撑四种并列的运行模式——数据交换调用、数据清洗异构入库、流量镜像、Mock 测试数据。

> 本目录为后端服务端。管理前端位于平级的 [`../data-gateway-web/`](../data-gateway-web/README.md)；仓库整体架构见 [`../README.md`](../README.md)；深入架构与开发约定见 [`CLAUDE.md`](./CLAUDE.md)。

### 架构全景

![数据网关核心架构](./docs/assets/data-gateway-architecture-overview.svg)

四种模式共享同一条前置链路（接收请求 → 身份与访问校验 → 智能字段编排），区别只在编排完成后执行器把映射结果发往哪里：调用业务目标系统（数据交换调用 / RPC，实时返回）、写入数据库（数据清洗异构入库）、旁路投递影子环境（流量镜像）、或按映射规则反向生成测试数据（Mock 测试数据）。模式之间相互独立，任一模式失败只记录日志，不影响其他模式与实时响应返回。详见 [`docs/operations/api-filter-data-exchange-flow.md`](./docs/operations/api-filter-data-exchange-flow.md)。

## 核心能力

围绕「一套映射引擎 + 可插拔执行器」组织：

- **规则映射引擎（共享基座）**：默认值 / 条件映射 / 组合拼接 / 类型转换，由插件化骨架统一驱动，请求方向与响应方向各自配置
- **数据交换调用（模式一）**：映射结果经执行器调用业务目标系统（RPC），响应沿原路转换后实时返回调用方
- **数据清洗异构入库（模式二）**：复用同一套映射引擎，执行器把映射结果写入数据库（调用业务系统的另一种实现），不参与实时响应
- **流量镜像（模式三）**：执行器旁路复制真实流量到影子环境，对在线链路零侵入，用于压测与安全分析
- **Mock 测试数据（模式四）**：执行器按真实字段映射规则反向造数，模拟生产数据用于联调、压测与回归验证
- **API 管理**：RESTful API 定义、生命周期管理与对外发布
- **多租户**：基于 `appId / appSecret` 认证与 `tenant_id` 全表隔离
- **对外集成**：第三方数据推送（`/openapi/pushData`）、短信发送等开放接口

## ApiFilter：数据处理链路（核心引擎）

ApiFilter 是数据网关的核心请求处理管道，采用**自定义责任链模式**（独立于 Servlet Filter 与 Spring Security），把一次 `/openapi/**` 推送从「鉴权 → 解密 → 映射 → 转换 → 分发 → 持久化 → 回程转换」串成一条完整流水线。

### 一台「协议交换机」

可以把数据网关理解为一台**智能协议交换机**：第三方系统按各自的语言（字段名、数据结构、加密方式各不相同）把数据从入口推入，网关查「转发表」（API 与转换任务配置），按「端口协议」（字段映射规则）把数据重组后，**并行转发**到一个或多个目标应用，再把目标响应沿原路转换（解密 → 映射 → 加密）回送给调用方。整条链路上的每个 `ApiFilter` 就是交换机流水线里的一个处理阶段。

### 它解决了什么问题

| 问题               | 链路如何解决                                                                                 |
| ------------------ | -------------------------------------------------------------------------------------------- |
| **异构系统对接**   | 源 / 目标的字段名、结构、类型、加密方式各不相同 → Schema 校验 + 字段映射 + 加解密屏蔽差异    |
| **一对多分发**     | 一次推送需落到多个下游系统 → 单请求并行 RPC fan-out（30s 超时）                              |
| **可观测与审计**   | 每次转换 / 调用都要留痕 → 运行数据、任务实例、任务日志经 RabbitMQ 异步落库，**不阻塞**主链路 |
| **安全与租户隔离** | 多租户共线 → IP 白名单 + appId 鉴权 + `tenant_id` 全表隔离                                   |
| **解耦与可扩展**   | 处理阶段需灵活增减 → 责任链 + 策略执行器，新增阶段或转换类型互不影响                         |

### 当前过滤器链（按执行顺序）

| #   | ApiFilter                                         | 职责（交换机类比）                                                           |
| --- | ------------------------------------------------- | ---------------------------------------------------------------------------- |
| 1   | `IpAccessValidationApiFilter`                     | IP 访问校验 — 入口 ACL / 端口安全                                            |
| 2   | `RequestApplicationApiFilter`                     | 校验 appId、查询应用与 API 配置、识别租户 — 接入鉴权                         |
| 3   | `RequestDataDecryptApiFilter`                     | 按 API 配置解密请求 — 剥离外层封装                                           |
| 4   | `RequestDataSchemaMappingApiFilter`               | Schema 校验，转成内部标准格式 — 帧格式归一化                                 |
| 5   | `TransformTaskInstanceCreateApiFilter`            | 查转换任务配置，按字段映射重组为目标格式，生成任务实例 — 查转发表 + 协议转换 |
| 6   | `TransformTaskInstanceRpcApiFilter`               | 并行调用目标应用 RPC — 多端口 fan-out                                        |
| 7   | `TransformTaskInstancePersistFilter`              | 运行数据异步持久化到 MongoDB — sFlow / NetFlow 采样（失败不影响响应）        |
| 8   | `TransformTaskInstanceRpcResponseDataFilter`      | 提取批量响应，失败即抛错 — 回程准入                                          |
| 9   | `TransformTaskInstanceRpcResponseHandleApiFilter` | 响应解密 → 映射 → 重加密，返回调用方 — 回程封装（**链终端**）                |

> 顺序由 `SortedApiEnum` 集中管理（`Integer.MIN_VALUE` 起步 → `MAX_VALUE` 收尾），新增 filter 只需加一个枚举值。

### 数据流转

```text
/openapi/pushData
   │
   ▼
[1 IP 校验] → [2 应用/API 鉴权 + 租户] → [3 请求解密] → [4 Schema → 内部标准格式]
   │
   ▼
[5 查转换任务 + 字段映射 → 目标格式 + 任务实例]
   │
   ▼
[6 并行 RPC fan-out → 多个目标应用]   ──→  [7 运行数据/日志 异步落 MongoDB（经 RabbitMQ）]
   │
   ▼
[8 提取响应（失败抛错）] → [9 响应解密 → 映射 → 重加密] → 返回调用方
```

过滤器之间不靠方法参数传递数据，而是统一读写 `ServerApiDataExchange.attributes`（`ConcurrentHashMap`）——它充当流水线各阶段之间的「通信协议」。

### 数据映射与转换

转换由策略执行器承担，按是否需要映射分流：

- `DataTransformFieldMappingExecutor` — 按字段映射规则转换（源字段 → 目标字段，支持路径提取、类型转换、必填校验、默认值）
- `DataTransformPassThroughExecutor` — 不转换，数据原样透传

请求体在链路中以 4 种角色流转（详见 [`CLAUDE.md`](./CLAUDE.md) 的 _TaskRequest Body Role_）：

| 角色               | 含义                                           |
| ------------------ | ---------------------------------------------- |
| `ORIGINAL`         | 原始加密的请求参数串                           |
| `ORIGINAL_DECRYPT` | 解密后、目标映射前的完整请求体                 |
| `BODY`             | 经 Schema 与字段映射后的目标请求体             |
| `RE_ENCRYPT`       | 映射后重新加密的目标请求体（存在时作为生效体） |

构造最终目标请求时统一用 `TaskRequest.getEffectiveBody()` 取生效体。映射是**双向**的：请求方向（源 → 目标）与响应方向（目标 → 源）各自配置，并各自伴随加解密。

### 关键设计

- **责任链 + 响应式**：`ApiFilter#filter` 返回 `Mono<Object>`，`DefaultApiFilterChain` 递归推进；任何 filter 不调用 `chain.filter()` 即**短路**终止并返回。
- **阻塞隔离**：热点链路**禁止** `.block()`；同步的 MyBatis / Mongo / CPU 密集转换经 `ApiFilterExecutionSupport.callBlocking(...)` / `runBlocking(...)` 切到 `boundedElastic`。
- **异步持久化**：运行数据、任务实例、任务日志优先经 RabbitMQ 投递，避免主请求链路同步等待写库。
- **资源兜底**：`FilteringApiDataHandler.handle()` 的 `finally` 清理上下文与 ThreadLocal，即使链路抛错也不泄漏。

> 更深的链路剖析见 [`docs/archive/analysis/apifilter-analysis.md`](./docs/archive/analysis/apifilter-analysis.md)（注：为订单功能下线前的历史快照，**已归档至** `docs/archive/analysis/`，订单相关部分已废弃，以本节与 [`CLAUDE.md`](./CLAUDE.md) 为准）。

## 领域概念

| 概念                       | 说明                                      |
| -------------------------- | ----------------------------------------- |
| Application（应用）        | 租户应用，使用 appId / appSecret 认证     |
| API（接口）                | RESTful API 定义，包含请求 / 响应字段映射 |
| Transform Task（转换任务） | 定时或触发的数据转换作业                  |
| Data Mapping（数据映射）   | 不同数据格式间的字段级映射                |

## 技术栈

- **框架**：Spring Boot 3.5.13、Spring Cloud
- **语言**：Java 21（编译与运行均基于 Java 21，不可使用 Java 8 / 17；Spring Boot 3.x 使用 `jakarta.*` 包）
- **服务发现 / 配置中心**：Nacos
- **数据库**：MySQL + MyBatis Plus
- **文档存储**：MongoDB（动态数据源，主数据源 `master`）
- **缓存**：Redis（缓存 + 分布式锁）
- **消息队列**：RabbitMQ（异步任务与运行数据持久化）
- **弹性**：Sentinel（限流熔断）、Resilience4j（熔断器）
- **HTTP 客户端**：WebClient（热点链路 / 目标应用 RPC，Mono 响应式）、RestOperations / RestTemplate（SDK 外部集成）
- **认证**：JWT（nimbus-jose-jwt 9.39.3）
- **对象映射**：MapStruct 1.6.3
- **监控**：Micrometer + Prometheus

## 模块结构

```text
data-gateway/
├── code-generator/          # MyBatis Plus 代码生成器
├── data-gateway-common/     # 共享实体、常量、异常
├── data-gateway-sdk/        # 双 Java 版本外部客户端 SDK
└── data-gateway-server/     # 主 Spring Boot 应用
```

> 管理前端 `data-gateway-web/` 与本目录在仓库根下**平级**，不属于本 Maven 聚合工程。

## DDD 分层架构（data-gateway-server）

```text
org.apollo.data.gateway/
├── interfaces/            # REST 控制器（API 入口）
│   └── controller/        # api / application / mapping / openapi / oauth / system / task
├── application/           # 应用服务（用例编排）
│   └── service/
├── domain/                # 核心业务逻辑
│   ├── convert/           # MapStruct 转换器（Entity ↔ DTO/VO）
│   ├── model/             # DTO / VO / 领域模型 / 枚举
│   ├── repository/        # 仓储接口
│   └── service/           # 领域服务
└── infrastructure/        # 基础设施层
    ├── entity/            # MyBatis 实体
    ├── mapper/            # MyBatis Mapper
    ├── repository/        # 仓储实现
    └── framework/         # 自定义基础设施组件
```

### Web Runtime 策略

- **后台管理面**（CRUD、Excel 导入导出、管理页面）继续使用 Spring MVC / Servlet / Undertow，**不**全量 WebFlux 化。
- **数据面**（`/openapi/**` 热点链路）以 Mono 响应式实现，链路构成、阻塞隔离与异步持久化设计见上文「ApiFilter」章节。
- 注解区分：MVC 入口用 `@HttpRequestLog`；WebFlux / Mono 入口用 `@ServerRequestLog`，不要批量替换后台 controller 的注解。

## 运行环境与前置依赖

| 依赖     | 说明                            |
| -------- | ------------------------------- |
| JDK 21   | 编译与运行必须（不可用 8 / 17） |
| MySQL    | 主业务数据存储                  |
| MongoDB  | 动态数据 / 文档存储             |
| Redis    | 缓存与分布式锁                  |
| RabbitMQ | 异步任务与运行数据投递          |
| Nacos    | 服务发现 + 配置中心             |

## 构建与运行

```bash
# 构建整个项目
mvn clean install

# 构建并打包 server 模块
mvn clean package -pl data-gateway-server

# 运行应用（默认端口: 8090）
cd data-gateway-server && mvn spring-boot:run

# 使用指定 profile 运行
mvn spring-boot:run -Dspring-boot.run.profiles=dev

# 运行测试
mvn test

# 构建 / 测试双版本 SDK
cd data-gateway-sdk && mvn test
```

> 本目录提供 `Dockerfile` 与 `settings.xml`（Maven 私有仓库配置），支持容器化构建与私有依赖拉取。

## 配置说明

- **激活 profile**：通过 `bootstrap.yaml` 中的 `spring.profiles.active` 设置（默认 `dev`）
- **环境配置**：`bootstrap-{profile}.yaml`
- **Nacos**：共享配置 `redis.yaml`，按环境区分 namespace
- **MongoDB**：动态数据源，主数据源为 `master`
- **Maven 资源分隔符**：使用 `@`（非 `${}`）；证书文件（`.pem` / `.pfx` / `.p12` / `.jks` / `.key`）不被过滤
- ⚠️ 全量测试若未设置 `nacos.url`，可能因 `http://${nacos.url}/redis-3.x.yaml...` 非法 URI 在 Spring 上下文启动阶段失败——属环境配置问题，不代表单测或 Mono 链路失败

## 代码生成

`code-generator` 模块基于 MyBatis Plus 自动生成 Entity / Mapper / Repository / DTO / VO / Convert / Service / Controller 全套代码：

```bash
cd code-generator && mvn exec:java -Dexec.mainClass="org.apollo.data.gateway.generator.MybatisPlusGenerator"
```

**模块代码**：`0` = 应用、`1` = 接口、`2` = 映射、`3` = 任务、`4` = 系统

## 多租户与命名约定

- 所有表包含 `tenant_id` 用于租户隔离；用 `@InterceptorIgnore(tenantLine = "true")` 跳过租户过滤
- 自动填充字段：`tenantId`、`createdAt`、`createdBy`、`updateTime`、`updateUser`
- **表名**：`sys_` 前缀（如 `sys_application`）
- **Mapper**：`{Name}Mapper extends BaseMapper<Entity>`
- **Repository**：`{Name}Repository`（接口）/ `{Name}RepositoryImpl`（实现）
- **Controller**：`{Name}Controller`，使用 `@RestController` + `@RequestMapping`

## 测试

测试位于 `src/test/java/`，命名遵循 `{ClassName}Test.java`，使用 `@SpringBootTest` 做集成测试。针对 ApiFilter Mono 链路优先运行：

```bash
mvn test -pl data-gateway-server -am \
  -Dtest=DefaultApiFilterChainTest,ApiFilterImplementationArchitectureTest,ReactiveResponseResultInterceptorTest,ServerRequestLogInterceptorTest,TaskRuntimeDataProducerConsumerTest \
  -Dsurefire.failIfNoSpecifiedTests=false
```

- `ApiFilterImplementationArchitectureTest`：防止 filter 实现直接调用旧的 Reactor context blocking helper
- `DefaultApiFilterChainTest`：验证 Mono 管道组合、属性跨 filter 可见性与 filter 顺序

## 通过 SDK 进行外部集成

`data-gateway-sdk` 提供协议无关的 `DataGatewayOperations` 和 `DataSmsOperations`，分别承载数据推送与短信调用：

- **数据推送**：`/openapi/pushData`、`/openapi/V2/pushData`、`/openapi/V3/pushData`
- **短信发送**：`/sms/sendVerificationCode`、`/sms/sendMessage`、`/sms/sendBatchMessage`

**发布矩阵**

| 消费方                  | artifact                                                   | bytecode |
| ----------------------- | ---------------------------------------------------------- | -------- |
| Spring Boot 2 / Java 8  | `org.apollo.gateway:data-gateway-sdk-spring-boot-starter`  | Java 8   |
| Spring Boot 3 / Java 21 | `org.apollo.gateway:data-gateway-sdk-spring-boot3-starter` | Java 21  |
| 非 Boot 应用            | `org.apollo.gateway:data-gateway-sdk-core`                 | Java 8   |

SDK 共享的 `data-gateway-sdk-api` 与 `data-gateway-sdk-core` 均为 Java 8 字节码，Java 21 应用可直接消费。core 通过 `RestOperations` 发起 HTTP 调用，并默认创建 UTF-8 String 与 byte array converter 的 `RestTemplate`；直用 core 时需自行提供 `org.springframework:spring-web`。

**依赖引入**

```xml
<!-- Spring Boot 2 / Java 8 -->
<dependency>
    <groupId>org.apollo.gateway</groupId>
    <artifactId>data-gateway-sdk-spring-boot-starter</artifactId>
    <version>1.0-SNAPSHOT</version>
</dependency>
```

```xml
<!-- Spring Boot 3 / Java 21 -->
<dependency>
    <groupId>org.apollo.gateway</groupId>
    <artifactId>data-gateway-sdk-spring-boot3-starter</artifactId>
    <version>1.0-SNAPSHOT</version>
</dependency>
```

**配置选择**

`registered-clients` 服务于 Spark Signature v1：V3 数据推送和短信发送都可按 `app-id` 复用同一份签名配置；`apis` 仍只用于 V3 请求参数加密，短信不读取它。`appId` 通过 HTTP Header 传给服务端，SDK 也会用它从 `registered-clients` 中查找签名和加密配置。

| 调用场景 | 必填地址 | `registered-clients` | `apis` |
| ------------------- | ------------------------------- | -------------------- | ---------------------------- |
| V1/V2 数据推送       | `apollo.data-gateway.url`       | 不需要               | 不需要                       |
| 短信发送（无签名）   | `apollo.data-sms.url`           | 不需要               | 不需要                       |
| 短信发送（签名）     | `apollo.data-sms.url`           | 需要，目标 `app-id` 必须有 `signature` | 不需要     |
| V3 仅请求签名        | `apollo.data-gateway.url`       | 需要，至少配置签名   | 不需要                       |
| V3 签名 + 参数加密   | `apollo.data-gateway.url`       | 需要                 | 只配置需要加密的 API `code` |

短信地址和 `registered-clients` 相互独立。`apollo.data-sms.url` 未配置时，Starter 不会创建 `DataSmsOperations`；仅为短信签名时也不需要 `apollo.data-gateway.url`，Starter 会单独装载签名客户端上下文。
V3 的 SDK 查找键是 `app-id`，并且会把它写入 `appId` Header；`tenant-id` 不是 V3 签名或参数加密的查找键，仅当消费方仍需要“租户 -> appId”映射时保留。

**最小配置：V1/V2 数据推送**

```yaml
apollo:
  data-gateway:
    url: https://data-gateway.example.com
    connect-timeout: 15000
    read-timeout: 15000
```

对应调用 `pushData(appId, OpenApiBasicRequest)` 或 `pushDataV2(appId, OpenApiBasicRequest)`。

**最小配置：短信发送**

```yaml
apollo:
  data-sms:
    url: https://data-gateway.example.com
    connect-timeout: 15000
    read-timeout: 15000
```

短信服务独立部署时，把 URL 改成短信服务地址。此时不需要 `registered-clients`。

**短信发送 + Spark Signature v1**

```yaml
apollo:
  data-sms:
    url: https://data-gateway.example.com
    connect-timeout: 15000
    read-timeout: 15000

  data-gateway:
    # 短信签名不需要 data-gateway.url；这里的 registered-clients 只提供签名凭据。
    registered-clients:
      - app-id: external-app
        signature:
          algorithm: SPARK1-HMAC-SHA256
          app-key: external-app
          secret: ${EXTERNAL_APP_SECRET}
```

SDK 按 `app-id` 查找目标应用的 `signature` 配置：找到后对三个短信接口的最终 URI 和实际请求字节签名，并附加 `X-Spark-*` Header；`appId` 仍作为已签名业务 Header 发送。目标应用未登记、或登记项没有 `signature` 时，SDK 回退为原来的无签名请求。不要为短信配置 `apis`；该配置只匹配 V3 数据推送的 API `code`。

**最小配置：V3 请求签名**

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

V3 签名密钥来自 `signature.secret`，SDK 按 `app-id` 查找该配置并添加 `appId` Header。未配置 `apis` 时，V3 只加签，不加密请求参数。

**完整配置：V3 签名 + SM4 参数加密**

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

**使用示例**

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

        dataGatewayOperations.pushDataV3("external-app", request);
    }

    public void sendRegisterCode(String mobile) {
        dataSmsOperations.sendVerificationCode("external-app", mobile, "REGISTER");
    }
}
```

按需注入 `DataGatewayOperations` 和 `DataSmsOperations`。V3 调用 `pushDataV3(appId, OpenApiV3DataRequest)` 时，SDK 按 `appId + code` 匹配 API 加密策略；如命中加密策略，先加密 `param`，再把同一份最终 body bytes 交给 Spark Signature v1 签名并生成 `X-Spark-*` Header。V1/V2 不使用签名；V2 请使用 `pushDataV2(appId, OpenApiBasicRequest)`。`OpenApiSignRequest` 与 `verifySign/addSign` 仅为兼容保留。V3 只对请求加签，响应不加签且 SDK 不校验响应签名，响应传输完整性由 HTTPS 保障。

Starter 优先复用容器中的 `RestOperations` bean，否则按超时配置创建默认 `RestTemplate`。`registered-clients` 只在启动时写入 `PlatformSecurityContextHolder`。非 Boot 应用可构造 `HttpDataGatewayOperations(baseUrl, objectMapper, restOperations)` 与 `HttpDataSmsOperations(baseUrl, objectMapper, restOperations)`；使用 V3 或签名短信时还须自行装载 `PlatformSecurityContextHolder`，签名短信可改用包含 `RequestSigner` 的 `HttpDataSmsOperations` 构造器。
服务端 V3 使用 Spark core 验签和 Redis 原子 nonce store，当前密钥来自 `sys_application_signature`；已认证 `appId`、签名业务头 `appId` 和应用登记必须一致。不提供密钥轮换与撤销接口。
短信调用应注入 `DataSmsOperations` 并使用同名方法；`DataGatewayOperations` 上的短信方法已标记 `@Deprecated`，保留原签名并继续通过旧网关地址委托，供存量消费方平滑迁移。短信应用配置可按应用灰度启用 Spark Signature v1：服务端发现应用登记了签名配置就强制验签，完全未配置签名的旧应用继续接受无签名请求。业务短信配置仍不绑定应用，`appId` 继续用于解析租户。运行时按 `sys_tenant_sms_config` 解析租户默认启用的挂载，从 `sys_sms_config` 读取签名、AK/SK和云厂商配置，并从 `sys_sms_template` 按 `SmsTemplateEnum.name()` 查找厂商模板；模板缺失或禁用会快速失败。短信客户端按租户、配置ID和 `config_version` 缓存，管理端更新配置会自动提升版本。表结构见 `sql/sms-config-mysql-ddl.sql` 中的短信配置、模板和租户挂载三张表。

发布产物验证：

```bash
cd data-gateway-sdk
mvn package -P release
```

## 路线图（演进方向）

当前已落地**模式一（数据交换调用 / RPC）**：数据面以 HTTP RPC（WebClient）为转发通道，由 `TransformTaskInstanceRpcApiFilter` 统一执行，共享前置链路与规则映射引擎均已就绪。架构的核心——「共享映射引擎 + 可插拔执行器」——正是为下列模式预留的天然扩展点（落地即扩展执行器实现，无需改动链路骨架与既有 filter 顺序）：

- **模式二 · 数据清洗异构入库**：执行器把映射结果写入数据库落点（本质即 ETL / 数据清洗入库），由扩展 `DataTransformExecutor` 策略与目标通道实现。
- **模式三 · 流量镜像**：在 ApiFilter 链路中旁路复制入站流量到影子通道，便于灰度、比对与回归验证，不影响主链路响应。
- **模式四 · Mock 测试数据**：基于真实字段映射规则反向生成 mock 业务数据，模拟生产数据用于联调、压测与回归验证。
- **更多协议**：扩展目标调用机制（如 gRPC、消息队列投递），使 `TransformTaskInstanceRpcApiFilter` 支持多协议统一分发。

> 整体产品路线图见根 [`../README.md`](../README.md)。四种运行模式的分叉结构见上文[架构全景](#架构全景)。

## 深入文档

- 完整架构设计与开发约定：[`CLAUDE.md`](./CLAUDE.md)
- 设计 / 分析文档索引：[`docs/README.md`](./docs/README.md)
- 管理前端：[`../data-gateway-web/`](../data-gateway-web/README.md)
- 仓库总览：[`../README.md`](../README.md)

## 短信管理

管理端入口为系统管理中的「短信管理」，包含短信配置、短信模板、租户挂载和只读发送记录。

- `/admin/sms-config` 管理全局厂商、签名和密钥；响应仅包含 `accessKeySecretMasked` 和 `accessKeyConfigured`，不会返回 Secret。更新 Secret 留空保留原值。新增和更新均拒绝把展示掩码（包括带前后空白的掩码）作为 Secret 保存。阿里云要求 Endpoint；腾讯云要求地域和 `sdkAppId`（腾讯云 SmsSdkAppId）。
- `/admin/sms-template` 按 `smsConfigId` 管理模板。业务编码来自 `/admin/sms-template/business-codes`；同一配置下编码唯一。厂商模板 ID 和内容只从表中读取。
- `/admin/tenant-sms-config` 管理显式租户挂载。保存和修改必须传入 `tenantId`；管理查询不使用当前租户的隐式过滤。挂载所属租户不可修改。默认切换在事务中锁定租户行，避免并发产生多个默认挂载。
- `/admin/sms-record` 仅提供 `page`、`list`、`getById`、`export`。导出为 UTF-8 CSV，沿 ID 倒序游标每批读取 500 条且不执行总数查询，避免并发新增记录导致偏移分页重复导出。导出不是数据库快照，不保证导出期间更新或删除的数据保持初始状态；文件包含敏感业务记录，需妥善保管。配置、模板、挂载暂不提供批量导入导出。

配置不绑定业务应用。业务 `appId` 只在发送入口解析租户，再通过启用挂载解析短信配置与模板。配置被模板或挂载引用时禁止删除。配置更新递增版本，使客户端缓存按版本失效。

后端和 SDK 的 `SmsTemplateEnum` 仅保留业务枚举名与说明，已删除厂商 ID、内容默认值及 `getById`；调用方应使用枚举名。使用旧 `getId()`、`getTemplate()` 或 `getById()` 的外部 SDK 消费方需要同步调整后重新编译。

本次实现复用已执行的三张短信配置表结构，无需新增 SQL。

本地定向回归：

```bash
mvn test -o -pl data-gateway-server -am \
  -Dtest='SmsManagementPersistenceIntegrationTest,Sms*Test,TenantSms*Test' \
  -Dsurefire.failIfNoSpecifiedTests=false
```

短信业务定向回归共 32 项通过，其中 `SmsManagementPersistenceIntegrationTest` 的 7 项测试使用隔离的 H2 MySQL 模式、生产 Mapper/Repository/Service 与真实事务代理，覆盖显式租户筛选、事务回滚、并发默认切换、Secret 留空保留、引用删除保护及 MockMvc 校验与序列化。另有 `ManagementAuthenticationIntegrationTest` 的 37 项测试，加载生产短信管理 MVC 配置、控制器、框架默认请求头拦截器及真实响应包装与异常处理，使用登录和业务服务替身，覆盖匿名访问、无效或重复认证头、过期或无效登录用户、缓存故障、审计身份覆盖、异常清理与 CSV 响应。测试不连接业务数据库、Redis、Nacos 或云厂商，不代表完整应用或真实登录缓存验收。

当前系统的授权规则为所有已登录用户均为管理用户，不另设管理员角色判定。`ManagementWebConfiguration` 为全部 `/admin/**` 及两个租户上下文接口固定注册登录与租户校验，不依赖可选的 SPI `preAuth` 配置；复用现有 token 缓存解析用户，要求用户存在、有 ID、启用且服务端租户非空，旧版缺少租户字段的登录缓存需重新登录。兼容 Bearer 和既有原始 token，拒绝重复 Authorization 请求头；缓存故障不回退放行。审计用户 ID、账号和名称来自可信登录记录，而不是调用方请求头。专用过滤器在请求开始和同步结束（含异常）时清理线程上下文。登录失效沿用现有 HTTP 200、响应体 `code=401` 契约，前端菜单不能代替服务端校验。

上线前仍需验证管理面访问控制、登录后的浏览器操作、真实 MySQL 事务并发和云厂商发送；隔离集成测试与前端构建不替代这些验收。

## 管理面服务端租户上下文

- 登录成功将当前 token 的 `LoginUserInfo.tenantId` 初始化为 `master`；缺失上下文不自动回退到 `master`，旧登录需重新登录。
- `GET /oauth/context-tenant` 返回当前会话的 `tenantId`、`tenantName`，忽略调用方租户 Header 和查询参数。
- `POST /oauth/change-tenant` 接收 `{"tenantId":"目标租户"}`，校验存在、启用、未过期后更新当前 token 的登录缓存，并返回新上下文。两个接口均验证登录且成功响应禁止缓存。
- `PreAuthInterceptor` 从服务端登录记录恢复用户与租户，覆盖框架请求头上下文；每次管理请求检查租户可用性。当前租户已失效时仍可调用切换接口迁出，但目标租户必须可用。
- 更新使用原始缓存字节 CAS 和 Lua，保持执行时剩余 TTL，不创建不存在的会话，不续期；并发竞争有限重试，退出、过期及缓存错误均不能通过写回复活会话。
- 所有有效登录用户均为管理用户。租户 ID 不是秘密；浏览器可以选择和展示它，但不能通过全局 Header 决定上下文。显式跨租户资源参数（如短信挂载的 `tenantId`）保持原有含义。
- 不增加管理面请求签名，不删除现有 JWT 认证或数据面签名。`/openapi/**` 与短信发送继续依据应用身份解析租户，不使用管理会话的当前租户。
- 前端初始化向服务端获取上下文，两个切换入口统一先调用服务端；成功后整页重载并通知同源标签页重新加载，不持久化当前租户。共享客户端自动添加的租户 Header 通过最终请求钩子移除。
- 同一 token 的标签页共享当前租户，不同 token 的会话相互独立。切换不追溯改变已经开始处理的服务端请求。浏览器禁用 localStorage 时当前页仍重载，但其他标签页的即时通知无法保证。

本地管理面专项回归：

```bash
mvn -o test -pl data-gateway-server -am \
  -Dtest='ManagementAuthenticationIntegrationTest,RedisLoginTenantStoreTest,TenantLoginInitializationTest' \
  -Dsurefire.failIfNoSpecifiedTests=false
```

MVC 测试使用真实管理面配置、控制器及异常/响应处理，登录缓存与租户目录使用替身；Redis 更新测试使用生产序列化器和命令替身，验证 CAS 参数及竞争、过期、故障处理，不等同于真实 Redis Lua 并发验收。真实 Redis TTL/退出竞争、MySQL 租户目录和多标签页浏览器闭环仍需隔离环境验证。

认证与租户恢复逻辑统一归 `PreAuthInterceptor`，不额外新增管理面认证拦截器类。`ManagementWebConfiguration` 仅负责管理路径的固定 MVC 适配注册和外层上下文清理；固定注册直接调用 `PreAuthInterceptor.doPreHandle`，不受远程 SPI include/exclude 配置影响。既有 SPI `preAuth` 描述符继续保留。
