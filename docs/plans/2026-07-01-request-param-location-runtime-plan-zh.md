# 请求参数位置运行时分组改造计划

## 背景

当前接口请求字段已经配置了参数位置：

```text
1 QUERY
2 PATH
3 BODY
4 FORM
```

字段位置保存在 `ApiRequestField.location`，并已经用于接口字段配置层面的唯一性校验、父子字段校验和页面展示。

但运行主链路没有真正按参数位置分开处理。当前请求映射链路大致为：

```text
源请求数据
  -> RequestDataSchemaMappingApiFilter
  -> DataTransformFieldMappingExecutor
  -> MappingPlanExecutor
  -> 得到 transformBodyData
  -> TaskRpcRequest.BODY
  -> TransformTaskInstanceDocument.targetData
  -> TaskRpcExecutionService.parsePayload(targetData)
  -> HttpRpcExecutor
```

也就是说，不论目标字段配置为 `QUERY`、`PATH`、`BODY` 还是 `FORM`，最终都被当成一个统一 body payload 处理。GET 请求之所以有时能拼 query，是因为 `HttpRpcExecutor` 对非 body 方法有一个兜底逻辑：当 payload 是 `Map` 时拼接到 URL query。这不是基于 `location=QUERY` 的稳定语义。

## 问题

### 1. GET 请求映射语义不完整

GET 目标接口需要支持：

```text
GET /users/{id}?name=zhangsan&page=1
```

但现状无法稳定表达：

```json
{
  "pathParams": {
    "id": "1001"
  },
  "queryParams": {
    "name": "zhangsan",
    "page": 1
  }
}
```

### 2. `location` 配置没有进入运行期

`ApiRequestField.location` 目前主要停留在配置管理和字段列表维度，没有参与：

- 字段映射结果拆分
- 任务实例持久化
- RPC 请求执行
- 日志与重试恢复

### 3. 请求结构定义承担了过多职责

`requestStructureDefinition` 当前会把转换结果再次包装到 `targetData`。这对 JSON body 可用，但不适合 query/path/form。QUERY/PATH/FORM 不应该被包装成 body 字符串再交给 HTTP 执行器猜测。

## 最终目标

让参数位置成为运行期一等结构，形成稳定链路：

```text
源请求数据
  -> 字段映射引擎生成完整 mappedData
  -> 按目标字段 location 拆分
  -> queryParams / pathParams / body / formParams
  -> 任务实例持久化
  -> RPC 执行器按位置发起请求
```

目标能力：

- GET 支持 `QUERY` 和 `PATH` 请求映射。
- POST/PUT/PATCH 支持 `BODY`，并可同时支持 `QUERY`、`PATH`。
- FORM 请求支持 `FORM` 参数。
- 字段映射引擎核心不改，避免破坏现有映射能力。
- 老任务尽量兼容，已有 `targetData` 仍可执行。

## 非目标

第一期不做以下能力：

- multipart 文件上传映射。
- 任意复杂 path template 语法，仅支持 `{id}` 和 `:id`。
- 修改映射规则引擎核心能力。
- 重构 OpenAPI schema 生成。
- 对响应映射按位置拆分，响应仍按现有 body 解析。

## 关键设计决策

### ADR-001：先映射，再按目标字段位置拆分

不要在映射前按位置分组源数据。

错误方向：

```text
源数据先拆 QUERY/BODY
  -> 分别跑映射引擎
```

原因：

- BODY 字段可能映射成 QUERY。
- 多个源字段可能合成 PATH。
- 条件规则、组合规则、类型转换可能跨字段，不应被 location 提前切断。

正确方向：

```text
完整源数据
  -> 映射引擎
  -> 完整 mappedData
  -> 按目标字段 location 拆分
```

### ADR-002：映射引擎核心保持不变

保持以下组件职责不变：

- `MappingPlanCompiler`
- `MappingPlanExecutor`
- `DataMappingRequestResolver`
- 映射模式插件
- 默认值、值映射、条件规则、组合规则、类型转换规则

新增一个映射后拆分器：

