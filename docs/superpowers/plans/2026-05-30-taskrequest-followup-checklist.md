# TaskRequest 后续待办清单实施计划

> **给后续执行 Agent 的要求：** 实施本计划时优先使用 `superpowers:subagent-driven-development`，或使用 `superpowers:executing-plans` 按任务逐项推进。所有步骤使用 checkbox (`- [ ]`) 语法便于跟踪。

**目标：** 在 ApiFilter Mono 迁移之后，继续收敛 `TaskRequest`、`RequestBodyData`、RPC payload 和运行数据记录的剩余风险。

**架构方向：** CRUD 和后台管理接口继续保持 Spring MVC；`/openapi/**` 热点链路继续围绕 `TaskRequest` 角色语义、`RequestBodyDataResolver` 转换边界、RabbitMQ 异步持久化做小步加固。避免大范围重构，每个任务都要保持现有响应语义，并补充聚焦测试。

**技术栈：** Java 21、Spring Boot 3.5.x、Reactor `Mono`、MyBatis Plus、MongoDB、RabbitMQ、WebClient、JUnit 5、Mockito、AssertJ。

---

## 文件范围

- 修改：`data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/entity/TaskRequest.java`
  - 维护 `ORIGINAL`、`ORIGINAL_DECRYPT`、`BODY`、`RE_ENCRYPT` 和 effective body 语义。
- 修改：`data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/executor/AbstractDataTransformExecutor.java`
  - 提供 `TaskRequest` 构建公共 helper。
- 修改：`data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/executor/DataTransformRequestExecutor.java`
  - 负责带字段映射和 Schema 处理的目标请求构建。
- 修改：`data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/resolver/processor/FieldGetValueProcessor.java`
  - 从环境变量、转换任务、请求参数中解析请求结构字段值。
- 修改：`data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/service/TaskRpcExecutionService.java`
  - 准备目标 RPC payload，并执行目标调用。
- 修改：`data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/datasource/HttpRpcExecutor.java`
  - 使用 WebClient 发送请求，并处理 GET/DELETE 参数或请求体。
- 修改：`data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/resolver/GeneralDataSchemaDefinitionResolver.java`
  - 构建目标请求结构，并加载目标应用环境变量。
- 测试：`data-gateway-server/src/test/java/org/apollo/data/gateway/infrastructure/framework/executor/DataTransformDefaultExecutorRequestBodyTest.java`
- 测试：`data-gateway-server/src/test/java/org/apollo/data/gateway/infrastructure/framework/executor/DataTransformRequestExecutorTest.java`
- 测试：`data-gateway-server/src/test/java/org/apollo/data/gateway/infrastructure/framework/resolver/processor/FieldGetValueProcessorTest.java`
- 测试：`data-gateway-server/src/test/java/org/apollo/data/gateway/infrastructure/framework/service/TaskRpcExecutionServiceTest.java`
- 测试：`data-gateway-server/src/test/java/org/apollo/data/gateway/infrastructure/framework/datasource/HttpRpcExecutorTest.java`
- 测试：`data-gateway-server/src/test/java/org/apollo/data/gateway/infrastructure/framework/resolver/GeneralDataSchemaDefinitionResolverStructuredInputTest.java`

---

## P0：锁定 TaskRequest 语义

### 任务 1：补充 DataTransformRequestExecutor 的源解密 body 回归测试

**风险：** `DataTransformRequestExecutor` 应该把完整源解密 body 保留在 `ORIGINAL_DECRYPT`，同时让 `BODY` 继续表示映射后的目标请求体。公共 helper 已经修复，但 request-transform executor 需要自己的回归测试。

- [x] **步骤 1：创建或扩展测试**

在 `data-gateway-server/src/test/java/org/apollo/data/gateway/infrastructure/framework/executor/DataTransformRequestExecutorTest.java` 增加测试，构造以下输入：

```java
RequestBodyData sourceBody = RequestBodyDataResolver.of(Map.of("id", "u-1"), SchemaFieldTypeEnum.JSON);
Request sourceRequest = new Request();
sourceRequest.setBody(sourceBody);

DefaultServerApiDataExchange exchange = new DefaultServerApiDataExchange(
        new RequestDataParam().setParam("raw-encrypted-param"), null, null);
exchange.getAttributes().put(GatewayConstant.GATEWAY_SOURCE_REQUEST_DATA, sourceRequest);
exchange.getAttributes().put(GatewayConstant.GATEWAY_SOURCE_REQUEST_DATA_DECRYPT_BODY,
        Map.of("dataInfo", Map.of("id", "u-1"), "timestamp", "2026-05-30"));
```

