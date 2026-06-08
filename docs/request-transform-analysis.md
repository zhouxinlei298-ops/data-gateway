# RequestAPIServiceImpl.transformRequest 流程分析

> 注意：这是订单功能下线前的历史分析快照，其中订单匹配、`OrderData`、订单实例/工作流相关描述已经废弃。当前代码不再支持订单相关功能，也不再保留订单 DB/Mongo 访问代码。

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

### 2.1 服务入口流程

```mermaid
flowchart LR
    A[客户端] --> B[RequestAPIServiceImpl]
    B --> C[1.参数校验]
    C --> D[2.IP访问验证]
    D --> E[3.创建Exchange上下文]
    E --> F[FilteringApiDataHandler]
    F --> G[执行过滤器链]
    G --> H[4.处理返回结果]
    H --> I[返回R.success]

    style A fill:#f0f0f0
    style B fill:#e1f5ff
    style F fill:#fff4e1
    style I fill:#e1ffe1
```

### 2.2 请求阶段流程 (Filter 1-6)

```mermaid
flowchart LR
    A[FilterChain] --> B[F1应用验证]
    B --> C[F2数据解密]
    C --> D[F3 Schema映射]
    D --> E[F4订单匹配]
    E --> F[F5任务解析]
    F --> G[F6实例创建]

    B -->|输出| BOUT[APPLICATION_API_DATA]
    C -->|输出| COUT[SOURCE_REQUEST_DATA]
    D -->|输出| DOUT[DECRYPT_BODY]
    E -->|输出| EOUT[ORDER_DATA]
    F -->|输出| FOUT[REQUEST_DATA_LIST]
    G -->|输出| GOUT[INSTANCE_LIST]

    GOUT --> H[返回Chain]

    style B fill:#e1f5ff
    style C fill:#e1f5ff
    style D fill:#e1f5ff
    style E fill:#fff4e1
    style F fill:#ffe1f5
    style G fill:#ffe1f5
    style H fill:#d4edda
```

### 2.3 响应阶段流程 (Filter 7-9)

```mermaid
flowchart TB
    A[FilterChain] --> B[F7 RPC执行]

    subgraph parallel ["并行执行"]
        B --> C1[任务1]
        B --> C2[任务2]
        B --> C3[任务N]

        C1 --> D[等待全部完成<br/>30s超时]
        C2 --> D
        C3 --> D
    end

    D --> E[F8数据提取]
    E --> F{检查状态}

    F -->|失败| G[抛出异常]
    F -->|成功| H[转换为TaskResponseData]

    H --> I[F9响应处理]
    I --> J{需要转换?}

    J -->|是| K[解密-字段映射-加密]
    J -->|否| L[直接返回]

    K --> M[返回结果]
    L --> M

    style A fill:#f0f0f0
    style B fill:#ffe1f5
    style E fill:#e1ffe1
    style I fill:#e1ffe1
    style M fill:#d4edda
    style G fill:#ffcccc
```

### 2.4 整体数据流转图

```mermaid
graph LR
    A[客户端请求] --> B[Filter1: 应用验证]
    B --> C[Filter2: 数据解密]
    C --> D[Filter3: Schema映射]
    D --> E[Filter4: 订单匹配]
    E --> F[Filter5: 任务解析]
    F --> G[Filter6: 实例创建]
    G --> H[Filter7: RPC执行]
    H --> I[Filter8: 数据提取]
    I --> J[Filter9: 响应处理]
    J --> K[返回客户端]

    style A fill:#f0f0f0
    style B fill:#e1f5ff
    style C fill:#e1f5ff
    style D fill:#e1f5ff
    style E fill:#fff4e1
    style F fill:#ffe1f5
    style G fill:#ffe1f5
    style H fill:#ffe1f5
    style I fill:#e1ffe1
    style J fill:#e1ffe1
    style K fill:#f0f0f0
```

---

## 3. 任务转换和映射流程

### 3.1 任务转换核心流程

#### 3.1.1 用户视角流程（简化版）

