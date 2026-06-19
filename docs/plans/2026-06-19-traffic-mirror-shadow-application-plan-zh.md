# 流量镜像影子应用实施计划

> **给自动化执行 Agent 的要求：** 实施本计划时必须使用 `superpowers:subagent-driven-development`（推荐）或 `superpowers:executing-plans`，并按任务逐项执行。本文使用复选框（`- [ ]`）跟踪步骤状态。

**目标：** 增加流量镜像能力，复用 `sys_application` 表配置影子目标服务，并通过异步投递保证镜像链路不影响 `/openapi/**` 主链路响应。

**架构：** 生产 `TransformTask` 仍然描述正常的“源应用 -> 目标应用”数据交换关系。新增镜像规则引用 `environment_type = SHADOW` 的 `sys_application` 作为影子目标应用，并在请求映射完成后、生产 RPC 调用前投递镜像事件。RabbitMQ 消费者独立调用影子应用并记录镜像日志，主请求链路不等待影子调用结果。

**技术栈：** Spring Boot 3.5.13、Java 21、MyBatis Plus、MongoDB、RabbitMQ、Reactor `Mono`、基于 WebClient 的 RPC 执行器、JUnit 5、AssertJ、Reactor Test。

---

> 类型：实施计划 · 状态：待实施 · 真相源：代码（冲突时以代码为准）
>
> 关联上下文：
> - 后端总览：`data-gateway/README.md`
> - 现有链路：`data-gateway/data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/filter`
> - 应用模型：`data-gateway/data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/entity/application/Application.java`
> - 目标调用上下文：`data-gateway/data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/entity/TaskRpcInvocation.java`

## 需求

### 功能需求

- 复用 `sys_application` 表表达影子目标服务。
- 为应用增加环境语义：`PROD`、`SHADOW`、`TEST`、`MOCK`。
- 新增镜像规则，将生产目标应用绑定到影子目标应用。
- 镜像发生在请求 Schema 归一化、转换任务映射之后，生产 RPC 调用之前。
- 镜像事件通过 RabbitMQ fire-and-forget 异步投递。
- 影子服务调用由消费者/Worker 执行，不在主请求线程执行。
- 记录镜像投递与执行结果，便于后续查看、告警与比对。
- 使用稳定请求头防止镜像流量再次进入镜像链路。

### 非功能需求

- 主 `/openapi/**` 响应耗时不能等待影子服务执行。
- 镜像投递失败只记录日志和指标，不影响主链路。
- 影子目标必须租户隔离，不能指向生产 endpoint。
- 影子调用有独立超时、重试和并发控制。
- 首版只支持 HTTP 目标，因为当前 `TaskRpcExecutionService` 已经覆盖 HTTP 风格任务实例执行。

## 架构决策

### ADR-001：复用 `sys_application` 表表达影子目标

**状态：** Proposed

**背景：** `sys_application` 已经包含 `app_type`、`endpoint`、`rpc_type`、状态，以及关联的加密/签名配置。影子目标服务从网关视角仍然是一类应用。如果新建 `sys_mirror_target`，会重复 CRUD、缓存、权限和凭证模型。

**决策：** 扩展 `sys_application` 的环境字段，让镜像规则通过 `shadow_target_app_id` 引用影子应用。

**影响：**

- 正向：统一应用注册表，复用 endpoint/RPC/加密/签名配置。
- 正向：现有 `ApplicationData` 缓存和转换流程只需扩展字段。
- 负向：需要校验 `SHADOW` 应用不能被误用为普通生产转换任务目标。
- 负向：管理端必须清晰展示应用环境，降低误配风险。

### ADR-002：镜像通过 MQ 异步 Worker 执行

**状态：** Proposed

**背景：** 流量镜像用于灰度验证、回归、压测和安全分析。影子服务异常不能影响生产调用方。

**决策：** 在 `TransformTaskInstanceCreateApiFilter` 后新增 `TrafficMirrorDispatchApiFilter`，只负责采样和投递 `TrafficMirrorEvent` 到 RabbitMQ。消费者负责执行影子调用，并记录 `TrafficMirrorLogDocument`。

**影响：**

- 正向：主响应链路和影子服务延迟隔离。
- 正向：RabbitMQ 提供缓冲、重试、死信和运维可观测性。
- 负向：镜像执行是最终执行，不是严格实时。
- 负向：Worker 幂等、死信队列和积压告警成为必要运维能力。