断言：

```java
assertThat(taskRequest.getBody(TaskBodyRoleEnum.ORIGINAL_DECRYPT).getBody())
        .isEqualTo(Map.of("dataInfo", Map.of("id", "u-1"), "timestamp", "2026-05-30"));
assertThat(taskRequest.getBody(TaskBodyRoleEnum.BODY).getBody())
        .isEqualTo(Map.of("targetId", "u-1"));
```

- [x] **步骤 2：运行聚焦测试**

```bash
mvn test -pl data-gateway-server -am -Dtest=DataTransformRequestExecutorTest -Dsurefire.failIfNoSpecifiedTests=false
```

预期：PASS。

- [x] **步骤 3：运行相关回归测试**

```bash
mvn test -pl data-gateway-server -am -Dtest=DataTransformDefaultExecutorRequestBodyTest,FieldGetValueProcessorTest,RequestBodyDataResolverTest,RequestDataMappingApiFilterTest,GeneralDataSchemaDefinitionResolverStructuredInputTest -Dsurefire.failIfNoSpecifiedTests=false
```

预期：PASS。

### 任务 2：明确并文档化 `transform_task` 字段语义

**风险：** `FieldGetValueProcessor.TRANSFORM_TASK_VALUE_PROCESSOR` 当前忽略 `fieldName`，直接返回整个 effective body。只有当 `datasource=transform_task` 的含义是“把目标请求体整体放到该字段”时，这个行为才是正确的。

- [x] **步骤 1：补充 JavaDoc**

在 `TRANSFORM_TASK_VALUE_PROCESSOR` 上方增加注释：

```java
/**
 * 转换任务字段获取处理器。
 * 当前 datasource=transform_task 表示取 TaskRequest 的最终请求体整体：
 * 优先 RE_ENCRYPT，否则 BODY。fieldName 仅用于 schema 字段定位，不用于从 body 中取子字段。
 */
```

- [x] **步骤 2：补充忽略 fieldName 的回归测试**

在 `FieldGetValueProcessorTest` 增加：

```java
@Test
void transformTaskValueProcessorTreatsFieldNameAsSchemaTargetOnly() {
    TaskRequest request = new TaskRequest();
    request.setBody(TaskBodyRoleEnum.BODY, body(SchemaFieldTypeEnum.JSON, Map.of("id", "u-1")));

    Object result = FieldGetValueProcessor.TRANSFORM_TASK_VALUE_PROCESSOR.process("anySchemaField", request);

    assertThat(result).isEqualTo("{\"id\":\"u-1\"}");
}
```

- [x] **步骤 3：运行聚焦测试**

```bash
mvn test -pl data-gateway-server -am -Dtest=FieldGetValueProcessorTest -Dsurefire.failIfNoSpecifiedTests=false
```

预期：PASS。

### 任务 3：确认 TaskRequest 没有作为跨进程 wire contract 直接序列化

**风险：** `TaskRequest` 现在会同步父类 `Request.body` 和 role `BODY`。如果未来直接序列化 `TaskRequest`，可能同时出现 `body` 和 `bodies`，造成字段重复或语义歧义。

- [x] **步骤 1：静态搜索**

```bash
rg -n "TaskRequest|GATEWAY_TARGET_REQUEST_DATA_LIST|toJson\\(.*taskRequest|convertAndSend\\(.*TaskRequest" data-gateway-server/src/main/java data-gateway-server/src/test/java -g '*.java'
```

预期：`TaskRequest` 只保存在 exchange attributes 中，用于运行时处理，不直接投 RabbitMQ 或直接持久化。

- [x] **步骤 2：如果发现直接序列化，新增专用 DTO**

执行结果：未发现直接序列化 `TaskRequest` 的路径，因此不需要新增 DTO。

候选 DTO：

```java
public record TaskRequestSnapshot(
        String taskId,
        String requestUrl,
        String requestMethod,
        Map<String, String> headers,
        RequestBodyData effectiveBody) {
}
```

- [x] **步骤 3：运行 diff 检查**

```bash
git diff --check
```

预期：无输出。

---

## P1：稳定 RPC Payload 构建

### 任务 4：引入 RpcRequestPayload，保留 body 形态

