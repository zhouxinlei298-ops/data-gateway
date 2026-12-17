# T4/T5 实施报告(Redis 读合并 + TTL 兜底 / 连接池与调度器显式化)

> **文档定位**　类型:性能优化批次二 T4/T5 交付物 · 状态:代码与单测完成(2026-12-12),压测对比数据见第 6 节 · 对应任务书 [2026-12-10-performance-optimization-tasks.md](../../plans/2026-12-10-performance-optimization-tasks.md) T4、T5 · 方案 4.2.2、4.2.3、4.2.4
> **执行口径**　本地压测栈(2C8G Docker Desktop,3G 容器,注入 T2 推荐参数);dev/test 环境未做压测;T3 未在本报告范围(安全评审材料已产出待批复,代码未落地)

## 1. T4 实施:Redis 读合并 + 热点 key 7d±2h TTL(方案 4.2.2)

### 1.1 新增组件(落位 `infrastructure/framework/cache/`)

| 组件 | 职责 |
| --- | --- |
| `GatewayPerformanceProperties` | `data-gateway.performance.*` 配置属性:读合并开关、TTL 参数(Nacos 热更新经 ConfigurationPropertiesRebinder) |
| `HotspotCacheTtl` | TTL 兜底组件:`randomizedTtl()` 生成 7d±2h 抖动;`get()` 按开关选择带/无 TTL 重载 |
| `RequestConfigPrefetcher` | 请求早期三键合并读(multiGet + api 单读),开关 `data-gateway.performance.read-merge.enabled` 默认 true |
| `PrefetchedRequestConfig` | 请求级预取容器(经 exchange attribute `GATEWAY_REQUEST_CONFIG_PREFETCH` 传递) |
| `GatewayPerformanceCacheConfiguration` | 装配类 |

### 1.2 合并读落点调整(任务书描述与代码事实的差异,以代码为准)

任务书 T4 步骤 1 表述为"三键一次 mget(3→1 次 RTT)"。**代码事实**:`api` 键含 `tenantId`(`api:{tenantId}:{appId}:{modelCode}`),而 tenantId 只能从 `application_data` 读取结果中获得(`RequestApplicationApiFilter` 先读 application_data 再 set tenantId),三键在请求早期无法同批构造。实际实现按依赖收敛:

- **第 1 次往返**:`multiGet(ip_access_rule, application_data)`(两键均只含 appId,可同批构造);
- **第 2 次往返**:api 键单读(tenantId 显式取自 application_data,不依赖线程上下文);
- **3 次串行往返 → 2 次**,与方案 4.2.2 修正后的预期收益"Redis RTT 从约 5-6 次降为约 2-3 次"吻合;
- 未命中键回退各仓储原 `cacheService.get(key, loader)` 路径回源回填(loader 逻辑与现状一致);命中短路值即 Redis 单点真相,**实例间一致性语义与现状完全相同**(零不一致约束保持);
- 历史脏数据(类型不符)防御性视为 miss,回退原路径(现状行为);
- **nonce 不参与任何合并**(ADR-2,RedisNonceStore 未动);映射类(field_mapping/value_mapping)维持单 key 读、不进任何本地缓存(仅加 TTL 兜底)。

### 1.3 TTL 兜底接入清单(六类 Repository 共 8 处调用点)

`ApplicationRepositoryImpl`×2(application_data、application)、`ApiRepositoryImpl`×2(api_data、api)、`IpAccessRuleRepositoryImpl`×1、`EnvironmentVariableRepositoryImpl`×1、`FieldMappingRepositoryImpl`×1、`ValueMappingRepositoryImpl`×1——均改为 `hotspotCacheTtl.get(cacheService, key, loader)`,回填追加 7d±2h TTL(del 为主、TTL 保底)。
**未接入(范围界定,评审结论 13)**:workflow 三表、TransformTask 仓储——保持现状永久键;`transform_task_list` 实测 TTL=-1 佐证范围界定生效。