```mermaid
flowchart LR
    subgraph rpcRequest ["　请求处理阶段　"]
        direction TB
        A([用户发起请求]) --> B[网关接收请求]
        B --> C[解析转换任务配置]
        C --> D{需要格式转换?}

        D -->|不需要| E[直接转发请求]
        D -->|需要| F[字段映射转换]

        F --> G[按目标格式重组数据]

        E --> H{需要加密?}
        G --> H

        H -->|是| I[加密请求数据]
        H -->|否| J[发送到目标系统]

        I --> J
    end

    subgraph response ["　响应处理阶段　"]
        direction TB
        K[接收目标系统响应]
        K --> L{需要转换响应?}

        L -->|不需要| M[直接返回给用户]
        L -->|需要| N{响应已加密?}

        N -->|是| O[解密响应数据]
        N -->|否| P[字段映射提取]

        O --> P

        P --> Q{返回时需要加密?}

        Q -->|是| R[加密响应数据]
        Q -->|否| S([返回最终结果])

        R --> S
        M --> S
    end

    rpcRequest -->|目标系统调用| response

    style A fill:#e8f4fd
    style S fill:#d4edda
    style D fill:#fff3cd
    style H fill:#fff3cd
    style L fill:#fff3cd
    style N fill:#fff3cd
    style Q fill:#fff3cd
    style E fill:#ffe1f5
    style F fill:#ffe1f5
    style G fill:#ffe1f5
    style I fill:#ffe1f5
    style J fill:#ffe1f5
    style K fill:#ffe1f5
    style M fill:#e1ffe1
    style O fill:#e1ffe1
    style P fill:#e1ffe1
    style R fill:#e1ffe1
    style rpcRequest fill:#f8f9fa,stroke:#dee2e6,stroke-width:2px
    style response fill:#f8f9fa,stroke:#dee2e6,stroke-width:2px
```

**流程说明**：

| 阶段 | 步骤 | 说明 |
|------|------|------|
| **请求处理** | 接收用户请求 | 网关接收外部系统的API调用请求 |
| | 解析转换任务配置 | 根据API编码查找对应的转换任务配置 |
| | 判断是否转换 | 检查源系统和目标系统的数据格式是否一致 |
| | 字段映射转换 | 将源系统字段映射到目标系统字段 |
| | 数据格式重组 | 按目标系统要求的格式重组数据 |
| | 数据加密 | 如果目标系统要求加密，则进行加密处理 |
| | 发送请求 | 将处理后的数据发送到目标系统 |
| **响应处理** | 接收响应 | 接收目标系统的返回数据 |
| | 判断是否转换 | 检查是否需要转换响应格式 |
| | 响应解密 | 如果响应是加密的，先进行解密 |
| | 字段提取 | 按配置提取需要的字段数据 |
| | 响应加密 | 如果需要，对最终响应进行加密 |
| | 返回用户 | 将最终结果返回给调用方 |

---

#### 3.1.2 技术实现流程（详细版）

```mermaid
flowchart TD
    Start([开始转换]) --> GetTask[获取 TransformTask 配置]
    GetTask --> CheckTransform{需要转换?}

    CheckTransform -->|否| NoTransform[DataTransformDefaultExecutor]
    CheckTransform -->|是| RequestTransform[DataTransformRequestExecutor]

    NoTransform --> BuildBase[构建基础请求数据]
    RequestTransform --> BuildBase

    BuildBase --> GetSourceData[获取源请求数据]
    GetSourceData --> LoadMapping[加载字段映射配置]

    LoadMapping --> FieldMapping[字段映射转换]
    FieldMapping --> ProcessBody[处理请求体转换]

    ProcessBody --> CheckBodyType{请求体类型}

    CheckBodyType -->|JSON/OBJECT| ParseMap[转换为Map]
    CheckBodyType -->|JSON_ARRAY| ParseList[转换为List]

    ParseMap --> ApplySchema[应用Schema定义]
    ParseList --> ApplySchema

    ApplySchema --> CheckReEncrypt{需要重新加密?}

    CheckReEncrypt -->|是| Encrypt[加密请求体]
    CheckReEncrypt -->|否| SetBody[设置请求体]
    Encrypt --> SetBody

    SetBody --> RpcCall[并行RPC执行]
    RpcCall --> GetResponse[获取响应数据]

    GetResponse --> CheckRespTransform{需要响应转换?}

    CheckRespTransform -->|否| ReturnRaw[返回原始响应]
    CheckRespTransform -->|是| ProcessResp[处理响应转换]

    ProcessResp --> CheckRespEncrypted{响应已加密?}

    CheckRespEncrypted -->|是| Decrypt[解密响应]
    CheckRespEncrypted -->|否| FieldMappingResp[字段映射]

    Decrypt --> FieldMappingResp
    FieldMappingResp --> ParseResp[按字段映射提取]

    ParseResp --> CheckRespReEncrypt{需要重新加密?}

    CheckRespReEncrypt -->|是| EncryptResp[加密响应]
    CheckRespReEncrypt -->|否| ReturnResult[返回结果]
    EncryptResp --> ReturnResult

    ReturnRaw --> FinalResult([最终响应])
    ReturnResult --> FinalResult

    style Start fill:#e8f4fd
    style FinalResult fill:#d4edda
    style CheckTransform fill:#fff3cd
    style CheckReEncrypt fill:#fff3cd
    style CheckRespTransform fill:#fff3cd
    style CheckRespEncrypted fill:#fff3cd
    style CheckRespReEncrypt fill:#fff3cd
```

