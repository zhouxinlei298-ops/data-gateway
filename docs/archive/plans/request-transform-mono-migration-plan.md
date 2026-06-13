# 全量 Mono 改造计划 — DataController → FilterChain → RPC → Persistence

> **📌 文档定位**　类型：规划记录 · 受众：回溯决策与迁移背景 · 状态：历史规划（实施情况以代码为准）· 真相源：代码

> 后续阻塞点与性能优化规划见 [docs/api-filter-blocking-optimization-plan.md](api-filter-blocking-optimization-plan.md)。

## Context

当前架构基于 Spring MVC 线程模型（Undertow 160 worker threads），每个请求阻塞一个线程。RPC 层已完成 Mono 化（`HttpRpcExecutor` 返回 `Mono<String>`，`BatchTaskExecutionService` 使用 `Flux.flatMap()`），但 Filter Chain 和 Controller 层仍是同步阻塞调用（`Object filter()` + `.block()`），导致：

- RPC 非阻塞优势被 `.block()` 吞掉
- MongoDB 持久化同步阻塞占用线程
- 160 线程池在高并发下可能耗尽

目标：Controller → Service → FilterChain 全链路 Mono，MongoDB 写入改用 RabbitMQ 异步持久化，实现真正的非阻塞数据网关。

---

## Phase 1: Reactor Context 替换 RequestLocalContextHolder ThreadLocal

**核心问题**: `RequestLocalContextHolder` 是 ThreadLocal，在 Netty EventLoop 或 `Flux.flatMap()` 切换线程后上下文丢失。30+ 个 Repository 实现类依赖 `getTenantId()` 生成缓存 key。

### 1.1 创建 Reactor Context 桥接工具类

**新建**: `infrastructure/framework/context/ReactorRequestContextHolder.java`

```java
public class ReactorRequestContextHolder {
    private static final String TENANT_ID_KEY = "tenantId";
    private static final String USER_ID_KEY = "userId";
    // ... 其他 context key

    // 写入 Reactor Context
    public static Context withTenantId(Context context, Long tenantId) { ... }
    public static Context withUserId(Context context, Long userId) { ... }

    // 从 Reactor Context 读取（在 Mono/Flux 内部用）
    public static Mono<Long> getTenantId() {
        return Mono.deferContextual(ctx -> Mono.justOrEmpty(ctx.getOrEmpty(TENANT_ID_KEY)));
    }

    // 桥接方法：从 ThreadLocal 读，写入 Reactor Context
    public static Context bridgeFromThreadLocal(Context context) { ... }
}
```

### 1.2 修改入口处 Context 初始化

**修改**: `DataController.java` (2个端点)
- `pushData()` / `pushDataV2()` 在返回 Mono 前将 tenantId 等写入 Reactor Context

**修改**: `PreAuthInterceptor.java`
- 保留 ThreadLocal 设置（向后兼容非 Mono 路径）
- 同时写入 Reactor Context

### 1.3 Repository 层适配策略

**策略**: 暂不改 Repository，在 Mono 链的阻塞操作边界（`Mono.fromCallable()`）之前从 Reactor Context 提取 tenantId 设回 ThreadLocal，操作完成后清除。

```java
Mono.fromCallable(() -> {
    // 从 Reactor Context 恢复 ThreadLocal
    Long tenantId = /* extract from context */;
    RequestLocalContextHolder.setTenantId(tenantId);
    try {
        return blockingOperation();
    } finally {
        RequestLocalContextHolder.clean();
    }
}).subscribeOn(Schedulers.boundedElastic())
  .contextWrite(ctx -> ctx.put("tenantId", tenantId));
```

---

## Phase 2: ServerApiDataExchange 从 Servlet 迁移到 WebFlux

### 2.1 接口签名变更

**修改**: `ServerApiDataExchange.java`
- `HttpServletRequest getRequest()` → `ServerHttpRequest getRequest()`
- `HttpServletResponse getResponse()` → `ServerHttpResponse getResponse()`

### 2.2 实现类变更

**修改**: `DefaultServerApiDataExchange.java`
- 存储类型改为 `ServerHttpRequest` / `ServerHttpResponse`
- 构造函数参数对应更新

