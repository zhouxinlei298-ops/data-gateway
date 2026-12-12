# ApiFilter 深度分析报告

> **📌 文档定位**　类型：技术分析 · 受众：想深入理解 ApiFilter 链路者 · 状态：历史快照（订单功能下线前，不再更新；订单相关内容已废弃）· 真相源：代码与 [AGENTS.md](../../../AGENTS.md)（冲突时以 AGENTS.md 为准）

> 注意：这是订单功能下线前的历史分析快照，其中 `RequestDataOrderMatchingApiFilter`、`OrderData`、订单实例/工作流相关描述已经废弃。当前代码不再支持订单匹配，也不再保留订单 DB/Mongo 访问代码。

## Context

本分析旨在深入理解 Data Gateway 项目中 **ApiFilter 过滤器链** 的完整架构设计、运行机制和每个过滤器的具体职责。该过滤器链是整个数据网关的核心请求处理管道，负责从请求验证到响应返回的全流程。

---

## 一、架构总览

ApiFilter 采用**自定义责任链模式**，独立于 Servlet Filter 和 Spring Security，在应用层实现了一套完整的请求处理管道。

### 架构层次

```
┌─────────────────────────────────────────────────────────────────┐
│                    HTTP Request 入口                              │
│              DataController (/openapi/pushData)                  │
└───────────────────────────┬─────────────────────────────────────┘
                            │
                            ▼
┌─────────────────────────────────────────────────────────────────┐
│              RequestAPIServiceImpl.transformRequest()            │
│         创建 DefaultServerApiDataExchange → 调用 handler         │
└───────────────────────────┬─────────────────────────────────────┘
                            │
                            ▼
┌─────────────────────────────────────────────────────────────────┐
│              FilteringApiDataHandler.handle()                    │
│         创建 DefaultApiFilterChain → 执行过滤器链                 │
│         finally: RequestContextCleanupManager 清理资源            │
└───────────────────────────┬─────────────────────────────────────┘
                            │
         ┌──────────────────┼──────────────────┐
         ▼                  ▼                  ▼
   ┌───────────┐    ┌───────────┐      ┌───────────┐
   │ Filter 1  │───▶│ Filter 2  │─...─▶│ Filter 9  │
   │ (验证)     │    │ (解密)     │      │ (响应处理) │
   └───────────┘    └───────────┘      └───────────┘
         每个Filter通过 exchange.getAttributes() 传递数据
```

### 核心设计模式

1. **责任链模式** — `ApiFilter` → `ApiFilterChain` → `DefaultApiFilterChain`
2. **适配器模式** — `ApiFilterAdapter` 包装任意 `ApiFilter`
3. **装饰器模式** — `OrderedApiFilter` 为过滤器添加排序能力
4. **策略模式** — `DataTransformExecutorFactory` 根据任务类型选择不同的执行器

---

## 二、核心接口与类

### 2.1 ApiFilter 接口

**文件**: `data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/filter/ApiFilter.java`

```java
public interface ApiFilter {
    Object filter(ServerApiDataExchange exchange, ApiFilterChain chain);
}
```

- 极简设计，仅一个方法
- 返回 `Object` 允许过滤器在任意位置终止链并返回结果
- 过滤器通过 `chain.filter(exchange)` 将控制权传递给下一个过滤器

### 2.2 ApiFilterChain 接口 & DefaultApiFilterChain 实现

**文件**: `infrastructure/framework/chain/ApiFilterChain.java`, `DefaultApiFilterChain.java`

```java
public class DefaultApiFilterChain implements ApiFilterChain {
    private final int index;
    private final List<ApiFilter> filters;

    @Override
    public Object filter(ServerApiDataExchange exchange) {
        if (this.index < filters.size()) {
            ApiFilter filter = filters.get(this.index);
            DefaultApiFilterChain chain = new DefaultApiFilterChain(this, this.index + 1);
            return filter.filter(exchange, chain);
        } else {
            return null;
        }
    }
}
```