```java
RequestLocationPayloadSplitter
```

该拆分器只负责把映射结果根据目标请求字段的 `location` 拆成运行时请求结构。

### ADR-003：任务实例必须持久化分组后的请求数据

RPC 执行不是直接使用内存中的 `TaskRpcRequest`，而是通过 `TransformTaskInstanceDocument` 落库后再执行。因此分组数据必须持久化，否则重试、日志、异步执行无法恢复完整请求。

新增持久化字段：

```text
targetQueryParams
targetPathParams
targetFormParams
targetData
```

其中 `targetData` 继续表示 body，保持历史语义。

### ADR-004：GET 请求允许请求映射，但限制目标位置

GET 请求可以启用请求映射，但目标字段仅允许：

```text
QUERY
PATH
```

GET 不允许映射到：

```text
BODY
FORM
```

如果未来确有 GET body 诉求，需要作为单独兼容开关处理，不作为默认行为。

## 数据模型改造

### RequestParamLocationEnum

新增枚举，替代魔法数字：

```java
public enum RequestParamLocationEnum {
    QUERY(1, "QUERY"),
    PATH(2, "PATH"),
    BODY(3, "BODY"),
    FORM(4, "FORM");
}
```

建议位置：

```text
data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/enums/RequestParamLocationEnum.java
```

职责：

- 根据 code 解析 location。
- 判断是否 query/path/body/form。
- 提供请求方法合法性校验。

### RpcRequest / TaskRpcRequest

在 `RpcRequest` 或 `TaskRpcRequest` 增加：

```java
private Map<String, Object> queryParams = new ConcurrentHashMap<>();
private Map<String, Object> pathParams = new ConcurrentHashMap<>();
private Map<String, Object> formParams = new ConcurrentHashMap<>();
```

建议放在 `RpcRequest`，这样 HTTP、未来 Dubbo/WebSocket 扩展都可以统一读取基础请求模型。

保留：

```java
private RequestBodyData body;
```

### TransformTaskInstanceDocument

新增字段：

```java
@Schema(description = "目标查询参数")
@Field("targetQueryParams")
private String targetQueryParams;

@Schema(description = "目标路径参数")
@Field("targetPathParams")
private String targetPathParams;

@Schema(description = "目标表单参数")
@Field("targetFormParams")
private String targetFormParams;
```

保留现有：

```java
targetData
targetDecryptData
```

语义调整：

- `targetData`：目标 body 数据。
- `targetDecryptData`：目标 body 明文快照。
- `targetQueryParams`：目标 query 参数 JSON。
- `targetPathParams`：目标 path 参数 JSON。
- `targetFormParams`：目标 form 参数 JSON。

### TransformTaskLogDocument

第一期可以不加字段，继续把完整请求快照写入 `requestBody`。但建议同步新增：

```text
requestQueryParams
requestPathParams
requestFormParams
```

如果不加字段，则 `requestBody` 需要改成完整结构：

```json
{
  "queryParams": {},
  "pathParams": {},
  "formParams": {},
  "body": {}
}
```

推荐新增字段，避免日志语义混乱。

## 核心组件设计

### RequestLocationPayload

新增运行时拆分结果对象：

```java
public class RequestLocationPayload {

    private Map<String, Object> queryParams;
    private Map<String, Object> pathParams;
    private Map<String, Object> formParams;
    private Object body;
    private SchemaFieldTypeEnum bodyType;
}
```

建议位置：

```text
infrastructure/framework/entity/RequestLocationPayload.java
```

### RequestLocationPayloadSplitter

新增拆分器：

```java
public class RequestLocationPayloadSplitter {

    RequestLocationPayload split(Object mappedData,
                                 List<RequestFieldData> targetRequestFields);
}
```

建议位置：

```text
infrastructure/framework/resolver/RequestLocationPayloadSplitter.java
```

输入：

- `mappedData`：映射引擎输出的完整目标数据。
- `targetRequestFields`：目标接口请求字段定义，包含 `location`、`fieldCode`、`fieldPath`、`fieldType`。