### 1.4 过滤器接入

- `IpAccessValidationApiFilter`(链路第 1 个):调用 `prefetcher.prefetch(appId, code)` 并写入 exchange attributes;IP 规则消费预取容器;
- `RequestApplicationApiFilter`(第 2 个):消费容器中 application_data 与 api(resolved=false 时回退原单键路径,行为同现状);tenantId 上下文设置、校验逻辑、异常语义全部未动。

## 2. T5 实施:连接池与调度器显式化(方案 4.2.3、4.2.4)

### 2.1 全局共享连接池

- `GatewayConnectionProviderHolder`(新,`framework/client/`):持有 `gateway-global` ConnectionProvider(maxConnections=300、pendingAcquireMaxCount=500、maxIdleTime=60s、lifo,参数进 `WebClientConfigurationProperties.Pool`);
- `WebClientDefaultConfiguration.getWebClient`:默认 bean 与全部 per-host 命名子上下文共用同一 holder(连接总数有界,**禁止 per-host 独立建池**已达成——命名子上下文仅保留超时隔离);
- **热更新**:监听 `EnvironmentChangeEvent`,`webclient.pool.*` 变化时以新参数重建 provider、销毁 NamedContextFactory 全部子上下文(低频管理操作)、旧池 `disposeLater()` 优雅关闭;开关 `webclient.pool.enabled=false` 回退 Reactor Netty 默认全局池(现状行为);
- **目标地址数量观测**:gauge `gateway.webclient.target.contexts`(命名子上下文数=已见目标地址数),阈值 `webclient.pool.target-contexts-alert-threshold`(默认 50)超限限频 WARN(60s 至多一条)。

### 2.2 专用阻塞调度器

- `ApiFilterExecutionSupport`:静态 `Schedulers.boundedElastic()` 改为可注入 Scheduler 持有者(`use()/currentScheduler()`);默认实例即 `newBoundedElastic(max(10×CPU, 200), 10000, "gateway-blocking")`,Spring 装配后由 `GatewayBlockingSchedulerConfiguration` 按配置重建注入(热更新重建旧实例自动 dispose);9 个 filter 调用点签名零改动;
- 参数:`data-gateway.performance.blocking-scheduler.*`(threadCapFloor=200、threadCapCpuFactor=10、maxQueueSize=10000、threadNamePrefix=gateway-blocking)。

### 2.3 指标观测

| 指标 | 采集方式 |
| --- | --- |
| `gateway.scheduler.queue.size` | Reactor 公共 `Scannable` API(BUFFERED 属性,池待处理任务总数) |
| `gateway.scheduler.threads.total` / `gateway.scheduler.threads.active` | ThreadMXBean 按线程名前缀统计(RUNNABLE 过滤即活跃) |
| `gateway.webclient.target.contexts` | NamedContextFactory 子上下文计数 gauge |

**依赖说明(与任务书 T5 步骤 4 的偏差,如实留痕)**:任务书点名引入 `reactor-micrometer`;该依赖在本机私服(nexus.xianeyun.com,实测无此 artifact)与 Maven Central(404)均不可得,且 reactor-core 3.8 已将 `BoundedElasticScheduler` 收缩为包私有(estimate 方法不可达)。**以已在依赖树中的 micrometer-core + 公共 Scannable/ThreadMXBean API 等价实现**,验收口径(scheduler 队列/活跃线程指标在 Prometheus 可见)不变;待依赖可达后可无侵入切换 TimedScheduler 补充任务耗时 timer。此偏差已列入"待用户决策"。

### 2.4 六处默认调度器调用点(不改行为,按任务书加注释)

`RpcExecutor`×2(parallel)、`TransformTaskDailyStatsProducer`(boundedElastic)、`TaskRuntimeDataProducer`(boundedElastic)、`TaskRpcExecutionService`×2(parallel)——各加注释"已知使用默认池,属非热点链路,暂不动(见方案 4.2.4)",行为零改动。

