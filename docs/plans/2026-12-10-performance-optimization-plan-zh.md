# data-gateway 性能优化实施方案

> **文档定位**　类型：实施计划（已评审通过，v1.2）· 受众：后端维护者、评审人、实施者 · 状态：评审完成（2026-12-10 两轮决策全部拍板，见第 8 节评审结论记录），可进入实施
> **v1.1 修订**　经 grill-with-docs 设计树拷问吸收第二轮共识：SLS 访问日志例外、敏感信息日志修复、SDK 压测客户端、全局连接池模型、缓存范围收敛、Redis 7d TTL 兜底、灰度节奏、文档资产落点
> **v1.2 修订**　pushData 零不一致约束（本地二级缓存退场，仅凭据缓存保留 + 失败回源重验 + Redis 读合并）；凭据缓存 TTL 收窄为 10s
> **v1.3 修订**　4.1.1 回填 JVM 定参结果（容器口径更新为 3G；推荐参数已于 2026-12-11 评审通过，待灰度实施——由运维在灰度实例注入 JAVA_TOOL_OPTIONS；压测数据与敏感度分析见 validation/performance-optimization-20261210/jvm-tuning.md）
> **范围**　吞吐、内存占用、GC 尾延迟、冷启动/扩容、稳定性五个维度；**镜像体积明确不纳入本期**（运维侧事项）。
> **事实来源**　代码与配置实测；实施前需按第 3 节采集基线。

## 1. 背景与问题清单

对 `/openapi/**` 热点链路（`DataController → RequestAPIService → ApiFilterChain → ApiFilter → RPC → 持久化`）的源码走查，确认当前每个 V3 pushData 请求的真实成本：

| 步骤 | 现状 | 成本 |
| --- | --- | --- |
| V3 验签凭据解析 | [ApplicationSignatureCredentialSource](data-gateway/data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/signature/ApplicationSignatureCredentialSource.java) 直查 `sys_application_signature`，**无缓存** | 每请求 1 次 MySQL |
| nonce 防重放 | [RedisNonceStore](data-gateway/data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/signature/RedisNonceStore.java) SET NX | 每请求 1 次 Redis（协议必需，不可省） |
| 应用 / API / IP 规则校验 | [RequestApplicationApiFilter](data-gateway/data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/filter/RequestApplicationApiFilter.java) 经 `callBlocking` 串行读 Redis 缓存 | 每请求 3 次同步 Redis GET |
| 字段映射装载 | `FieldMappingRepositoryImpl` 走 Redis 缓存 | 每请求 1-2 次 Redis GET |
| 目标应用 RPC | [HttpRpcExecutor](data-gateway/data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/datasource/HttpRpcExecutor.java) WebClient 全默认连接池，**每次 RPC 打 2 条 info 日志** | 1 次 HTTP + 日志开销 |
| 运行数据落库 | 已走 RabbitMQ 异步投递 ✅ | 无主链路成本 |

由此归纳出六个已确认问题（按杠杆排序）：

- **P1 验签凭据每请求查库**：V3 验签是数据面吞吐的直接上限因素之一，且命中生产 MySQL 主库。
- **P2 每请求 5-6 次串行 Redis 同步往返**：全部在 `Schedulers.boundedElastic()`（默认 10×CPU 上限）上串行执行，延迟线性累加。
- **P3 热点链路日志过重**：framework + openapi 包内 **56 处 `log.info`**；本地 [application.yaml](data-gateway/data-gateway-server/src/main/resources/application.yaml) 还开着 `infrastructure.mapper: debug`、`MongoTemplate: debug`，而生产 [nacos-config-prod.yaml](data-gateway/deploy/nacos-config-prod.yaml) 的 logging 段未覆盖这两个包，**需核查 Nacos 上 `data-gateway-server-3.x.yaml` 是否关闭**。
- **P4 JVM 参数完全缺失**：[Dockerfile](data-gateway/Dockerfile) 无任何 `-Xmx/GC/直接内存` 参数，堆大小、GC 行为全部靠默认值。
- **P5 WebClient 连接池与阻塞调度器全默认**：[WebClientDefaultConfiguration](data-gateway/data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/client/WebClientDefaultConfiguration.java) 用 `HttpClient.create()` 默认连接池，峰值并发行为不可控。
- **P6 冷启动慢**：Spring 全量初始化 + Nacos 配置拉取，扩容时新实例分钟级就绪。