**风险：** `TaskRpcExecutionService.prepareRpcRequest(...)` 当前把 `targetData` 固定解析为 `Map<String,Object>`。这对 JSON 数组、标量 JSON、加密字符串、未来表单 body 都不够稳。

- [x] **步骤 1：在 `TaskRpcExecutionServiceTest` 增加失败用例**

覆盖：

```java
// JSON object 保持现有行为
instance.setTargetData("{\"id\":\"u-1\"}");

// JSON array 不应在准备请求阶段报错
instance.setTargetData("[{\"id\":\"u-1\"}]");

// 加密字符串在 request format 表示 string/encrypted 时，应作为原始 body 传递
instance.setTargetData("\"cipher-text\"");
```

- [x] **步骤 2：增加 payload 载体**

先在 `TaskRpcExecutionService` 内部增加：

```java
private record PreparedRpcRequest(Map<String, String> headerMap, Object payload) {
}
```

- [x] **步骤 3：谨慎评估是否修改 RpcExecutor 接口**

执行结果：保留原 `Map<String,Object>` 方法兼容存量调用，新增 `Object payload` 重载用于 JSON 数组、字符串、标量 body；`HttpRpcExecutor` 支持 Map/List/String payload。

- [x] **步骤 4：运行测试**

```bash
mvn test -pl data-gateway-server -am -Dtest=TaskRpcExecutionServiceTest,HttpRpcExecutorTest -Dsurefire.failIfNoSpecifiedTests=false
```

预期：PASS。

### 任务 5：检查 GET/DELETE Query 参数编码

**风险：** `HttpRpcExecutor.appendQueryParams(...)` 先手动编码 value，再交给 `UrlBuilder`，可能对空格、`%`、`+`、中文字符产生双重编码。

- [x] **步骤 1：在 `HttpRpcExecutorTest` 增加编码测试**

覆盖：

```java
Map<String, Object> params = Map.of(
        "name", "张三",
        "keyword", "a b",
        "encoded", "a%20b"
);
```

预期 URI 只编码一次。

- [x] **步骤 2：如果测试暴露双重编码，修复 `appendQueryParams`**

优先把原始值交给 `UrlBuilder`：

```java
params.forEach((key, value) -> urlBuilder.addQuery(key, String.valueOf(value)));
```

- [x] **步骤 3：运行聚焦测试**

```bash
mvn test -pl data-gateway-server -am -Dtest=HttpRpcExecutorTest -Dsurefire.failIfNoSpecifiedTests=false
```

预期：PASS。

### 任务 6：让 HttpCommandType 支持大小写不敏感解析

**风险：** DB 或配置中如果出现 `post`，当前 `HttpCommandType.get(...)` 会返回 `null`。

- [x] **步骤 1：增加 enum 测试**

```java
assertThat(HttpCommandType.get("post")).isEqualTo(HttpCommandType.POST);
assertThat(HttpCommandType.get("POST")).isEqualTo(HttpCommandType.POST);
assertThat(HttpCommandType.get(null)).isNull();
```

- [x] **步骤 2：实现大小写不敏感解析**

```java
if (name == null) {
    return null;
}
for (HttpCommandType value : values()) {
    if (value.name().equalsIgnoreCase(name)) {
        return value;
    }
}
return null;
```

- [x] **步骤 3：运行聚焦测试**

```bash
mvn test -pl data-gateway-server -am -Dtest=HttpCommandTypeTest,TaskRpcExecutionServiceTest -Dsurefire.failIfNoSpecifiedTests=false
```

预期：PASS。

---

## P1：运行记录与敏感数据

### 任务 7：定义运行数据脱敏边界

**风险：** `sourceDecryptData` 现在更准确，可能记录完整源明文数据，也就可能暴露更多敏感字段。

- [x] **步骤 1：确认写入 Mongo 运行文档的字段**

```bash
rg -n "setSourceDecryptData|setTargetDecryptData|setTargetData|setSourceData|TransformTaskInstanceDocument" data-gateway-server/src/main/java -g '*.java'
```

- [x] **步骤 2：确认策略后新增脱敏 helper**

候选 helper：

```java
public final class RuntimeDataMasker {
    private static final Set<String> SENSITIVE_KEYS = Set.of("password", "token", "secret", "idCard", "phone");

    private RuntimeDataMasker() {
    }

    public static Object mask(Object value) {
        // 递归处理 Map/List，根据 key 脱敏
    }
}
```

- [x] **步骤 3：补充嵌套 Map 和数组测试**

