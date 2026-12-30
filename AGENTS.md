# AGENTS.md

> **📌 文档定位**　类型：AI 协作指南（本仓库权威开发约定）· 受众：AI 编码助手与维护者 · 状态：活文档 · 真相源：代码（冲突时以代码为准）
>
> 后端总览见 [`README.md`](./README.md)；文档索引见 [`docs/README.md`](./docs/README.md)；技能用法约定见根目录 [`../AGENTS.md`](../AGENTS.md)。

## 一句话定位

**Data Gateway（数据网关）** —— 基于 Spring Boot 3.5.13 + Java 21 的多租户 API 网关与数据集成平台。`/openapi/**` 数据面采用 **Mono 响应式 + 自定义 ApiFilter 责任链**；后台管理面保持 Spring MVC。

## 项目概述

这是 **Data Gateway（数据网关）** —— 基于 Spring Boot 3.5.13 构建的多租户 API 网关和数据集成平台。提供 API 管理、数据转换、工作流执行和外部系统集成能力。

**核心领域概念：**

- **Application（应用）**: 表示租户应用，使用 appId/appSecret 认证
- **API（接口）**: RESTful API 定义，包含请求/响应字段映射
- **Transform Task（转换任务）**: 定时或触发的数据转换作业
- **Data Mapping（数据映射）**: 不同数据格式间的字段级映射

## 不可违背的硬约定