## 2. 目标与非目标

### 2.1 目标

| 维度 | 目标（相对基线，基线见第 3 节） |
| --- | --- |
| 吞吐 | 数据面 QPS 提升 ≥ 30% |
| 延迟 | P99 收敛，GC 相关毛刺消除，P99 下降 ≥ 30% |
| 内存 | 堆使用稳定在显式预算内，无 OOM、无堆收缩抖动 |
| GC | `jvm_gc_pause_seconds` P99 < 100ms，YGC 频率明显下降 |
| 冷启动 | 批次三落地后启动较基线 -30%（CDS） |
| 日志 | 热点链路 info 日志量下降 ≥ 80%，排障能力不降低 |

### 2.2 非目标

1. 不更换语言、不拆分服务、不改变单体架构。
2. 不动镜像体积（基础镜像、jlink、分层均不在本期）。
3. 不修改 V1/V2/V3 协议语义、签名算法、加密逻辑。
4. 不引入新的中间件（Redis/MySQL/Mongo/RabbitMQ 不变）。
5. 不做订单功能恢复等任何业务变更。

## 3. 基线采集与验收方式（所有批次的前置动作）

### 3.1 压测方案

- **工具**：自研轻量 Java 压测客户端（新建 `data-gateway/loadtest/` 模块，复用 `data-gateway-sdk-core` 生成合法 V3 签名报文——nonce/签名动态生成零维护），替代 JMeter；压 `/openapi/V3/pushData`，并发阶梯 50/100/200/400。
- **环境**：本地 Docker 容器 `--memory=2g` 复刻生产限制（cgroup OOM-kill 行为无法用本地 JVM 模拟）+ WireMock/MockServer 模拟目标应用；Mock 延迟取保守假设 **P50=30ms / P99=300ms**，并对 50/200/1000ms 三档做敏感度分析，结论对假设不敏感才算数。
- **矩阵执行（两阶段正交收敛，≤10 组）**：阶段 A 固定 direct/栈默认值跑"堆×GC"6 组选堆档；阶段 B 固定胜出堆档跑"direct×栈"4 组。基线（当前零参数版本）在阶段 A 开头先跑，作为全部对比的锚点。
- **定参权衡（评审结论）**：RSS 硬约束 > P99 > QPS；QPS 只设"不劣于基线"下限。
- **拓扑**：压测**直连单实例**（绕过 NGINX）——生产为多实例 + NGINX 轮询，单实例容量决定总容量，NGINX 层变量排除在外（其性能单独评估）；多实例行为（缓存独立热、广播覆盖）由灰度期实测验证，不靠单机压测推断。
- 每轮 10 分钟，记录：QPS、P50/P99、错误率、容器 RSS、GC 日志摘要。

### 3.2 指标清单（Prometheus 已接 Micrometer，直接建面板）

| 指标 | 用途 |
| --- | --- |
| `jvm_gc_pause_seconds`（分 GC 类型、quantile） | GC 尾延迟验收 |
| `jvm_memory_used_bytes{area=heap|nonheap}` | 内存验收 |
| `jvm_buffer_memory_used_bytes` / `jvm_buffer_total_capacity_bytes` | 堆外（Netty/Undertow）监控 |
| `http_server_requests_seconds`（P99） | 端到端延迟 |
| Druid 池指标（stat filter 已开） | 连接池健康 |
| `process_files_max` / 日志写入速率 | 日志降级验收 |
| reactor scheduler 队列指标（批次二引入 reactor-micrometer 后） | boundedElastic 排队观测 |

### 3.3 验收门槛

每个优化项完成前后各压一轮，对比第 2.1 节目标；**任何一项出现 P99 或错误率回退即停止灰度并回滚**。

## 4. 实施方案（三批次）

### 批次一：配置层（1 周，零/低代码改动，收益最大）

#### 4.1.1 JVM 参数显式化（P4，参数终值由本地压测确定）

**现状**：无任何 JVM 参数；Java 21 容器感知下默认堆 = 容器内存 25%，GC 为 G1 默认目标。

**原则（评审结论）**：JVM 参数**不预设终值**，以本地压测结果为唯一依据定参；压测对比完成并确认后才写入生产。

**流程**：