## 高层流程

```mermaid
flowchart TD
    A["/openapi 请求"] --> B["1-4 鉴权、解密、Schema 归一化"]
    B --> C["5 TransformTaskInstanceCreateApiFilter"]
    C --> D["5.5 TrafficMirrorDispatchApiFilter"]
    D --> E["RabbitMQ traffic.mirror.exchange"]
    E --> F["TrafficMirrorConsumer"]
    F --> G["影子 sys_application endpoint"]
    F --> H["MongoDB TrafficMirrorLogDocument"]
    D --> I["6 TransformTaskInstanceRpcApiFilter"]
    I --> J["7 运行数据异步持久化"]
    J --> K["8-9 响应处理"]
```

## 文件结构

### 数据库与迁移

- 新建：`data-gateway/sql/feat-traffic-mirror-mysql-ddl.sql`
- 新建：`data-gateway/sql/feat-traffic-mirror-mysql-dml.sql`

### 应用环境扩展

- 修改：`data-gateway/data-gateway-common/src/main/java/org/apollo/gateway/common/entity/ApplicationData.java`
- 修改：`data-gateway/data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/entity/application/Application.java`
- 修改：`data-gateway/data-gateway-server/src/main/java/org/apollo/data/gateway/domain/model/dto/application/ApplicationSaveDTO.java`
- 修改：`data-gateway/data-gateway-server/src/main/java/org/apollo/data/gateway/domain/model/dto/application/ApplicationUpdateDTO.java`
- 修改：`data-gateway/data-gateway-server/src/main/java/org/apollo/data/gateway/domain/model/vo/application/ApplicationVO.java`
- 修改：`data-gateway/data-gateway-server/src/main/java/org/apollo/data/gateway/domain/convert/application/ApplicationConvert.java`
- 修改：`data-gateway/data-gateway-server/src/main/resources/mapper/ApplicationMapper.xml`
- 新建：`data-gateway/data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/enums/ApplicationEnvironmentTypeEnum.java`

### 镜像规则管理

- 新建：`data-gateway/data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/entity/mirror/TrafficMirrorRule.java`
- 新建：`data-gateway/data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/mapper/TrafficMirrorRuleMapper.java`
- 新建：`data-gateway/data-gateway-server/src/main/resources/mapper/TrafficMirrorRuleMapper.xml`
- 新建：`data-gateway/data-gateway-server/src/main/java/org/apollo/data/gateway/domain/repository/mirror/TrafficMirrorRuleRepository.java`
- 新建：`data-gateway/data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/repository/mirror/TrafficMirrorRuleRepositoryImpl.java`
- 新建：`data-gateway/data-gateway-server/src/main/java/org/apollo/data/gateway/application/service/mirror/TrafficMirrorRuleService.java`
- 新建：`data-gateway/data-gateway-server/src/main/java/org/apollo/data/gateway/domain/service/mirror/TrafficMirrorRuleServiceImpl.java`
- 新建：`data-gateway/data-gateway-server/src/main/java/org/apollo/data/gateway/interfaces/controller/mirror/TrafficMirrorRuleController.java`
- 新建：`domain/model/dto/mirror`、`domain/model/vo/mirror`、`domain/convert/mirror` 下对应 DTO、VO、Convert。

### 镜像运行时

- 新建：`data-gateway/data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/mirror/TrafficMirrorEvent.java`
- 新建：`data-gateway/data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/mirror/TrafficMirrorDecision.java`
- 新建：`data-gateway/data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/mirror/TrafficMirrorRuleResolver.java`
- 新建：`data-gateway/data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/mirror/TrafficMirrorEventFactory.java`
- 新建：`data-gateway/data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/mirror/TrafficMirrorHeaderPolicy.java`
- 新建：`data-gateway/data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/message/TrafficMirrorProducer.java`
- 新建：`data-gateway/data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/message/TrafficMirrorConsumer.java`
- 新建：`data-gateway/data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/service/TrafficMirrorExecutionService.java`
- 新建：`data-gateway/data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/entity/mongo/TrafficMirrorLogDocument.java`
- 新建：`data-gateway/data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/repository/mongo/TrafficMirrorLogMongoRepository.java`

