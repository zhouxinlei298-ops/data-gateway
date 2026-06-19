# Traffic Mirror Shadow Application Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Add traffic mirroring that reuses `sys_application` for shadow target services and dispatches mirrored requests asynchronously without affecting the `/openapi/**` main response path.

**Architecture:** The production `TransformTask` continues to describe the normal source-to-target exchange. A new mirror rule references a shadow `sys_application` row (`environment_type = SHADOW`) and an async filter emits mirror events after request mapping but before the production RPC filter. A RabbitMQ consumer invokes the shadow application and records mirror execution logs independently from the main task logs.

**Tech Stack:** Spring Boot 3.5.13, Java 21, MyBatis Plus, MongoDB, RabbitMQ, Reactor `Mono`, WebClient-backed RPC executor, JUnit 5, AssertJ, Reactor Test.

---

> 类型：实施计划 · 状态：待实施 · 真相源：代码（冲突时以代码为准）
>
> 关联上下文：
> - 后端总览：`data-gateway/README.md`
> - 现有链路：`data-gateway/data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/filter`
> - 应用模型：`data-gateway/data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/entity/application/Application.java`
> - 目标调用上下文：`data-gateway/data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/entity/TaskRpcInvocation.java`

## Requirements

### Functional

- Reuse `sys_application` to represent shadow target services.
- Add application environment semantics: `PROD`, `SHADOW`, `TEST`, `MOCK`.
- Add mirror rules that bind a production target application to a shadow target application.
- Mirror after request schema normalization and task request mapping, before production RPC execution.
- Send mirror traffic through RabbitMQ in fire-and-forget mode.
- Invoke the shadow service from a consumer/worker, not from the main request thread.
- Record mirror dispatch and execution results for inspection.
- Prevent mirror loopback with a stable header.

### Non-Functional

- Main `/openapi/**` response latency must not wait for shadow service execution.
- Mirror dispatch failure must only log metrics and continue the main chain.
- Shadow targets must be tenant-isolated and cannot point to production endpoints.
- Shadow calls must have independent timeout, retry, and concurrency controls.
- The first release should support HTTP targets only because current `TaskRpcExecutionService` already executes HTTP-style task instances.

## Architecture Decisions

### ADR-001: Reuse `sys_application` For Shadow Targets

**Status:** Proposed

**Context:** `sys_application` already has `app_type`, `endpoint`, `rpc_type`, status, and related crypto/signature tables. Shadow target services are still applications from the gateway point of view; creating `sys_mirror_target` would duplicate CRUD, cache, permission, and credential models.

**Decision:** Extend `sys_application` with environment fields and let mirror rules reference `shadow_target_app_id`.

**Consequences:**

- Positive: One application registry, consistent endpoint/RPC/crypto/signature configuration, less management surface.
- Positive: Existing `ApplicationData` cache and conversion flow can be extended.
- Negative: Application validation must prevent `SHADOW` applications from being used accidentally as normal production targets.
- Negative: Management UI must expose environment semantics clearly to avoid misconfiguration.

### ADR-002: Mirror Through MQ Async Worker

**Status:** Proposed

**Context:** Mirror traffic is for validation, regression, and pressure testing. Shadow service failure must not affect the production caller.

**Decision:** Add an `ApiFilter` after `TransformTaskInstanceCreateApiFilter` that samples and emits `TrafficMirrorEvent` to RabbitMQ. A consumer executes the shadow call and records `TrafficMirrorLogDocument`.

**Consequences:**

- Positive: Main response path remains isolated from shadow service latency.
- Positive: RabbitMQ gives buffering, retry, dead-letter, and operational visibility.
- Negative: Mirroring is eventually executed, not strictly real-time.
- Negative: Worker idempotency and DLQ handling become required operational concerns.

## High-Level Flow

```mermaid
flowchart TD
    A["/openapi request"] --> B["1-4 auth, decrypt, schema normalize"]
    B --> C["5 TransformTaskInstanceCreateApiFilter"]
    C --> D["5.5 TrafficMirrorDispatchApiFilter"]
    D --> E["RabbitMQ traffic.mirror.exchange"]
    E --> F["TrafficMirrorConsumer"]
    F --> G["Shadow sys_application endpoint"]
    F --> H["TrafficMirrorLogDocument in MongoDB"]
    D --> I["6 TransformTaskInstanceRpcApiFilter"]
    I --> J["7 Persist runtime data"]
    J --> K["8-9 Response handling"]
```

## File Structure

### Database And Migration

- Create: `data-gateway/sql/feat-traffic-mirror-mysql-ddl.sql`
- Create: `data-gateway/sql/feat-traffic-mirror-mysql-dml.sql`

