# ApiFilter Blocking Optimization Plan

> **📌 文档定位**　类型：规划记录 · 受众：回溯决策与迁移背景 · 状态：历史规划（实施情况以代码为准）· 真相源：代码

## Context

This plan tracks the remaining performance and blocking-risk work for the `/openapi/**` ApiFilter data path after the first Mono migration work.

Current state:

- `ApiFilter`, `ApiFilterChain`, and `ApiDataHandler` use `Mono<Object>`.
- Direct `.block()` calls are not allowed in the ApiFilter hot path.
- Direct `ReactorRequestContextHolder.fromCallable/fromRunnable` usage is not allowed in filters.
- Target application RPC uses `WebClient + Mono`.
- Runtime data persistence and daily task statistics are published through RabbitMQ.
- Order matching and order persistence are removed from the ApiFilter path.
- CRUD, Excel, and management pages remain Spring MVC.

The next optimization goal is not another broad WebFlux migration. The goal is to reduce CPU waste, isolate thread pools by workload type, and make backpressure/data-loss behavior explicit.

## Non-Goals

- Do not switch the whole `data-gateway-server` application to WebFlux/Netty in this phase.
- Do not migrate background CRUD controllers.
- Do not reintroduce order matching, order workflow, or order instance code.
- Do not address cache hit sync blocking/cache stampede in this batch. That is a separate future cache plan.

## Current Blocking Boundaries

| Area | Current Boundary | Risk |
| --- | --- | --- |
| MyBatis/cache repository access | `ApiFilterExecutionSupport.callBlocking/runBlocking` on `boundedElastic` | Safe for Reactor threads, but still sync IO |
| Request decrypt/encrypt | `runBlocking/callBlocking` on `boundedElastic` | CPU-heavy crypto can contend with sync IO |
| Request/response schema mapping | `runBlocking/callBlocking` on `boundedElastic` or `Schedulers.parallel()` | CPU and allocation pressure |
| Runtime data persistence | RabbitMQ producer fire-and-forget | No main-chain wait, but needs delivery observability |
| Daily stats persistence | RabbitMQ producer/consumer | No main-chain DB write, but needs delivery observability |
| Cache hits | `CacheService.get(...)` | Still synchronous; explicitly deferred |

## Phase 1: Reduce JSON Serialization and Mapping CPU

Status: implemented for the current RPC contract.

### Problem

Request and response mapping still frequently performs:

- `Object -> JSON String -> JsonNode`
- `Map/List -> JSON String -> Map/List`
- `responseBody -> Map -> schema resolver`

This is not blocking IO, but under high concurrency it increases CPU usage and GC pressure.

Primary files:

- `DataMappingRequestResolver`
- `AbstractDataTransformExecutor`
- `DataTransformRequestExecutor`
- `TaskRpcExecutionService`
- `GeneralDataSchemaDefinitionResolver`
- `RequestBodyDataUtils`

### Planned Changes

1. Done: add `DataMappingRequestResolver` overloads for `JsonNode`, `Map<String, Object>`, and `List<Map<String, Object>>`.
2. Done: keep existing `String` APIs as compatibility wrappers.
3. Done: change rpcRequest mapping to avoid `convertToJsonString(body)` when body is already structured.
4. Done: change response mapping to avoid `JsonUtils.getJson().toJson(data)` when `data` is already a `Map` or `JsonNode`.
5. Done: change `RequestBodyDataUtils.convertBodyToMap(...)` to avoid JSON string round trips for structured `Map`, `List`, and `JsonNode` bodies.
6. Done: add architecture tests to prevent unnecessary `toJson(...)->parseJsonTo...` patterns in ApiFilter mapping code.
7. Done: change `GeneralDataSchemaDefinitionResolver` rpcRequest parameter extraction to convert the existing bean directly.
8. Done: add `RpcExecutor.execForResponse(...)` and `RpcResponse` so `TaskRpcExecutionService` consumes parsed response data without reparsing the raw response body.

### Acceptance Criteria

- Existing rpcRequest/response mapping behavior remains unchanged.
- Existing string-based resolver tests still pass.
- New tests cover direct `Map`, `List`, and `JsonNode` mapping paths.
- ApiFilter hot path has fewer JSON string round trips.

### Suggested Tests

```bash
mvn test -pl data-gateway-server -am -Dtest=RpcResponseTest,TaskRpcExecutionServiceTest,RequestBodyDataUtilsTest,DataMappingRequestResolverStructuredInputTest,GeneralDataSchemaDefinitionResolverStructuredInputTest,ApiFilterImplementationArchitectureTest -Dsurefire.failIfNoSpecifiedTests=false
```

## Phase 2: Split Scheduler Boundaries by Workload Type

### Problem

`boundedElastic` currently handles mixed work:

- MyBatis/cache sync IO
- RabbitTemplate sync send
- encryption/decryption
- schema mapping and JSON transformation

This protects Reactor event loops, but different workload types can still contend with each other.

### Planned Changes

1. Introduce a small scheduler provider, for example `ApiFilterSchedulers`.
2. Keep sync IO on a bounded blocking scheduler.
3. Move crypto work to a dedicated crypto scheduler.
4. Move heavy transform/schema work to a dedicated transform scheduler or `Schedulers.parallel()` depending on benchmark results.
5. Add execution support helpers:
   - `ApiFilterExecutionSupport.callBlocking(...)`
   - `ApiFilterExecutionSupport.callTransform(...)`
   - `ApiFilterExecutionSupport.callCrypto(...)`