输出：

- `queryParams`
- `pathParams`
- `formParams`
- `body`

### 拆分规则

#### QUERY

使用目标字段 `fieldCode` 作为 query 参数名。

示例：

```text
fieldCode = page
location = QUERY
```

输出：

```json
{
  "page": 1
}
```

#### PATH

使用目标字段 `fieldCode` 作为 path 参数名。

示例：

```text
fieldCode = id
location = PATH
```

输出：

```json
{
  "id": "1001"
}
```

用于替换：

```text
/users/{id}
/users/:id
```

#### FORM

使用目标字段 `fieldCode` 作为 form 参数名。

示例：

```text
fieldCode = username
location = FORM
```

输出：

```json
{
  "username": "zhangsan"
}
```

第一期只支持普通表单：

```text
application/x-www-form-urlencoded
```

multipart 后续单独设计。

#### BODY

使用 `fieldPath` 还原 body 结构。

示例字段：

```text
user.id     BODY /user/id
user.name   BODY /user/name
```

输出：

```json
{
  "user": {
    "id": "1001",
    "name": "张三"
  }
}
```

### 叶子字段规则

拆分器应优先处理叶子字段。

OBJECT/ARRAY 父字段只用于结构辅助，避免父子字段重复写入。

判断方式：

- 如果存在其他字段的 `fieldPath` 以当前字段 `fieldPath + "/"` 开头，则当前字段是父字段。
- 父字段为 `OBJECT/ARRAY` 时不直接写入，除非没有子字段。

## 后端链路改造

### 1. 撤销 GET 禁用请求映射

当前已加入的限制：

```text
GET请求暂不支持启用请求映射
```

需要移除或改造为：

```text
GET请求仅支持映射 QUERY/PATH 参数
```

涉及位置：

```text
TransformTaskServiceImpl
```

新增校验：

- 目标接口为 GET 时：
  - 请求映射可启用。
  - 目标请求字段中被映射的字段 `location` 只能是 `QUERY/PATH`。
- 目标接口为普通 JSON POST：
  - 支持 `BODY/QUERY/PATH`。
  - 若 `requestFormat=FORM`，支持 `FORM/QUERY/PATH`。

### 2. DataTransformFieldMappingExecutor

当前逻辑：

```java
Object mappedBody = mappingPlanExecutor.execute(...);
Object transformBodyData = applyRequestDataDefinition(requestDataDefinition, mappedBody);
setRequestBody(taskRequestData, TaskBodyRoleEnum.BODY, transformBodyData, schemaBodyType);
```

改造为：

```java
Object mappedData = mappingPlanExecutor.execute(...);
RequestLocationPayload payload = requestLocationPayloadSplitter.split(
        mappedData,
        targetApiData.getRequestFields());

taskRequestData.setQueryParams(payload.getQueryParams());
taskRequestData.setPathParams(payload.getPathParams());
taskRequestData.setFormParams(payload.getFormParams());
setRequestBody(taskRequestData, TaskBodyRoleEnum.BODY, payload.getBody(), payload.getBodyType());
```

注意：

- `applyRequestDataDefinition` 不应再包装 QUERY/PATH/FORM。
- 可只对 BODY 部分应用 `requestDataDefinition`。
- 如果目标接口没有配置任何 `location`，兼容旧逻辑：全部作为 BODY。

### 3. DataTransformPassThroughExecutor

第一期保持旧逻辑：

```text
透传仍然整体进入 BODY
```

第二期再支持按目标字段 location 从源数据拆分。

原因：

- 透传没有字段映射，难以判断源字段到目标字段的位置对应关系。
- 若要支持，需要基于同名字段或 request field 定义做结构拆分，风险更高。

### 4. TransformTaskInstanceCreateApiFilter

当前只写：

```java
instance.setTargetData(json(requestStructureData));
```

改为：

```java
instance.setTargetQueryParams(json(taskRpcRequest.getQueryParams()));
instance.setTargetPathParams(json(taskRpcRequest.getPathParams()));
instance.setTargetFormParams(json(taskRpcRequest.getFormParams()));
instance.setTargetData(convertBodyToString(taskRpcRequest.getBody()));
```

