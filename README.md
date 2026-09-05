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

| 问题 | 链路如何解决 |
|------|--------------|
| **异构系统对接** | 源 / 目标的字段名、结构、类型、加密方式各不相同 → Schema 校验 + 字段映射 + 加解密屏蔽差异 |
| **一对多分发** | 一次推送需落到多个下游系统 → 单请求并行 RPC fan-out（30s 超时） |
| **可观测与审计** | 每次转换 / 调用都要留痕 → 运行数据、任务实例、任务日志经 RabbitMQ 异步落库，**不阻塞**主链路 |
| **安全与租户隔离** | 多租户共线 → IP 白名单 + appId 鉴权 + `tenant_id` 全表隔离 |
| **解耦与可扩展** | 处理阶段需灵活增减 → 责任链 + 策略执行器，新增阶段或转换类型互不影响 |

### 当前过滤器链（按执行顺序）

| # | ApiFilter | 职责（交换机类比） |
|---|-----------|--------------------|
| 1 | `IpAccessValidationApiFilter` | IP 访问校验 — 入口 ACL / 端口安全 |
| 2 | `RequestApplicationApiFilter` | 校验 appId、查询应用与 API 配置、识别租户 — 接入鉴权 |
| 3 | `RequestDataDecryptApiFilter` | 按 API 配置解密请求 — 剥离外层封装 |
| 4 | `RequestDataSchemaMappingApiFilter` | Schema 校验，转成内部标准格式 — 帧格式归一化 |
| 5 | `TransformTaskInstanceCreateApiFilter` | 查转换任务配置，按字段映射重组为目标格式，生成任务实例 — 查转发表 + 协议转换 |
| 6 | `TransformTaskInstanceRpcApiFilter` | 并行调用目标应用 RPC — 多端口 fan-out |
| 7 | `TransformTaskInstancePersistFilter` | 运行数据异步持久化到 MongoDB — sFlow / NetFlow 采样（失败不影响响应） |
| 8 | `TransformTaskInstanceRpcResponseDataFilter` | 提取批量响应，失败即抛错 — 回程准入 |
| 9 | `TransformTaskInstanceRpcResponseHandleApiFilter` | 响应解密 → 映射 → 重加密，返回调用方 — 回程封装（**链终端**） |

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

请求体在链路中以 4 种角色流转（详见 [`CLAUDE.md`](./CLAUDE.md) 的 *TaskRequest Body Role*）：

| 角色 | 含义 |
|------|------|
| `ORIGINAL` | 原始加密的请求参数串 |
| `ORIGINAL_DECRYPT` | 解密后、目标映射前的完整请求体 |
| `BODY` | 经 Schema 与字段映射后的目标请求体 |
| `RE_ENCRYPT` | 映射后重新加密的目标请求体（存在时作为生效体） |

构造最终目标请求时统一用 `TaskRequest.getEffectiveBody()` 取生效体。映射是**双向**的：请求方向（源 → 目标）与响应方向（目标 → 源）各自配置，并各自伴随加解密。

### 关键设计

- **责任链 + 响应式**：`ApiFilter#filter` 返回 `Mono<Object>`，`DefaultApiFilterChain` 递归推进；任何 filter 不调用 `chain.filter()` 即**短路**终止并返回。
- **阻塞隔离**：热点链路**禁止** `.block()`；同步的 MyBatis / Mongo / CPU 密集转换经 `ApiFilterExecutionSupport.callBlocking(...)` / `runBlocking(...)` 切到 `boundedElastic`。
- **异步持久化**：运行数据、任务实例、任务日志优先经 RabbitMQ 投递，避免主请求链路同步等待写库。
- **资源兜底**：`FilteringApiDataHandler.handle()` 的 `finally` 清理上下文与 ThreadLocal，即使链路抛错也不泄漏。

> 更深的链路剖析见 [`docs/archive/analysis/apifilter-analysis.md`](./docs/archive/analysis/apifilter-analysis.md)（注：为订单功能下线前的历史快照，**已归档至** `docs/archive/analysis/`，订单相关部分已废弃，以本节与 [`CLAUDE.md`](./CLAUDE.md) 为准）。

## 领域概念