**关键设计点**:
- **不可变链**: `filters` 列表在构造时确定，运行时不改变
- **递归式推进**: 每次调用 `filter()` 创建新的 `DefaultApiFilterChain` 实例（index+1），通过创建新对象而非修改状态来推进链
- **终止条件**: `index >= filters.size()` 时返回 null，链自然终止
- **短路能力**: 任何过滤器可以不调用 `chain.filter(exchange)` 来终止链（如验证失败直接返回）

### 2.3 ServerApiDataExchange — 请求上下文交换器

**文件**: `infrastructure/framework/web/ServerApiDataExchange.java`, `DefaultServerApiDataExchange.java`

这是过滤器链中数据流转的核心载体，类似 Spring 的 `ServerWebExchange`：

| 组件 | 作用 |
|------|------|
| `HttpServletRequest` | 原始HTTP请求 |
| `HttpServletResponse` | 原始HTTP响应 |
| `RequestDataParam` | 请求参数（appId, code, param, sign, timestamp, nonce） |
| `Map<String, Object> attributes` | **ConcurrentHashMap** — 过滤器间数据传递的核心机制 |

`attributes` 的 key 由 `GatewayConstant` 定义，充当过滤器间的"通信协议"：

```
GATEWAY_SOURCE_APPLICATION_API_DATA    → Filter 1 写入，后续读取
GATEWAY_SOURCE_REQUEST_DATA            → Filter 2 写入，后续读取/修改
GATEWAY_SOURCE_REQUEST_DATA_DECRYPT_BODY → Filter 3 写入原始解密数据
GATEWAY_CURRENT_ORDER_DATA             → Filter 4 写入匹配到的订单
GATEWAY_TARGET_REQUEST_DATA_LIST       → Filter 5 写入转换后的请求列表
GATEWAY_CURRENT_TRANSFORM_TASK_INSTANCE_LIST → Filter 5 写入任务实例列表
GATEWAY_CURRENT_CLIENT_RESPONSE_ATTR   → Filter 6 写入RPC执行结果
GATEWAY_CURRENT_TASK_LOG_LIST          → Filter 6 写入任务日志
GATEWAY_CURRENT_CLIENT_RESPONSE_DATA_LIST → Filter 8 写入处理后的响应数据
```

### 2.4 FilteringApiDataHandler — 过滤器链编排器

**文件**: `infrastructure/framework/handler/FilteringApiDataHandler.java`

```java
public class FilteringApiDataHandler implements ApiDataHandler {
    private final List<ApiFilter> sortedApiFilters;

    public FilteringApiDataHandler(List<ApiFilter> apiFilters) {
        this.sortedApiFilters = sortFilters(loadFilters(apiFilters));
    }

    @Override
    public Object handle(ServerApiDataExchange exchange) {
        try {
            return new DefaultApiFilterChain(sortedApiFilters).filter(exchange);
        } finally {
            cleanupResources(exchange);
        }
    }
}
```

**关键设计点**:
- **初始化时排序**: `sortFilters()` 使用 Spring 的 `AnnotationAwareOrderComparator`，仅在构造时执行一次
- **双重包装**: `loadFilters()` 先用 `ApiFilterAdapter` 包装，再根据是否实现 `Ordered` 用 `OrderedApiFilter` 装饰
- **资源清理保障**: `finally` 块确保无论过滤器链是否抛异常，资源都会被清理
- **不可变过滤器列表**: `Collections.unmodifiableList()` 防止运行时修改

### 2.5 排序机制 — SortedApiEnum

**文件**: `infrastructure/framework/filter/SortedApiEnum.java`

