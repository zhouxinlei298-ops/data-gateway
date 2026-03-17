# RequestAPIServiceImpl.transformRequest 流程分析

> **文档版本**: v1.0
> **创建日期**: 2026-03-17
> **作者**: Claude Code
> **项目**: apollo-data-gateway

---

## 目录

- [1. 概述](#1-概述)
- [2. 整体流程图](#2-整体流程图)
- [3. 任务转换和映射流程](#3-任务转换和映射流程)
- [4. 过滤器详细说明](#4-过滤器详细说明)
- [5. 核心类说明](#5-核心类说明)
- [6. 上下文数据流转](#6-上下文数据流转)

---

## 1. 概述

### 1.1 功能简介

`RequestAPIServiceImpl.transformRequest` 是数据网关的核心入口方法，负责处理外部 API 请求，通过责任链模式执行一系列过滤器，完成数据转换、任务调度和响应处理。

### 1.2 架构设计

```
┌─────────────────────────────────────────────────────────────────┐
│                      RequestAPIServiceImpl                       │
│                                                                  │
│  ┌──────────────────────────────────────────────────────────┐  │
│  │              FilteringApiDataHandler                       │  │
│  │  ┌────────────────────────────────────────────────────┐  │  │
│  │  │         DefaultApiFilterChain (责任链)               │  │  │
│  │  │  Filter1 → Filter2 → Filter3 → ... → FilterN        │  │  │
│  │  └────────────────────────────────────────────────────┘  │  │
│  └──────────────────────────────────────────────────────────┘  │
└─────────────────────────────────────────────────────────────────┘
```

### 1.3 过滤器执行顺序

| 序号 | 过滤器 | Order值 | 职责 |
|-----|--------|---------|------|
| 1 | RequestApplicationApiFilter | Integer.MIN_VALUE | 获取并验证应用和API信息 |
| 2 | RequestDataDecryptApiFilter | MIN+1 | 解密请求数据 |
| 3 | RequestDataMappingApiFilter | MIN+2 | 应用Schema验证和转换请求数据 |
| 4 | RequestDataOrderMatchingApiFilter | MIN+3 | 请求匹配订单并处理订单实例 |
| 5 | TransformTaskDataResolverApiFilter | MIN+4 | 解析数据转换任务配置 |
| 6 | TransformTaskInstanceCreateApiFilter | MIN+5 | 创建数据转换任务实例 |
| 7 | TransformTaskInstanceRpcApiFilter | MIN+6 | 并行执行RPC请求 |
| 8 | TransformTaskInstanceRpcResponseDataFilter | MIN+7 | 提取RPC响应数据 |
| 9 | TransformTaskInstanceRpcResponseHandleApiFilter | MAX | 处理响应转换、加解密 |

---

## 2. 整体流程图

### 2.1 完整调用时序图

```mermaid
sequenceDiagram
    participant Client as 客户端
    participant Service as RequestAPIServiceImpl
    participant Handler as FilteringApiDataHandler
    participant Chain as DefaultApiFilterChain
    participant F1 as RequestApplicationApiFilter
    participant F2 as RequestDataDecryptApiFilter
    participant F3 as RequestDataMappingApiFilter
    participant F4 as RequestDataOrderMatchingApiFilter
    participant F5 as TransformTaskDataResolverApiFilter
    participant F6 as TransformTaskInstanceCreateApiFilter
    participant F7 as TransformTaskInstanceRpcApiFilter
    participant F8 as TransformTaskInstanceRpcResponseDataFilter
    participant F9 as TransformTaskInstanceRpcResponseHandleApiFilter

    Client->>Service: transformRequest(appId, signRequest, request, response)
    activate Service

    Note over Service: 1. 参数校验
    Service->>Service: ArgumentAssert.notEmpty(appId)
    Service->>Service: IpCidrValidator.validateIpAccess()

    Note over Service: 2. 创建 ServerApiDataExchange
    Service->>Service: new DefaultServerApiDataExchange(requestDataParam, request, response)

    Note over Service: 3. 执行过滤器链
    Service->>Handler: handle(exchange)
    activate Handler
    Handler->>Chain: filter(exchange)
    activate Chain

    Note over Chain,F1: ═══ Filter 1: 请求应用验证 ═══
    Chain->>F1: filter(exchange, chain)
    F1->>F1: 获取 appId, modelCode
    F1->>F1: 查询 ApplicationData, Api
    F1->>F1: 设置 GATEWAY_SOURCE_APPLICATION_API_DATA
    F1->>Chain: chain.filter(exchange)

    Note over Chain,F2: ═══ Filter 2: 请求数据解密 ═══
    Chain->>F2: filter(exchange, chain)
    F2->>F2: 获取 Api.requestIsEncrypted
    F2->>F2: ApiDataDecryptExecutor.decryptData()
    F2->>F2: 设置 GATEWAY_SOURCE_REQUEST_DATA
    F2->>Chain: chain.filter(exchange)

    Note over Chain,F3: ═══ Filter 3: 数据映射转换 ═══
    Chain->>F3: filter(exchange, chain)
    F3->>F3: 获取 requestDataDefinition
    F3->>F3: 解析 JSON 请求体
    F3->>F3: dataSchemaDefinitionResolver.resolver2RequestData()
    F3->>F3: 设置 GATEWAY_SOURCE_REQUEST_DATA_DECRYPT_BODY
    F3->>Chain: chain.filter(exchange)

    Note over Chain,F4: ═══ Filter 4: 订单匹配 ═══
    Chain->>F4: filter(exchange, chain)
    F4->>F4: 查询 OrderModelMatch
    F4->>F4: 提取订单号 orderNo
    F4->>F4: 查询或创建 OrderInstance
    opt 订单匹配成功
        F4->>F4: 设置 GATEWAY_CURRENT_ORDER_DATA
    end
    F4->>Chain: chain.filter(exchange)

    Note over Chain,F5: ═══ Filter 5: 转换任务解析 ═══
    Chain->>F5: filter(exchange, chain)
    F5->>F5: 查询 TransformTask 列表
    loop 每个转换任务
        F5->>F5: dataTransformExecutorFactory.getExecutor()
        F5->>F5: executor.transformRequest()
        Note over F5: 字段映射 + Schema转换
    end
    F5->>F5: 设置 GATEWAY_TARGET_REQUEST_DATA_LIST
    F5->>Chain: chain.filter(exchange)

    Note over Chain,F6: ═══ Filter 6: 任务实例创建 ═══
    Chain->>F6: filter(exchange, chain)
    F6->>F6: 获取 TaskRequest 列表
    loop 每个请求
        F6->>F6: buildTransformTaskInstance()
        Note over F6: 设置基本信息、请求头<br/>响应定义、源/目标数据、状态
    end
    F6->>F6: 设置 GATEWAY_CURRENT_TRANSFORM_TASK_INSTANCE_LIST
    F6->>Chain: chain.filter(exchange)

    Note over Chain,F7: ═══ Filter 7: 并行RPC执行 ═══
    Chain->>F7: filter(exchange, chain)
    F7->>F7: 获取 TransformTaskInstance 列表
    par 并行执行多个任务
        loop 每个任务实例
            F7->>F7: 创建 CompletableFuture
            F7->>F7: executeTaskInstance()
            Note over F7: RpcExecutor.exec() 执行HTTP请求
            F7->>F7: responseToResult() 解析响应
            F7->>F7: updateTaskStatus() 更新状态
        end
    end
    F7->>F7: 等待所有任务完成 (超时30秒)
    F7->>F7: saveRuntimeData() 保存日志
    F7->>F7: 设置 GATEWAY_CURRENT_CLIENT_RESPONSE_ATTR
    F7->>Chain: chain.filter(exchange)

    Note over Chain,F8: ═══ Filter 8: 响应数据提取 ═══
    Chain->>F8: filter(exchange, chain)
    F8->>F8: 获取 BatchTaskExecutionResult
    loop 每个任务结果
        alt 任务失败
            F8->>F8: 抛出 DataResponseException
        else 任务成功
            F8->>F8: 转换为 TaskResponseData
        end
    end
    F8->>F8: 设置 GATEWAY_CURRENT_CLIENT_RESPONSE_DATA_LIST
    F8->>Chain: chain.filter(exchange)

    Note over Chain,F9: ═══ Filter 9: 响应处理 (终端) ═══
    Chain->>F9: filter(exchange, chain)
    F9->>F9: 获取 TaskRequest + TaskResponseData 列表
    loop 处理每个任务响应
        F9->>F9: processTask()
        alt 需要响应转换
            alt 响应已加密
                F9->>F9: decryptResponseData()
            end
            F9->>F9: transformResponse() 字段映射
            alt 需要重新加密
                F9->>F9: encryptData()
            end
        end
    end
    F9-->>Chain: 返回 List<Object> (最终结果)

    Chain-->>Handler: filter结果
    deactivate Chain
    Handler->>Handler: cleanupResources() 清理上下文
    Handler-->>Service: handle结果
    deactivate Handler

    Note over Service: 4. 处理并返回结果
    Service->>Service: processResultData()
    Service->>Service: buildSuccessResponse()
    Service-->>Client: R.success(resultData)
    deactivate Service
```

### 2.2 整体数据流转图

```mermaid
graph TD
    Start([客户端请求]) --> Param[RequestDataParam<br/>appId, code, param, sign...]
    Param --> Exchange[ServerApiDataExchange<br/>请求上下文]

    Exchange --> F1[Filter1: 应用验证]
    F1 --> |GATEWAY_SOURCE_APPLICATION_API_DATA| F2[Filter2: 数据解密]

    F2 --> |GATEWAY_SOURCE_REQUEST_DATA| F3[Filter3: Schema映射]
    F3 --> |GATEWAY_SOURCE_REQUEST_DATA_DECRYPT_BODY| F4[Filter4: 订单匹配]

    F4 --> |GATEWAY_CURRENT_ORDER_DATA?| F5[Filter5: 任务解析]
    F5 --> |GATEWAY_TARGET_REQUEST_DATA_LIST<br/>List&lt;TaskRequest&gt;| F6[Filter6: 实例创建]

    F6 --> |GATEWAY_CURRENT_TRANSFORM_TASK_INSTANCE_LIST<br/>List&lt;TransformTaskInstance&gt;| F7[Filter7: RPC执行]

    F7 --> |GATEWAY_CURRENT_CLIENT_RESPONSE_ATTR<br/>BatchTaskExecutionResult| F8[Filter8: 数据提取]

    F8 --> |GATEWAY_CURRENT_CLIENT_RESPONSE_DATA_LIST<br/>List&lt;TaskResponseData&gt;| F9[Filter9: 响应处理]

    F9 --> Result[处理结果]
    Result --> Response[R.success响应]
    Response --> End([返回客户端])

    style F1 fill:#e1f5ff
    style F2 fill:#e1f5ff
    style F3 fill:#e1f5ff
    style F4 fill:#fff4e1
    style F5 fill:#ffe1f5
    style F6 fill:#ffe1f5
    style F7 fill:#ffe1f5
    style F8 fill:#e1ffe1
    style F9 fill:#e1ffe1
```

---

## 3. 任务转换和映射流程

### 3.1 任务转换核心流程

```mermaid
flowchart TD
    subgraph RequestStage ["请求阶段 (Filter 5)"]
        Start([开始转换]) --> GetTask[获取 TransformTask 配置]
        GetTask --> CheckTransform{requestTransform?}

        CheckTransform -->|否| NoTransform[DataTransformDefaultExecutor]
        CheckTransform -->|是| RequestTransform[DataTransformRequestExecutor]

        NoTransform --> BuildBase[buildBaseTaskRequestData<br/>获取目标API信息]
        RequestTransform --> BuildBase

        BuildBase --> GetSourceData[获取源请求数据<br/>GATEWAY_SOURCE_REQUEST_DATA]
        GetSourceData --> LoadMapping[加载字段映射配置<br/>FieldMappingRepository]

        LoadMapping --> FieldMapping[字段映射转换<br/>FieldMapping → DataFieldMapping]

        FieldMapping --> ProcessBody[processRequestBody<br/>根据映射规则转换数据]

        ProcessBody --> CheckBodyType{请求体类型?}

        CheckBodyType -->|JSON/OBJECT| ParseMap[parseJsonToMap<br/>转换为Map]
        CheckBodyType -->|JSON_ARRAY| ParseList[parseJsonToList<br/>转换为List]

        ParseMap --> ApplySchema[应用Schema定义<br/>dataSchemaDefinitionResolver]
        ParseList --> ApplySchema

        ApplySchema --> CheckReEncrypt{requestShouldReEncrypt?}

        CheckReEncrypt -->|是| Encrypt[encryptBody<br/>使用目标应用加密算法]
        CheckReEncrypt -->|否| SetBody[设置请求体]
        Encrypt --> SetBody

        SetBody --> StoreContext[存入上下文<br/>GATEWAY_TARGET_REQUEST_DATA_LIST]
    end

    subgraph ResponseStage ["响应阶段 (Filter 9)"]
        StoreContext --> RpcCall[并行RPC执行]
        RpcCall --> GetResponse[获取响应数据]

        GetResponse --> CheckRespTransform{responseTransform?}

        CheckRespTransform -->|否| ReturnRaw[直接返回原始响应]
        CheckRespTransform -->|是| ProcessResp[处理响应转换]

        ProcessResp --> CheckRespEncrypted{响应已加密?}

        CheckRespEncrypted -->|是| Decrypt[decryptResponseData<br/>解密响应数据]
        CheckRespEncrypted -->|否| FieldMappingResp[响应字段映射]

        Decrypt --> FieldMappingResp
        FieldMappingResp --> ParseResp[parseJsonToMap<br/>按字段映射提取]

        ParseResp --> CheckRespReEncrypt{responseShouldReEncrypt?}

        CheckRespReEncrypt -->|是| EncryptResp[encryptData<br/>重新加密响应]
        CheckRespReEncrypt -->|否| ReturnResult[返回结果]
        EncryptResp --> ReturnResult

        ReturnRaw --> FinalResult([最终响应])
        ReturnResult --> FinalResult
    end

    style RequestStage fill:#e8f4fd
    style ResponseStage fill:#d4edda
    style CheckTransform fill:#fff3cd
    style CheckReEncrypt fill:#fff3cd
    style CheckRespTransform fill:#fff3cd
    style CheckRespEncrypted fill:#fff3cd
    style CheckRespReEncrypt fill:#fff3cd
```

### 3.2 字段映射详细流程

```mermaid
sequenceDiagram
    participant Executor as DataTransformRequestExecutor
    participant Repo as FieldMappingRepository
    participant Resolver as DataMappingRequestResolver
    participant Schema as DataSchemaDefinitionResolver

    Executor->>Repo: listByMappingId(mappingId)
    Repo-->>Executor: List<FieldMapping>

    Note over Executor: 字段映射配置结构
    Executor->>Executor: 转换为 DataFieldMapping
    Note over Executor: 源字段: sourceField.fieldPath<br/>目标字段: targetField.fieldCode<br/>类型: targetField.fieldType<br/>必填: targetField.required<br/>默认值: targetField.defaultValue

    Executor->>Resolver: parseJsonToMap(jsonBody, dataFieldMappingList)

    loop 遍历每个字段映射
        Resolver->>Resolver: 根据 paramPath 提取值
        Note over Resolver: 支持嵌套路径: user.name[0].id

        Resolver->>Resolver: 类型转换和验证
        alt 字段为空且必填
            Resolver->>Resolver: 抛出异常
        else 字段为空且有默认值
            Resolver->>Resolver: 使用默认值
        end
    end

    Resolver-->>Executor: Map<String, Object> 转换后数据

    Executor->>Schema: processJsonData(schemaDefinition, data)
    Note over Schema: 按Schema定义构建请求结构
    Schema-->>Executor: Object 符合Schema的数据

    alt requestShouldReEncrypt = true
        Executor->>Executor: encryptBody()
    end
```

### 3.3 Schema解析流程

```mermaid
flowchart TD
    Start([Schema定义]) --> Parse[解析Schema JSON]

    Parse --> CheckType{Schema类型}

    CheckType -->|OBJECT| BuildObject[构建对象结构]
    CheckType -->|ARRAY| BuildArray[构建数组结构]
    CheckType -->|PRIMITIVE| BuildPrimitive[构建原始类型]

    BuildObject --> GetFields[获取字段定义列表]
    GetFields --> LoopFields

    BuildArray --> GetItemSchema[获取元素Schema]
    GetItemSchema --> LoopFields

    BuildPrimitive --> SetValue[设置值]

    LoopFields{遍历字段}
    LoopFields -->|有字段| ProcessField[处理字段]
    LoopFields -->|无字段| Return([返回结构])

    ProcessField --> FieldCheck{字段类型}
    FieldCheck -->|NESTED| Recursive[递归处理嵌套对象]
    FieldCheck -->|REFERENCE| ResolveRef[解析引用]
    FieldCheck -->|PRIMITIVE| SetFieldValue[设置字段值]

    Recursive --> LoopFields
    ResolveRef --> LoopFields
    SetFieldValue --> LoopFields

    style Parse fill:#e1f5ff
    style BuildObject fill:#fff4e1
    style BuildArray fill:#fff4e1
    style ProcessField fill:#ffe1f5
```

---

## 4. 过滤器详细说明

### 4.1 RequestApplicationApiFilter

**职责**: 获取并验证应用和API信息

**输入**:
- `RequestDataParam`: 包含 appId, modelCode

**输出**:
- `GATEWAY_SOURCE_APPLICATION_API_DATA`: ApplicationAPIData

**核心逻辑**:
```java
// 1. 验证 appId
ApplicationData applicationData = applicationRepository.getApplicationDataByAppId(appId);

// 2. 验证 modelCode 并获取 API
Api api = apiRepository.getApiByModelCode(appId, modelCode);

// 3. 构建应用API数据
ApplicationAPIData applicationApiData = new ApplicationAPIData();
applicationApiData.setApplicationData(applicationData);
applicationApiData.setApi(api);
```

---

### 4.2 RequestDataDecryptApiFilter

**职责**: 解密请求数据

**输入**:
- `GATEWAY_SOURCE_APPLICATION_API_DATA`: ApplicationAPIData
- `RequestDataParam.param`: 加密的请求参数

**输出**:
- `GATEWAY_SOURCE_REQUEST_DATA`: Request (解密后)

**核心逻辑**:
```java
// 根据 API 配置决定是否解密
String decryptBody = ApiDataDecryptExecutor.decryptData(
    api.getRequestIsEncrypted(),
    applicationApiData.getApplicationData(),
    param
);

RequestBodyData bodyData = new RequestBodyData();
bodyData.setBodyType(SchemaFieldTypeEnum.STRING);
bodyData.setBody(decryptBody);
```

---

### 4.3 RequestDataMappingApiFilter

**职责**: 应用Schema验证和转换请求数据

**输入**:
- `GATEWAY_SOURCE_APPLICATION_API_DATA`
- `GATEWAY_SOURCE_REQUEST_DATA`

**输出**:
- `GATEWAY_SOURCE_REQUEST_DATA_DECRYPT_BODY`: 解密的Body数据
- 更新 `GATEWAY_SOURCE_REQUEST_DATA`

**核心逻辑**:
```java
// 1. 解析JSON
Map<String, Object> data = parseRequestBody(requestBodyData);

// 2. 应用Schema验证和转换
RequestBodyData processedBodyData = dataSchemaDefinitionResolver.resolver2RequestData(
    requestDataDefinition,
    data
);
```

---

### 4.4 RequestDataOrderMatchingApiFilter

**职责**: 请求匹配订单并处理订单实例

**输入**:
- `GATEWAY_SOURCE_REQUEST_DATA`
- `RequestDataParam.code`

**输出** (可选):
- `GATEWAY_CURRENT_ORDER_DATA`: OrderData

**核心流程**:
```java
// 1. 查询订单模型匹配配置
OrderModelMatch orderModelMatch = orderModelMatchRepository.getByModelCode(taskCode);

// 2. 从请求体提取订单号
String orderNo = extractFromRequestBody(orderModelMatch.getOrderField());

// 3. 查询或创建订单实例
OrderInstance orderInstance = orderInstanceRepository.getByOrderNo(orderNo);
if (orderInstance == null) {
    // 创建新订单实例及任务列表
    createNewOrderWithTasks(orderInfo, taskCode);
}
```

---

### 4.5 TransformTaskDataResolverApiFilter

**职责**: 解析数据转换任务配置，执行请求转换

**输入**:
- `GATEWAY_SOURCE_APPLICATION_API_DATA`
- `RequestDataParam`

**输出**:
- `GATEWAY_TARGET_REQUEST_DATA_LIST`: List<TaskRequest>

**核心逻辑**:
```java
// 1. 查询转换任务列表
List<TransformTask> transformTaskList = transformTaskRepository.listByAppIdAndModelCode(
    applicationData.getAppId(),
    modelCode
);

// 2. 对每个任务执行转换
List<TaskRequest> targetRequestDataList = transformTaskList.stream()
    .map(transformTask -> {
        DataTransformExecutor executor = dataTransformExecutorFactory.getExecutor(
            transformTask.getRequestTransform()
        );
        return executor.transformRequest(exchange, applicationApiData, transformTask);
    })
    .collect(Collectors.toList());
```

---

### 4.6 TransformTaskInstanceCreateApiFilter

**职责**: 创建数据转换任务实例

**输入**:
- `GATEWAY_TARGET_REQUEST_DATA_LIST`

**输出**:
- `GATEWAY_CURRENT_TRANSFORM_TASK_INSTANCE_LIST`: List<TransformTaskInstance>

**核心逻辑**:
```java
List<TransformTaskInstance> transformTaskInstanceList = targetRequestDataList.stream()
    .map(targetRequestData -> buildTransformTaskInstance(exchange, targetRequestData))
    .collect(Collectors.toList());

// 实例包含:
// - 基本信息: taskId, taskName, rpcType, requestUrl
// - 请求头: requestHeaders (JSON格式)
// - 响应定义: targetResponseStructureDefinition
// - 源数据: sourceData, sourceDecryptData
// - 目标数据: targetDecryptData, targetData
// - 状态: TaskStatusEnum.IN_HAND
```

---

### 4.7 TransformTaskInstanceRpcApiFilter

**职责**: 并行执行RPC请求

**输入**:
- `GATEWAY_CURRENT_TRANSFORM_TASK_INSTANCE_LIST`

**输出**:
- `GATEWAY_CURRENT_CLIENT_RESPONSE_ATTR`: BatchTaskExecutionResult

**核心特性**:
- 使用 `CompletableFuture` 实现并行执行
- 30秒超时机制
- 性能监控统计
- 任务日志记录

**核心逻辑**:
```java
for (TransformTaskInstance instance : taskInstances) {
    CompletableFuture<TaskExecutionResult> future = CompletableFuture.supplyAsync(() -> {
        return executeTaskInstance(instance, taskLogs, clientIp);
    }, executorService);
    futureMap.put(targetModelCode, future);
}

// 等待所有任务完成
CompletableFuture<Void> allFutures = CompletableFuture.allOf(
    futureMap.values().toArray(new CompletableFuture[0])
);
batchResult = allFutures.get(30, TimeUnit.SECONDS);
```

---

### 4.8 TransformTaskInstanceRpcResponseDataFilter

**职责**: 提取RPC响应数据

**输入**:
- `GATEWAY_CURRENT_CLIENT_RESPONSE_ATTR`

**输出**:
- `GATEWAY_CURRENT_CLIENT_RESPONSE_DATA_LIST`: List<TaskResponseData>

**核心逻辑**:
```java
List<TaskResponseData> dataList = results.values().stream()
    .map(taskResult -> {
        if (!taskResult.isSuccess()) {
            throw new DataResponseException(taskResult.getErrorMessage());
        }
        TaskResponseData responseData = new TaskResponseData();
        responseData.setTaskId(taskResult.getTaskId());
        responseData.setData(taskResult.getData());
        return responseData;
    })
    .collect(Collectors.toList());
```

---

### 4.9 TransformTaskInstanceRpcResponseHandleApiFilter

**职责**: 处理响应转换、加解密 (终端过滤器)

**输入**:
- `GATEWAY_TARGET_REQUEST_DATA_LIST`
- `GATEWAY_CURRENT_CLIENT_RESPONSE_DATA_LIST`

**输出**:
- 直接返回 `List<Object>`

**处理流程**:
```java
// 1. 构建响应Map
Map<String, TaskResponseData> responseMap = mapResponseDataById(responses);

// 2. 处理每个任务
return requests.stream()
    .map(request -> processTask(exchange, request, responseMap))
    .filter(Objects::nonNull)
    .collect(Collectors.toList());

// 3. processTask 内部逻辑
if (responseTransform) {
    // 解密 -> 字段映射 -> 加密
    if (targetApiData.getResponseIsEncrypted()) {
        decryptResponseData(request, response);
    }
    Object transformed = executor.transformResponse(exchange, response, responseFields);
    if (responseShouldReEncrypt) {
        return encryptData(transformed);
    }
    return transformed;
}
```

---

## 5. 核心类说明

### 5.1 类层次结构

```
ServerApiDataExchange (请求上下文)
├── RequestDataParam (请求参数)
├── HttpServletRequest (原始请求)
├── HttpServletResponse (原始响应)
└── attributes (上下文属性Map)

TaskRequest (任务请求数据)
├── transformTask: TransformTask
├── targetApiData: ApiData
├── targetApplicationData: ApplicationData
├── url: String
├── method: HttpMethod
├── headers: Map<String, String>
├── originalBody: RequestBodyData (原始加密)
├── originalDecryptBody: RequestBodyData (原始解密)
├── body: RequestBodyData (转换后)
└── encryptBody: RequestBodyData (转换后加密)

TransformTaskInstance (任务实例)
├── id: Long
├── taskId: String
├── taskName: String
├── rpcType: String
├── requestUrl: String
├── requestHeaders: String (JSON)
├── sourceData: String
├── targetData: String
├── status: String
└── targetResponseStructureDefinition: String

TaskExecutionResult (任务执行结果)
├── taskId: String
├── targetModelCode: String
├── success: boolean
├── errorCode: String
├── errorMessage: String
├── data: Object
├── duration: long
├── startTime: LocalDateTime
└── endTime: LocalDateTime

BatchTaskExecutionResult (批量执行结果)
├── batchId: String
├── startTime: LocalDateTime
├── results: Map<String, TaskExecutionResult>
├── successCount: long
└── failedCount: long
```

### 5.2 DataTransformExecutor 执行器

```
DataTransformExecutor (接口)
├── transformRequest(): TaskRequest
├── transformResponse(): Object
└── named(): String

AbstractDataTransformExecutor (抽象类)
├── buildBaseTaskRequestData()
├── setupRequestBodyFormats()
├── processRequestBody()
├── encryptBody()
└── cleanup()

DataTransformRequestExecutor (请求转换执行器)
└── 实现字段映射转换逻辑

DataTransformDefaultExecutor (默认执行器)
└── 不做转换，直接传递数据
```

---

## 6. 上下文数据流转

### 6.1 上下文常量定义

| 常量名 | 类型 | 说明 | 设置过滤器 | 使用过滤器 |
|--------|------|------|------------|------------|
| `GATEWAY_SOURCE_APPLICATION_API_DATA` | ApplicationAPIData | 应用和API信息 | Filter1 | Filter2-9 |
| `GATEWAY_SOURCE_REQUEST_DATA` | Request | 原始请求数据 | Filter2 | Filter3,4,5,6 |
| `GATEWAY_SOURCE_REQUEST_DATA_DECRYPT_BODY` | Map | 解密后的Body | Filter3 | Filter5 |
| `GATEWAY_CURRENT_ORDER_DATA` | OrderData | 订单数据 | Filter4 | Filter7 |
| `GATEWAY_TARGET_REQUEST_DATA_LIST` | List<TaskRequest> | 转换后的请求列表 | Filter5 | Filter6,9 |
| `GATEWAY_CURRENT_TRANSFORM_TASK_INSTANCE_LIST` | List<TransformTaskInstance> | 任务实例列表 | Filter6 | Filter7 |
| `GATEWAY_CURRENT_CLIENT_RESPONSE_ATTR` | BatchTaskExecutionResult | 批量执行结果 | Filter7 | Filter8 |
| `GATEWAY_CURRENT_CLIENT_RESPONSE_DATA_LIST` | List<TaskResponseData> | 响应数据列表 | Filter8 | Filter9 |

### 6.2 数据流转时序图

```mermaid
graph LR
    A[Filter1<br/>应用验证] -->|设置| B[GATEWAY_SOURCE_APPLICATION_API_DATA]
    B --> C[Filter2<br/>数据解密]
    C -->|设置| D[GATEWAY_SOURCE_REQUEST_DATA]
    D --> E[Filter3<br/>Schema映射]
    E -->|设置| F[GATEWAY_SOURCE_REQUEST_DATA_DECRYPT_BODY]
    F --> G[Filter4<br/>订单匹配]
    G -->|可选设置| H[GATEWAY_CURRENT_ORDER_DATA]
    H --> I[Filter5<br/>任务解析]
    I -->|设置| J[GATEWAY_TARGET_REQUEST_DATA_LIST]
    J --> K[Filter6<br/>实例创建]
    K -->|设置| L[GATEWAY_CURRENT_TRANSFORM_TASK_INSTANCE_LIST]
    L --> M[Filter7<br/>RPC执行]
    M -->|设置| N[GATEWAY_CURRENT_CLIENT_RESPONSE_ATTR]
    N --> O[Filter8<br/>数据提取]
    O -->|设置| P[GATEWAY_CURRENT_CLIENT_RESPONSE_DATA_LIST]
    P --> Q[Filter9<br/>响应处理]
    Q -->|读取 J,P| R[返回结果]

    style B fill:#e1f5ff
    style D fill:#e1f5ff
    style F fill:#e1f5ff
    style H fill:#fff4e1
    style J fill:#ffe1f5
    style L fill:#ffe1f5
    style N fill:#e1ffe1
    style P fill:#e1ffe1
```

---

## 附录

### A. 相关文件路径

```
data-gateway-server/src/main/java/org/apollo/data/gateway/
├── domain/service/openapi/
│   └── RequestAPIServiceImpl.java           # 服务入口
├── infrastructure/framework/
│   ├── filter/                              # 过滤器
│   │   ├── ApiFilter.java                   # 过滤器接口
│   │   ├── RequestApplicationApiFilter.java
│   │   ├── RequestDataDecryptApiFilter.java
│   │   ├── RequestDataMappingApiFilter.java
│   │   ├── RequestDataOrderMatchingApiFilter.java
│   │   ├── TransformTaskDataResolverApiFilter.java
│   │   ├── TransformTaskInstanceCreateApiFilter.java
│   │   ├── TransformTaskInstanceRpcApiFilter.java
│   │   ├── TransformTaskInstanceRpcResponseDataFilter.java
│   │   └── TransformTaskInstanceRpcResponseHandleApiFilter.java
│   ├── chain/                                # 责任链
│   │   ├── ApiFilterChain.java
│   │   └── DefaultApiFilterChain.java
│   ├── handler/                              # 处理器
│   │   ├── ApiDataHandler.java
│   │   └── FilteringApiDataHandler.java
│   ├── executor/                             # 执行器
│   │   ├── DataTransformExecutor.java
│   │   ├── AbstractDataTransformExecutor.java
│   │   ├── DataTransformRequestExecutor.java
│   │   ├── DataTransformDefaultExecutor.java
│   │   └── DataTransformExecutorFactory.java
│   └── web/                                  # Web组件
│       ├── ServerApiDataExchange.java
│       └── DefaultServerApiDataExchange.java
└── infrastructure/framework/constant/
    └── GatewayConstant.java                  # 上下文常量定义
```

### B. 流程图图例说明

- **蓝色背景**: 请求处理阶段过滤器
- **黄色背景**: 订单处理相关
- **粉色背景**: 任务转换处理阶段
- **绿色背景**: 响应处理阶段过滤器
- **菱形**: 条件判断节点
- **圆角矩形**: 开始/结束节点
- **平行线**: 并行执行

---

> **文档维护**: 本文档应随代码变更同步更新
> **问题反馈**: 如有疑问，请联系开发团队