`requestStructureDefinition` 的使用策略：

- 老任务或未分组任务：继续使用 `resolver2RequestStructureData`。
- 新分组任务：
  - BODY 用 body 数据。
  - QUERY/PATH/FORM 不再走 request structure 包装。

### 5. TaskRpcExecutionService

当前执行输入：

```java
requestHeaders
targetData
```

改为：

```java
requestHeaders
targetQueryParams
targetPathParams
targetFormParams
targetData
requestMethod
requestFormat
```

新增 `PreparedRpcRequest`：

```java
private record PreparedRpcRequest(
        Map<String, String> headerMap,
        Map<String, Object> queryParams,
        Map<String, Object> pathParams,
        Map<String, Object> formParams,
        Object bodyPayload
) {
}
```

兼容规则：

- 如果 `targetQueryParams/targetPathParams/targetFormParams` 都为空，走老的 `targetData` payload。
- 如果有分组字段，则优先使用分组字段构建请求。

### 6. HttpRpcExecutor

建议新增请求对象版本：

```java
Mono<String> exec(String appName,
                  HttpStatement httpStatement,
                  Map<String, String> headerMap,
                  HttpRequestPayload payload);
```

`HttpRequestPayload`：

```java
public class HttpRequestPayload {
    private Map<String, Object> queryParams;
    private Map<String, Object> pathParams;
    private Map<String, Object> formParams;
    private Object body;
}
```

执行规则：

1. 先替换 path：

```text
/users/{id}
/users/:id
```

2. 再追加 query。
3. 如果 `formParams` 非空，使用 form body。
4. 如果 body 非空且方法允许 body，使用 JSON body。
5. GET/DELETE 默认不发送 body。

兼容保留现有方法：

```java
exec(appName, statement, headers, Object payload)
```

内部可转换成 `HttpRequestPayload`，避免一次性改所有调用点。

## 前端改造

### 1. 任务编辑页恢复 GET 请求映射开关

当前前端禁用了 GET 下请求映射开关。需要改为：

- GET 下允许开启请求映射。
- 提示文案：`GET 请求仅支持 QUERY/PATH 参数映射`。
- 请求映射步骤允许进入。

### 2. 目标字段显示参数位置

请求映射表目标字段列增加或展示：

```text
字段编码
字段名称
参数位置
字段类型
```

使用现有 `locationName`。

### 3. 目标字段选择过滤

按目标接口方法和请求格式过滤目标字段：

```text
GET: QUERY, PATH
DELETE: QUERY, PATH
POST/PUT/PATCH + JSON: BODY, QUERY, PATH
POST/PUT/PATCH + FORM: FORM, QUERY, PATH
```

前端过滤只是体验优化，后端必须做最终校验。

### 4. 提交前校验

提交任务时校验：

- GET 不允许目标字段为 BODY/FORM。
- FORM 请求不允许 BODY 与 FORM 混用，除非后端明确支持。
- PATH 参数必须能在 URL 模板中找到对应占位符。

## 数据兼容与迁移

### MongoDB 文档兼容

MongoDB 是无 schema 文档，新字段可以平滑增加。

老文档没有：

```text
targetQueryParams
targetPathParams
targetFormParams
```

执行时按空 Map 处理。

### 老任务兼容

老任务执行规则：

- 如果没有分组字段，继续使用 `targetData`。
- 如果新任务有分组字段，优先使用分组字段。

### 导入导出兼容

任务导出需补充：

- 目标字段 `location`
- `locationName` 可选

任务导入需校验：

- GET 请求映射目标字段位置是否合法。
- PATH 字段是否存在 URL 占位符。

如果导入文件没有 location：

- 可从当前系统目标接口字段定义重新补全。
- 无法补全时报错。

## 校验规则

### 保存/更新任务校验

位置：

```text
TransformTaskServiceImpl.save
TransformTaskServiceImpl.updateById
TransformTaskServiceImpl.importExcel
TransformTaskServiceImpl.importExcelCoverTask
```