### ApiFilter 链路

- 修改：`data-gateway/data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/enums/SortedApiEnum.java`
- 新建：`data-gateway/data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/filter/TrafficMirrorDispatchApiFilter.java`

### 测试

- 新建：`data-gateway/data-gateway-server/src/test/java/org/apollo/data/gateway/domain/service/mirror/TrafficMirrorRuleServiceImplTest.java`
- 新建：`data-gateway/data-gateway-server/src/test/java/org/apollo/data/gateway/infrastructure/framework/mirror/TrafficMirrorEventFactoryTest.java`
- 新建：`data-gateway/data-gateway-server/src/test/java/org/apollo/data/gateway/infrastructure/framework/filter/TrafficMirrorDispatchApiFilterTest.java`
- 新建：`data-gateway/data-gateway-server/src/test/java/org/apollo/data/gateway/infrastructure/framework/service/TrafficMirrorExecutionServiceTest.java`
- 修改：`data-gateway/data-gateway-server/src/test/java/org/apollo/data/gateway/infrastructure/framework/filter/DefaultApiFilterChainTest.java`
- 修改：`data-gateway/data-gateway-server/src/test/java/org/apollo/data/gateway/infrastructure/framework/filter/ApiFilterImplementationArchitectureTest.java`

## 数据模型

### 扩展 `sys_application`

```sql
ALTER TABLE sys_application
    ADD COLUMN environment_type varchar(32) NOT NULL DEFAULT 'PROD' COMMENT '应用环境类型：PROD、SHADOW、TEST、MOCK' AFTER app_type,
    ADD COLUMN mirror_enabled tinyint(1) NOT NULL DEFAULT 0 COMMENT '是否允许作为流量镜像目标：0-否，1-是' AFTER environment_type,
    ADD COLUMN origin_app_id varchar(64) NULL COMMENT '影子/测试/Mock应用关联的生产应用ID' AFTER mirror_enabled;

CREATE INDEX idx_application_env_origin
    ON sys_application (tenant_id, environment_type, origin_app_id, is_delete);
```

### 新增 `sys_traffic_mirror_rule`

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

## 任务 1：新增数据库迁移

**文件：**
- 新建：`data-gateway/sql/feat-traffic-mirror-mysql-ddl.sql`
- 新建：`data-gateway/sql/feat-traffic-mirror-mysql-dml.sql`

- [ ] **步骤 1：创建 DDL 文件**

把“数据模型”章节中的 SQL 写入 `feat-traffic-mirror-mysql-ddl.sql`，文件头格式参考 `feat-basic-mapping-mysql-ddl.sql`。

- [ ] **步骤 2：创建 DML 文件**

创建 `feat-traffic-mirror-mysql-dml.sql`：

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

- [ ] **步骤 3：验证 SQL 引用**

运行：

```bash
rg -n "sys_traffic_mirror_rule|environment_type|mirror_enabled|origin_app_id" data-gateway/sql
```

期望：两个新 SQL 文件中都能检索到对应内容。

## 任务 2：扩展应用模型的环境语义

**文件：**
- 修改：`data-gateway/data-gateway-common/src/main/java/org/apollo/gateway/common/entity/ApplicationData.java`
- 修改：`data-gateway/data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/entity/application/Application.java`
- 修改：`data-gateway/data-gateway-server/src/main/java/org/apollo/data/gateway/domain/model/dto/application/ApplicationSaveDTO.java`
- 修改：`data-gateway/data-gateway-server/src/main/java/org/apollo/data/gateway/domain/model/dto/application/ApplicationUpdateDTO.java`
- 修改：`data-gateway/data-gateway-server/src/main/java/org/apollo/data/gateway/domain/model/vo/application/ApplicationVO.java`
- 修改：`data-gateway/data-gateway-server/src/main/resources/mapper/ApplicationMapper.xml`
- 新建：`data-gateway/data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/enums/ApplicationEnvironmentTypeEnum.java`
- 测试：`data-gateway/data-gateway-server/src/test/java/org/apollo/data/gateway/domain/service/application/ApplicationServiceImplTest.java`

- [ ] **步骤 1：新增环境枚举**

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

- [ ] **步骤 2：给 `Application` 增加字段**

在 `appType` 后增加：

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

- [ ] **步骤 3：同步 DTO、VO 与 `ApplicationData` 字段**

