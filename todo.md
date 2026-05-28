★ Insight ─────────────────────────────────────
当前 ApiFilter 链已经把多数同步逻辑包进 ApiFilterExecutionSupport.callBlocking/runBlocking，所以“阻塞事件循环”的风险比之前低了。但缓存命中不等于非阻塞：如果 CacheService 后面是 Redis，同样是同步 I/O，只是比 DB 快。
─────────────────────────────────────────────────

还有这些阻塞点/性能点值得继续优化，按优先级排：

**P0：目标响应解析可能跑在 Netty EventLoop 上**

位置：
TaskRpcExecutionService.java

WebClient 返回后这里会做：

- JsonUtils.getJson().toMap(responseBody, Object.class)
- dataSchemaDefinitionResolver.responseToResult(...)
- 更新 taskLog、instance.status

这些逻辑在 executor.exec(...).map(...) 里，理论上可能直接在 WebClient 的响应线程上执行。JSON 解析和 schema 处理不是 I/O 阻塞，但属于 CPU/内存密集，响应体大时会拖慢 Netty EventLoop。

建议：

- 在 TaskRpcExecutionService.execute 的 WebClient 响应后加明确调度边界，例如 publishOn(Schedulers.parallel()) 或按实际复杂度切到专用转换线程池。
- 不要用 boundedElastic 承载纯 CPU 转换太多任务，否则 DB/Redis/Rabbit 的阻塞任务会和 JSON/加解密争线程。

**P0：GeneralDataSchemaDefinitionResolver 每个 task 查询环境变量**

位置：
GeneralDataSchemaDefinitionResolver.java

resolver2RequestStructureData(...) 里每次都会：

java



```
environmentVariableRepository.list(... appId ...)
```

这个目前没有缓存。一个请求如果有 N 个 TransformTask，且多个 task 指向同一个目标应用，会重复查 DB。

建议：

- 给 EnvironmentVariableRepository.listByAppId(appId) 加缓存，和 ApplicationRepository / ApiRepository 一样走 CacheService。
- 更进一步，在 TransformTaskInstanceCreateApiFilter 里按本次请求的 targetAppId 批量预加载环境变量，放到 exchange attributes，resolver 不再直接查库。
- 如果环境变量变化频率低，可以加本地 L1 Caffeine + Redis L2。

**P0：IP 白名单每次请求都查 DB**

位置：
IpAccessValidationApiFilter.java
IpAccessRuleRepositoryImpl.java

ipAccessRuleRepository.listByAppId(appId) 直接 MyBatis 查询，没有缓存。这个 filter 是链路第一个 filter，高 QPS 下会把所有请求都打到 DB。

建议：

- 按 appId 缓存 IP 规则。
- 如果规则量较大，缓存时预编译 CIDR/range，而不是每次请求重新做字符串解析。
- 管理端修改 IP 规则时清理缓存即可。

**P1：缓存命中仍是同步阻塞，且可能有缓存击穿**

位置：
ApplicationRepositoryImpl.java
ApiRepositoryImpl.java
TransformTaskRepositoryImpl.java
FieldMappingRepositoryImpl.java

这些已经是 cache-aside，方向对。但注意：

- Redis cache hit 仍然是同步网络 I/O。
- cache miss 会走 DB。
- 高并发同 key miss 时可能并发打 DB，取决于 CacheService.get(key, loader) 是否有 single-flight 保护。

建议：

- 热点配置加本地 L1 Caffeine：appId -> ApplicationData、tenant/app/model -> Api/ApiData、tenant/app/model -> TransformTaskList、mappingId -> FieldMappingList。
- Redis 做 L2，DB 做最终 loader。
- 对 loader 做 per-key single-flight，避免缓存击穿时同一 key 并发加载。
- 启动或配置变更后预热热点 app/api/task。

**P1：TransformTaskInstanceCreateApiFilter 里存在多次重复配置加载**

位置：
TransformTaskInstanceCreateApiFilter.java

每个 TransformTask 都会通过 executor 走：