规则：

```text
GET:
  allowed = QUERY, PATH

DELETE:
  allowed = QUERY, PATH

POST/PUT/PATCH + requestFormat=FORM:
  allowed = FORM, QUERY, PATH

POST/PUT/PATCH + requestFormat=JSON:
  allowed = BODY, QUERY, PATH
```

### PATH 参数校验

目标字段：

```text
location = PATH
fieldCode = id
```

目标 URL 必须包含：

```text
{id}
```

或：

```text
:id
```

否则报错：

```text
路径参数【id】未在目标接口路径中声明
```

### FORM 参数校验

第一期限制：

- `requestFormat=FORM` 才允许 FORM。
- FORM 字段只允许标量类型。
- 暂不支持 ARRAY/OBJECT FORM。

## 分期实施计划

### 第一期：支持 GET QUERY/PATH 与 POST BODY 兼容

范围：

- 新增 `RequestParamLocationEnum`。
- 新增 `RequestLocationPayload`。
- 新增 `RequestLocationPayloadSplitter`。
- `TaskRpcRequest/RpcRequest` 增加 `queryParams/pathParams`。
- `TransformTaskInstanceDocument` 增加 `targetQueryParams/targetPathParams`。
- `DataTransformFieldMappingExecutor` 映射后拆分。
- `TaskRpcExecutionService` 读取 query/path/body。
- `HttpRpcExecutor` 支持 path 替换和 query 拼接。
- 前端 GET 映射开关恢复，只允许 QUERY/PATH。

验收：

- GET `/users/{id}?name=xxx` 可以由请求映射生成。
- 原 POST JSON body 映射不变。
- 老任务仍可执行。

### 第二期：支持 FORM

范围：

- `formParams` 运行时字段。
- `targetFormParams` 持久化。
- `HttpRpcExecutor` 支持 `application/x-www-form-urlencoded`。
- 前端支持 FORM 字段过滤和提示。

验收：

- POST FORM 能发送表单参数。
- FORM 与 BODY 不混用。

### 第三期：完善日志、重试和导入导出

范围：

- 任务日志增加 query/path/form 字段。
- 导入导出包含完整 location 信息。
- 任务实例详情页展示分组后的目标请求。
- 增加运行期排障视图。

验收：

- 失败重试能恢复完整请求。
- 日志中可以看到实际 query/path/form/body。

## 测试计划

### 单元测试

新增：

```text
RequestLocationPayloadSplitterTest
HttpRpcExecutorRequestPayloadTest
DataTransformFieldMappingExecutorLocationTest
```

覆盖：

- QUERY 字段拆分。
- PATH 字段拆分。
- BODY 嵌套字段还原。
- QUERY + PATH + BODY 混合。
- 父子字段不重复写入。
- 缺失 URL path 占位符时报错。
- 老任务无分组字段时走 `targetData`。

### 集成测试

覆盖主链路：

```text
RequestDataSchemaMappingApiFilter
  -> TransformTaskInstanceCreateApiFilter
  -> TaskRpcExecutionService
```

场景：

1. GET + QUERY/PATH 映射。
2. POST JSON + BODY 映射。
3. POST JSON + QUERY + BODY 混合映射。
4. POST FORM 映射。

### 回归测试

- 原字段映射规则测试。
- 原值映射测试。
- 原组合规则测试。
- 原响应映射测试。
- 原任务实例执行测试。

## 风险与应对

### 风险 1：拆分器破坏 BODY 嵌套结构

应对：

- 使用 `fieldPath` 还原 BODY。
- 为嵌套对象和数组补充 focused tests。
- 父字段只作为结构辅助，不重复写入。

### 风险 2：老任务执行语义改变

应对：

- 没有分组字段时保留旧逻辑。
- 新字段为空时继续读取 `targetData`。
- 第一版不改透传执行器。

### 风险 3：PATH 替换不完整

应对：

- 仅支持 `{id}` 和 `:id` 两种模板。
- 保存任务时校验 PATH 字段必须在 URL 中出现。
- 未使用的 path 参数记录 warning 或直接报错，建议报错。

