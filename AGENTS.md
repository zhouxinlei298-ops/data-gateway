# AGENTS.md

> **📌 文档定位**　类型：AI 协作指南（面向 Codex / 通用代码代理）· 受众：AI 编码助手与维护者 · 状态：活文档 · 真相源：代码
>
> 本仓库的**权威开发约定统一以 [`CLAUDE.md`](./CLAUDE.md) 为准**；本文件为其摘要与索引，避免双份维护导致漂移。如二者有出入，**一律以 `CLAUDE.md` 为准**。

## 一句话定位

**Data Gateway（数据网关）** —— 基于 Spring Boot 3.5.13 + Java 21 的多租户 API 网关与数据集成平台。`/openapi/**` 数据面采用 **Mono 响应式 + 自定义 ApiFilter 责任链**；后台管理面保持 Spring MVC。

## 不可违背的硬约定（详见 CLAUDE.md）

- **JDK 21**：编译与运行均不可降级到 8/17；Spring Boot 3.x 使用 `jakarta.*`，禁止回退 `javax.*`。
- **热点链路（`/openapi/**`）禁止 `.block()`**：`ApiFilter` / `ApiFilterChain` / `ApiDataHandler` 必须返回 `Mono<Object>`；同步的 MyBatis / Mongo / CPU 密集转换经 `ApiFilterExecutionSupport.callBlocking(...)` / `runBlocking(...)` 切到 `boundedElastic`。
- **不要全量 WebFlux 化 `data-gateway-server`**：后台 CRUD、Excel 导入导出、管理页面继续用 MVC / Servlet / Undertow。
- **注解区分**：MVC 入口用 `@HttpRequestLog`；WebFlux / Mono 入口用 `@ServerRequestLog`；不要批量替换后台 controller 的 `@HttpRequestLog`。
- **订单（order）功能已下线**：不要恢复 order 分层包、订单 Mapper/XML、订单 Mongo Document/Repository，链路也不再写入 `OrderData`。订单代码已完全移除，由架构测试 `orderFeatureCodeHasBeenRemoved()` 守卫。
- **多租户**：所有表含 `tenant_id`；`@InterceptorIgnore(tenantLine = "true")` 跳过过滤；自动填充 `tenantId`、`createdAt`、`createdBy`、`updateTime`、`updateUser`。
- **命名约定**：表名 `sys_` 前缀；`{Name}Mapper extends BaseMapper<Entity>`；Repository 接口/实现成对；Controller 用 `@RestController` + `@RequestMapping`。
- **SQL 脚本**：独立存放于 `data-gateway/sql/`（不放 docs）；命名 `{分支名}-{mysql}-{ddl|dml}.sql`，按 ddl/dml 拆分；详见 [`CLAUDE.md → SQL 脚本约定`](./CLAUDE.md)。
- **代码生成**：新增或变更数据库表后，必须先让用户执行对应 SQL；确认表结构已落库后，再使用 `code-generator` 模块的 `MybatisPlusGenerator` 从数据库生成代码，不要手写替代生成产物。
- **资源过滤**：Maven 分隔符用 `@`（非 `${}`）；证书文件（`.pem` / `.pfx` / `.p12` / `.jks` / `.key`）不被过滤。

## 常用命令

```bash
mvn clean install                              # 构建整个项目
mvn clean package -pl data-gateway-server      # 打包 server 模块
cd data-gateway-server && mvn spring-boot:run  # 运行（默认端口 8090）
mvn spring-boot:run -Dspring-boot.run.profiles=dev
mvn test                                        # 运行测试
cd code-generator && mvn exec:java -Dexec.mainClass="org.apollo.data.gateway.generator.MybatisPlusGenerator"  # MyBatis Plus 代码生成
```

ApiFilter Mono 链路专项测试：

```bash
mvn test -pl data-gateway-server -am \
  -Dtest=DefaultApiFilterChainTest,ApiFilterImplementationArchitectureTest,ReactiveResponseResultInterceptorTest,ServerRequestLogInterceptorTest,TaskRuntimeDataProducerConsumerTest \
  -Dsurefire.failIfNoSpecifiedTests=false
```

## 模块结构

```text
data-gateway/
├── code-generator/        # MyBatis Plus 代码生成器
├── data-gateway-common/   # 共享实体、常量、异常
├── data-gateway-sdk/      # 外部客户端 SDK（基于 Retrofit；面向 Java 8 客户端，独立以 Java 8 编译发布，不纳入 Java 21 聚合 pom）
└── data-gateway-server/   # 主 Spring Boot 应用（DDD 分层）
```

> DDD 分层（interfaces / application / domain / infrastructure）、业务领域模块（api / application / mapping / openapi / system / task）、代码生成产物落点、SDK 端点、`TaskRequest` Body Role 语义等**完整说明，见 [`CLAUDE.md`](./CLAUDE.md)**。

## 文档导航

- 权威开发约定：[`CLAUDE.md`](./CLAUDE.md)
- 后端总览：[`README.md`](./README.md)
- 设计 / 分析 / 契约 / 规划文档索引：[`docs/README.md`](./docs/README.md)

## 技能调度约定

> **每次回答用户前，必须在开头明确标注本次调度了哪个技能**，格式如下：

```
本次调度技能
- 主技能：xxx
- 底层方法论：xxx
```

后端常见任务与技能匹配（识别后自动调度）：

| 任务场景 | 主技能 |
| --- | --- |
| Spring Boot 3.x + WebFlux 响应式开发 | `spring-boot-engineer` |
| 工作流引擎设计、触发机制、节点编排 | `architecture-designer` |
| 微服务、消息驱动、缓存路由 | `microservices-architect` |
| API 设计、ApiFilter 责任链、OpenAPI 推送 | `api-designer` |
| MongoDB + MySQL + Redis 三库协同 | `database-optimizer` |
| DDL 设计、SQL 优化 | `sql-pro` |
| Java 21 多模块、MapStruct、对象转换 | `java-architect` |
| 单元测试、Mockito、ArchUnit | `test-master` |
| Docker + Jenkins CI/CD | `devops-engineer` |
| 监控、Prometheus、告警 | `monitoring-expert` |
| 安全审查、JWT、加解密、脱敏 | `security-reviewer` / `secure-code-guardian` |
| 代码审查、Bug 排查、回归风险 | `code-reviewer` |

底层方法论（superpower，几乎每次伴随触发）：`writing-plans` / `executing-plans` / `brainstorming` / `systematic-debugging` / `test-driven-development` / `verification-before-completion` / `requesting-code-review` / `dispatching-parallel-agents`。