### Application Environment Extension

- Modify: `data-gateway/data-gateway-common/src/main/java/org/apollo/gateway/common/entity/ApplicationData.java`
- Modify: `data-gateway/data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/entity/application/Application.java`
- Modify: `data-gateway/data-gateway-server/src/main/java/org/apollo/data/gateway/domain/model/dto/application/ApplicationSaveDTO.java`
- Modify: `data-gateway/data-gateway-server/src/main/java/org/apollo/data/gateway/domain/model/dto/application/ApplicationUpdateDTO.java`
- Modify: `data-gateway/data-gateway-server/src/main/java/org/apollo/data/gateway/domain/model/vo/application/ApplicationVO.java`
- Modify: `data-gateway/data-gateway-server/src/main/java/org/apollo/data/gateway/domain/convert/application/ApplicationConvert.java`
- Modify: `data-gateway/data-gateway-server/src/main/resources/mapper/ApplicationMapper.xml`
- Create: `data-gateway/data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/enums/ApplicationEnvironmentTypeEnum.java`

### Mirror Rule Management

- Create: `data-gateway/data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/entity/mirror/TrafficMirrorRule.java`
- Create: `data-gateway/data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/mapper/TrafficMirrorRuleMapper.java`
- Create: `data-gateway/data-gateway-server/src/main/resources/mapper/TrafficMirrorRuleMapper.xml`
- Create: `data-gateway/data-gateway-server/src/main/java/org/apollo/data/gateway/domain/repository/mirror/TrafficMirrorRuleRepository.java`
- Create: `data-gateway/data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/repository/mirror/TrafficMirrorRuleRepositoryImpl.java`
- Create: `data-gateway/data-gateway-server/src/main/java/org/apollo/data/gateway/application/service/mirror/TrafficMirrorRuleService.java`
- Create: `data-gateway/data-gateway-server/src/main/java/org/apollo/data/gateway/domain/service/mirror/TrafficMirrorRuleServiceImpl.java`
- Create: `data-gateway/data-gateway-server/src/main/java/org/apollo/data/gateway/interfaces/controller/mirror/TrafficMirrorRuleController.java`
- Create DTO/VO/Convert files under `domain/model/dto/mirror`, `domain/model/vo/mirror`, and `domain/convert/mirror`.

### Mirror Runtime

- Create: `data-gateway/data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/mirror/TrafficMirrorEvent.java`
- Create: `data-gateway/data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/mirror/TrafficMirrorDecision.java`
- Create: `data-gateway/data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/mirror/TrafficMirrorRuleResolver.java`
- Create: `data-gateway/data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/mirror/TrafficMirrorEventFactory.java`
- Create: `data-gateway/data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/mirror/TrafficMirrorHeaderPolicy.java`
- Create: `data-gateway/data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/message/TrafficMirrorProducer.java`
- Create: `data-gateway/data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/message/TrafficMirrorConsumer.java`
- Create: `data-gateway/data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/service/TrafficMirrorExecutionService.java`
- Create: `data-gateway/data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/entity/mongo/TrafficMirrorLogDocument.java`
- Create: `data-gateway/data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/repository/mongo/TrafficMirrorLogMongoRepository.java`

### ApiFilter Chain

- Modify: `data-gateway/data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/enums/SortedApiEnum.java`
- Create: `data-gateway/data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/filter/TrafficMirrorDispatchApiFilter.java`

### Tests

- Create: `data-gateway/data-gateway-server/src/test/java/org/apollo/data/gateway/domain/service/mirror/TrafficMirrorRuleServiceImplTest.java`
- Create: `data-gateway/data-gateway-server/src/test/java/org/apollo/data/gateway/infrastructure/framework/mirror/TrafficMirrorEventFactoryTest.java`
- Create: `data-gateway/data-gateway-server/src/test/java/org/apollo/data/gateway/infrastructure/framework/filter/TrafficMirrorDispatchApiFilterTest.java`
- Create: `data-gateway/data-gateway-server/src/test/java/org/apollo/data/gateway/infrastructure/framework/service/TrafficMirrorExecutionServiceTest.java`
- Modify: `data-gateway/data-gateway-server/src/test/java/org/apollo/data/gateway/infrastructure/framework/filter/DefaultApiFilterChainTest.java`
- Modify: `data-gateway/data-gateway-server/src/test/java/org/apollo/data/gateway/infrastructure/framework/filter/ApiFilterImplementationArchitectureTest.java`

## Data Model

### `sys_application` Extension