6. Preserve Reactor Context -> `RequestLocalContextHolder` restore behavior at every boundary.

### Acceptance Criteria

- DB/cache/MQ, crypto, and transform tasks no longer all share the same scheduler by default.
- Context restoration behavior remains covered by tests.
- No filter directly calls `Schedulers.boundedElastic()` except through shared support classes.

### Suggested Tests

```bash
mvn test -pl data-gateway-server -am -Dtest=DefaultApiFilterChainTest,ApiFilterImplementationArchitectureTest -Dsurefire.failIfNoSpecifiedTests=false
```

## Phase 3: Make RPC Concurrency Configurable

### Problem

`BatchTaskExecutionService` currently has a fixed max concurrency of `8`. The correct value depends on target application capacity, transform task count, and timeout policy.

### Planned Changes

1. Add configuration properties, for example:

```yaml
data-gateway:
  openapi:
    rpc:
      batch-timeout-seconds: 35
      max-concurrent-requests: 8
```

2. Replace hardcoded constants with properties.
3. Optionally support app/API-level override later.
4. Add validation to avoid zero/negative concurrency values.

### Acceptance Criteria

- Default behavior remains `35s` timeout and `8` max concurrency.
- Tests can override max concurrency.
- Batch result aggregation remains deterministic.

### Suggested Tests

```bash
mvn test -pl data-gateway-server -am -Dtest=BatchTaskExecutionServiceTest,ApiFilterImplementationArchitectureTest -Dsurefire.failIfNoSpecifiedTests=false
```

## Phase 4: Reduce Hot-Path Success Logging

### Problem

High-QPS success logs can become hidden IO overhead, especially if logging appenders are synchronous or under pressure.

Primary candidates:

- `HttpRpcExecutor` rpcRequest/response success logs.
- `BatchTaskExecutionService` per-batch success logs.
- RabbitMQ producer/consumer success logs.

### Planned Changes

1. Downgrade high-volume success logs to `debug`.
2. Keep failure, timeout, retry, and DLQ logs at `warn/error`.
3. Add Micrometer counters/timers for success path visibility.
4. Keep rpcRequest identifiers in logs for failure path traceability.

### Acceptance Criteria

- Normal successful `/openapi/**` requests do not emit noisy info logs per internal step.
- Failure logs retain enough data to diagnose app/API/task failures.
- Metrics provide aggregate success/latency visibility.

## Phase 5: RabbitMQ Delivery Failure Strategy

### Problem

Runtime data and daily stats are now fire-and-forget from the main rpcRequest path. This is good for latency, but delivery failure semantics must be explicit.

### Planned Changes

1. Add producer failure counters and alerts for:
   - runtime data message send failure
   - daily stats message send failure
2. Consider Rabbit publisher confirm/return callback metrics.
3. Decide whether to add a local bounded buffer or outbox table for stronger delivery guarantees.
4. Keep main rpcRequest path non-blocking unless a future product requirement says runtime records are mandatory.

### Acceptance Criteria

- RabbitMQ unavailable does not block `/openapi/**`.
- Message send failures are observable.
- Consumer failures retry and eventually enter DLQ.
- Operators can distinguish target app RPC failures from side-effect persistence failures.

## Phase 6: Cache Strategy Plan (Deferred)

### Problem

Most MyBatis queries are cache-backed, but cache hits still call synchronous cache APIs and cache misses can stampede.

### Deferred Scope

- L1 local cache for stable configuration data.
- Single-flight/load coalescing per cache key.
- Explicit negative cache for absent config.
- Cache prewarm for hot app/API/model combinations.
- Redis timeout/fallback policy.

This phase is intentionally deferred and should not be mixed with the JSON/scheduler/RPC concurrency work.

## Phase 7: Re-Evaluate WebFlux/Netty Split

### Decision Rule

Only split `/openapi/**` into a standalone WebFlux/Netty service if pressure tests show Servlet async remains a material bottleneck after:

1. JSON round trips are reduced.
2. Scheduler boundaries are separated.
3. RPC concurrency is configurable.
4. Cache strategy is understood.
5. RabbitMQ side effects are observable.

If the bottleneck is DB/cache/JSON/crypto/target-app latency, splitting Netty first will not fix the real issue.

## Recommended Execution Order

1. Phase 1: JSON/mapping direct structured-data path.
2. Phase 2: scheduler isolation for blocking IO, crypto, and transform work.
3. Phase 3: configurable RPC concurrency.
4. Phase 4: hot-path success logging reduction.
5. Phase 5: RabbitMQ delivery metrics and failure strategy.
6. Phase 6: cache strategy, explicitly deferred for now.
7. Phase 7: WebFlux/Netty split decision after pressure testing.

## Baseline Verification

Run the focused ApiFilter regression suite before and after each phase:

```bash
mvn test -pl data-gateway-server -am -Dtest=DefaultApiFilterChainTest,ApiFilterImplementationArchitectureTest,ReactiveResponseResultInterceptorTest,ServerRequestLogInterceptorTest,TaskRuntimeDataProducerConsumerTest,BatchTaskExecutionServiceTest -Dsurefire.failIfNoSpecifiedTests=false
```

Full test execution may still require local Nacos placeholder configuration.