给 `ApplicationData`、`ApplicationSaveDTO`、`ApplicationUpdateDTO`、`ApplicationVO` 增加：

```java
@Schema(description = "应用环境类型：PROD、SHADOW、TEST、MOCK")
private String environmentType;

@Schema(description = "是否允许作为流量镜像目标")
private Boolean mirrorEnabled;

@Schema(description = "影子/测试/Mock应用关联的生产应用ID")
private String originAppId;
```

保存时如果调用方未传值，服务层默认：

```java
environmentType = "PROD";
mirrorEnabled = Boolean.FALSE;
```

- [ ] **步骤 4：更新 `ApplicationMapper.xml` 查询列**

在选择 `ApplicationData` 的 SQL 中补充：

```sql
a.environment_type,
a.mirror_enabled,
a.origin_app_id
```

- [ ] **步骤 5：增加枚举测试**

测试断言：

```java
assertThat(ApplicationEnvironmentTypeEnum.isShadow("SHADOW")).isTrue();
assertThat(ApplicationEnvironmentTypeEnum.isProd("PROD")).isTrue();
assertThat(ApplicationEnvironmentTypeEnum.isShadow("PROD")).isFalse();
```

- [ ] **步骤 6：运行聚焦测试**

```bash
mvn test -pl data-gateway-server -am \
  -Dtest=ApplicationServiceImplTest \
  -Dsurefire.failIfNoSpecifiedTests=false
```

期望：PASS。

## 任务 3：新增镜像规则 CRUD 模型

**文件：**
- 新建镜像规则 Entity、Mapper、Repository、Service、Controller、Convert、DTO、VO。
- 测试：`data-gateway/data-gateway-server/src/test/java/org/apollo/data/gateway/domain/service/mirror/TrafficMirrorRuleServiceImplTest.java`

- [ ] **步骤 1：创建 `TrafficMirrorRule` 实体**

使用 `@TableName("sys_traffic_mirror_rule")`、`@TableId(type = IdType.ASSIGN_ID)`、租户自动填充，并与 DDL 字段一致。

必需 Java 字段：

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

- [ ] **步骤 2：创建 DTO 校验**

`TrafficMirrorRuleSaveDTO` 必须校验：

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

- [ ] **步骤 3：实现服务层应用配对校验**

`TrafficMirrorRuleServiceImpl` 必须拒绝以下错误配置：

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

- [ ] **步骤 4：增加服务测试**

覆盖：

```text
允许 PROD -> SHADOW，且 appType 一致、mirrorEnabled=true
拒绝 PROD -> PROD
拒绝 mirrorEnabled=false 的 SHADOW 应用
拒绝 appType 不一致
拒绝 productionTargetAppId 和 shadowTargetAppId 相同
```

- [ ] **步骤 5：运行聚焦测试**

```bash
mvn test -pl data-gateway-server -am \
  -Dtest=TrafficMirrorRuleServiceImplTest \
  -Dsurefire.failIfNoSpecifiedTests=false
```

期望：PASS。

## 任务 4：运行时解析镜像规则

**文件：**
- 新建：`data-gateway/data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/mirror/TrafficMirrorDecision.java`
- 新建：`data-gateway/data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/mirror/TrafficMirrorRuleResolver.java`
- 测试：`data-gateway/data-gateway-server/src/test/java/org/apollo/data/gateway/infrastructure/framework/mirror/TrafficMirrorRuleResolverTest.java`

- [ ] **步骤 1：创建决策模型**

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

- [ ] **步骤 2：实现优先级**

规则选择顺序：

```text
1. transform_task_id 精确匹配
2. source_api_id 精确匹配
3. source_app_id 精确匹配
4. tenant 级兜底规则
```

同级规则按 `priority ASC, id DESC` 排序。

- [ ] **步骤 3：实现确定性采样**

```java
int bucket = Math.floorMod(Objects.hash(requestId, rule.getId()), 10000);
boolean selected = bucket < rule.getSampleRate();
```

这样同一请求重试时采样结果保持稳定。

- [ ] **步骤 4：运行解析器测试**

```bash
mvn test -pl data-gateway-server -am \
  -Dtest=TrafficMirrorRuleResolverTest \
  -Dsurefire.failIfNoSpecifiedTests=false
```