```bash
mvn test -pl data-gateway-server -am -Dtest=RuntimeDataMaskerTest,DataTransformDefaultExecutorRequestBodyTest -Dsurefire.failIfNoSpecifiedTests=false
```

预期：PASS。

### 任务 8：增加运行数据体积保护

**风险：** 完整源解密数据可能增大 Mongo 文档。

- [x] **步骤 1：确定最大序列化长度**

建议第一版限制：每个运行 body 字段 `64 KB`。

- [x] **步骤 2：增加截断 helper**

候选行为：

```java
if (json.length() > maxLength) {
    return json.substring(0, maxLength) + "...[truncated]";
}
```

- [x] **步骤 3：补充测试**

```bash
mvn test -pl data-gateway-server -am -Dtest=RuntimeDataSizeGuardTest,TaskRuntimeDataProducerConsumerTest -Dsurefire.failIfNoSpecifiedTests=false
```

预期：PASS。

---

## P2：减少剩余阻塞与重复查询

### 任务 9：按请求缓存环境变量

**风险：** `GeneralDataSchemaDefinitionResolver.resolver2RequestStructureData(...)` 会按目标应用加载环境变量。一个请求中多个转换任务指向同一目标应用时，可能重复查询。

- [x] **步骤 1：增加 exchange-scoped cache 常量**

在 `GatewayConstant` 增加：

```java
public static final String GATEWAY_TARGET_ENVIRONMENT_VARIABLE_CACHE = "gateway_target_environment_variable_cache";
```

- [x] **步骤 2：向 resolver 传递 exchange 或 cache**

优先避免扩大 `DataSchemaDefinitionResolver` 接口。如果必须改签名，要同步更新所有调用方和测试。

- [x] **步骤 3：测试重复目标应用只查一次**

使用 mock 的 `EnvironmentVariableRepository`，验证同一 targetAppId 重复解析时 `listByAppId(targetAppId)` 只调用一次。

```bash
mvn test -pl data-gateway-server -am -Dtest=GeneralDataSchemaDefinitionResolverStructuredInputTest -Dsurefire.failIfNoSpecifiedTests=false
```

预期：PASS。

### 任务 10：重新评估 Schema cache key

**风险：** Schema cache 当前使用 `hashCode#length`，碰撞概率低但不是零。

- [x] **步骤 1：增加碰撞相关单元测试**

如果能低成本构造 hash 碰撞，增加两个不同 schema 的碰撞测试；如果不能，则在测试或注释中说明。

- [x] **步骤 2：必要时替换为稳定 digest**

候选：

```java
private String schemaCacheKey(String schemaDefinition) {
    return DigestUtil.sha256Hex(schemaDefinition);
}
```

- [x] **步骤 3：运行 resolver 测试**

```bash
mvn test -pl data-gateway-server -am -Dtest=GeneralDataSchemaDefinitionResolverStructuredInputTest,RequestBodyDataResolverTest -Dsurefire.failIfNoSpecifiedTests=false
```

预期：PASS。

---

## P2：并发结果准确性

### 任务 11：断言批量执行结果 key 唯一

**风险：** `BatchTaskExecutionResult` 当前按 `taskId` 聚合。一个批次内如果出现重复 taskId，会覆盖结果。

- [x] **步骤 1：在 `BatchTaskExecutionServiceTest` 增加测试**

构造两个相同 `taskId` 的 task instance，并显式断言行为：

```java
assertThatThrownBy(() -> service.validateUniqueTaskIds(instances))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("重复 taskId");
```

- [x] **步骤 2：执行前增加唯一性校验**

在 `executeBatch(...)` 的 `Flux.fromIterable(instances)` 之前调用：

```java
validateUniqueTaskIds(instances);
```

- [x] **步骤 3：运行聚焦测试**

```bash
mvn test -pl data-gateway-server -am -Dtest=BatchTaskExecutionServiceTest,TransformTaskInstanceRpcResponseHandleApiFilterTest -Dsurefire.failIfNoSpecifiedTests=false
```

预期：PASS。

### 任务 12：补充响应匹配回归测试

**风险：** `TransformTaskInstanceRpcResponseHandleApiFilter` 按 `taskId` 关联 request/response。只有批次内 taskId 唯一时才安全。

- [x] **步骤 1：增加响应匹配测试**

构造两个 `TaskRequest` 和两个 `TaskResponseData`，使用不同 taskId，断言每个 response 都映射到正确的 transform task。