```sql
ALTER TABLE sys_application
    ADD COLUMN environment_type varchar(32) NOT NULL DEFAULT 'PROD' COMMENT '应用环境类型：PROD、SHADOW、TEST、MOCK' AFTER app_type,
    ADD COLUMN mirror_enabled tinyint(1) NOT NULL DEFAULT 0 COMMENT '是否允许作为流量镜像目标：0-否，1-是' AFTER environment_type,
    ADD COLUMN origin_app_id varchar(64) NULL COMMENT '影子/测试/Mock应用关联的生产应用ID' AFTER mirror_enabled;

CREATE INDEX idx_application_env_origin
    ON sys_application (tenant_id, environment_type, origin_app_id, is_delete);
```

### `sys_traffic_mirror_rule`

```sql
CREATE TABLE sys_traffic_mirror_rule (
    id bigint NOT NULL COMMENT '主键ID',
    tenant_id varchar(64) NOT NULL COMMENT '租户ID',
    rule_name varchar(128) NOT NULL COMMENT '规则名称',
    enabled tinyint(1) NOT NULL DEFAULT 0 COMMENT '是否启用：0-禁用，1-启用',
    source_app_id varchar(64) NULL COMMENT '源应用ID；为空表示不限',
    source_api_id bigint NULL COMMENT '源API ID；为空表示不限',
    transform_task_id bigint NULL COMMENT '转换任务主键ID；为空表示不限',
    production_target_app_id varchar(64) NOT NULL COMMENT '生产目标应用ID',
    shadow_target_app_id varchar(64) NOT NULL COMMENT '影子目标应用ID，引用 sys_application.app_id',
    sample_rate int NOT NULL DEFAULT 0 COMMENT '采样率，0-10000，10000表示100%',
    body_mode varchar(32) NOT NULL DEFAULT 'MAPPED_BODY' COMMENT '镜像请求体模式：MAPPED_BODY、ORIGINAL_DECRYPT',
    dispatch_mode varchar(32) NOT NULL DEFAULT 'MQ_ASYNC' COMMENT '投递模式：MQ_ASYNC',
    compare_enabled tinyint(1) NOT NULL DEFAULT 0 COMMENT '是否启用响应比对：0-否，1-是',
    header_policy text NULL COMMENT '请求头白名单/覆盖配置JSON',
    masking_policy text NULL COMMENT '字段脱敏配置JSON',
    timeout_ms int NOT NULL DEFAULT 3000 COMMENT '影子调用超时时间毫秒',
    max_retries int NOT NULL DEFAULT 0 COMMENT '影子调用最大重试次数',
    priority int NOT NULL DEFAULT 100 COMMENT '优先级，数字越小越优先',
    effective_start_time datetime NULL COMMENT '生效开始时间',
    effective_end_time datetime NULL COMMENT '生效结束时间',
    status tinyint(1) NOT NULL DEFAULT 1 COMMENT '状态：0-禁用，1-启用',
    created_by varchar(64) NULL COMMENT '创建人',
    created_at datetime NULL COMMENT '创建时间',
    updated_by varchar(64) NULL COMMENT '更新人',
    updated_at datetime NULL COMMENT '更新时间',
    PRIMARY KEY (id),
    KEY idx_mirror_rule_lookup (tenant_id, enabled, status, production_target_app_id, priority),
    KEY idx_mirror_rule_task (tenant_id, transform_task_id, enabled, status),
    KEY idx_mirror_rule_api (tenant_id, source_api_id, enabled, status)
) COMMENT='流量镜像规则表';
```

## Task 1: Add Database Migration

**Files:**
- Create: `data-gateway/sql/feat-traffic-mirror-mysql-ddl.sql`
- Create: `data-gateway/sql/feat-traffic-mirror-mysql-dml.sql`

- [ ] **Step 1: Create DDL file**

Add the exact SQL from the "Data Model" section to `feat-traffic-mirror-mysql-ddl.sql`. Keep the file header format consistent with `feat-basic-mapping-mysql-ddl.sql`.

- [ ] **Step 2: Create DML file**

Create `feat-traffic-mirror-mysql-dml.sql` with environment defaults:

```sql
-- ============================================================
-- 文件：feat-traffic-mirror-mysql-dml.sql
-- 分支：feat-traffic-mirror  |  数据库：MySQL  |  类型：DML
-- 说明：流量镜像应用环境字段初始化
-- ============================================================

UPDATE sys_application
SET environment_type = 'PROD',
    mirror_enabled = 0
WHERE environment_type IS NULL
   OR environment_type = '';
```

- [ ] **Step 3: Verify SQL references**

Run:

```bash
rg -n "sys_traffic_mirror_rule|environment_type|mirror_enabled|origin_app_id" data-gateway/sql
```

Expected: all new DDL/DML statements are found in the two new SQL files.

## Task 2: Extend Application Model With Environment Semantics

**Files:**
- Modify: `data-gateway/data-gateway-common/src/main/java/org/apollo/gateway/common/entity/ApplicationData.java`
- Modify: `data-gateway/data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/entity/application/Application.java`
- Modify: `data-gateway/data-gateway-server/src/main/java/org/apollo/data/gateway/domain/model/dto/application/ApplicationSaveDTO.java`
- Modify: `data-gateway/data-gateway-server/src/main/java/org/apollo/data/gateway/domain/model/dto/application/ApplicationUpdateDTO.java`
- Modify: `data-gateway/data-gateway-server/src/main/java/org/apollo/data/gateway/domain/model/vo/application/ApplicationVO.java`
- Modify: `data-gateway/data-gateway-server/src/main/resources/mapper/ApplicationMapper.xml`
- Create: `data-gateway/data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/enums/ApplicationEnvironmentTypeEnum.java`
- Test: `data-gateway/data-gateway-server/src/test/java/org/apollo/data/gateway/domain/service/application/ApplicationServiceImplTest.java`

- [ ] **Step 1: Add enum**

Create:

```java
package org.apollo.data.gateway.infrastructure.framework.enums;

import lombok.Getter;

@Getter
public enum ApplicationEnvironmentTypeEnum {
    PROD("生产环境"),
    SHADOW("影子环境"),
    TEST("测试环境"),
    MOCK("Mock环境");

    private final String description;

    ApplicationEnvironmentTypeEnum(String description) {
        this.description = description;
    }

    public static boolean isShadow(String value) {
        return SHADOW.name().equals(value);
    }

    public static boolean isProd(String value) {
        return PROD.name().equals(value);
    }
}
```

- [ ] **Step 2: Add fields to `Application`**

Add fields after `appType`:

```java
@Schema(description = "应用环境类型：PROD、SHADOW、TEST、MOCK")
@TableField("environment_type")
private String environmentType;

@Schema(description = "是否允许作为流量镜像目标")
@TableField("mirror_enabled")
private Boolean mirrorEnabled;

@Schema(description = "影子/测试/Mock应用关联的生产应用ID")
@TableField("origin_app_id")
private String originAppId;
```

- [ ] **Step 3: Add fields to `ApplicationData`, save/update DTOs, and VO**

Add the same Java properties:

```java
@Schema(description = "应用环境类型：PROD、SHADOW、TEST、MOCK")
private String environmentType;

@Schema(description = "是否允许作为流量镜像目标")
private Boolean mirrorEnabled;

@Schema(description = "影子/测试/Mock应用关联的生产应用ID")
private String originAppId;
```

For `ApplicationSaveDTO`, initialize defaults in service code when fields are omitted:

```java
environmentType = "PROD";
mirrorEnabled = Boolean.FALSE;
```

- [ ] **Step 4: Update `ApplicationMapper.xml` select columns**

Include these columns wherever `ApplicationData` is selected:

```sql
a.environment_type,
a.mirror_enabled,
a.origin_app_id
```

- [ ] **Step 5: Add validation tests**

Add tests proving:

```java
assertThat(ApplicationEnvironmentTypeEnum.isShadow("SHADOW")).isTrue();
assertThat(ApplicationEnvironmentTypeEnum.isProd("PROD")).isTrue();
assertThat(ApplicationEnvironmentTypeEnum.isShadow("PROD")).isFalse();
```

- [ ] **Step 6: Run focused tests**

Run:

```bash
mvn test -pl data-gateway-server -am \
  -Dtest=ApplicationServiceImplTest \
  -Dsurefire.failIfNoSpecifiedTests=false
```

Expected: PASS.

## Task 3: Add Mirror Rule CRUD Model

**Files:**
- Create entity, mapper, repository, service, controller, convert, DTO, and VO files listed in "Mirror Rule Management".
- Test: `data-gateway/data-gateway-server/src/test/java/org/apollo/data/gateway/domain/service/mirror/TrafficMirrorRuleServiceImplTest.java`

- [ ] **Step 1: Create `TrafficMirrorRule` entity**

Use `@TableName("sys_traffic_mirror_rule")`, `@TableId(type = IdType.ASSIGN_ID)`, tenant auto-fill, and fields matching the DDL.

Required Java fields:

```java
private Long id;
private String tenantId;
private String ruleName;
private Boolean enabled;
private String sourceAppId;
private Long sourceApiId;
private Long transformTaskId;
private String productionTargetAppId;
private String shadowTargetAppId;
private Integer sampleRate;
private String bodyMode;
private String dispatchMode;
private Boolean compareEnabled;
private String headerPolicy;
private String maskingPolicy;
private Integer timeoutMs;
private Integer maxRetries;
private Integer priority;
private LocalDateTime effectiveStartTime;
private LocalDateTime effectiveEndTime;
private Boolean status;
private String createdBy;
private LocalDateTime createdAt;
private String updatedBy;
private LocalDateTime updatedAt;
```

- [ ] **Step 2: Create DTO validation**

`TrafficMirrorRuleSaveDTO` must validate:

```java
@NotEmpty(message = "规则名称不能为空")
private String ruleName;

@NotEmpty(message = "生产目标应用不能为空")
private String productionTargetAppId;

@NotEmpty(message = "影子目标应用不能为空")
private String shadowTargetAppId;

@Min(value = 0, message = "采样率不能小于0")
@Max(value = 10000, message = "采样率不能大于10000")
private Integer sampleRate;
```

- [ ] **Step 3: Implement service validation**

`TrafficMirrorRuleServiceImpl` must reject invalid app pairing:

```java
if (productionTargetAppId.equals(shadowTargetAppId)) {
    throw new DataGatewayException("生产目标应用和影子目标应用不能相同");
}
if (!ApplicationEnvironmentTypeEnum.isProd(productionApplication.getEnvironmentType())) {
    throw new DataGatewayException("生产目标应用必须是PROD环境");
}
if (!ApplicationEnvironmentTypeEnum.isShadow(shadowApplication.getEnvironmentType())) {
    throw new DataGatewayException("影子目标应用必须是SHADOW环境");
}
if (!Boolean.TRUE.equals(shadowApplication.getMirrorEnabled())) {
    throw new DataGatewayException("影子目标应用未开启镜像能力");
}
if (!productionApplication.getAppType().equals(shadowApplication.getAppType())) {
    throw new DataGatewayException("生产目标应用和影子目标应用类型必须一致");
}
```

- [ ] **Step 4: Add service tests**

Cover these cases:

```java
// accepts PROD -> SHADOW with same appType and mirrorEnabled=true
// rejects PROD -> PROD
// rejects SHADOW with mirrorEnabled=false
// rejects mismatched appType
// rejects same productionTargetAppId and shadowTargetAppId
```

- [ ] **Step 5: Run focused tests**

Run:

```bash
mvn test -pl data-gateway-server -am \
  -Dtest=TrafficMirrorRuleServiceImplTest \
  -Dsurefire.failIfNoSpecifiedTests=false
```

Expected: PASS.

## Task 4: Resolve Mirror Rule At Runtime

**Files:**
- Create: `data-gateway/data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/mirror/TrafficMirrorDecision.java`
- Create: `data-gateway/data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/mirror/TrafficMirrorRuleResolver.java`
- Test: `data-gateway/data-gateway-server/src/test/java/org/apollo/data/gateway/infrastructure/framework/mirror/TrafficMirrorRuleResolverTest.java`

- [ ] **Step 1: Create decision model**

```java
public record TrafficMirrorDecision(
        boolean mirror,
        TrafficMirrorRule rule,
        ApplicationData shadowApplicationData,
        String skipReason
) {
    public static TrafficMirrorDecision skip(String reason) {
        return new TrafficMirrorDecision(false, null, null, reason);
    }
}
```

- [ ] **Step 2: Implement priority order**

The resolver must select one enabled rule in this order:

```text
1. transform_task_id exact match
2. source_api_id exact match
3. source_app_id exact match
4. tenant-level fallback
```

Within the same level, sort by `priority ASC, id DESC`.

- [ ] **Step 3: Implement sampling**

Use deterministic sampling by request id when available:

```java
int bucket = Math.floorMod(Objects.hash(requestId, rule.getId()), 10000);
boolean selected = bucket < rule.getSampleRate();
```

This avoids random behavior changing between retries of the same event.

- [ ] **Step 4: Run resolver tests**

Run:

```bash
mvn test -pl data-gateway-server -am \
  -Dtest=TrafficMirrorRuleResolverTest \
  -Dsurefire.failIfNoSpecifiedTests=false
```

Expected: PASS.

## Task 5: Build Mirror Event And Header Policy

**Files:**
- Create: `data-gateway/data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/mirror/TrafficMirrorEvent.java`
- Create: `data-gateway/data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/mirror/TrafficMirrorEventFactory.java`
- Create: `data-gateway/data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/mirror/TrafficMirrorHeaderPolicy.java`
- Test: `data-gateway/data-gateway-server/src/test/java/org/apollo/data/gateway/infrastructure/framework/mirror/TrafficMirrorEventFactoryTest.java`