期望：PASS。

## 任务 5：构建镜像事件与请求头策略

**文件：**
- 新建：`data-gateway/data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/mirror/TrafficMirrorEvent.java`
- 新建：`data-gateway/data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/mirror/TrafficMirrorEventFactory.java`
- 新建：`data-gateway/data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/mirror/TrafficMirrorHeaderPolicy.java`
- 测试：`data-gateway/data-gateway-server/src/test/java/org/apollo/data/gateway/infrastructure/framework/mirror/TrafficMirrorEventFactoryTest.java`

- [ ] **步骤 1：创建事件模型**

必需字段：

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

- [ ] **步骤 2：增加镜像请求头**

`TrafficMirrorHeaderPolicy` 必须固定添加：

```java
headers.put("X-Gateway-Mirror", "true");
headers.put("X-Gateway-Mirror-Id", mirrorId);
headers.put("X-Origin-Trace-Id", traceId);
```

必须移除：

```java
Authorization
Cookie
Set-Cookie
X-App-Secret
```

- [ ] **步骤 3：根据影子应用和目标 API 构建 URL**

```java
String requestUrl = shadowApplicationData.getEndpoint() + targetApiData.getApiPath();
```

如果 `endpoint` 以 `/` 结尾且 `apiPath` 以 `/` 开头，只保留一个 `/`。

- [ ] **步骤 4：选择请求体**

首版支持：

```text
MAPPED_BODY -> TaskRpcRequest.getEffectiveBody()
ORIGINAL_DECRYPT -> exchange attributes 中的原始解密请求体
```

默认使用 `MAPPED_BODY`。

- [ ] **步骤 5：运行事件工厂测试**

```bash
mvn test -pl data-gateway-server -am \
  -Dtest=TrafficMirrorEventFactoryTest \
  -Dsurefire.failIfNoSpecifiedTests=false
```

期望：PASS。

## 任务 6：新增 RabbitMQ 生产者和消费者

**文件：**
- 新建：`data-gateway/data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/message/TrafficMirrorProducer.java`
- 新建：`data-gateway/data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/message/TrafficMirrorConsumer.java`
- 新建：`data-gateway/data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/message/TrafficMirrorMessage.java`
- 如项目集中配置交换机/队列，修改对应 RabbitMQ 配置文件。
- 测试：`data-gateway/data-gateway-server/src/test/java/org/apollo/data/gateway/infrastructure/framework/message/TrafficMirrorProducerConsumerTest.java`

- [ ] **步骤 1：定义路由名**

```java
public static final String TRAFFIC_MIRROR_EXCHANGE = "traffic.mirror.exchange";
public static final String TRAFFIC_MIRROR_QUEUE = "traffic.mirror.queue";
public static final String TRAFFIC_MIRROR_ROUTING_KEY = "traffic.mirror.dispatch";
public static final String TRAFFIC_MIRROR_DLQ = "traffic.mirror.dlq";
```

- [ ] **步骤 2：实现生产者 fire-and-forget 契约**

生产者方法：

```java
public Mono<Void> sendAsync(TrafficMirrorEvent event, Map<String, Object> contextMap)
```

调用方只订阅并记录错误，不能阻塞主链路。

- [ ] **步骤 3：实现消费者**

消费者流程：

```text
1. 反序列化 TrafficMirrorEvent
2. 调用 TrafficMirrorExecutionService.execute(event)
3. 将成功/失败写入 TrafficMirrorLogDocument
4. 不可恢复的消息错误进入 DLQ
```

- [ ] **步骤 4：运行消息测试**

```bash
mvn test -pl data-gateway-server -am \
  -Dtest=TrafficMirrorProducerConsumerTest \
  -Dsurefire.failIfNoSpecifiedTests=false
```

期望：PASS。

## 任务 7：把镜像投递过滤器插入 ApiFilter 链路

**文件：**
- 修改：`data-gateway/data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/enums/SortedApiEnum.java`
- 新建：`data-gateway/data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/filter/TrafficMirrorDispatchApiFilter.java`
- 测试：`data-gateway/data-gateway-server/src/test/java/org/apollo/data/gateway/infrastructure/framework/filter/TrafficMirrorDispatchApiFilterTest.java`
- 修改：`data-gateway/data-gateway-server/src/test/java/org/apollo/data/gateway/infrastructure/framework/filter/DefaultApiFilterChainTest.java`