- **JDK 21**：编译与运行均不可降级到 8/17；Spring Boot 3.x 使用 `jakarta.*`，禁止回退 `javax.*`。
- **SDK 发布矩阵例外**：`data-gateway-sdk-api`、`data-gateway-sdk-core`、`data-gateway-sdk-spring-boot-starter` 保持 Java 8 字节码；`data-gateway-sdk-spring-boot3-starter` 保持 Java 21 字节码。
- **热点链路（`/openapi/**`）禁止 `.block()`**：`ApiFilter` / `ApiFilterChain` / `ApiDataHandler` 必须返回 `Mono<Object>`；同步的 MyBatis / Mongo / CPU 密集转换经 `ApiFilterExecutionSupport.callBlocking(...)` / `runBlocking(...)` 切到 `boundedElastic`。
- **不要全量 WebFlux 化 `data-gateway-server`**：后台 CRUD、Excel 导入导出、管理页面继续用 MVC / Servlet / Undertow。
- **注解区分**：MVC 入口用 `@HttpRequestLog`；WebFlux / Mono 入口用 `@ServerRequestLog`；不要批量替换后台 controller 的 `@HttpRequestLog`。
- **订单（order）功能已下线**：不要恢复 order 分层包、订单 Mapper/XML、订单 Mongo Document/Repository，链路也不再写入 `OrderData`。订单代码已完全移除，由架构测试 `orderFeatureCodeHasBeenRemoved()` 守卫。
- **多租户**：所有表含 `tenant_id`；`@InterceptorIgnore(tenantLine = "true")` 跳过过滤；已在 `application-mybatis.yaml` 的 `mybatis-plus.data.ignore-table` 中全局忽略的表不要重复标注；自动填充 `tenantId`、`createdAt`、`createdBy`，更新字段按表结构匹配 `updatedAt/updatedBy` 或历史 `updateTime/updateUser`。
- **命名约定**：表名 `sys_` 前缀；`{Name}Mapper extends BaseMapper<Entity>`；Repository 接口/实现成对；Controller 用 `@RestController` + `@RequestMapping`。
- **SQL 脚本**：独立存放于 `data-gateway/sql/`（不放 docs）；命名 `{分支名}-{mysql}-{ddl|dml}.sql`，按 ddl/dml 拆分；详见下文 [SQL 脚本约定](#sql-脚本约定)。
- **代码生成**：新增或变更数据库表后，必须先让用户执行对应 SQL；确认表结构已落库后，再使用 `code-generator` 模块的 `MybatisPlusGenerator` 从数据库生成代码，不要手写替代生成产物。
- **资源过滤**：Maven 分隔符用 `@`（非 `${}`）；证书文件（`.pem` / `.pfx` / `.p12` / `.jks` / `.key`）不被过滤。

## 运行环境

- **JDK**: Java 21
- 编译和运行均基于 Java 21，不要使用 Java 8/17 编译
- SDK 例外：`data-gateway-sdk-api`、`data-gateway-sdk-core`、`data-gateway-sdk-spring-boot-starter` 显式以 Java 8 为 bytecode 目标，供 Java 8 消费方使用
- Spring Boot 3.x 代码使用 `jakarta.*` 包，不要回退到 `javax.*`

## 构建与开发命令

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
cd data-gateway-sdk-parent && mvn test
cd data-gateway-sdk-parent && mvn package -P release

# 从数据库生成代码（使用 MyBatis Plus 生成器）
cd code-generator && mvn exec:java -Dexec.mainClass="org.apollo.data.gateway.generator.MybatisPlusGenerator"
```

## 本地联调环境

- 功能开发与联调一律以本地环境契约启动：data-gateway-server `8090`（dev profile，`NACOS_URL=127.0.0.1:8848` + 本地环境 namespace）↔ 配套前端 `data-gateway-web`（`5174`，link 模式，`pnpm dev`）。
- 启动环境变量、本地 namespace 必需的 4 个 Nacos 配置、离线 `mvn -o` 启动、沙箱 `user.home` 重定向约定与健康检查见 [LOCAL_DEV_ENVIRONMENT.md](LOCAL_DEV_ENVIRONMENT.md)（随仓库演进，命令以该文件为准）。

## 架构设计

### 模块结构

```
data-gateway/
├── code-generator/           # MyBatis Plus 代码生成器
├── data-gateway-common/      # 共享实体、常量、异常
├── data-gateway-sdk-parent/  # SDK 聚合模块
│   ├── data-gateway-sdk-api/                    # 协议无关契约与模型（Java 8）
│   ├── data-gateway-sdk-core/                   # RestOperations + Jackson 实现（Java 8）
│   ├── data-gateway-sdk-spring-boot-starter/    # Spring Boot 2 / Java 8 starter
│   └── data-gateway-sdk-spring-boot3-starter/   # Spring Boot 3 / Java 21 starter
└── data-gateway-server/      # 主 Spring Boot 应用
```

当前第一阶段仍是单体 server 模块。若后续拆分开放接口高并发数据面，推荐新增：

```
data-gateway-openapi-core/       # ApiFilter 调用链、RPC、映射、运行数据持久化等核心能力
data-gateway-openapi-reactive/   # 仅承载 /openapi/**，WebFlux + Netty 独立运行
```

### DDD 分层架构（data-gateway-server 模块）

```
org.apollo.data.gateway/
├── interfaces/            # REST 控制器（API 入口）
│   └── controller/
├── application/           # 应用服务（用例编排）
│   └── service/          # 编排领域服务
├── domain/                # 核心业务逻辑
│   ├── convert/          # MapStruct 转换器（Entity ↔ DTO/VO）
│   ├── model/            # DTOs、VOs、领域模型
│   ├── repository/       # 仓储接口
│   └── service/          # 领域服务
└── infrastructure/        # 基础设施层
    ├── entity/           # MyBatis 实体（数据库表）
    ├── mapper/           # MyBatis Mapper
    ├── repository/       # 仓储实现
    └── framework/        # 自定义基础设施组件
```

**业务领域模块：**

- `api/`: API 定义与执行
- `application/`: 应用管理
- `mapping/`: 数据/字段映射
- `openapi/`: 外部 API 集成
- `system/`: 系统配置（用户、租户、字典）
- `task/`: 转换任务执行

### 技术栈

- **框架**: Spring Boot 3.5.13, Spring Cloud
- **服务发现**: Nacos（服务发现 + 配置中心）
- **数据库**: MySQL + MyBatis Plus
- **文档存储**: MongoDB（动态数据源）
- **弹性**: Sentinel（限流熔断）, Resilience4j（熔断器）
- **HTTP 客户端**: WebClient（热点链路/目标应用 RPC），RestOperations / RestTemplate（SDK 外部集成）
- **认证**: JWT（nimbus-jose-jwt 9.39.3）
- **监控**: Micrometer + Prometheus
- **对象映射**: MapStruct 1.6.3

### Web Runtime 与 ApiFilter Mono 化

当前架构决策：

- **不要全量 WebFlux 化 `data-gateway-server`**：后台 CRUD、Excel 导入导出、管理页面继续使用 Spring MVC/Servlet/Undertow。
- **热点数据调用链使用 Mono**：`DataController -> RequestAPIService -> ApiDataHandler -> ApiFilterChain -> ApiFilter -> RPC -> Persistence` 这条 `/openapi/**` 链路优先响应式化。
- `ApiFilter` 的业务本质是请求转换、请求目标应用、处理目标响应并返回数据，不是普通 Web 过滤器。
- `ApiFilter`、`ApiFilterChain`、`ApiDataHandler` 必须返回 `Mono<Object>`，禁止在热点链路中使用 `.block()`。
- 外部 HTTP/RPC 调用使用 `WebClient + Mono`；同步 MyBatis/Mongo/CPU 密集转换必须通过 `ApiFilterExecutionSupport.callBlocking(...)` 或 `runBlocking(...)` 切到 `boundedElastic`。
- 运行数据、任务实例、任务日志持久化优先通过 RabbitMQ 异步投递，避免主请求链路同步等待 Mongo 写入。
- `ServerApiDataExchange` 内部以 `ServerHttpRequest` / `ServerHttpResponse` 为核心抽象；当前 MVC 入口通过 Servlet adapter 适配。
- 订单匹配、订单工作流、订单实例功能已下线；不要恢复 `order` 分层包、订单 Mapper/XML、订单 Mongo Document/Repository，ApiFilter 链路也不再写入 `OrderData`。订单代码已完全移除，由 `ApiFilterImplementationArchitectureTest.orderFeatureCodeHasBeenRemoved()` 守卫防止回归。

### TaskRequest Body Role Semantics

- `ORIGINAL`: raw encrypted source rpcRequest param string.
- `ORIGINAL_DECRYPT`: complete decrypted source rpcRequest body before target mapping.
- `BODY`: target rpcRequest body after schema and field mapping.
- `RE_ENCRYPT`: encrypted target rpcRequest body, used as effective body when present.
- Use `TaskRequest.getEffectiveBody()` when building final target rpcRequest structures.

如果未来单独跑 WebFlux/Netty：

- 新建独立 `data-gateway-openapi-reactive` 服务，只承载 `/openapi/**`。
- 该服务只引入 `spring-boot-starter-webflux`，不要引入 `spring-boot-starter-web`、Undertow 或强依赖 MVC 的 starter。
- `DataController` 可直接使用 `ServerWebExchange`、`ServerHttpRequest`、`ServerHttpResponse`，并使用 `@ServerRequestLog`。
- 后台 CRUD 服务继续保持 MVC，流量层将 `/openapi/**` 路由到 reactive 服务。

## 代码生成

项目使用自定义 MyBatis Plus 生成器（`code-generator` 模块），可生成：

涉及新增或变更数据库表时，必须先让用户执行 `data-gateway/sql/` 下对应的 DDL/DML SQL；确认目标数据库表结构已落库后，再运行 `code-generator` 模块的 `MybatisPlusGenerator` 从数据库生成代码，不要手写替代生成产物。

1. **Entity** → `infrastructure/entity/{module}/`
2. **Mapper** → `infrastructure/mapper/`
3. **Repository 接口** → `domain/repository/{module}/`
4. **Repository 实现** → `infrastructure/repository/{module}/`
5. **DTO/SaveDTO/UpdateDTO** → `domain/model/dto/{module}/`
6. **VO** → `domain/model/vo/{module}/`
7. **Convert (MapStruct)** → `domain/convert/`
8. **Application Service** → `application/service/{module}/`
9. **Domain Service** → `domain/service/{module}/`
10. **Controller** → `interfaces/controller/`

**模块代码**: 0=应用, 1=接口, 2=映射, 3=任务, 4=系统

## 重要模式与约定

### 多租户

- 所有表包含 `tenant_id` 用于租户隔离
- 使用 `@InterceptorIgnore(tenantLine = "true")` 跳过租户过滤
- 已在 `data-gateway-server/src/main/resources/config/application-mybatis.yaml` 的 `mybatis-plus.data.ignore-table` 中配置的全局忽略表，不要在 Mapper 或方法上重复添加 `@InterceptorIgnore(tenantLine = "true")`；当前 `sys_model`、`sys_model_data`、`sys_model_scope`、`sys_model_data_scope` 均走该配置。
- 租户字段自动填充：`tenantId`、`createdAt`、`createdBy`；更新字段按表结构匹配 `updatedAt/updatedBy` 或历史 `updateTime/updateUser`

### 命名约定

- **表名**: 使用 `sys_` 前缀（如 `sys_application`）
- **Mapper**: `{Name}Mapper` 继承 `BaseMapper<Entity>`
- **Repository**: `{Name}Repository`（接口）、`{Name}RepositoryImpl`（实现）
- **Controller**: `{Name}Controller` 使用 `@RestController` 和 `@RequestMapping`

### SQL 脚本约定

- **目录**：SQL 脚本独立存放于 `data-gateway/sql/`，**不放在 `docs/` 下**（SQL 是数据库工件，非说明文档；且被测试当契约依赖，如 `FieldMappingPersistenceMetadataTest` 读取校验）。
- **文件命名**：`{分支名}-{数据库类型}-{ddl|dml}.sql`。分支名为脚本所属 git 分支；数据库类型当前仅 `mysql`；`ddl` 为建表/改结构，`dml` 为数据初始化/迁移。示例：`feat-basic-mapping-mysql-ddl.sql`。
- **DDL/DML 拆分**：同一分支的 SQL 按 ddl/dml 拆为两个文件；存在"加列 → 迁数据 → 删列"等跨文件顺序依赖时，DDL 文件分 Part 1（建表/加列）与 Part 2（删列），按 **Part 1 → DML → Part 2** 顺序执行。

### 配置

- **激活 profile**: 通过 `bootstrap.yaml` 中的 `spring.profiles.active` 设置（默认: dev）
- **环境配置**: `bootstrap-{profile}.yaml` 文件
- **Nacos**: 共享配置 `redis.yaml`，按环境区分 namespace
- **MongoDB**: 动态数据源，主数据源为 `master`
- 全量测试若未设置 `nacos.url`，可能因 `http://${nacos.url}/redis-3.x.yaml...` 非法 URI 在 Spring 上下文启动阶段失败；这属于环境配置问题，不代表单元测试或 Mono 链路失败。

### 资源过滤

- Maven 资源分隔符：`@`（非 `${}`）
- 证书文件（`.pem`、`.pfx`、`.p12`、`.jks`、`.key`）不会被过滤

## 结构规则模板约定

- **只选模板，没有手写入口**：资源与任务的结构规则只能引用模板。保存时按模板定义物化到四个规则列，并记录 `*_template_id` 来源列；对外一律用模板编码，库里存 ID。导入文件里的规则必须与某个启用模板的定义等值，否则拒绝。
- **模板表是全局配置**：`sys_schema_rule_template` 不含 `tenant_id`，登记在 `mybatis-plus.data.ignore-table`；模板不物理删除。
- **生命周期**：内置模板不可修改、不可停用；被依赖（引用数大于 0）的自定义模板不可改定义、不可停用，只允许改名称、备注、排序与规约方。变更走「复制为新模板 → 切换引用 → 停用旧模板」。
- **写路径加全局锁**：结构规则模板用 `global:schema-rule-template`，映射规则模板用 `global:mapping-rule-template`（`ManagementLockKeys`）。引用统计、引用清单与切换引用跨租户执行。
- **骨架与校验集中**：骨架声明在 `infrastructure/framework/resolver/skeleton/`，渲染在 `SchemaRuleRenderer`，结构校验在 `SchemaRuleValidator`；骨架角色必须是运行时处理器注册表的子集。
- **数据面零改动**：不改 `DataSchemaDefinitionResolver`、任何 ApiFilter 与四个规则列的 JSON 形态；`ApiData` 不带模板 ID。
- **旧字典已停用**：`requestDataSchema`、`responseResultSchema`、`responseDataSchema`、`targetParamRuleSchema` 四个字典类型只停用不删除，保留一个版本周期供回退。

## 测试

- 测试类命名遵循 `{ClassName}Test.java`
- 位于 `src/test/java/`
- 使用 `@SpringBootTest` 进行集成测试
- 针对 ApiFilter Mono 链路优先运行：

```bash
mvn test -pl data-gateway-server -am -Dtest=DefaultApiFilterChainTest,ApiFilterImplementationArchitectureTest,ReactiveResponseResultInterceptorTest,ServerRequestLogInterceptorTest,TaskRuntimeDataProducerConsumerTest -Dsurefire.failIfNoSpecifiedTests=false
```

- `ApiFilterImplementationArchitectureTest` 用于防止 filter 实现直接调用旧的 Reactor context blocking helper。
- `DefaultApiFilterChainTest` 用于验证 Mono 管道组合、属性跨 filter 可见性和 filter 顺序。

## Reactive 兼容约定

- `@HttpRequestLog` 仍用于 MVC/Servlet controller。
- `@ServerRequestLog` 用于 WebFlux/Mono/Flux 入口，避免依赖 `HttpServletRequest`。
- 保留 sparkzxl 的 `@ResponseResult` 注解；reactive 环境下通过 `ReactiveResponseResultInterceptor` 包装 `Mono`/`Flux` 返回值，MVC 环境仍由原 `ResponseBodyAdvice` 处理。
- 不要批量替换后台 controller 的 `@HttpRequestLog`；只迁移热点开放接口或真正 reactive 的 controller。

## 通过 SDK 进行外部集成

`data-gateway-sdk` 提供协议无关的操作契约：`DataGatewayOperations` 用于数据推送与交换，`DataSmsOperations` 用于短信发送。数据交换覆盖 `/openapi/exchangeData`（V1）、`/openapi/V2/exchangeData`（V2）与 `/openapi/V3/exchangeData`（V3，唯一的签名数据交换入口；V4 已撤销，见仓库外 [`docs/data-gateway/adr/0004-retire-v4-single-signed-entry.md`](../docs/data-gateway/adr/0004-retire-v4-single-signed-entry.md)）；短信覆盖验证码、单条和批量发送接口，短信 SDK 发送 `X-Data-Gateway-Tenant-Id` Header。

Spring Boot 2 / Java 8 消费方引入 `data-gateway-sdk-spring-boot-starter`；Spring Boot 3 / Java 21 消费方引入 `data-gateway-sdk-spring-boot3-starter`。两者通过 `apollo.data-gateway.url` 创建 `DataGatewayOperations`，通过独立的 `apollo.data-sms.url` 创建 `DataSmsOperations`，并复用容器中的 `RestOperations` 和 `ObjectMapper`。网关地址配置支持 `apollo.data-gateway.connect-timeout`、`apollo.data-gateway.read-timeout`、`apollo.data-gateway.registered-clients[*]`（绑定 `appId`、`tenantId`、加密配置和 V3 `signature` 配置）；短信地址配置支持超时和 `registered-tenants[*]`（绑定 `tenantId` 和租户 `signature` 配置），也可用 `apollo.data-sms.enabled=false` 显式关闭。已注册客户端与租户写入共享的 `PlatformSecurityContextHolder`。

V3 使用 `exchangeData(appId, OpenApiV3DataRequest)` 和 Spark Signature v1。SDK 会按 `appId + code` 匹配 API 加密策略，先使用配置的 SM4 算法加密 `param`，再把最终 body 只序列化一次，交给 `spark-signature-core` 对最终 URI、业务 Header 和同一份 bytes 签名，并生成 `X-Spark-*` Header；不会在 body 中生成 `timestamp`、`nonce`、`sign`。部署 profile 固定为 carrier `X-Spark-Authorization`、前缀 `X-Spark-`、region `spark`、service `data-gateway`。SDK 签名配置使用 `app-key + secret`。V1/V2 入口统一更名为 exchangeData，原 pushData 路径已下线且不再兼容；V1 调用 `exchangeDataV1(appId, OpenApiBasicRequest)`，V2 调用 `exchangeDataV2(appId, OpenApiBasicRequest)`，`verifySign/addSign` 与 `OpenApiSignRequest` 保留类型但不再使用。`exchangeData(appId, OpenApiV3DataRequest)` 请求 `/openapi/V3/exchangeData`；原 `pushDataV3` 方法与 `/openapi/V4/exchangeData` 路径已移除（决策见仓库外 [`docs/data-gateway/adr/0004-retire-v4-single-signed-entry.md`](../docs/data-gateway/adr/0004-retire-v4-single-signed-entry.md)）。旧坐标 `data-gateway-sdk` 与 `ApiDockingClient` 已废弃移除。V3 只对请求加签，响应不加签且 SDK 不校验响应签名，响应传输完整性由 HTTPS 保障。数据推送方法在参数中传入 `appId`；非 Boot 应用可依赖 `data-gateway-sdk-core`（自备 `spring-web`，core 传递 Spark core 和 Bouncy Castle SM4 依赖）并构造 `HttpDataGatewayOperations(baseUrl, objectMapper, restOperations)`。
服务端 V3 使用 Spark core 验签和 Redis 原子 nonce store。密钥来自 `sys_application_signature` 当前 `app_key + app_secret + key_version`；Spark identity、已签名业务头 `appId` 和当前应用登记三者必须一致。不做密钥轮换、撤销和多密钥表，管理端查询始终脱敏 `appSecret`。
短信调用应注入 `DataSmsOperations`。`DataGatewayOperations` 上的 `sendVerificationCode`、`sendMessage` 和 `sendBatchMessage` 已废弃，但签名和二进制契约保留；旧实现继续通过原网关地址委托短信路径。短信方法显式传入 `tenantId`，不兼容旧 `appId` 方法；租户签名统一保存在通用 `sys_tenant_signature`，每租户一条有效凭据，与应用和短信业务无关。短信 SDK 按 `registered-tenants[*].tenant-id` 查找 Spark Signature v1 凭据；未登记租户回退无签名迁移请求，登记但禁用或删除时请求被拒绝。服务端 `/sms/**` 按 `X-Data-Gateway-Tenant-Id` 查询 `sys_tenant_signature`：行不存在允许无签名迁移，行禁用或删除拒绝；验签前置缓存原始请求体。服务端按显式租户解析短信客户端，短信配置不绑定应用。表驱动模型由 `sys_tenant_sms_config` 找到租户默认启用的挂载，`sys_sms_config` 承载厂商、签名与密钥，`sys_sms_template` 挂载到短信配置并保存云厂商模板。`SmsTemplateEnum.name()` 是业务模板编码，枚举不再保存厂商模板 ID 或内容默认值；运行时模板缺失或禁用必须快速失败，模板每次发送时读取。短信客户端按租户、配置ID和 `config_version` 缓存，管理端更新短信配置时自动提升版本。

### 短信管理契约

短信业务编码由 `SmsTemplateEnum.name()` 表达；厂商模板 ID、内容归 `sys_sms_template`。全局配置归 `sys_sms_config`，租户关系归 `sys_tenant_sms_config`。不得恢复枚举内的厂商 ID 或内容兜底。管理接口统一位于 `/admin`；发送记录只读。Secret 仅写入，查询和导出均不可包含明文；更新空 Secret 表示不变。跨租户挂载管理必须显式使用目标 `tenantId`，默认切换通过租户行锁和事务完成。

当前所有有效登录用户均可使用短信管理，不另设管理员角色或硬编码账号。`ManagementWebConfiguration` 固定保护全部 `/admin/**` 与 `/oauth/change-tenant`、`/oauth/context-tenant`，不依赖可选的 SPI `preAuth`；从既有 token 缓存校验用户存在、ID 非空且启用，缓存故障不回退放行。审计身份须由可信登录记录覆盖调用方请求头；专用过滤器清理请求前后线程上下文，包含同步异常路径。无效登录沿用现有 HTTP 200、响应体 `code=401` 契约。

### 管理面租户上下文契约

登录初始化服务端 `LoginUserInfo.tenantId=master`，缺失租户字段的旧登录缓存必须重新登录，不得在请求阶段静默回退。管理请求的租户和审计身份只从已认证 token 对应的登录缓存恢复；固定拦截器在框架 Header 上下文之后执行，外层过滤器负责同步正常/异常退出清理。当前租户每次请求需校验存在、启用且未过期；切换入口允许从已失效旧租户迁出，目标仍须校验可用。

`POST /oauth/change-tenant` 更新当前 token 的选中租户；`GET /oauth/context-tenant` 返回租户 ID 和名称。更新必须 CAS、保留剩余 TTL、不续期、不创建会话，不能在并发退出或过期后复活登录。所有有效登录用户均可管理，不增加硬编码管理员或角色规则。前端不再注入租户 Header，显示状态来自服务端；显式跨租户业务参数不受影响。管理面不新增签名，数据面应用身份及既有签名契约保持不变。

认证与租户恢复逻辑统一归 `PreAuthInterceptor`，不额外新增管理面认证拦截器类。`ManagementWebConfiguration` 仅负责管理路径的固定 MVC 适配注册和外层上下文清理；固定注册直接调用 `PreAuthInterceptor.doPreHandle`，不受远程 SPI include/exclude 配置影响。既有 SPI `preAuth` 描述符继续保留。

## 文档导航

- 后端总览：[`README.md`](./README.md)
- 设计 / 分析 / 契约 / 规划文档索引：[`docs/README.md`](./docs/README.md)
- 术语表：[`GLOSSARY.md`](./GLOSSARY.md)。概念名与实现名的对照见术语表「应用、数据资源与数据模型」一节；代码标识符沿用实现名