1. 阶段 0 基线压测（第 3 节）完成后，按以下候选矩阵逐组压测对比：

| 维度 | 候选值（按评审结论：容器上限 2G） |
| --- | --- |
| 堆 `-XX:MaxRAMPercentage` | 50（1G）/ 60（1.2G）/ 70（1.4G）；**硬约束：容器 RSS < 2G 且无 OOM-kill** |
| GC 停顿目标 `-XX:MaxGCPauseMillis` | 100 / 200 |
| 直接内存 `-XX:MaxDirectMemorySize` | 256m / 512m（Netty + Undertow direct-buffers 实测占用后定） |
| 线程栈 `-Xss` | 1m / 512k（160 worker + boundedElastic 等线程是 2G 下的隐性大头；512k 需压测深调用链） |
| 固定项 | `-XX:ReservedCodeCacheSize=128m`、`-XX:+ExitOnOutOfMemoryError` |

> **2G 预算说明**：非堆部分（Metaspace + CodeCache + 线程栈 + 堆外 + 进程自身）粗估 700m-1.1G；堆候选上限 1.4G 成立的前提是 `-Xss` 与 direct buffer 取低档且压测 RSS 不触限。**压测必须同时监控 cgroup 内存（OOM-kill），不能只看 JVM 堆。**

2. 每组压测记录：QPS、P50/P99、`jvm_gc_pause_seconds` P99、YGC 频率、容器 RSS、错误率。
3. 按"P99 最优且 RSS 不触限"选定终值，将选定参数与压测数据记录回本文档并评审确认后生效。
4. 生产按选定参数灰度单实例 → 全量。

**注入方式**：容器环境变量 `JAVA_TOOL_OPTIONS`，不改基础镜像 entrypoint、不改 [Dockerfile](data-gateway/Dockerfile)。

**说明**：堆 >16G 或 P99 目标更严时再评估 ZGC（分代 ZGC），本期默认不上。

**回滚**：移除环境变量即可。

**定参结果（2026-12-11 本地压测，v1.3 回填，状态：待评审——参数未写入生产任何配置）**：

- **容器内存上限口径更新**：经确认生产目标为 **3G**（非本节原 2G 口径，4G 仅为可能上限），候选堆档按 3G 实测（实际堆 1.5/1.8/2.1G）；
- **两阶段正交矩阵 10 组全部完成**（并发=基线 200 档，每组 600s），推荐参数与全部数据见 [jvm-tuning.md](../validation/performance-optimization-20261210/jvm-tuning.md)：

```text
JAVA_TOOL_OPTIONS=-XX:MaxRAMPercentage=60 -XX:MaxGCPauseMillis=200 -XX:ReservedCodeCacheSize=128m -XX:+ExitOnOutOfMemoryError
```

- 关键实测：堆 1.8G（60%）胜出（QPS 373.93 / P99 1030.73ms / 错误率 0 / RSS 峰值 1136MB / GC Pause P99 25.21ms，均优于零参数基线 337.73 / 1520.21ms）；**堆 70%（2.1G）显著劣化（吞吐 -45% 以上、错误率 2.2%、挂死样本）被淘汰**；显式 MaxDirectMemorySize（256m/512m）与 Xss 显式值均不优于 JVM 默认，**不设置**；
- **敏感度分析**：胜出参数在 WireMock 延迟 P99 50/200/1000ms 三档下复跑，错误率全零、无异常，结论对延迟假设不敏感；
- **环境限制声明**：压测宿主为 2 核 8G Docker Desktop（全部组件共享 2 核），绝对吞吐不代表生产容量，参数淘汰结论与 RSS/错误率硬约束判定有效；生产灰度单实例时以实例级指标做最终确认；
- 附加修复留痕：压测冒烟期发现 pushData 链路缺少验签 raw body 的 exchange attribute 桥接（短信链路已有同类桥接），经批准在 RequestAPIServiceImpl 补 3 行桥接（详见 validation/performance-optimization-20261210/baseline.md 第 3 节）。

#### 4.1.2 热点链路日志降级（P3）

**改动点**：