- 目标 ApplicationData
- 目标 ApiData
- 字段映射配置
- 请求结构 schema
- 环境变量
- JSON 转换/字段映射

虽然部分有缓存，但一个请求内多个 task 可能重复访问相同目标应用/API/mapping/env。

建议：

- 在创建 task request 前，按 targetAppId、targetAppId + targetModelCode、requestMappingId 做请求级去重预加载。
- 把这些结果放进一个请求级上下文对象，例如 TransformTaskExecutionContext，后续 executor 只读上下文。
- 这比继续在各 repository 里零散查缓存更容易压低尾延迟。

**P1：RabbitMQ 投递仍在响应主链路上等待**

位置：
TransformTaskInstancePersistFilter.java

现在已经把运行数据落库改成 MQ，方向对。但 taskRuntimeDataProducer.send(...) 仍然在 filter 链里执行，只是异常被吞掉。如果 RabbitMQ 短暂卡顿，主请求仍可能在这里等一段时间。

建议：

- Producer 投递改成真正 fire-and-forget：主链路只提交异步任务，不等待 RabbitTemplate 完成。
- 或者设置严格的 RabbitTemplate 超时/confirm 策略，避免 broker 异常拖慢响应。
- 更稳的是本地 outbox/内存队列 + 后台 worker 投递，但复杂度会高一些。

**P1：连续多个 callBlocking 会带来多次线程切换**

位置：
ApiFilterExecutionSupport.java

当前链路里这些 filter 都会切到 boundedElastic：

- IpAccessValidationApiFilter
- RequestApplicationApiFilter
- RequestDataDecryptApiFilter
- RequestDataMappingApiFilter
- TransformTaskInstanceCreateApiFilter
- TransformTaskInstanceRpcResponseDataFilter
- TransformTaskInstanceRpcResponseHandleApiFilter
- TransformTaskInstancePersistFilter

这比直接阻塞请求线程好，但每个 filter 单独 subscribeOn(boundedElastic) 会有调度成本。单次请求 filter 越多，线程切换越多。

建议：

- 短期先观察，不急着合并。
- 如果压测显示调度开销明显，可以把前置同步阶段合并成一个 blocking segment：应用/API/IP/解密/映射/任务构建一次切线程完成。
- 或让 ApiFilterExecutionSupport 检测当前是否已在指定 blocking scheduler，避免重复切换。

**P2：日志输出可能成为同步瓶颈**

位置：
HttpRpcExecutor.java

RPC 每次都有 log.info("准备发送HTTP请求...")、log.info("HTTP请求响应...")。高 QPS 下，如果日志 appender 是同步的，I/O 会成为隐藏阻塞点。

建议：

- 请求级成功日志降到 debug。
- 错误、超时、熔断保留 warn/error。
- 生产使用 async appender，并限制大对象日志，尤其是 headers/body/param。

**P2：WebClient/CircuitBreaker 名称可能高基数**

位置：
HttpRpcExecutor.java

当前：

java



```
ReactiveCircuitBreaker circuitBreaker = reactiveCircuitBreakerFactory.create(uri);
```

如果 uri 带动态 query 或路径参数，会导致 circuit breaker/metrics key 高基数。不是传统阻塞点，但会增加内存、指标和锁竞争压力。

建议：

- circuit breaker name 用稳定维度：targetAppName + modelCode 或 host + pathTemplate。
- WebClient named context 也尽量按目标应用/host 复用，不要按完整动态 URL 拆太细。

**结论**

当前最值得优先处理的 4 个点是：

1. TaskRpcExecutionService 的响应 JSON/schema 解析从 Netty EventLoop 挪走。
2. IpAccessRuleRepository.listByAppId 加缓存。
3. EnvironmentVariableRepository.listByAppId 加缓存或请求级预加载。
4. TransformTaskInstanceCreateApiFilter 做请求级配置去重预加载，减少同一请求内重复 Redis/DB/cache 调用。

这几个改完，对高并发下的尾延迟和 boundedElastic 压力会最明显。