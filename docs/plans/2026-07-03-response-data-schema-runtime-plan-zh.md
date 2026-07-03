# 响应真实数据结构解析改造计划

## 背景

当前 A -> B 转换链路中，目标接口响应处理已经拆出了 `responseResultRuleSchema`：

```text
目标接口原始响应
  -> responseResultRuleSchema
  -> R.result
  -> TaskResponseData.data
```

`responseResultRuleSchema` 的职责是解析目标接口响应包，例如从 `code/message/data` 中识别调用是否成功、错误码、错误信息以及真实业务数据字段。

但在后续响应字段映射前，系统缺少对 `TaskResponseData.data` 的结构解析。当前 `TransformTaskInstanceRpcResponseHandleApiFilter` 在调用 `transformResponse(...)` 前，直接把 `taskResponseData.getData()` 交给 `DataTransformExecutor`：

```text
TaskResponseData.data
  -> DataTransformExecutor.transformResponse(...)
```

这会导致一个问题：如果目标接口真实业务数据本身还有结构约束，例如 `data` 是对象、数组或嵌套对象，字段映射只能依赖运行时原始数据形态，无法先按目标 API 配置的响应数据结构做归一化、校验和类型整理。

## 核心结论

`responseResultRuleSchema` 不应改名为“响应结构解析”，它仍然是 **响应结果规则**。

应新增一类定义：**响应结构解析**，用于描述 `responseResultRuleSchema` 解析出的真实业务数据结构。

三类配置的边界如下：

| 配置 | 归属 | 职责 |
| --- | --- | --- |
| `requestDataSchema` | 源接口 `sys_api` | 请求结构解析：从源请求中解析真实业务请求数据 |
| `responseResultRuleSchema` | 目标接口 `sys_api` | 响应结果规则：从目标响应包中识别成功状态、错误信息和真实业务数据字段 |
| `responseDataSchema` | 目标接口 `sys_api` | 响应结构解析：解析真实业务响应数据 `TaskResponseData.data` 的内部结构 |

## 目标链路

改造后的目标响应处理链路：

```text
TaskRpcExecutionService
  -> resolveResponseResult(responseResultRuleSchema, rpcResponse.bodyMap())
  -> TaskResponseData.data = R.result

TransformTaskInstanceRpcResponseHandleApiFilter
  -> 判断 TaskResponseData.data 是否为空
  -> 如目标响应加密，先解密
  -> 如 responseDataSchema 为空，直接进入 transformResponse
  -> 如 responseDataSchema 不为空，先执行响应结构解析
  -> DataTransformExecutor.transformResponse(...)
  -> 如配置响应重加密，执行加密
```

简化表达：

```text
响应结果规则负责“data 在哪”
响应结构解析负责“data 长什么样”
字段映射负责“data 怎么映射给源接口响应”
```

## 字段设计

### sys_api

最终字段：

```text
request_data_schema
response_data_schema
```

Java 字段：

```java
private String requestDataSchema;
private String responseDataSchema;
```

页面名称：

```text
请求结构解析
响应结构解析
```

字段含义：

> 源接口真实业务请求数据结构定义。该结构作用于源请求数据，未配置时默认使用完整源请求数据；配置后从源请求中解析出指定业务数据节点，供后续目标入参组装和字段映射使用。

> 目标接口真实业务响应数据结构定义。该结构作用于 `responseResultRuleSchema` 解析出的 `R.result` / `TaskResponseData.data`，用于在响应字段映射前完成数据结构归一化。

两个字段均为非必填：

```text
requestDataSchema 为空：默认使用完整源请求数据
responseDataSchema 为空：默认使用完整 TaskResponseData.data
```

### ApiData

`org.apollo.gateway.common.entity.ApiData` 需要同步新增：

```java
private String requestDataSchema;
private String responseDataSchema;
```

原因：ApiFilter 运行时通过 `ApiData` 获取接口配置，请求结构解析和响应结构解析都应从接口配置中读取。

### DTO / VO

同步新增：

```text
ApiDTO.requestDataSchema
ApiSaveDTO.requestDataSchema
ApiUpdateDTO.requestDataSchema
ApiVO.requestDataSchema
ApiDTO.responseDataSchema
ApiSaveDTO.responseDataSchema
ApiUpdateDTO.responseDataSchema
ApiVO.responseDataSchema
```

源接口 `SOURCE` 角色下展示和保存 `requestDataSchema`，目标接口 `TARGET` 角色下展示和保存 `responseDataSchema`。

## Resolver 设计