- [ ] **Step 1: Create event model**

Required fields:

```java
private String mirrorId;
private String traceId;
private String tenantId;
private String sourceAppId;
private Long sourceApiId;
private Long transformTaskId;
private String productionTargetAppId;
private String shadowTargetAppId;
private String shadowEndpoint;
private String rpcType;
private String requestMethod;
private String requestPath;
private String requestUrl;
private Map<String, String> headers;
private Object body;
private Boolean compareEnabled;
private Integer timeoutMs;
private Integer maxRetries;
private LocalDateTime occurredAt;
```

- [ ] **Step 2: Add required mirror headers**

`TrafficMirrorHeaderPolicy` must always add:

```java
headers.put("X-Gateway-Mirror", "true");
headers.put("X-Gateway-Mirror-Id", mirrorId);
headers.put("X-Origin-Trace-Id", traceId);
```

It must remove:

```java
Authorization
Cookie
Set-Cookie
X-App-Secret
```

- [ ] **Step 3: Build URL from shadow application and target API**

Use:

```java
String requestUrl = shadowApplicationData.getEndpoint() + targetApiData.getApiPath();
```

If `endpoint` ends with `/` and `apiPath` starts with `/`, normalize to one slash.

- [ ] **Step 4: Select request body**

For first release, support:

```text
MAPPED_BODY -> TaskRpcRequest.getEffectiveBody()
ORIGINAL_DECRYPT -> original decrypted body from exchange attributes
```

Default to `MAPPED_BODY`.

- [ ] **Step 5: Run event factory tests**

Run:

```bash
mvn test -pl data-gateway-server -am \
  -Dtest=TrafficMirrorEventFactoryTest \
  -Dsurefire.failIfNoSpecifiedTests=false
```

Expected: PASS.

## Task 6: Add RabbitMQ Producer And Consumer

**Files:**
- Create: `data-gateway/data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/message/TrafficMirrorProducer.java`
- Create: `data-gateway/data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/message/TrafficMirrorConsumer.java`
- Create: `data-gateway/data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/message/TrafficMirrorMessage.java`
- Modify: RabbitMQ configuration file if this project centralizes exchanges/queues there.
- Test: `data-gateway/data-gateway-server/src/test/java/org/apollo/data/gateway/infrastructure/framework/message/TrafficMirrorProducerConsumerTest.java`

- [ ] **Step 1: Define routing names**

Use stable names:

```java
public static final String TRAFFIC_MIRROR_EXCHANGE = "traffic.mirror.exchange";
public static final String TRAFFIC_MIRROR_QUEUE = "traffic.mirror.queue";
public static final String TRAFFIC_MIRROR_ROUTING_KEY = "traffic.mirror.dispatch";
public static final String TRAFFIC_MIRROR_DLQ = "traffic.mirror.dlq";
```

- [ ] **Step 2: Implement producer fire-and-forget contract**

Producer method:

```java
public Mono<Void> sendAsync(TrafficMirrorEvent event, Map<String, Object> contextMap)
```

The caller subscribes with error logging and never blocks the chain.

- [ ] **Step 3: Implement consumer**

Consumer must:

```text
1. Deserialize TrafficMirrorEvent
2. Call TrafficMirrorExecutionService.execute(event)
3. Log success/failure into TrafficMirrorLogDocument
4. Let unrecoverable message errors go to DLQ
```

- [ ] **Step 4: Run messaging tests**

Run:

```bash
mvn test -pl data-gateway-server -am \
  -Dtest=TrafficMirrorProducerConsumerTest \
  -Dsurefire.failIfNoSpecifiedTests=false
```

Expected: PASS.

## Task 7: Insert Mirror Dispatch Filter Into ApiFilter Chain

**Files:**
- Modify: `data-gateway/data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/enums/SortedApiEnum.java`
- Create: `data-gateway/data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/filter/TrafficMirrorDispatchApiFilter.java`
- Test: `data-gateway/data-gateway-server/src/test/java/org/apollo/data/gateway/infrastructure/framework/filter/TrafficMirrorDispatchApiFilterTest.java`
- Modify: `data-gateway/data-gateway-server/src/test/java/org/apollo/data/gateway/infrastructure/framework/filter/DefaultApiFilterChainTest.java`

- [ ] **Step 1: Add order enum**

Insert after `TRANSFORM_TASK_INSTANCE_CREATE_FILTER` and before `TRANSFORM_TASK_INSTANCE_RPC_FILTER`:

```java
TRAFFIC_MIRROR_DISPATCH_FILTER(Integer.MIN_VALUE + 5, "流量镜像投递过滤器"),
TRANSFORM_TASK_INSTANCE_RPC_FILTER(Integer.MIN_VALUE + 6, "数据转换任务实例RPC请求过滤器"),
TRANSFORM_TASK_INSTANCE_PERSIST_FILTER(Integer.MIN_VALUE + 7, "数据转换任务实例持久化过滤器"),
TRANSFORM_TASK_INSTANCE_RPC_RESPONSE_DATA_FILTER(Integer.MIN_VALUE + 8, "数据转换任务实例RPC响应数据过滤器"),
```

- [ ] **Step 2: Implement filter behavior**

Filter contract:

```java
return Mono.deferContextual(contextView -> {
    if (isMirrorRequest(exchange)) {
        return chain.filter(exchange);
    }
    TrafficMirrorDecision decision = resolver.resolve(exchange, contextView);
    if (!decision.mirror()) {
        return chain.filter(exchange);
    }
    TrafficMirrorEvent event = eventFactory.create(exchange, decision, contextView);
    Map<String, Object> contextMap = ReactorRequestContextHolder.getContextMap(contextView);
    producer.sendAsync(event, contextMap)
            .subscribe(unused -> { }, e -> log.error("流量镜像消息发送失败，不影响主链路", e));
    return chain.filter(exchange);
});
```

`isMirrorRequest` must return true when request header `X-Gateway-Mirror` is `true`.

- [ ] **Step 3: Add tests**

Cover:

```text
filter continues when no rule matches
filter continues when producer fails
filter skips mirror when X-Gateway-Mirror=true
filter publishes event before RPC filter order
```

- [ ] **Step 4: Run filter tests**

Run:

```bash
mvn test -pl data-gateway-server -am \
  -Dtest=TrafficMirrorDispatchApiFilterTest,DefaultApiFilterChainTest \
  -Dsurefire.failIfNoSpecifiedTests=false
```

Expected: PASS.

## Task 8: Execute Shadow Request And Persist Mirror Log

**Files:**
- Create: `data-gateway/data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/service/TrafficMirrorExecutionService.java`
- Create: `data-gateway/data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/entity/mongo/TrafficMirrorLogDocument.java`
- Create: `data-gateway/data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/repository/mongo/TrafficMirrorLogMongoRepository.java`
- Test: `data-gateway/data-gateway-server/src/test/java/org/apollo/data/gateway/infrastructure/framework/service/TrafficMirrorExecutionServiceTest.java`

- [ ] **Step 1: Create Mongo document**

Fields:

```java
private String id;
private String mirrorId;
private String traceId;
private String tenantId;
private String productionTargetAppId;
private String shadowTargetAppId;
private String requestUrl;
private String requestMethod;
private String requestHeaders;
private String requestBody;
private String responseBody;
private Integer responseStatus;
private Boolean success;
private String errorCode;
private String errorMessage;
private Long duration;
private LocalDateTime requestTime;
private LocalDateTime responseTime;
```

- [ ] **Step 2: Implement execution service**

Use the same `DataSourceFactory` and `RpcExecutor` pattern as `TaskRpcExecutionService`, but build from `TrafficMirrorEvent` instead of `TransformTaskInstanceDocument`.

Shadow execution must:

```text
1. Use event.rpcType
2. Use event.requestUrl
3. Use event.requestMethod
4. Use event.headers and event.body
5. Apply timeoutMs
6. Record success/failure to TrafficMirrorLogDocument
```

- [ ] **Step 3: Enforce no response coupling**

Do not write shadow response into:

```text
GATEWAY_CURRENT_CLIENT_RESPONSE_ATTR
GATEWAY_CURRENT_TASK_LOG_LIST
GATEWAY_CURRENT_TRANSFORM_TASK_INSTANCE_LIST
```

- [ ] **Step 4: Run execution tests**

Run:

```bash
mvn test -pl data-gateway-server -am \
  -Dtest=TrafficMirrorExecutionServiceTest \
  -Dsurefire.failIfNoSpecifiedTests=false
```

Expected: PASS.

## Task 9: Add Architecture Guard Tests

**Files:**
- Modify: `data-gateway/data-gateway-server/src/test/java/org/apollo/data/gateway/infrastructure/framework/filter/ApiFilterImplementationArchitectureTest.java`

- [ ] **Step 1: Prevent blocking calls in mirror filter**

Add assertions that `TrafficMirrorDispatchApiFilter` does not contain:

```text
.block(
blockOptional(
toFuture().get
HttpServletRequest
```