### 2.3 影响的 Filter

需要适配的 3 个 Filter（直接使用 HttpServletRequest）：

| Filter | 用途 | 改造方式 |
|-------|------|---------|
| `IpAccessValidationApiFilter` | 获取 clientIp | `rpcRequest.getRemoteAddress()` |
| `TransformTaskInstanceCreateApiFilter` | 提取请求头 | `rpcRequest.getHeaders()` |
| `TransformTaskInstanceRpcApiFilter` | 获取 clientIp | `rpcRequest.getRemoteAddress()` |

---

## Phase 3: ApiFilter / FilterChain / Handler 返回 Mono<Object>

### 3.1 ApiFilter 接口

**修改**: `ApiFilter.java`

```java
// Before
Object filter(ServerApiDataExchange exchange, ApiFilterChain chain);
// After
Mono<Object> filter(ServerApiDataExchange exchange, ApiFilterChain chain);
```

### 3.2 ApiFilterChain 接口

**修改**: `ApiFilterChain.java`

```java
// Before
Object filter(ServerApiDataExchange exchange);
// After
Mono<Object> filter(ServerApiDataExchange exchange);
```

### 3.3 DefaultApiFilterChain

**修改**: `DefaultApiFilterChain.java`

```java
@Override
public Mono<Object> filter(ServerApiDataExchange exchange) {
    if (this.index < filters.size()) {
        ApiFilter filter = filters.get(this.index);
        DefaultApiFilterChain chain = new DefaultApiFilterChain(this, this.index + 1);
        return filter.filter(exchange, chain);
    }
    return Mono.empty();
}
```

### 3.4 FilteringApiDataHandler

**修改**: `FilteringApiDataHandler.java`

```java
@Override
public Mono<Object> handle(ServerApiDataExchange exchange) {
    return Mono.defer(() -> new DefaultApiFilterChain(sortedApiFilters).filter(exchange))
            .doFinally(signal -> cleanupResources(exchange));
}
```

---

## Phase 4: 11 个 Filter 实现 Mono 化

| # | Filter | 改造方式 |
|---|--------|---------|
| 1 | `RequestApplicationApiFilter` | 纯同步查询 → `Mono.fromCallable().subscribeOn(boundedElastic)` |
| 2 | `ApiDataDecryptFilter` | CPU 密集 → `Mono.fromCallable().subscribeOn(boundedElastic)` |
| 3 | `DataMappingTransformApiFilter` | CPU 密集 → `Mono.fromCallable()` |
| 4 | `IpAccessValidationApiFilter` | 同步校验 → `Mono.fromCallable()` + Phase 2 适配 |
| 5 | `OrderMatchingApiFilter` | MongoDB 同步 → `Mono.fromCallable().subscribeOn(boundedElastic)` |
| 6 | `TransformTaskInstanceCreateApiFilter` | DB查询+构建 → `Mono.fromCallable()` + Phase 2 适配 |
| 7 | `TransformTaskInstanceRpcApiFilter` | **已 Mono 化**，去掉 `.block()` + Phase 2 适配 |
| 8 | `TransformTaskInstancePersistFilter` | MongoDB 写入 → RabbitMQ 发消息（Phase 6） |
| 9 | `TransformTaskInstanceRpcResponseHandleApiFilter` | CPU 密集 → `Mono.fromCallable()` |
| 10 | 其他适配器类 | `ApiFilterAdapter`、`OrderedApiFilter` 签名跟随变更 |

**阻塞操作统一模式**：
```java
@Override
public Mono<Object> filter(ServerApiDataExchange exchange, ApiFilterChain chain) {
    return Mono.fromCallable(() -> {
        // 恢复 ThreadLocal
        restoreContext(exchange);
        try {
            // 原同步逻辑
            doFilterLogic(exchange);
        } finally {
            RequestLocalContextHolder.clean();
        }
    }).subscribeOn(Schedulers.boundedElastic())
      .then(chain.filter(exchange));
}
```

---

## Phase 5: RequestAPIService + DataController Mono 化

### 5.1 RequestAPIService 接口

**修改**: `RequestAPIService.java`