### 3.2 字段映射详细流程

```mermaid
flowchart TD
    A[转换执行器] --> B[映射配置库]
    B --> C[返回映射配置]
    C --> D[转换为DataFieldMapping]

    D --> E[映射解析器]

    subgraph loop ["遍历每个字段"]
        E --> F{字段处理}
        F --> G[根据路径提取值]
        G --> H[类型转换验证]

        H --> I{字段为空?}
        I -->|必填| J[抛出异常]
        I -->|有默认值| K[使用默认值]
        I -->|正常| L[继续下一个]

        K --> L
        L --> F
    end

    loop --> M[返回转换后数据]
    M --> N[Schema解析器]
    N --> O[返回符合Schema数据]

    O --> P{需要加密?}
    P -->|是| Q[加密数据]
    P -->|否| R[完成]
    Q --> R

    style A fill:#e1f5ff
    style J fill:#ffcccc
    style R fill:#d4edda
```

### 3.3 Schema解析流程

```mermaid
flowchart TD
    Start([Schema定义]) --> Parse[解析Schema JSON]
    Parse --> CheckType{Schema类型}

    CheckType -->|OBJECT| BuildObject[构建对象结构]
    CheckType -->|ARRAY| BuildArray[构建数组结构]
    CheckType -->|PRIMITIVE| BuildPrimitive[构建原始类型]

    BuildObject --> GetFields[获取字段定义]
    BuildArray --> GetItemSchema[获取元素Schema]
    BuildPrimitive --> SetValue[设置值]

    GetFields --> ProcessField[处理字段]
    GetItemSchema --> ProcessField

    ProcessField --> FieldCheck{字段类型}

    FieldCheck -->|NESTED| Recursive[递归处理]
    FieldCheck -->|REFERENCE| ResolveRef[解析引用]
    FieldCheck -->|PRIMITIVE| SetFieldValue[设置值]

    Recursive --> NextField{还有字段?}
    ResolveRef --> NextField
    SetFieldValue --> NextField

    NextField -->|是| ProcessField
    NextField -->|否| Return([返回结构])

    SetValue --> Return

    style Start fill:#e1f5ff
    style Return fill:#d4edda
    style CheckType fill:#fff3cd
    style FieldCheck fill:#fff3cd
    style NextField fill:#fff3cd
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
    .map(rpcRequest -> processTask(exchange, rpcRequest, responseMap))
    .filter(Objects::nonNull)
    .collect(Collectors.toList());

// 3. processTask 内部逻辑
if (responseTransform) {
    // 解密 -> 字段映射 -> 加密
    if (targetApiData.getResponseIsEncrypted()) {
        decryptResponseData(rpcRequest, response);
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

### 6.2 上下文数据流转图

```mermaid
graph LR
    subgraph rpcRequest ["请求阶段"]
        A1[F1应用验证] -->|API_DATA| A2[F2数据解密]
        A2 -->|REQ_DATA| A3[F3 Schema映射]
        A3 -->|DECRYPT_BODY| A4[F4订单匹配]
        A4 -->|ORDER_DATA| A5[F5任务解析]
        A5 -->|DATA_LIST| A6[F6实例创建]
        A6 -->|INSTANCE_LIST| A7[F7 RPC执行]
    end

    subgraph response ["响应阶段"]
        A7 -->|RESPONSE_ATTR| B1[F8数据提取]
        B1 -->|DATA_LIST| B2[F9响应处理]
        B2 --> R[返回结果]
    end

    style A1 fill:#e1f5ff
    style A2 fill:#e1f5ff
    style A3 fill:#e1f5ff
    style A4 fill:#fff4e1
    style A5 fill:#ffe1f5
    style A6 fill:#ffe1f5
    style A7 fill:#ffe1f5
    style B1 fill:#e1ffe1
    style B2 fill:#e1ffe1
    style R fill:#f0f0f0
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