- [ ] **Step 2: Prevent synchronous shadow execution in filter**

Add assertion that `TrafficMirrorDispatchApiFilter` does not depend on:

```text
TrafficMirrorExecutionService
TaskRpcExecutionService
```

The filter should depend on resolver, event factory, and producer only.

- [ ] **Step 3: Run architecture tests**

Run:

```bash
mvn test -pl data-gateway-server -am \
  -Dtest=ApiFilterImplementationArchitectureTest \
  -Dsurefire.failIfNoSpecifiedTests=false
```

Expected: PASS.

## Task 10: Update Documentation

**Files:**
- Modify: `data-gateway/README.md`
- Modify: `data-gateway/docs/operations/api-filter-data-exchange-flow.md`

- [ ] **Step 1: Update ApiFilter order table**

Add a new row:

```markdown
| 6 | `TrafficMirrorDispatchApiFilter` | 按镜像规则采样并异步投递影子流量，失败只记录日志，不影响主链路 |
```

Renumber the existing RPC/persist/response filters after it.

- [ ] **Step 2: Document application environment rules**

Add:

```markdown
影子目标服务复用 `sys_application`。生产目标应用使用 `environment_type = PROD`；影子目标应用使用 `environment_type = SHADOW`、`mirror_enabled = true`，并通过 `origin_app_id` 关联生产应用。镜像规则使用 `shadow_target_app_id` 引用影子应用，不创建新的转换任务。
```

- [ ] **Step 3: Document safety constraints**

Add:

```markdown
流量镜像默认通过 RabbitMQ 异步投递。影子调用不会影响主链路响应，不会覆盖主任务日志，不会写入主响应上下文。所有镜像请求都携带 `X-Gateway-Mirror: true`，用于防止影子流量再次进入镜像链路。
```

- [ ] **Step 4: Verify docs references**

Run:

```bash
rg -n "TrafficMirrorDispatchApiFilter|environment_type|shadow_target_app_id|X-Gateway-Mirror" data-gateway/README.md data-gateway/docs/operations/api-filter-data-exchange-flow.md
```

Expected: all new terms are found.

## Final Verification

Run:

```bash
mvn test -pl data-gateway-server -am \
  -Dtest=TrafficMirrorRuleServiceImplTest,TrafficMirrorRuleResolverTest,TrafficMirrorEventFactoryTest,TrafficMirrorDispatchApiFilterTest,TrafficMirrorExecutionServiceTest,DefaultApiFilterChainTest,ApiFilterImplementationArchitectureTest \
  -Dsurefire.failIfNoSpecifiedTests=false
```

Expected: PASS.

Run a broader compile check:

```bash
mvn test -pl data-gateway-server -am \
  -Dsurefire.failIfNoSpecifiedTests=false
```

Expected: PASS, unless local Nacos/profile configuration blocks full Spring context startup. If that happens, record the exact failing profile/config URI and keep the focused tests above as the acceptance gate.

## Rollout Plan

- Deploy DB migration with all existing applications defaulted to `environment_type = PROD`.
- Create one shadow application for a low-risk target service.
- Create one disabled mirror rule with `sample_rate = 0`.
- Enable the rule at `sample_rate = 100` (1%) and verify mirror logs.
- Increase to `sample_rate = 1000` (10%) after error rate and latency are stable.
- Enable response comparison only after mirror execution stability is proven.

## Risks And Mitigations

| Risk | Impact | Mitigation |
|------|--------|------------|
| Shadow app points to production endpoint | Production side effects | Validate `environment_type = SHADOW`, `mirror_enabled = true`, and endpoint allowlist in service validation |
| Mirror loopback | Message storm | Skip mirror when `X-Gateway-Mirror=true` |
| MQ unavailable | Mirror loss | Producer logs error and continues main chain; metrics alert on producer failure |
| Shadow service slow | Worker backlog | Consumer timeout, max concurrency, DLQ, and queue depth alert |
| Sensitive headers leak | Security incident | Header whitelist plus explicit removal of auth/cookie/secret headers |
| Mismatched app type | Invalid comparison | Reject mirror rule when `production.appType != shadow.appType` |

## Open Review Points

- Whether `TEST` applications should be allowed as mirror targets in non-production deployments. Default decision in this plan: only `SHADOW` is accepted.
- Whether `origin_app_id` should be mandatory for `SHADOW` applications. Default decision in this plan: require it in service validation for mirror-enabled shadow apps.
- Whether response comparison belongs in the first release. Default decision in this plan: store `compare_enabled`, but implement raw response capture first and field-level diff in a later plan.