```
执行顺序    枚举值                                    Order值
──────────────────────────────────────────────────────────────────
   1       REQUEST_APPLICATION_FILTER                Integer.MIN_VALUE
   2       REQUEST_DATA_DECRYPT_FILTER               Integer.MIN_VALUE + 1
   3       REQUEST_DATA_MAPPING_FILTER               Integer.MIN_VALUE + 2
   4       REQUEST_DATA_ORDER_MATCHING_FILTER        Integer.MIN_VALUE + 3
   5       TRANSFORM_TASK_INSTANCE_CREATE_FILTER     Integer.MIN_VALUE + 4
   6       TRANSFORM_TASK_INSTANCE_RPC_FILTER        Integer.MIN_VALUE + 5
   7       TRANSFORM_TASK_INSTANCE_PERSIST_FILTER    Integer.MIN_VALUE + 6
   8       TRANSFORM_TASK_RPC_RESPONSE_DATA_FILTER   Integer.MIN_VALUE + 7
   9       TRANSFORM_TASK_RPC_RESPONSE_HANDLE_FILTER Integer.MAX_VALUE
```

使用 `Integer.MIN_VALUE` 起步确保在 Spring 排序中拥有最高优先级，`Integer.MAX_VALUE` 确保响应处理总是最后执行。

---

## 三、9个过滤器详解

### Filter 1: RequestApplicationApiFilter — 应用验证

**文件**: `infrastructure/framework/filter/RequestApplicationApiFilter.java`
**Order**: `Integer.MIN_VALUE`

**职责**: 验证请求的应用和API信息是否合法

**流程**:
1. 校验 `appId` 非空
2. 从 `ApplicationRepository` 查询应用信息 → 设置租户ID到 `RequestLocalContextHolder`
3. 从 `ApiRepository` 查询API信息（通过 appId + modelCode）
4. 校验API状态是否启用
5. 组装 `ApplicationAPIData`（包含 applicationData + api）→ 存入 exchange attributes

**数据流**: `RequestDataParam` → `ApplicationAPIData`（写入 attributes）

### Filter 2: RequestDataDecryptApiFilter — 数据解密

**文件**: `infrastructure/framework/filter/RequestDataDecryptApiFilter.java`
**Order**: `Integer.MIN_VALUE + 1`

**职责**: 根据API配置决定是否解密请求数据

**流程**:
1. 读取上一步的 `ApplicationAPIData`
2. 获取原始请求参数 `param`
3. 调用 `ApiDataDecryptExecutor.decryptData()` 根据加密标志解密
4. 构建 `Request` 对象（包含 `RequestBodyData`）→ 存入 attributes

**依赖**: `ApiDataDecryptExecutor`（构造器注入）

### Filter 3: RequestDataMappingApiFilter — Schema 验证与转换

**文件**: `infrastructure/framework/filter/RequestDataMappingApiFilter.java`
**Order**: `Integer.MIN_VALUE + 2`

**职责**: 根据 API 的 `requestDataDefinition` 验证和转换请求数据

**流程**:
1. 获取上一步的 `Request` 对象和 `ApplicationAPIData`
2. 解析请求体 JSON 为 `Map<String, Object>`
3. **保存原始解密数据** → `GATEWAY_SOURCE_REQUEST_DATA_DECRYPT_BODY`
4. 调用 `DataSchemaDefinitionResolver.resolver2RequestData()` 应用 Schema 转换
5. 更新 `Request` 的 body 为转换后的数据

**关键**: 这一步将外部格式的数据转换为内部标准格式

### Filter 4: RequestDataOrderMatchingApiFilter — 订单匹配

**文件**: `infrastructure/framework/filter/RequestDataOrderMatchingApiFilter.java`
**Order**: `Integer.MIN_VALUE + 3`

**职责**: 根据请求中的字段值匹配或创建订单

**流程**:
1. 通过 `OrderModelMatchRepository` 查询模型匹配配置
2. 从转换后的请求体中提取订单字段（`orderField`）和订单名称字段（`orderFieldName`）
3. 调用 `OrderMatchingService.getOrCreateOrderInstance()` 匹配/创建订单
4. 将 `OrderData` 存入 attributes