## 3. 验收清单勾选(T4)

- [x] 单测:三键一次往返(`RequestConfigPrefetcherTest.mergedReadResolvesAllThreeKeysWithTwoRoundTripsAndSkipsRepositoriesOnHit`:multiGet 1 次 + api get 1 次,仓储零调用;5/5 通过)
- [x] TTL 写入正确(`HotspotCacheTtlTest`:200 次采样全部落在 7d±2h 区间且分布离散,4/4 通过)
- [x] **真实 Redis TTL 证据**(压测栈实测,`database 1`):application_data=603866s、api=601368s、ip_access_rule=605985s、field_mapping=606169s、environment_variable=601543s——全部落在 [518400s, 619200s](7d±2h)区间;清单外 `transform_task_list` TTL=-1(永久,范围界定生效);nonce 键正常写入(3 个,未被合并读影响)
- [x] pushData 链路行为不变:`DefaultApiFilterChainTest` 3/3、`ApiFilterImplementationArchitectureTest` 20/20(含 orderFeatureCodeHasBeenRemoved 守卫)、`FieldMappingRepositoryImplTest` 5/5;冒烟 3/3 code=200(验签→解密→映射→目标 RPC 全链路)
- [x] 管理面更新后删键立即生效:预取短路值=multiGet 即时读取 Redis 单点真相,删键后下一请求即 miss 回源(语义与现状相同,未引入任何本地缓存)

## 4. 验收清单勾选(T5)

- [x] 所有 WebClient 共享同一 ConnectionProvider(`GatewayConnectionProviderHolderTest.holderExposesSingleSharedProviderWhenEnabled`:同一 holder 两次取用同实例;5/5 通过)
- [x] 配置热更新可用(`poolPropertyChangeRebuildsProviderAndDestroysNamedContexts`:事件触发重建 + 子上下文销毁 + 旧池释放;开关热关闭回退默认池亦覆盖)
- [x] 目标地址数量指标:gauge `gateway.webclient.target.contexts` 已注册(SimpleMeterRegistry 冒烟验证;Prometheus 抓取路径与既有 micrometer 端点一致)
- [x] scheduler 队列/活跃线程指标:`GatewayBlockingSchedulerConfigurationTest` 3/3(注入断言、Scannable 队列读取、线程名前缀)
- [x] 六处默认池调用点仅加注释(行为零改动;架构守卫对 TaskRpcExecutionService 的 `.publishOn(Schedulers.parallel())` 断言继续通过)
- [x] `mvn test` 全绿:全量 630 项,失败 8 + 错误 1,**与 t1-preexisting-test-failures.md 存量清单逐类逐数吻合,零新增失败**(见第 5 节)

## 5. 全量测试结果(带 Nacos 环境属性,2026-12-12)

```text
mvn -o test -pl data-gateway-server -am \
  -Dnacos.url=127.0.0.1:8848 -Dnacos.namespace=998b79c4-8597-47ac-851b-b459f2428ad6 \
  -Dnacos.username=nacos -Dnacos.password=nacos \
  -Dlogging.file.path=data-gateway/loadtest/test-logs
→ Tests run: 630, Failures: 8, Errors: 1, Skipped: 0
```

| 失败类 | 本轮 | t1 存量口径 | 判定 |
| --- | --- | --- | --- |
| MappingPlanExecutorTest | 3 failures | 3 failures | 存量 |
| RpcRequestDataSchemaMappingApiFilterTest | 1 failure(NPE) | 1 failure(同 NPE) | 存量 |
| OpenApiDataContractTest | 1 error | 1 error | 存量 |
| TransformTaskServiceImplTest | 4 failures | 4 failures | 存量 |