`DataSchemaDefinitionResolver.resolveRequestData(...)` 的空值语义需要调整为默认使用完整请求数据：

```text
requestDataSchemaDefinition 为空：
  返回 normalizeBody(data, 根据 data 推断类型)

requestDataSchemaDefinition 不为空：
  按 schema 从源请求中解析指定业务数据节点
```

在 `DataSchemaDefinitionResolver` 中新增响应真实数据解析方法：

```java
RequestBodyData resolveBusinessResponseData(String responseDataSchemaDefinition, Object data);
```

返回 `RequestBodyData` 的原因：

- 现有请求结构解析已经使用 `RequestBodyData` 表示 body 和 bodyType。
- 响应真实数据同样需要表达 `JSON` / `JSON_ARRAY` / `STRING` 等类型。
- 可复用 `RequestBodyDataResolver.normalizeBody(...)` 的结构归一能力。

`GeneralDataSchemaDefinitionResolver` 实现逻辑建议：

```text
1. responseDataSchemaDefinition 为空：
   返回 normalizeBody(data, 根据 data 推断类型)

2. responseDataSchemaDefinition 不为空：
   解析为 ResponseSchemaDefinition 或通用 schema definition
   按 schema 对 data 做归一化
   返回 RequestBodyData
```

第一阶段可以先保持轻量：

```text
不做深度字段校验
先完成 JSON 字符串、Map、List 的标准化
为后续字段必填、类型校验预留入口
```

## Filter 改造点

核心改造文件：

```text
data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/filter/TransformTaskInstanceRpcResponseHandleApiFilter.java
```

新增依赖：

```java
@Autowired
private DataSchemaDefinitionResolver dataSchemaDefinitionResolver;
```

在 `processTransformedResponse(...)` 中，解密之后、字段映射之前插入响应结构解析：

```java
TaskResponseData responseData = response;
if (targetApiData.getResponseIsEncrypted()) {
    responseData = decryptResponseData(invocation, response);
}

responseData = prepareBusinessResponseData(targetApiData, responseData);

Object transformed = executor.transformResponse(
        exchange,
        invocation.getTransformTask(),
        responseData,
        responseFields);
```

新增方法：

```java
private TaskResponseData prepareBusinessResponseData(ApiData targetApiData, TaskResponseData responseData) {
    String responseDataSchema = targetApiData.getResponseDataSchema();
    if (StringUtils.isBlank(responseDataSchema)) {
        return responseData;
    }
    RequestBodyData parsed = dataSchemaDefinitionResolver.resolveBusinessResponseData(
            responseDataSchema,
            responseData.getData());

    TaskResponseData parsedResponse = new TaskResponseData();
    parsedResponse.setTaskId(responseData.getTaskId());
    parsedResponse.setData(parsed.getBody());
    return parsedResponse;
}
```

非映射路径也应保持同样语义。也就是说 `task.getResponseTransform()` 为 `false` 时，如果配置了 `responseDataSchema`，仍应先解析再透传。

推荐将结构解析提升到 `processTaskRpcInvocation(...)` 中统一执行：

```text
response
  -> decrypt if needed
  -> prepareBusinessResponseData if configured
  -> executor.transformResponse(...)
```

这样字段映射和透传路径都能共享同一套预处理逻辑。

## 执行器边界

`DataTransformExecutor` 不需要感知 `responseDataSchema`。

原因：

- `DataTransformExecutor` 的职责是转换数据。
- 响应结构解析属于过滤器阶段的响应预处理。
- 保持 executor 只消费已经准备好的 `TaskResponseData.data`，可以避免每种转换模式重复实现结构解析。

因此 `DataTransformFieldMappingExecutor.transformResponse(...)` 继续保持：

```java
Object data = taskResponseData.getData();
return transformResponseBody(exchange, transformTask, data, fieldMappingList);
```

## 数据库脚本

`request_data_source_schema` 尚未上线，`data-gateway/sql` 下现有 SQL 脚本应直接改成新字段名，不保留旧字段兼容。

当前已发现需要调整的脚本：

```text
data-gateway/sql/master-mysql-ddl.sql
data-gateway/sql/master-mysql-dml.sql
data-gateway/sql/master-mysql-post-dml.sql
```

### master-mysql-ddl.sql

将 `sys_api` 字段定义从旧名改为新名，并补充响应结构解析字段：