1. [HttpRpcExecutor](data-gateway/data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/datasource/HttpRpcExecutor.java)：`准备发送HTTP请求`、`HTTP请求响应` 两条 `log.info` → `log.debug`；失败路径保留 error/warn。
2. framework + openapi 包内 56 处 `log.info` **全部降 debug，无保留名单**——安全审计已确认不依赖业务日志（登录/验签失败路径只抛异常+指标，零日志）；异常路径（error/warn）不动。
3. **日志配置按 profile 拆分（评审结论）**：将 [application.yaml](data-gateway/data-gateway-server/src/main/resources/application.yaml) 中的 `infrastructure.mapper: debug`、`MongoTemplate: debug` 移出主文件，新建 `application-dev.yaml` 承接（**不建 test 文件**：CI 平台 handler 无任何 profile 指定，test profile 从不激活）；主文件仅保留与 profile 无关的告警抑制（seata/druid/sentinel/resilience4j）。当前测试运行在默认 dev profile 下（无 `@ActiveProfiles` 覆盖），拆分后测试行为不变。生产部署已确认：环境变量 `SPRING_PROFILES_ACTIVE=prod`、配置读取自 Nacos——prod 不加载 `application-dev.yaml`，拆分安全。实施时仍需核查 Nacos 上 `data-gateway-server-3.x.yaml` / `aliyun-sls-log.yaml` 未显式开启这两个包的 debug（当前主文件 debug 配置对 prod 生效，拆分即修复）。
4. **访问日志例外（评审确认）**：`HttpRequestLogHandler` **保留 info**——生产 SLS 的请求访问日志由 sparkzxl-log-starter 的 logback appender 全级别采集（root=INFO 无独立阈值过滤，已核对其 logback-appender-aliyun.xml），该 handler 是 SLS 访问日志来源；保留前提是**入参脱敏**。
5. **敏感信息日志修复（优先级最高）**：`SmsApiServiceImpl` 验证码明文 info **直接移除**；`HttpRequestLogHandler` 请求入参打印**脱敏后保留**（掩码手机号/密码/token）。

**排障补偿（评审结论）**：生产排障靠 SLS 日志，**不开放** actuator `/loggers` 端点；如需临时开 debug，仍可通过 Nacos 配置热刷新（`refreshEnabled=true`）动态调整 `logging.level.*`，排查完改回，不用重启。

**预期收益**：CPU、堆分配率、日志磁盘 IO 三者同时下降；分配率下降直接改善 GC 维度。

**回滚**：单文件 revert。

#### 4.1.3 验收

按第 3 节压测比对；本批预计贡献吞吐提升的 10-20%（日志降级与 GC 部分，JVM 参数的实际贡献以压测实测为准）。

### 批次二：缓存与连接池（2-4 周，小范围代码改动）

#### 4.2.1 验签凭据本地缓存（P1，单点最大吞吐杠杆）

**现状**：每个 V3 请求 `ApplicationSignatureCredentialSource.resolve()` 查一次 `sys_application_signature`。

**方案**：

1. 新增本地缓存组件（Caffeine）：key = `accessKeyId:keyVersion`，value = 已解析的凭据快照，`expireAfterWrite=10s`（评审拍板：吊销窗口收窄）、`maximumSize=10000`、开启 stats。
2. `resolve()` 使用 Caffeine 的 `get(key, loader)` loading 语义回源——同一 key 的并发 miss **天然单飞**（只回源一次），禁止 `getIfPresent`+手动回填的击穿写法。**多实例说明**：单飞仅在实例内生效，生产 N 实例对该 key 的回源频率为 N 次/10s（实例内单飞、实例间独立），量级仍可忽略（如 10 实例 ≈ 60 次/分钟 ≈ 1 QPS）。
3. 管理面更新/禁用/吊销凭据时，本地通过 Spring Event 失效；**跨实例失效用 Redis pub/sub**（channel 如 `data-gateway:cache-evict`）广播，订阅方逐出本地 key；Redis 广播异常时靠 10s TTL 兜底。
4. 配置开关：`data-gateway.performance.credential-cache.enabled=true/false`，默认开启，可一键回退直查库路径。
5. **失败回源重验（pushData 零不一致约束下的补偿）**：本地凭据验签失败且为缓存命中时，**逐出本地条目并回源 DB 重验一次**——改密过渡期内，旧实例对"新密钥签名的请求"验签失败后回源读到新密钥重验成功，请求**不失败**（代价仅偶发一次查库）；该路径不新增攻击面（现状每请求都查库，改后仅失败请求查库）。