```java
// Before
R transformRequest(String appId, OpenApiDataSignRequest signRequest,
                   HttpServletRequest rpcRequest, HttpServletResponse response);
// After
Mono<R> transformRequest(String appId, OpenApiDataSignRequest signRequest,
                         ServerHttpRequest rpcRequest, ServerHttpResponse response);
```

### 5.2 RequestAPIServiceImpl

**修改**: `RequestAPIServiceImpl.java`

```java
@Override
public Mono<R> transformRequest(String appId, OpenApiDataSignRequest signRequest,
                                ServerHttpRequest rpcRequest, ServerHttpResponse response) {
    // 参数校验（同步，无 IO）
    validateParams(appId, signRequest);

    ServerApiDataExchange exchange = new DefaultServerApiDataExchange(requestDataParam, rpcRequest, response);

    return apiDataHandler.handle(exchange)
            .map(this::processResultData)
            .map(this::buildSuccessResponse)
            .contextWrite(ctx -> /* 写入 tenantId 等 */);
}
```

### 5.3 DataController

**修改**: `DataController.java`

```java
@PostMapping("/pushData")
public Mono<R> pushData(@RequestHeader(AppConstant.APP_ID) String appId,
                        @Valid @RequestBody OpenApiDataSignRequest dataRequest,
                        ServerHttpRequest rpcRequest, ServerHttpResponse response) {
    return Mono.defer(() -> {
        RequestLocalContextHolder.setUserId(0L);
        RequestLocalContextHolder.setName("openapi");
        return requestAPIService.transformRequest(appId, dataRequest, rpcRequest, response);
    });
}
```

---

## Phase 6: RabbitMQ 异步持久化

### 6.1 添加依赖

**修改**: `data-gateway-server/pom.xml`

```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-amqp</artifactId>
</dependency>
```

### 6.2 创建消息定义

**新建**: `infrastructure/framework/message/TaskRuntimeDataMessage.java`
- 序列化 `List<TransformTaskInstanceDocument>` + `List<TransformTaskLogDocument>`；订单功能已下线，不再携带 `OrderData`

**新建**: `infrastructure/framework/message/TaskRuntimeDataProducer.java`
- `convertAndSend()` 到 RabbitMQ Exchange

**新建**: `infrastructure/framework/message/TaskRuntimeDataConsumer.java`
- `@RabbitListener` 消费消息，调用 `TaskRuntimeStoreService.saveRuntimeData()`
- 支持重试 + 死信队列

### 6.3 替换 PersistFilter

**修改**: `TransformTaskInstancePersistFilter.java`

```java
// Before: 同步 MongoDB 写入
taskRuntimeStoreService.saveRuntimeData(orderData, taskInstances, taskLogs);

// After: 异步 RabbitMQ 发送
taskRuntimeDataProducer.send(orderData, taskInstances, taskLogs);
```

---

## 改造顺序与文件清单

| 阶段 | 文件数 | 依赖 |
|------|-------|------|
| Phase 1: Reactor Context | 4 新建 + 2 修改 | 无 |
| Phase 2: ServerApiDataExchange | 3 修改 | Phase 1 |
| Phase 3: Filter 框架 | 4 修改 | Phase 1+2 |
| Phase 4: 11 个 Filter | ~11 修改 | Phase 3 |
| Phase 5: Service + Controller | 3 修改 | Phase 3+4 |
| Phase 6: RabbitMQ | 3 新建 + 2 修改 | Phase 4 |

**总计**: ~7 新建 + ~25 修改

---

## 验证

1. **编译**: `mvn clean compile -pl data-gateway-server -am`
2. **单元测试**: `mvn test`
3. **集成测试**: 启动应用后通过 SDK 调用 `/openapi/pushData` 和 `/openapi/V2/pushData`
4. **关键验证点**:
   - 多租户隔离：tenantId 在 Reactor Context 中正确传递
   - MongoDB 事务：Consumer 端 `saveRuntimeData()` 的 `@Transactional` 正常工作
   - RabbitMQ：消息发送/消费正常，死信队列兜底
   - 响应正确性：返回的加密/解密数据与改造前一致
   - 并发压力：JMeter 对比改造前后的吞吐量和 P99 延迟