| 概念 | 说明 |
|------|------|
| Application（应用） | 租户应用，使用 appId / appSecret 认证 |
| API（接口） | RESTful API 定义，包含请求 / 响应字段映射 |
| Transform Task（转换任务） | 定时或触发的数据转换作业 |
| Data Mapping（数据映射） | 不同数据格式间的字段级映射 |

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

| 依赖 | 说明 |
|------|------|
| JDK 21 | 编译与运行必须（不可用 8 / 17） |
| MySQL | 主业务数据存储 |
| MongoDB | 动态数据 / 文档存储 |
| Redis | 缓存与分布式锁 |
| RabbitMQ | 异步任务与运行数据投递 |
| Nacos | 服务发现 + 配置中心 |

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

`data-gateway-sdk` 提供协议无关的 `DataGatewayOperations`，供外部系统调用：

- **数据推送**：`/openapi/pushData`、`/openapi/V2/pushData`、`/openapi/V3/pushData`
- **短信发送**：`/sms/sendVerificationCode`、`/sms/sendMessage`、`/sms/sendBatchMessage`

**发布矩阵**

| 消费方 | artifact | bytecode |
| --- | --- | --- |
| Spring Boot 2 / Java 8 | `org.apollo.gateway:data-gateway-sdk-spring-boot-starter` | Java 8 |
| Spring Boot 3 / Java 21 | `org.apollo.gateway:data-gateway-sdk-spring-boot3-starter` | Java 21 |
| 非 Boot 应用 | `org.apollo.gateway:data-gateway-sdk-core` | Java 8 |

SDK 共享的 `data-gateway-sdk-api` 与 `data-gateway-sdk-core` 均为 Java 8 字节码，Java 21 应用可直接消费。core 通过 `RestOperations` 发起 HTTP 调用，并默认创建 UTF-8 String 与 byte array converter 的 `RestTemplate`；直用 core 时需自行提供 `org.springframework:spring-web`。Spring 应用配置：

```yaml
apollo:
  data-gateway:
    url: https://data-gateway.example.com
    connect-timeout: 15000
    read-timeout: 15000
    registered-clients:
      - app-id: external-app
        tenant-id: tenant-id
        sm4-key: sm4-key
        sm4-iv: sm4-iv
        algorithm: SM4
        apis:
          - code: xe_push_enterprise
            encryption:
              enabled: true
              type: SM4
              algorithm-name: SM4/CBC/PKCS5PADDING
        signature:
          algorithm: HMAC-SHA256
          app-key: external-app
          active-key-version: 2
          keys:
            - key-version: 1
              secret: ${EXTERNAL_APP_V1_SECRET}
            - key-version: 2
              secret: ${EXTERNAL_APP_V2_SECRET}
```

随后直接注入 `DataGatewayOperations`。V3 调用 `pushDataV3(appId, OpenApiV3DataRequest)`，SDK 会按 `appId + code` 匹配 API 加密策略，先加密 `param`，再生成 Header 签名材料，并把同一份序列化 bytes 用于摘要、签名和 HTTP 发送；core 会传递 Bouncy Castle SM4 依赖。多版本密钥通过 `signature.active-key-version` 指定发送版本，未指定时选择最大版本；仅配置 `key-version + secret` 的旧单密钥格式继续兼容。V2 新调用使用 `pushDataV2(appId, OpenApiBasicRequest)`；`OpenApiSignRequest` 与 `verifySign/addSign` 已废弃。starter 优先复用容器中的 `RestOperations` bean，否则按超时配置创建默认 `RestTemplate`；`registered-clients` 会在启动时写入 `PlatformSecurityContextHolder`。V3 只对请求加签，响应不加签且 SDK 不校验响应签名，响应传输完整性由 HTTPS 保障；非 Boot 应用可构造 `HttpDataGatewayOperations(baseUrl, objectMapper, restOperations)` 并自行调用 `PlatformSecurityContextHolder.addAll(...)`。
服务端密钥轮换通过 `/application-signature-key/rotate` 新增版本并把旧版本置为 `ROTATING`；`/application-signature-key/revoke` 立即撤销指定版本。V3 验签接受当前 `ACTIVE` 密钥和未过期 `ROTATING` 密钥，管理端查询不会返回真实 `secretKey`。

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