**一致性语义（区分两类变更）**：**改密**——失败回源重验自愈，请求不失败；**吊销/禁用**——广播正常亚秒级生效，广播异常时最长 **10s**（TTL 已按评审拍板收窄）内旧实例仍接受已吊销凭据（验签成功不触发重验，属残余安全窗口，上限 10s）。

**安全说明**：缓存的密钥材料驻留堆内存时间从"请求级"延长到"分钟级"——原有代码对 secret 有 `Arrays.fill(secret, 0)` 清零，缓存引入后清零语义变为"逐出时清零"（Caffeine removalListener 中执行）；本点需安全评审，**安排在批次二开发前**（removalListener 清零方案先过安全侧，避免返工）。

**预期收益**：消除每请求 1 次 MySQL，是 QPS 上限提升的最大单一因素。

#### 4.2.2 Redis 读取合并（pipeline/mget）（P2，pushData 链路零不一致约束下的修订）

**现状**：应用、API、IP 规则、字段映射每请求 5-6 次**串行同步** Redis GET。

**约束（评审补充结论，最高优先级）**：pushData 链路上的配置读取**不能出现实例间不一致**——映射/加密类配置的不一致是**静默数据污染**（请求成功但数据错误），无法用重试补偿，且会随 NGINX 轮询在实例间交替出现。因此**本地二级缓存从本方案退场**，本节的优化改为"Redis 单点真相 + 读合并"。

**零容忍清单（不进本地缓存，维持 Redis 单点真相）**：`field_mapping`、`value_mapping`、`api`、`environment_variable`、`ip_access_rule`、`application_data`（含加密配置）。这些 key 的实例间一致性语义与现状**完全相同**（管理面删 Redis 键后全局一致），pushData 链路不新增任何不一致风险。唯一允许本地缓存的是 4.2.1 的验签凭据（失败可见 + 回源重验补偿，无静默污染）。

**读合并方案**：

1. 请求早期即可确定的 keys（`application_data`、`api`、`ip_access_rule`）在 `RequestApplicationApiFilter` 中一次性 **mget / Lettuce pipeline** 合并——3 次 RTT → 1 次。
2. 映射类 key（`field_mapping`/`value_mapping` 依赖请求解析后的 mappingId）维持单 key 读；可选优化：同租户映射集按前缀 mget（后续按实测 RTT 决定是否做）。
3. **Redis 层 TTL 兜底（7d + 抖动，防击穿分析）**：现有热点缓存 key 均**无 TTL 永久驻留**（仅靠管理面 del），管理面删失败=脏数据永久驻留；统一为热点 key 加 **7d TTL + 随机抖动（±2h）**（del 为主、TTL 保底）。

   **防击穿说明**：永久 key 的本意之一是避免过期击穿，但本链路的"击穿"实际发生在两类时刻——管理面删键后的并发回填（**现状已存在且 sparkzxl 的 get(key, loader) 无单飞**）与 TTL 到期瞬间（新增）。两者的回源都是**索引级单行查询**（appId/modelCode 主键/索引命中）、并发面仅为 N 个实例，危害极低——系统在"现状无单飞 + 删键回填"下长期稳定运行即是反证。TTL 抖动让各 key 过期时刻错开，避免批量同时到期；若压测发现 miss 回填毛刺，再补**回填单飞**（SETNX 锁或本地锁），不预先引入复杂度。

**nonce 明确不参与任何合并**：防重放必须 Redis 原子占位，维持现状。

**预期收益（修正）**：Redis RTT 从约 5-6 次降为约 2-3 次（nonce + 合并读 + 映射单读），叠加 4.2.1 消除每请求 1 次 MySQL；**一致性语义与现状完全一致**。

#### 4.2.3 WebClient 连接池显式化（P5）

**现状与关键事实（grill 核查）**：目标地址是任务实例级运行时数据（MongoDB `requestUrl`），per-host 的 WebClient 命名上下文数量随登记目标增长；`HttpClient.create()` 当前共享 Reactor Netty 全局池（默认上限 500），但无人显式管理。

**方案（全局共享池 + 显式上限）**：**不按目标建独立连接池**——目标数 × 每目标预算会击穿 2G 内存。在 [WebClientDefaultConfiguration](data-gateway/data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/client/WebClientDefaultConfiguration.java) 中为所有 client 注入同一个显式 `ConnectionProvider`：