```sql
ALTER TABLE sys_api
    ADD COLUMN request_data_schema text NULL COMMENT '请求结构解析' AFTER request_format,
    ADD COLUMN response_result_rule_schema text NULL COMMENT '响应结果规则' AFTER request_data_schema,
    ADD COLUMN response_data_schema text NULL COMMENT '响应结构解析' AFTER response_result_rule_schema;
```

如当前脚本仍存在：

```sql
request_data_source_schema
```

应全部替换为：

```sql
request_data_schema
```

### master-mysql-dml.sql

历史回填、清理和字典初始化中的旧字段名也要同步替换。

字段回填：

```sql
set request_data_schema = request_data_definition
where request_data_schema is null;
```

目标接口字段清理：

```sql
request_data_schema = null
```

字典组改为：

```text
code: requestDataSchema
name: 请求结构解析
describe_: 源接口请求结构解析定义
```

从旧字典迁移时，`data_type` 也应使用：

```text
requestDataSchema
```

新增响应结构解析字典组：

```text
code: responseDataSchema
name: 响应结构解析
describe_: 目标接口真实业务响应数据结构解析定义
```

保留响应结果规则字典组：

```text
code: responseResultRuleSchema
name: 响应结果规则
describe_: 目标接口响应结果解析规则
```

### master-mysql-post-dml.sql

发布前校验脚本中的旧字段名也要同步替换：

```text
request_data_source_schema -> request_data_schema
```

示例：

```sql
and (request_data_schema is null or trim(request_data_schema) = '');
```

以及：

```sql
or request_data_schema is not null
```

### 后续分支 SQL

如果本分支另起增量脚本，按仓库约定放在：

```text
data-gateway/sql/{branch-name}-mysql-ddl.sql
```

增量 DDL 示例：

```sql
ALTER TABLE sys_api
    CHANGE COLUMN request_data_source_schema request_data_schema text NULL COMMENT '请求结构解析',
    ADD COLUMN response_data_schema text NULL COMMENT '响应结构解析定义' AFTER response_result_rule_schema;
```

但由于旧字段尚未上线，更推荐直接修改 `master-mysql-ddl.sql` 中的字段定义，避免制造无意义的 `CHANGE COLUMN` 迁移。

最终字段和字典命名：

```text
requestDataSchema: 请求结构解析
responseResultRuleSchema: 响应结果规则
responseDataSchema: 响应结构解析
```

## 前端改造

请求结构解析和响应结构解析在页面上都应表现为 **数据源下拉选择**，而不是必填输入项。

下拉选项来自当前接口示例或结构树：

```text
不选择：使用完整对应数据
选择某个字段/节点：使用该字段/节点作为真实业务数据
```

空值是合法配置：

```text
requestDataSchema 为空：源请求整体作为真实业务请求数据
responseDataSchema 为空：响应结果规则解析出的 data 整体作为真实业务响应数据
```

源接口配置页展示顺序建议：

```text
接口用途角色
请求结构解析
请求示例
```

目标接口配置页展示顺序建议：

```text
接口用途角色
响应结果规则
响应结构解析
响应示例
```

交互规则：

- `apiRole = SOURCE`：展示请求结构解析，不展示响应结果规则、响应结构解析。
- `apiRole = TARGET`：展示响应结果规则、响应结构解析，不展示请求结构解析。
- `requestDataSchema` 非必填；为空表示直接使用完整源请求数据。
- `responseResultRuleSchema` 必填。
- `responseDataSchema` 非必填；为空表示直接使用 `TaskResponseData.data` 做映射或透传。

## 兼容策略

### 存量数据

存量源 API 的 `requestDataSchema` 默认为 `NULL`，存量目标 API 的 `responseDataSchema` 默认为 `NULL`。

运行时兼容规则：

```text
requestDataSchema 为空：
  使用完整源请求数据进入后续链路

requestDataSchema 不为空：
  按配置解析源请求中的真实业务请求数据

responseDataSchema 为空：
  保持现有行为，TaskResponseData.data 直接进入 transformResponse

responseDataSchema 不为空：
  先解析 TaskResponseData.data，再进入 transformResponse
```

因此该改造对存量任务应无行为变化。

### 命名调整

`request_data_source_schema` 尚未上线，不需要保留旧字段名兼容。

本次应直接将原计划中的旧命名替换为新命名：

```text
request_data_source_schema -> request_data_schema
requestDataSourceSchema -> requestDataSchema
```

原因：

- `source` 容易被理解为 `body/query/header/path` 等数据来源位置。
- 当前字段真实职责是解析源请求中的真实业务数据结构。
- `requestDataSchema` 可以和新增的 `responseDataSchema` 保持对称。