**特点**: 订单匹配是可选的，如果没有匹配配置则跳过（返回 null 直接继续链）

### Filter 5: TransformTaskInstanceCreateApiFilter — 任务创建

**文件**: `infrastructure/framework/filter/TransformTaskInstanceCreateApiFilter.java`
**Order**: `Integer.MIN_VALUE + 4`

**职责**: 查询转换任务配置，执行请求转换，创建任务实例

**流程**:
1. 查询该 appId + modelCode 下的所有 `TransformTask` 配置
2. 对每个 TransformTask：
   - 通过 `DataTransformExecutorFactory` 获取对应的执行器
   - 调用 `executor.transformRequest()` 转换请求为目标API格式
3. 将 `TaskRequest` 列表转换为 `TransformTaskInstanceDocument` 列表（MongoDB文档）
4. 设置任务实例的各种属性（基本信息、请求头、响应定义、源/目标数据、状态）
5. 生成雪花ID作为实例ID
6. 将任务实例列表和任务请求列表存入 attributes

**这是最复杂的过滤器**，包含了大量数据组装逻辑。

### Filter 6: TransformTaskInstanceRpcApiFilter — RPC 执行

**文件**: `infrastructure/framework/filter/TransformTaskInstanceRpcApiFilter.java`
**Order**: `Integer.MIN_VALUE + 5`

**职责**: 并行执行所有任务的 RPC 调用

**流程**:
1. 获取任务实例列表
2. 委托 `BatchTaskExecutionService.executeBatch()` 并行执行
3. 收集执行结果 `BatchTaskExecutionResult` 和日志列表
4. 异步写入每日统计（`TransformTaskDailyStatsAsyncService`）
5. 结果存入 attributes

**设计**: 定位为"薄编排器"，将并行执行逻辑委托给 `BatchTaskExecutionService`

### Filter 7: TransformTaskInstancePersistFilter — 数据持久化

**文件**: `infrastructure/framework/filter/TransformTaskInstancePersistFilter.java`
**Order**: `Integer.MIN_VALUE + 6`

**职责**: 将运行时数据持久化到 MongoDB

**流程**:
1. 获取订单数据、任务实例列表、任务日志列表
2. 调用 `TaskRuntimeStoreService.saveRuntimeData()` 批量保存
3. **持久化失败不影响响应返回**（catch Exception 仅记录日志）

### Filter 8: TransformTaskInstanceRpcResponseDataFilter — 响应数据处理

**文件**: `infrastructure/framework/filter/TransformTaskInstanceRpcResponseDataFilter.java`
**Order**: `Integer.MIN_VALUE + 7`

**职责**: 从批量执行结果中提取并验证响应数据

**流程**:
1. 获取 `BatchTaskExecutionResult`
2. 遍历每个任务结果：
   - 如果任务失败 → 抛出 `DataResponseException`
   - 如果成功 → 收集为 `TaskResponseData`
3. 将成功响应列表存入 attributes

### Filter 9: TransformTaskInstanceRpcResponseHandleApiFilter — 响应转换（终态）

**文件**: `infrastructure/framework/filter/TransformTaskInstanceRpcResponseHandleApiFilter.java`
**Order**: `Integer.MAX_VALUE`

**职责**: 处理API响应数据的转换、解密和加密逻辑

**流程**:
1. 获取响应数据列表和请求数据列表
2. 对每个任务：
   - **无需字段映射**: 直接转换响应并返回
   - **需要字段映射** (`responseTransform=true`):
     - 解密响应（如果加密）
     - 执行字段映射转换
     - 重新加密（如果配置要求）
3. **不调用 `chain.filter()`** — 作为责任链的终端节点
4. 返回转换后的响应数据列表

---

## 四、数据流转全景图