```text
ConnectionProvider.builder("gateway-global")
    .maxConnections(300)          # 全局连接上限，初始 300，压测逐档调
    .pendingAcquireMaxCount(500)  # 等待队列上限
    .maxIdleTime(60s)
    .lifo()
```

per-host 子上下文仅保留超时隔离（connectTimeout/responseTimeout）。参数全部进 `WebClientConfigurationProperties`，支持 Nacos 热更新。同时新增**目标地址数量观测**：WebClient 命名上下文数量指标，地址种类超阈值告警。

**预期收益**：峰值并发下连接等待时间可控且总连接数有界；目标地址爆炸可观测。

#### 4.2.4 boundedElastic 容量显式化 + 观测（P5）

**现状**：每请求 5-6 次 `callBlocking` 落在 `Schedulers.boundedElastic()` 默认池（上限 10×CPU），无队列深度观测。

**方案**：

1. [ApiFilterExecutionSupport](data-gateway/data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/filter/ApiFilterExecutionSupport.java) 由静态 `Schedulers.boundedElastic()` 改为注入自定义 `Scheduler`：`Schedulers.newBoundedElastic(max(10×CPU, 200), 10000, "gateway-blocking")`，参数进配置。
2. 引入 `reactor-micrometer`，暴露 scheduler 队列深度与活跃线程指标。
3. **先观测后调参**：基线数据出来前不盲目加大线程数（4.2.1/4.2.2 落地后大部分阻塞任务已变内存命中，压力大幅下降）。
4. **范围界定（评审结论）**：另有 6 处默认调度器直接调用（`TaskRuntimeDataProducer`、`TransformTaskDailyStatsProducer`、`RpcExecutor`×2、`TaskRpcExecutionService`×2，属消息生产/任务执行路径，非主请求链路）**本期不改**，标注"已知、暂不动"。

**风险**：线程数过大反而增加上下文切换；以指标为准绳。

#### 4.2.5 灰度与验收

**灰度节奏（评审结论）**：按实例滚动——1 台 24h → 50% 48h → 全量；租户级灰度经"实例分组"变相实现，不引入请求级租户路由。**多实例观测（生产 NGINX 轮询）**：全局 P99 是新旧实例的混合值，**回退判断只看实例级指标**（per-instance P99/错误率对比：开缓存的实例 vs 未开实例）。**回退触发**：开缓存实例 P99 相对未开实例劣化 >10% 或错误率升高即回退，并保留现场（jfr / heap dump）。

**验收**：压测比对 QPS/P99/Redis 命令量（redis commandstats）/MySQL 查询量（Druid stat 或慢日志）。

### 批次三：启动与流量层（可选，4-6 周，有扩容痛点时再做）

#### 4.3.1 CDS 训练（P6，冷启动唯一方案）

**评审结论**：CRaC 不考虑（需更换镜像发行版，属运维侧变更）；冷启动优化采用 CDS。

Spring Boot 3.3+ 训练模式 + 标准 JDK 21 的 `-XX:SharedArchiveFile`，无镜像变更、无运维依赖，启动时间降 30-40%。

#### 4.3.2 大报文观测（暂不做流式改造）

**诚实结论**：映射引擎需要完整 JSON 树做字段映射，响应体流式化收益有限。本期只做两件事：

1. 观测大响应体占比（按字节分布打点）；
2. 若大报文占比高，将 [WebClientDefaultConfiguration](data-gateway/data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/client/WebClientDefaultConfiguration.java) 的 `maxInMemorySize=16MB` 调低到合理值并加超限策略（拒绝/降级），避免个别大报文击穿堆内存。

## 5. 关键设计决策

- **ADR-1 缓存层选型（已按零不一致约束修订）**：本地 Caffeine 仅用于验签凭据（10s TTL + 失败回源重验）；其余配置维持 Redis 单点真相并做 mget/pipeline 读合并。pushData 链路一致性语义与现状完全一致。
- **ADR-2 nonce 不缓存**：防重放依赖 Redis 原子操作，任何本地化都会引入重放窗口，明确不做。
- **ADR-3 参数全部配置化 + 开关化**：所有优化项带开关，支持一键回退，灰度按租户/实例滚动。
- **ADR-4 日志降级以"热路径 info 清零"为原则**：排障靠 Nacos 热刷新动态开 debug，不靠常驻 info。
- **ADR-5 冷启动优化采用 CDS**：CRaC 已按评审结论排除（换镜像发行版属运维侧变更，本期不做）；CDS 训练零镜像依赖，作为冷启动唯一方案。