- [ ] **步骤 1：增加排序枚举**

放在 `TRANSFORM_TASK_INSTANCE_CREATE_FILTER` 之后、`TRANSFORM_TASK_INSTANCE_RPC_FILTER` 之前：

```java
TRAFFIC_MIRROR_DISPATCH_FILTER(Integer.MIN_VALUE + 5, "流量镜像投递过滤器"),
TRANSFORM_TASK_INSTANCE_RPC_FILTER(Integer.MIN_VALUE + 6, "数据转换任务实例RPC请求过滤器"),
TRANSFORM_TASK_INSTANCE_PERSIST_FILTER(Integer.MIN_VALUE + 7, "数据转换任务实例持久化过滤器"),
TRANSFORM_TASK_INSTANCE_RPC_RESPONSE_DATA_FILTER(Integer.MIN_VALUE + 8, "数据转换任务实例RPC响应数据过滤器"),
```

- [ ] **步骤 2：实现过滤器行为**

过滤器契约：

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

`isMirrorRequest` 在请求头 `X-Gateway-Mirror` 为 `true` 时返回 true。

- [ ] **步骤 3：增加测试**

覆盖：

```text
无匹配规则时继续执行链路
producer 失败时继续执行链路
X-Gateway-Mirror=true 时跳过镜像
镜像过滤器排序在 RPC 过滤器之前
```

- [ ] **步骤 4：运行过滤器测试**

```bash
mvn test -pl data-gateway-server -am \
  -Dtest=TrafficMirrorDispatchApiFilterTest,DefaultApiFilterChainTest \
  -Dsurefire.failIfNoSpecifiedTests=false
```

期望：PASS。

## 任务 8：执行影子请求并持久化镜像日志

**文件：**
- 新建：`data-gateway/data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/service/TrafficMirrorExecutionService.java`
- 新建：`data-gateway/data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/entity/mongo/TrafficMirrorLogDocument.java`
- 新建：`data-gateway/data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/repository/mongo/TrafficMirrorLogMongoRepository.java`
- 测试：`data-gateway/data-gateway-server/src/test/java/org/apollo/data/gateway/infrastructure/framework/service/TrafficMirrorExecutionServiceTest.java`

- [ ] **步骤 1：创建 Mongo 文档**

字段：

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

- [ ] **步骤 2：实现执行服务**

复用 `TaskRpcExecutionService` 中的 `DataSourceFactory` 和 `RpcExecutor` 思路，但入参来自 `TrafficMirrorEvent`，不是 `TransformTaskInstanceDocument`。

影子执行必须：

```text
1. 使用 event.rpcType
2. 使用 event.requestUrl
3. 使用 event.requestMethod
4. 使用 event.headers 和 event.body
5. 应用 timeoutMs
6. 记录成功/失败到 TrafficMirrorLogDocument
```

- [ ] **步骤 3：确保不影响主响应**

禁止把影子响应写入：

```text
GATEWAY_CURRENT_CLIENT_RESPONSE_ATTR
GATEWAY_CURRENT_TASK_LOG_LIST
GATEWAY_CURRENT_TRANSFORM_TASK_INSTANCE_LIST
```

- [ ] **步骤 4：运行执行服务测试**

```bash
mvn test -pl data-gateway-server -am \
  -Dtest=TrafficMirrorExecutionServiceTest \
  -Dsurefire.failIfNoSpecifiedTests=false
```

期望：PASS。

## 任务 9：增加架构守护测试

**文件：**
- 修改：`data-gateway/data-gateway-server/src/test/java/org/apollo/data/gateway/infrastructure/framework/filter/ApiFilterImplementationArchitectureTest.java`

- [ ] **步骤 1：禁止镜像过滤器阻塞调用**

断言 `TrafficMirrorDispatchApiFilter` 不包含：

```text
.block(
blockOptional(
toFuture().get
HttpServletRequest
```

- [ ] **步骤 2：禁止过滤器同步执行影子调用**

断言 `TrafficMirrorDispatchApiFilter` 不依赖：

```text
TrafficMirrorExecutionService
TaskRpcExecutionService
```

过滤器只依赖 resolver、event factory 和 producer。

- [ ] **步骤 3：运行架构测试**