### 风险 4：FORM 与 JSON BODY 混用

应对：

- 第一版限制 FORM 仅在 `requestFormat=FORM` 时可用。
- 不支持 FORM 和 BODY 同时发送。

### 风险 5：前后端校验不一致

应对：

- 前端只做体验校验。
- 后端作为最终真相源。
- 错误信息统一：

```text
GET请求仅支持映射QUERY/PATH参数
路径参数【xxx】未在目标接口路径中声明
FORM参数仅支持FORM请求格式
```

## 建议文件清单

### 新增

```text
data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/enums/RequestParamLocationEnum.java
data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/entity/RequestLocationPayload.java
data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/entity/HttpRequestPayload.java
data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/resolver/RequestLocationPayloadSplitter.java
data-gateway-server/src/test/java/org/apollo/data/gateway/infrastructure/framework/resolver/RequestLocationPayloadSplitterTest.java
```

### 修改

```text
data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/entity/RpcRequest.java
data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/entity/TaskRpcRequest.java
data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/entity/mongo/TransformTaskInstanceDocument.java
data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/executor/DataTransformFieldMappingExecutor.java
data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/filter/TransformTaskInstanceCreateApiFilter.java
data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/service/TaskRpcExecutionService.java
data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/datasource/HttpRpcExecutor.java
data-gateway-server/src/main/java/org/apollo/data/gateway/domain/service/task/TransformTaskServiceImpl.java
data-gateway-web/src/views/task-management/task-list/module/TaskEdit.vue
data-gateway-web/src/views/task-management/task-list/module/FieldMappingConfig.vue
```

## 里程碑

### M1：后端模型与拆分器

- 枚举、payload 模型、splitter 完成。
- splitter 单测通过。

### M2：映射执行链路接入

- 字段映射后按 location 拆分。
- 任务实例持久化 query/path/body。
- GET query/path 集成测试通过。

### M3：HTTP 执行器接入

- path 替换。
- query 拼接。
- body 兼容。
- 老任务回归通过。

### M4：前端配置体验

- GET 请求映射可启用。
- 目标字段按 location 展示和过滤。
- 提交校验完成。

### M5：FORM 与日志完善

- FORM 参数发送。
- 日志字段完善。
- 导入导出补齐。

## 验收标准

### GET QUERY/PATH

配置：

```text
目标接口: GET /users/{id}
目标字段:
  id      PATH
  name    QUERY
  page    QUERY
```

映射后执行：

```text
GET /users/1001?name=zhangsan&page=1
```

### POST BODY

配置：

```text
目标接口: POST /users
目标字段:
  user.id      BODY
  user.name    BODY
```

请求 body：

```json
{
  "user": {
    "id": "1001",
    "name": "zhangsan"
  }
}
```

### POST QUERY + BODY

配置：

```text
目标接口: POST /users?traceId=xxx
目标字段:
  traceId      QUERY
  user.id      BODY
```

执行：

```text
POST /users?traceId=t-1
```

body：

```json
{
  "user": {
    "id": "1001"
  }
}
```

## 推荐实施顺序

优先做：

```text
QUERY/PATH/BODY
```

暂缓：

```text
FORM
```

原因：

- GET 的核心诉求主要是 QUERY/PATH。
- BODY 兼容现有链路。
- FORM 涉及 content-type、编码、数组对象表达方式，适合第二期单独收口。

## 总结

本次改造的关键不是重写映射引擎，而是把 `ApiRequestField.location` 从配置字段提升为运行时请求构建依据。

最终链路应变为：

```text
映射引擎负责生成目标业务数据
RequestLocationPayloadSplitter 负责按参数位置拆分
TaskRpcRequest / TransformTaskInstanceDocument 负责保存分组结构
HttpRpcExecutor 负责按分组结构发起真实 HTTP 请求
```

这样既能支持 GET 请求映射，也能保留现有 POST BODY 映射能力，并为 FORM、PATH、混合参数请求打好基础。