最终命名：

```text
requestDataSchema  -> 请求结构解析
responseDataSchema -> 响应结构解析
```

## 测试计划

### Resolver 单测

新增或扩展：

```text
GeneralDataSchemaDefinitionResolverStructuredInputTest
```

覆盖：

- `resolveRequestData` 在 schema 为空时直接标准化完整请求 Map。
- `resolveRequestData` 在 schema 为空时标准化完整 JSON 字符串。
- `resolveBusinessResponseData` 在 schema 为空时直接标准化 Map。
- `resolveBusinessResponseData` 在 schema 为空时标准化 JSON 字符串。
- `resolveBusinessResponseData` 在 schema 为空时标准化数组。
- `resolveBusinessResponseData` 在 schema 不为空时返回 schema 约束后的真实数据。

### Filter 单测

新增或扩展：

```text
TransformTaskInstanceRpcResponseHandleApiFilterTest
```

覆盖：

- `responseDataSchema` 为空时保持现有映射行为。
- `responseDataSchema` 不为空时，在 `transformResponse` 前替换 `TaskResponseData.data`。
- 响应加密时，先解密再执行响应结构解析。
- `responseTransform = false` 时，配置 `responseDataSchema` 仍会先解析再透传。

### 回归测试

建议运行：

```bash
mvn test -pl data-gateway-server -am \
  -Dtest=GeneralDataSchemaDefinitionResolverStructuredInputTest,TransformTaskInstanceRpcResponseHandleApiFilterTest,DataTransformFieldMappingExecutorTest,DataTransformPassThroughExecutorTest \
  -Dsurefire.failIfNoSpecifiedTests=false
```

## 实施步骤

1. 更新 `data-gateway/sql/master-mysql-ddl.sql`：`request_data_source_schema` 直接改为 `request_data_schema`，并新增 `response_data_schema`。
2. 更新 `data-gateway/sql/master-mysql-dml.sql`：回填、清理、字典组和字典迁移全部使用 `requestDataSchema` / `request_data_schema`，并新增 `responseDataSchema` 字典。
3. 更新 `data-gateway/sql/master-mysql-post-dml.sql`：发布前校验全部使用 `request_data_schema`。
4. 更新 `Api`、`ApiData`、`ApiDTO`、`ApiSaveDTO`、`ApiUpdateDTO`、`ApiVO` 字段。
5. 更新 MapStruct 转换映射，如当前转换器未自动映射则显式补充。
6. 在 `DataSchemaDefinitionResolver` 新增 `resolveBusinessResponseData(...)`。
7. 在 `GeneralDataSchemaDefinitionResolver` 实现响应真实数据结构解析。
8. 改造 `TransformTaskInstanceRpcResponseHandleApiFilter`，在 `transformResponse(...)` 前统一插入响应结构解析。
9. 更新 API 保存/更新校验：`requestDataSchema`、`responseDataSchema` 均非必填，空值表示使用完整对应数据。
10. 更新字典和前端页面文案：请求结构解析、响应结构解析均使用数据源下拉，支持不选择。
11. 补充单测和回归测试。

## 风险与控制

| 风险 | 控制方式 |
| --- | --- |
| 响应结果规则和响应结构解析混淆 | 页面文案明确：响应结果规则解析外层响应包，响应结构解析解析真实 data |
| 存量任务行为变化 | `requestDataSchema`、`responseDataSchema` 为空时完全保持整体数据直通逻辑 |
| 加密响应解析失败 | 固定顺序为先解密、后结构解析 |
| 字段映射输入类型变化 | `resolveBusinessResponseData` 第一阶段只做标准化，不做激进转换 |
| executor 职责膨胀 | 结构解析统一放在 filter，不下沉到 executor |

## 验收标准

- 目标 API 可配置 `responseDataSchema`。
- 源 API 可配置 `requestDataSchema`，且允许为空。
- `responseResultRuleSchema` 继续只负责响应结果规则，不承担真实数据结构解析。
- `TransformTaskInstanceRpcResponseHandleApiFilter` 在调用 `transformResponse(...)` 前完成响应结构解析。
- `requestDataSchema` 为空时，源请求整体作为真实业务请求数据。
- `responseDataSchema` 为空时，存量响应映射和透传行为不变。
- 前端请求结构解析、响应结构解析均为非必填数据源下拉；未选择时提交空值。
- 加密响应场景中，结构解析发生在解密之后。
- 单测覆盖响应结构解析、字段映射前置处理、透传兼容和加密顺序。