## 6. 实施排期

| 阶段 | 内容 | 周期 | 依赖 |
| --- | --- | --- | --- |
| 0 | SDK 压测客户端开发 + 基线压测 + 面板建设 | 3-5 天 | 压测环境同规格 |
| 1 | 批次一（JVM 压测调参、日志 profile 拆分、日志降级） | 1-2 周 | 无（评审已拍板） |
| 2 | 批次二开发 + 单测 | 1-2 周 | 无（评审已拍板） |
| 3 | 批次二灰度（单实例 → 全量）+ 复测 | 1 周 | 压测环境 |
| 4 | 批次三（CDS） | 1-2 周 | 无 |

## 7. 风险与回滚

| 风险 | 等级 | 缓解 |
| --- | --- | --- |
| 缓存引入后凭据变更延迟生效 | 中 | 10s TTL + pub/sub 广播（吊销窗口 ≤10s）；开关可即时回退 |
| 本地缓存击穿/雪崩 | 低 | 现有 Redis 层仍在，本地 miss 即回落 Redis；容量上限 + stats 观测 |
| 密钥材料驻留内存时间变长 | 中 | removalListener 清零 + 安全评审（见 4.2.1） |
| JVM 参数调整引发 GC 行为回退 | 低 | 仅配置变更，逐实例灰度，回滚即移除 `JAVA_TOOL_OPTIONS` |
| 日志降级后排障困难 | 低 | Nacos 热刷新动态开 debug |

**总回滚原则**：所有改动按批次可独立回退；批次间不耦合；任何压测指标回退即停。

## 8. 评审结论记录（2026-12-10，已全部拍板）

| # | 决策点 | 结论 |
| --- | --- | --- |
| 1 | 容器规格 | 生产容器上限 **2G**（运维限制）；JVM 候选矩阵按 2G 缩放（见 4.1.1），参数终值仍由本地压测确定 |
| 2 | 生产日志级别 | 主 application.yaml 的 debug 日志**移出**，拆到 `application-dev.yaml`（不建 test，profile 从不激活）；生产已确认环境变量指定 `prod`（读 Nacos 配置），不加载 dev 文件，拆分安全 |
| 3 | 凭据变更时效 | 改密：失败回源重验自愈；吊销：凭据缓存 TTL **收窄为 10s**（2026-12-10 补充拍板） |
| 4 | 本地二级缓存一致性 | **已被第三轮零不一致约束取代**：本地二级缓存退场，仅验签凭据保留本地缓存（10s TTL） |
| 5 | 动态日志排障 | **不开放** actuator `/loggers`；生产排障用 SLS 日志，临时开 debug 走 Nacos 热刷新 |

### 第二轮共识（grill-with-docs 设计树拷问，2026-12-10）

| # | 决策 | 结论 |
| --- | --- | --- |
| 1 | SLS 访问日志来源 | 框架 logback appender 全级别采集（root=INFO）；`HttpRequestLogHandler` **例外保留 info + 入参脱敏** |
| 2 | 敏感信息日志 | 验证码明文**移除**；请求入参**脱敏保留**（优先级最高，独立小项） |
| 3 | 压测资产 | 自研 SDK 压测客户端（`data-gateway/loadtest/`，复用 sdk-core 生成合法 V3 报文），替代 JMeter |
| 4 | Mock 延迟假设 | P50=30ms / P99=300ms 保守假设 + 50/200/1000ms 三档敏感度分析 |
| 5 | 压测矩阵 | 两阶段正交收敛 ≤10 组（基线 → 堆×GC 6 组 → direct×栈 4 组） |
| 6 | 灰度节奏 | 1 台 24h → 50% 48h → 全量；P99 劣化 >10% 或错误率升即回退（保留 jfr/heap dump） |
| 7 | 文档资产落点 | GLOSSARY.md 放 `data-gateway/`；ADR 放 `data-gateway/docs/adr/` |
| 8 | 缓存预热 | 不做（懒加载自然热） |
| 9 | 连接池模型 | 全局共享池 + 显式上限（初始 300 压测定）+ 目标地址数量观测 |
| 10 | 调度器改造范围 | 仅改 `ApiFilterExecutionSupport`；其余 6 处标注"已知、暂不动" |
| 11 | Redis TTL 兜底 | 热点 key 加 7d TTL（修复既有永久 key 风险） |
| 12 | 日志降级标准 | 全部 debug、无保留名单；仅 `HttpRequestLogHandler` 例外 |
| 13 | 本地缓存范围 | 热读 6 类 key 进本地；`WorkflowDefinition`/`TenantSignature` 只补 Redis；workflow 三表不动 |
| 14 | 失效消息 | 双类型：精确 key + 前缀批量 |