```bash
mvn test -pl data-gateway-server -am \
  -Dtest=ApiFilterImplementationArchitectureTest \
  -Dsurefire.failIfNoSpecifiedTests=false
```

期望：PASS。

## 任务 10：更新文档

**文件：**
- 修改：`data-gateway/README.md`
- 修改：`data-gateway/docs/operations/api-filter-data-exchange-flow.md`

- [ ] **步骤 1：更新 ApiFilter 顺序表**

新增一行：

```markdown
| 6 | `TrafficMirrorDispatchApiFilter` | 按镜像规则采样并异步投递影子流量，失败只记录日志，不影响主链路 |
```

并重新编号后续 RPC、持久化、响应处理过滤器。

- [ ] **步骤 2：补充应用环境规则**

新增说明：

```markdown
影子目标服务复用 `sys_application`。生产目标应用使用 `environment_type = PROD`；影子目标应用使用 `environment_type = SHADOW`、`mirror_enabled = true`，并通过 `origin_app_id` 关联生产应用。镜像规则使用 `shadow_target_app_id` 引用影子应用，不创建新的转换任务。
```

- [ ] **步骤 3：补充安全约束**

新增说明：

```markdown
流量镜像默认通过 RabbitMQ 异步投递。影子调用不会影响主链路响应，不会覆盖主任务日志，不会写入主响应上下文。所有镜像请求都携带 `X-Gateway-Mirror: true`，用于防止影子流量再次进入镜像链路。
```

- [ ] **步骤 4：验证文档引用**

```bash
rg -n "TrafficMirrorDispatchApiFilter|environment_type|shadow_target_app_id|X-Gateway-Mirror" data-gateway/README.md data-gateway/docs/operations/api-filter-data-exchange-flow.md
```

期望：全部关键术语都能检索到。

## 最终验证

运行：

```bash
mvn test -pl data-gateway-server -am \
  -Dtest=TrafficMirrorRuleServiceImplTest,TrafficMirrorRuleResolverTest,TrafficMirrorEventFactoryTest,TrafficMirrorDispatchApiFilterTest,TrafficMirrorExecutionServiceTest,DefaultApiFilterChainTest,ApiFilterImplementationArchitectureTest \
  -Dsurefire.failIfNoSpecifiedTests=false
```

期望：PASS。

再运行更宽的编译/测试检查：

```bash
mvn test -pl data-gateway-server -am \
  -Dsurefire.failIfNoSpecifiedTests=false
```

期望：PASS。如果本地 Nacos/profile 配置导致 Spring 上下文启动失败，需要记录具体失败的 profile 或配置 URI，并以前面的聚焦测试作为本次验收门槛。

## 上线计划

- 先执行数据库迁移，将现有应用默认设为 `environment_type = PROD`。
- 为一个低风险目标服务创建影子应用。
- 创建一条禁用状态的镜像规则，`sample_rate = 0`。
- 启用规则并设置 `sample_rate = 100`（1%），验证镜像日志。
- 错误率和延迟稳定后提升到 `sample_rate = 1000`（10%）。
- 影子执行稳定后再启用响应比对。

## 风险与缓解

| 风险 | 影响 | 缓解 |
|------|------|------|
| 影子应用指向生产 endpoint | 产生生产副作用 | 服务层校验 `environment_type = SHADOW`、`mirror_enabled = true`，并增加 endpoint allowlist |
| 镜像回环 | 消息风暴 | 请求头 `X-Gateway-Mirror=true` 时跳过镜像 |
| MQ 不可用 | 镜像丢失 | producer 记录错误并继续主链路，指标告警 producer 失败 |
| 影子服务过慢 | Worker 积压 | consumer 超时、并发限制、DLQ、队列深度告警 |
| 敏感请求头泄露 | 安全事故 | 请求头白名单，并显式移除鉴权、cookie、secret 类头 |
| 应用类型不一致 | 比对无意义 | 规则保存时拒绝 `production.appType != shadow.appType` |

## 待评审点

- 非生产部署中，是否允许 `TEST` 应用作为镜像目标。本文默认只允许 `SHADOW`。
- `SHADOW` 应用是否必须填写 `origin_app_id`。本文默认镜像能力开启时必须填写。
- 响应比对是否放入首版。本文默认首版先记录原始响应，字段级 diff 另起计划。