- [x] **步骤 2：运行聚焦测试**

```bash
mvn test -pl data-gateway-server -am -Dtest=TransformTaskInstanceRpcResponseHandleApiFilterTest,BatchTaskExecutionServiceTest -Dsurefire.failIfNoSpecifiedTests=false
```

预期：PASS。

---

## P3：文档与保护测试

### 任务 13：文档化 TaskRequest body role 语义

**风险：** 后续修改可能把 `ORIGINAL_DECRYPT` 和 `BODY` 再次混用。

- [x] **步骤 1：更新 `AGENTS.md` 和 `CLAUDE.md`（如果存在）**

增加：

```markdown
### TaskRequest Body Role Semantics

- `ORIGINAL`: raw encrypted source request param string.
- `ORIGINAL_DECRYPT`: complete decrypted source request body before target mapping.
- `BODY`: target request body after schema and field mapping.
- `RE_ENCRYPT`: encrypted target request body, used as effective body when present.
- Use `TaskRequest.getEffectiveBody()` when building final target request structures.
```

- [x] **步骤 2：运行文档 grep**

```bash
rg -n "TaskRequest Body Role|ORIGINAL_DECRYPT|RE_ENCRYPT|getEffectiveBody" AGENTS.md CLAUDE.md docs -g '*.md'
```

预期：文档中能搜到 role 语义。

### 任务 14：保持架构保护测试更新

**风险：** 后续新增 ApiFilter 时，可能重新引入 `.block()` 或旧的上下文 blocking helper。

- [x] **步骤 1：复查架构测试覆盖**

```bash
sed -n '1,220p' data-gateway-server/src/test/java/org/apollo/data/gateway/infrastructure/framework/filter/ApiFilterImplementationArchitectureTest.java
```

- [x] **步骤 2：如果出现新的禁用 API，补充检查**

示例：

```java
assertThat(source).doesNotContain(".block()");
assertThat(source).doesNotContain("ReactorRequestContextHolder.fromCallable");
assertThat(source).doesNotContain("ReactorRequestContextHolder.fromRunnable");
```

- [x] **步骤 3：运行架构测试**

```bash
mvn test -pl data-gateway-server -am -Dtest=ApiFilterImplementationArchitectureTest,DefaultApiFilterChainTest -Dsurefire.failIfNoSpecifiedTests=false
```

预期：PASS。

---

## 最终验证

- [x] 运行主回归测试：

```bash
mvn test -pl data-gateway-server -am -Dtest=DefaultApiFilterChainTest,ApiFilterImplementationArchitectureTest,ReactiveResponseResultInterceptorTest,ServerRequestLogInterceptorTest,TaskRuntimeDataProducerConsumerTest,BatchTaskExecutionServiceTest,DataMappingRequestResolverStructuredInputTest,RequestBodyDataResolverTest,GeneralDataSchemaDefinitionResolverStructuredInputTest,FieldGetValueProcessorTest,RpcResponseTest,TaskRpcExecutionServiceTest,RequestDataDecryptApiFilterTest,RequestDataMappingApiFilterTest,DataTransformDefaultExecutorRequestBodyTest -Dsurefire.failIfNoSpecifiedTests=false
```

预期：PASS。

- [ ] 运行静态检查：

```bash
rg -n "RequestBodyDataUtils|framework\\.utils\\.RequestBodyDataResolver|\\.block\\(\\)|ReactorRequestContextHolder\\.fromCallable|ReactorRequestContextHolder\\.fromRunnable" data-gateway-server/src/main/java data-gateway-server/src/test/java -g '*.java'
git diff --check
```

预期：没有旧 `RequestBodyDataUtils`；ApiFilter 实现中没有禁用的阻塞 helper；没有空白格式错误。

执行说明：`git diff --check` 已通过；`src/main/java` 中未命中旧 `RequestBodyDataUtils`、旧 `framework.utils.RequestBodyDataResolver` 和旧 Reactor context blocking helper。原始宽泛 `rg` 命令会命中测试里的 `.block()`、架构测试自身的字符串常量，以及存量后台 `TaskInstanceExecuteServiceImpl` 同步执行路径，因此该静态检查项暂不整体勾选。

---

## 执行选项

1. **内联执行**：先执行 P0，完成后做检查点。
2. **批量执行**：一起执行 P0 + P1，然后运行主回归测试。
3. **仅保留计划**：把本文件作为后续 backlog，稍后再实施。