### 第三轮共识（pushData 零不一致约束，2026-12-10）

| # | 决策 | 结论 |
| --- | --- | --- |
| 1 | pushData 链路一致性约束 | **配置读取不允许实例间不一致**（映射/加密类不一致 = 静默数据污染，不可补偿）→ **本地二级缓存退场** |
| 2 | 零容忍清单 | `field_mapping`/`value_mapping`/`api`/`environment_variable`/`ip_access_rule`/`application_data` 维持 Redis 单点真相，一致性语义与现状完全相同 |
| 3 | 唯一允许的本地缓存 | 仅验签凭据（4.2.1）——失败可见 + **失败回源重验**补偿，无静默污染 |
| 4 | Redis 读合并 | 请求早期 keys（application/api/ip_rule）mget/pipeline 合并 3→1 次 RTT；映射类维持单读 |
| 5 | 凭据改密 vs 吊销语义 | 改密：失败重验自愈；吊销：广播亚秒级 + TTL 兜底（残余窗口已接受，可选 TTL 10s 收窄） |
| 6 | Redis 7d TTL 与防击穿 | 7d + 随机抖动（±2h）兜底脏数据驻留；击穿危害低（索引级回源 + 有限实例），回填单飞按压测结果按需补 |

## 9. 附录：文件级改动清单（预估）

| 批次 | 文件 | 改动 |
| --- | --- | --- |
| 一 | 容器环境变量 / K8s deployment | 新增 `JAVA_TOOL_OPTIONS`（值由本地压测确定） |
| 一 | [HttpRpcExecutor.java](data-gateway/data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/datasource/HttpRpcExecutor.java) | info→debug（2 处） |
| 一 | framework/openapi 包若干类 | info→debug 逐处评审（56 处清单随实施产出） |
| 一 | 新建 application-dev.yaml（不建 test，test profile 从不激活） | 承接 mapper/MongoTemplate debug 日志（自主文件移出） |
| 一 | [HttpRequestLogHandler](data-gateway/data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/config/HttpRequestLogHandler.java) | 保留 info + 入参脱敏 |
| 一 | SmsApiServiceImpl 验证码明文 info | 直接移除 |
| 二 | 新增 `infrastructure/framework/cache/LocalCacheConfig.java` 等 | 仅凭据缓存：Caffeine 实例、pub/sub 失效、失败回源重验、开关配置 |
| 二 | [ApplicationSignatureCredentialSource.java](data-gateway/data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/signature/ApplicationSignatureCredentialSource.java) | resolve() 前置本地缓存 |
| 二 | [RequestApplicationApiFilter.java](data-gateway/data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/filter/RequestApplicationApiFilter.java) 及仓储实现 | 查询点改为 mget/pipeline 合并读（3→1 次 RTT） |
| 二 | [WebClientDefaultConfiguration.java](data-gateway/data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/client/WebClientDefaultConfiguration.java) + Properties | 显式 ConnectionProvider + 新配置项 |
| 二 | [ApiFilterExecutionSupport.java](data-gateway/data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/filter/ApiFilterExecutionSupport.java) | 注入自定义 Scheduler |
| 二 | pom.xml（server） | 新增 caffeine、reactor-micrometer 依赖 |
| 二 | 热点缓存调用点（Repository 层） | 统一加 7d TTL 兜底（del 为主、TTL 保底） |
| 〇 | 新建 data-gateway/loadtest/ | SDK 压测客户端模块 |
| 〇 | 新建 data-gateway/GLOSSARY.md 与 data-gateway/docs/adr/0001 | 术语表 + 缓存一致性语义 ADR |
| 三 | 部署侧（启动命令） | CDS 启动参数 |

> 实施时以代码为准；本清单为规划粒度，实际改动经评审后细化。