```
RequestAPIServiceImpl
  │
  ├─ RequestDataParam {appId, code, param, sign, timestamp, nonce}
  │
  ▼
Filter 1 (验证) ─── 写入 ─▶ ApplicationAPIData
  │
  ▼
Filter 2 (解密) ─── 写入 ─▶ Request {RequestBodyData}
  │
  ▼
Filter 3 (映射) ─── 读取原始body ─▶ Map<String,Object>
  │               写入原始数据 ─▶ GATEWAY_SOURCE_REQUEST_DATA_DECRYPT_BODY
  │               Schema转换 ─▶ 更新 Request.body
  ▼
Filter 4 (订单) ─── 写入 ─▶ OrderData (可选)
  │
  ▼
Filter 5 (任务创建) ─ 写入 ─▶ List<TaskRequest>
  │                    写入 ─▶ List<TransformTaskInstanceDocument>
  ▼
Filter 6 (RPC执行) ─ 写入 ─▶ BatchTaskExecutionResult
  │                    写入 ─▶ List<TransformTaskLogDocument>
  ▼
Filter 7 (持久化) ── 读取并保存到 MongoDB
  │
  ▼
Filter 8 (响应提取) ─ 写入 ─▶ List<TaskResponseData>
  │
  ▼
Filter 9 (响应转换) ─ 返回最终响应数据（终止链）
```

---

## 五、Spring 集成方式

### Bean 注册

```java
// StartConfig.java
@Configuration
public class StartConfig {

    @Bean
    public FilteringApiDataHandler filteringApiDataHandler(List<ApiFilter> apiFilters) {
        return new FilteringApiDataHandler(apiFilters);
    }
}
```

Spring 自动收集所有标注 `@Component` 的 `ApiFilter` 实现，注入到 `FilteringApiDataHandler`。

### 过滤器如何被识别

每个过滤器实现 `ApiFilter` 接口 + 标注 `@Component` + 实现 `Ordered` 接口（通过 `getOrder()` 返回 `SortedApiEnum` 的值）。

### 过滤器注册三要素

```java
@Component                                                    // 1. Spring自动发现
public class XxxApiFilter implements ApiFilter, Ordered {     // 2. 实现ApiFilter + Ordered

    @Override
    public Object filter(ServerApiDataExchange exchange, ApiFilterChain chain) {
        // 业务逻辑
        return chain.filter(exchange);                        // 3. 调用chain继续链
    }

    @Override
    public int getOrder() {
        return SortedApiEnum.XXX_FILTER.getOrder();           // 4. 绑定排序枚举
    }
}
```

---

## 六、资源管理

### RequestContextCleanupManager

**文件**: `infrastructure/framework/context/RequestContextCleanupManager.java`

- 收集所有 `ResourceCleaner` 实现（策略模式）
- `FilteringApiDataHandler.handle()` 的 `finally` 块中调用 `cleanupAll()`
- 清理内容包括：
  - `exchange.getAttributes().clear()` — 清除上下文数据
  - 所有注册的 `ResourceCleaner.cleanup()` — 如 ThreadLocal 清理等

### 资源清理时序

```
FilteringApiDataHandler.handle()
  ├── try:  DefaultApiFilterChain.filter(exchange)
  │            ├── Filter 1 → Filter 2 → ... → Filter 9
  │            └── (可能抛出异常)
  └── finally:
               ├── exchange.getAttributes().clear()     // 清理上下文数据
               └── cleanupManager.cleanupAll()           // 执行所有ResourceCleaner
```

---

## 七、设计亮点与权衡

### 亮点

1. **不依赖 Servlet 容器**: 在应用层实现责任链，更灵活可控，不与 Tomcat/Jetty 耦合
2. **不可变过滤器列表**: `Collections.unmodifiableList()` 保证初始化后不可修改，线程安全
3. **统一的上下文传递**: 通过 `ServerApiDataExchange.attributes` 统一数据流转，避免方法参数膨胀
4. **排序与枚举绑定**: `SortedApiEnum` 集中管理顺序，新增过滤器只需添加枚举值
5. **资源清理保障**: `finally` 块确保无资源泄漏，即使过滤器链抛异常也能正确清理
6. **短路能力**: 任何过滤器可以通过不调用 `chain.filter()` 来提前终止链并返回结果