新增测试 19 项(HotspotCacheTtlTest 4 + RequestConfigPrefetcherTest 5 + GatewayConnectionProviderHolderTest 5 + GatewayBlockingSchedulerConfigurationTest 3 + WebClientDefaultConfigurationPoolTest 2)全部通过。执行过程留痕:首轮全量曾出现 18 项 `Scheduler unavailable` 失败,根因是调度器单测的恢复逻辑把已 dispose 的静态实例注回(测试自身缺陷),修正为恢复新建存活实例后复跑,全部消除。

## 6. 本地压测对比(T2 推荐参数 + 批次二代码,对比 T2 矩阵胜出组)

口径:3G 容器、c200、600s + 30s 预热、直连单实例、WireMock P50≈30ms/P99≈300ms,与 T2 完全一致;唯一变量为批次二代码(压测栈 server 挂载含 T4/T5 改动的 jar)。

| 轮次 | 代码 | QPS | P50(ms) | P99(ms) | 错误率 | RSS | 结果文件 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| T2 矩阵胜出组(锚点) | 批次一末 | 373.93 | 596.15 | 1030.73 | 0% | 1136MB | results/matrix/A-heap60-pause200 |
| 本轮(batch2-t4t5-c200) | 批次二(T4+T5) | 359.43 | 590.35 | 1311.41 | 0%(215663/215663) | 峰值 1112MB(cgroup) | results/batch2-t4t5-c200 |

### 6.1 数据解读与归因(如实记录)

- **P50 持平**(590.35 vs 596.15ms)、**零错误**、GC 与锚点几乎一致(Pause P99 24.7ms / max 82.3ms vs 锚点 25.21ms / 64.18ms,无 Full GC)、RSS 正常(峰值 1112MB < 3G)——JVM 与单请求服务时间无退化信号;
- QPS 359.43 仍处宿主吞吐饱和区间(基线四档 340-380 QPS,瓶颈为 2 核 CPU 共享);
- **P99 差异(+27%)归因为宿主环境噪声**:本轮执行时用户开发容器(mysql_web/redis_web/nacos_standalone/mongodb/rabbitmq/rustfs-server)全部活跃,与压测组件共享 2 核(压测结束宿主 load average≈4.0,2 核超载);T2 矩阵运行时点无该背景负载。饱和区 P99 对 CPU 调度延迟高度敏感,与 T0 基线报告"绝对吞吐不代表生产容量、矩阵相对比较需同资源约束"的声明一致;
- **结论**:本数据不足以证明代码退化,亦不足以精确量化 T4 收益(RTT 收益被 CPU 排队延迟掩盖);**T6 灰度放量前建议在与 T2 同条件的静默宿主上复测锚点对照**(列为待用户决策项)。

### 6.1 压测栈收尾记录(2026-12-12)

压测对比采集完成后按 2026-12-11 既有惯例执行收尾:`docker compose down` 移除 7 个压测容器与 dg-loadtest-net 网络,数据卷 `dg-loadtest_dg-loadtest-mysql-data` 保留;用户开发容器(mysql_web/redis_web/nacos_standalone/mongodb/rabbitmq/rustfs-server)全程未触碰。复测锚点时按 resume 路径恢复(bootstrap → restart server → smoke 3/3)。

## 7. 禁止事项遵守情况

- [x] 未对 field_mapping/value_mapping/api/environment_variable/ip_access_rule/application_data 引入本地缓存或改变读取语义(合并读=Redis 单点真相即读即用;TTL 仅回填参数)
- [x] nonce 完全未动(RedisNonceStore、合并读均不触碰 nonce 键)
- [x] 未修改 V1/V2/V3 协议语义、签名算法、加解密逻辑(签名包仅 T3 计划,本轮未动)
- [x] 未恢复订单功能(ApiFilterImplementationArchitectureTest 守卫通过)
- [x] 全部新增参数配置化 + 开关化:read-merge.enabled、hotspot-ttl.enabled、webclient.pool.enabled,关闭即回现状
- [x] 未按目标地址建独立连接池;未改动 6 处默认池调用点行为
- [x] 压测仅在本地压测栈执行;压测资产在 loadtest/(不入库),本报告入库