### 权衡

1. **attributes 无类型安全**: 通过字符串 key 存取数据，依赖 `getAttribute(name, Class)` 做类型检查，拼写错误只能运行时发现
2. **每次链推进创建新对象**: `DefaultApiFilterChain` 每次推进创建新实例，有轻微GC压力（但过滤器数量有限影响不大）
3. **Filter 5 过重**: `TransformTaskInstanceCreateApiFilter` 职责较多，包含数据组装逻辑，可考虑进一步拆分
4. **异常处理依赖 `ArgumentAssert`**: 断言失败直接抛异常，没有统一的错误码体系

---

## 八、涉及的文件清单

所有文件基于 `data-gateway-server/src/main/java/org/apollo/data/gateway/` 路径：

### 框架层（infrastructure/framework/）

| 类型 | 文件路径 |
|------|---------|
| 核心接口 | `infrastructure/framework/filter/ApiFilter.java` |
| 链接口 | `infrastructure/framework/chain/ApiFilterChain.java` |
| 链实现 | `infrastructure/framework/chain/DefaultApiFilterChain.java` |
| 适配器 | `infrastructure/framework/filter/ApiFilterAdapter.java` |
| 排序装饰器 | `infrastructure/framework/filter/OrderedApiFilter.java` |
| 排序枚举 | `infrastructure/framework/filter/SortedApiEnum.java` |
| 处理器接口 | `infrastructure/framework/handler/ApiDataHandler.java` |
| 处理器实现 | `infrastructure/framework/handler/FilteringApiDataHandler.java` |
| 上下文接口 | `infrastructure/framework/web/ServerApiDataExchange.java` |
| 上下文实现 | `infrastructure/framework/web/DefaultServerApiDataExchange.java` |
| 请求参数 | `infrastructure/framework/entity/RequestDataParam.java` |
| 常量定义 | `infrastructure/framework/constant/GatewayConstant.java` |
| 清理管理 | `infrastructure/framework/context/RequestContextCleanupManager.java` |
| Spring配置 | `infrastructure/framework/config/StartConfig.java` |

### 过滤器实现

| 序号 | 文件路径 | 职责 |
|------|---------|------|
| 1 | `infrastructure/framework/filter/RequestApplicationApiFilter.java` | 应用和API验证 |
| 2 | `infrastructure/framework/filter/RequestDataDecryptApiFilter.java` | 请求数据解密 |
| 3 | `infrastructure/framework/filter/RequestDataMappingApiFilter.java` | Schema验证与数据转换 |
| 4 | `infrastructure/framework/filter/RequestDataOrderMatchingApiFilter.java` | 订单匹配 |
| 5 | `infrastructure/framework/filter/TransformTaskInstanceCreateApiFilter.java` | 转换任务创建 |
| 6 | `infrastructure/framework/filter/TransformTaskInstanceRpcApiFilter.java` | RPC并行执行 |
| 7 | `infrastructure/framework/filter/TransformTaskInstancePersistFilter.java` | 运行时数据持久化 |
| 8 | `infrastructure/framework/filter/TransformTaskInstanceRpcResponseDataFilter.java` | 响应数据提取 |
| 9 | `infrastructure/framework/filter/TransformTaskInstanceRpcResponseHandleApiFilter.java` | 响应转换（终态） |

### 调用入口

| 文件路径 | 职责 |
|---------|------|
| `domain/service/openapi/RequestAPIServiceImpl.java` | 过滤器链调用入口，创建Exchange并触发handle |
| `interfaces/controller/openapi/DataController.java` | HTTP入口，接收 `/openapi/pushData` 请求 |
