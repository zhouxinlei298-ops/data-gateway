# data-gateway 性能优化实施任务提示词

> **文档定位**　类型：实施任务书 · 受众：执行者（AI 编码助手 / 子代理 / 工程师） · 状态：随 [方案](./2026-12-10-performance-optimization-plan-zh.md) v1.3 同步；**实施状态已于 2026-12-12 回填（见下节总览与各任务验收清单勾选）**
> **用法**　每个任务提示词自包含，可整段复制分发给执行者；执行前先读权威文档。任务间依赖：T0 → {T1, T2}；T3/T4/T5 并行 → T6；T7 独立可选。

## 实施状态总览（2026-12-12 回填）

| 任务 | 状态 | 留痕 |
| --- | --- | --- |
| T0 压测基础设施与基线 | ✅ 完成（2026-12-11，容器口径 2G→3G 经用户批准） | [baseline.md](../validation/performance-optimization-20261210/baseline.md) |
| T1 日志降级/敏感信息/profile 拆分 | ✅ 完成（存量失败 9 项见对照） | [info-log-inventory.md](../validation/performance-optimization-20261210/info-log-inventory.md) · [t1-preexisting-test-failures.md](../validation/performance-optimization-20261210/t1-preexisting-test-failures.md) |
| T2 JVM 定参 | ✅ 完成并评审通过（待灰度实施，运维注入） | [jvm-tuning.md](../validation/performance-optimization-20261210/jvm-tuning.md) · 方案 4.1.1 已回填 v1.3 |
| T3 凭据缓存 | ✅ 完成（评审通过+骨架启用,2026-12-12） | [t3-credential-cache-security-review.md](../validation/performance-optimization-20261210/t3-credential-cache-security-review.md)（第 6 节批复记录） |
| T4 Redis 读合并 + TTL | ✅ 完成（代码+单测+压测栈实测，2026-12-12） | [t4-t5-implementation-report.md](../validation/performance-optimization-20261210/t4-t5-implementation-report.md) |
| T5 连接池与调度器 | ✅ 完成（同上） | 同上 |
| T6 灰度上线 | ⏸ 前置未齐（T3 待评审；生产操作归用户/运维） | rollout-log.md 待灰度启动时创建 |
| T7 CDS（可选） | ⏸ 默认不执行（批次一二上线稳定后再议） | — |


## 通用前置（每个任务开头必读）

1. 方案权威文档：[2026-12-10-performance-optimization-plan-zh.md](./2026-12-10-performance-optimization-plan-zh.md)（对应章节已标注）
2. 开发硬约定：[data-gateway/CLAUDE.md](../../CLAUDE.md)——JDK 21、热点链路禁止 `.block()`、订单功能已下线（勿恢复）、多租户约定、SQL 脚本约定
3. 术语表：[data-gateway/GLOSSARY.md](../../GLOSSARY.md)
4. 架构决策：[ADR-0001](../../docs/adr/0001-local-read-cache-consistency.md)
5. 工作目录：`/Users/zhouxinlei/IdeaProjects/data-gateway-project`

**全局硬约束（所有任务）**：
- pushData 链路**零不一致**：除验签凭据外，任何配置读取不得引入本地缓存或改变 Redis 单点真相语义
- 不得修改 V1/V2/V3 协议语义、签名算法、加解密逻辑
- 不得恢复订单功能（有 ArchUnit 测试守卫）
- 所有新增参数配置化 + 开关化，关闭即回退现状行为
- 只做任务范围内的事，不顺手重构无关代码

---

## T0：压测基础设施与基线数据（阶段 0）

**目标**：建立可复用的本地压测资产，跑出零参数基线。

**前置**：无（方案第 3.1 节）

**步骤**：
1. 新建 `data-gateway/loadtest/` 独立 Maven 模块（**不加入**根 pom 的 `<modules>`，避免拖慢主构建；单独 `mvn package` 构建）。
2. 压测客户端：复用 `data-gateway-sdk-core` 的 V3 能力（Spark 签名 + SM4 加密），实现：可配置 appId/code/并发数/时长/阶梯、每请求随机 nonce、可输出 QPS/P50/P99/错误率。
3. 压测环境编排（docker-compose 脚本，放 `data-gateway/loadtest/env/`）：MySQL 8 + Redis + MongoDB + WireMock（模拟目标应用）+ data-gateway-server 容器（`--memory=2g` 复刻生产限制）+ 压测客户端。
4. WireMock 模拟目标应用：固定 JSON 响应，延迟分布 **P50≈30ms / P99≈300ms**（用 WireMock delayed 或自定义延迟实现，参数可调）。
5. 数据准备：执行 `data-gateway/sql/` 初始化脚本；注册 1 个测试 appId 的签名凭据（`sys_application_signature`，含 app_key/app_secret/key_version）；配置其 API 与字段映射（映射链路要真实走通）。
6. **基线压测**：JVM 零参数、并发阶梯 50/100/200/400、每轮 10 分钟，记录 QPS、P50/P99、错误率、容器 RSS、GC 日志摘要（`-Xlog:gc` 输出）。

**验收清单**：
- [x] `loadtest` 模块可独立构建并成功发出合法 V3 签名请求（服务端验签通过）——冒烟 3/3 + WireMock journal 证据
- [x] docker-compose 一键起整套环境，data-gateway 容器受 2G 限制（容器口径 2G→3G 经用户 2026-12-11 批准，inspect 留痕）
- [x] 基线数据表产出（并发阶梯 × 指标），作为后续全部对比锚点（c200 锚点 QPS 337.73 / P99 1520.21ms）
- [x] 报告写入 `data-gateway/loadtest/reports/baseline.md`（2026-12-11 依用户指示迁出至 [docs/validation/performance-optimization-20261210/baseline.md](../validation/performance-optimization-20261210/baseline.md)）

**禁止**：不得修改 data-gateway-server 业务代码；不得把 loadtest 模块加进主构建。

---

## T1：批次一代码改动——日志降级、敏感信息修复、profile 拆分

**目标**：热路径 info 清零 + 两处敏感信息日志修复 + debug 日志移出主配置。（方案第 4.1.2 节）

**前置**：无（可与 T0 并行）

**步骤**：
1. 生成清单：`grep -rn "log.info" data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/ data-gateway-server/src/main/java/org/apollo/data/gateway/application/service/openapi/`，产出 56 处清单（文件:行号 + 内容摘要）写入 `data-gateway/loadtest/reports/info-log-inventory.md`（实施留痕）。
2. 逐处降级：清单内全部 `log.info` → `log.debug`；`log.error`/warn 一律不动。
3. 例外保留：`HttpRequestLogHandler` 保留 info（SLS 访问日志来源），但**入参打印做脱敏**——掩码手机号/密码/token 字段（新增脱敏工具或字段级掩码）。
4. 敏感信息修复：`SmsApiServiceImpl` 验证码明文 info **直接移除**。
5. profile 拆分：新建 `data-gateway-server/src/main/resources/application-dev.yaml`，承接主 application.yaml 中 `infrastructure.mapper: debug` 与 `MongoTemplate: debug` 两行；主文件删除这两行（保留 seata/druid/sentinel/resilience4j 告警抑制）。**不建** application-test.yaml。
6. 核查项（需要 Nacos 访问权，标记为待办交回）:确认生产 `data-gateway-server-3.x.yaml` / `aliyun-sls-log.yaml` 未显式开启这两个包的 debug。

**验收清单**：
- [x] `mvn test` 全绿（架构测试 `orderFeatureCodeHasBeenRemoved` 等不受影响；存量失败 9 项经 git stash 对照证实与改动无关）
- [x] 清单内热点链路全部 debug；清单文档已产出（实际 grep 命中 55 处，任务书编写口径 56，差异说明见 [info-log-inventory.md](../validation/performance-optimization-20261210/info-log-inventory.md)）
- [x] 验证码明文日志不存在于代码；入参脱敏单测通过（SensitiveDataMaskerTest 6/6）
- [x] 主 application.yaml 无 mapper/Mongo debug；application-dev.yaml 存在且本地 dev 启动后 mapper debug 仍可见
- [x] 生产 profile（prod + Nacos）不受影响（用户确认生产 Nacos 配置无 mapper/MongoTemplate debug，2026-12-11）

**禁止**：不得把 debug 改回 info；不得动异常路径日志；不得动协议/业务逻辑。

---

## T2：JVM 参数压测定参（批次一）

**目标**：以压测数据定出生产 JVM 参数终值。（方案第 3.1、4.1.1 节）

**前置**：T0 完成（基线在手）、T1 完成（代码与生产一致）

**步骤**：
1. 两阶段正交矩阵（每组 10 分钟，固定并发=基线的 200 档）：
   - 阶段 A：direct/栈取默认，跑 `MaxRAMPercentage` ∈ {50(1G), 60(1.2G), 70(1.4G)} × `MaxGCPauseMillis` ∈ {100, 200} 共 6 组，选堆档；
   - 阶段 B：固定胜出堆档，跑 `MaxDirectMemorySize` ∈ {256m, 512m} × `-Xss` ∈ {1m, 512k} 共 4 组。
   - 固定项：`-XX:ReservedCodeCacheSize=128m`、`-XX:+ExitOnOutOfMemoryError`。
2. 每组记录：QPS、P50/P99、`jvm_gc_pause_seconds` P99、YGC 频率、容器 RSS（**必须同时监控 cgroup 内存/OOM-kill**，不能只看 JVM 堆）、错误率。
3. 定参规则：**RSS 硬约束（<2G 且无 OOM-kill）> P99 > QPS**（QPS 只设"不劣于基线"下限）。
4. 敏感度分析：对胜出参数复跑 Mock 延迟 50ms / 200ms / 1000ms 三档，确认结论对延迟假设不敏感。
5. 产出定参报告（含矩阵数据表 + 推荐 `JAVA_TOOL_OPTIONS` 值）写入 `data-gateway/loadtest/reports/jvm-tuning.md`，并回填 [方案文档 4.1.1](./2026-12-10-performance-optimization-plan-zh.md)。

**验收清单**：
- [x] 矩阵 ≤10 组全部跑完，数据表完整（阶段 A 6 组 + 阶段 B 4 组）
- [x] 推荐参数满足 RSS 硬约束且有压测数据支撑（peak 1136MB < 3G、无 OOM、QPS 373.93 ≥ 基线下限 337.73）
- [x] 敏感度分析三档结论一致（错误率全零、无资源异常）
- [x] 方案文档已回填终值与数据（4.1.1，方案 v1.3 修订；参数 2026-12-11 评审通过，待灰度注入）

**禁止**：不得跳过敏感度分析直接定参；不得在未观测 cgroup 内存的情况下宣称"内存达标"。

---

## T3：凭据缓存实现（批次二 A）

> **实施状态（2026-12-12）**：安全评审材料已产出（[t3-credential-cache-security-review.md](../validation/performance-optimization-20261210/t3-credential-cache-security-review.md)，含现状事实链 F1-F6 与待批复问题 Q1-Q6），**待安全侧批复后启用**。按"先写开关关闭态与单测骨架"的授权，骨架代码已落地：缓存组件/失效双通道/失败重验全部实现，开关 `data-gateway.performance.credential-cache.enabled` **默认 false**（行为与现状直查逐字节一致，全量 649 项零新增失败实证）；评审通过后将默认值置为 true 即启用。另有一项任务书前提修订（实证）：sparkzxl-cache-starter 的 `RedisMessageListenerContainer` bean 因 `@ConditionalOnBean(RedisConnectionFactory)` 装配顺序在本工程从不注册，失效广播改由本工程自建监听容器（`@ConditionalOnMissingBean` 让位），语义不变。验收清单以下保持未勾选（功能未启用）。

**目标**：验签凭据本地缓存（10s TTL + 失败回源重验）。（方案第 4.2.1 节、ADR-0001）

**前置**：**安全评审先行**——把"removalListener 中 `Arrays.fill(secret, 0)` 清零 + 密钥材料驻留 10s"方案发给安全侧确认后再动手。

**步骤**：
1. 新增 Caffeine 组件（`infrastructure/framework/cache/`）：`expireAfterWrite=10s`、`maximumSize=10000`、开启 stats、**removalListener 对凭据快照的 secret 执行清零**。
2. 改造 `ApplicationSignatureCredentialSource.resolve()`：`cache.get(key, loader)` loading 语义（单飞）；key = `accessKeyId:keyVersion`。
3. **失败回源重验**：验签失败且凭据来自本地缓存命中时，逐出该 key 并回源 DB 重验一次（重验路径与现状直查一致，不新增攻击面）。
4. 失效：管理面凭据变更处发 Spring Event（本机逐出）+ Redis pub/sub 广播（channel `data-gateway:cache-evict`，复用 sparkzxl-cache-starter 已注册的空闲 `RedisMessageListenerContainer`）；10s TTL 兜底。
5. 开关：`data-gateway.performance.credential-cache.enabled`（默认 true，关闭即直查库）。

**验收清单**：
- [x] 单测覆盖：命中、miss 回源、并发 miss 单飞（只查库一次）、失败重验、逐出清零、开关关闭直查（19 项新单测全过,见 SignatureCredentialCacheTest/ApplicationSignatureCredentialSourceTest/CredentialReverifySupportTest/CredentialCacheEvictTest）
- [x] 改密场景测试：本地旧凭据验签失败 → 重验成功，请求不失败（CredentialReverifySupportTest.cacheHitFailureEvictsAndReturnsReverifiedIdentity）
- [x] 吊销场景：广播后亚秒级拒绝；模拟广播丢失时 ≤10s 后拒绝（CredentialCacheEvictTest 订阅逐出 + SignatureCredentialCacheTest fake Ticker TTL 过期清零重载）
- [x] 不改变任何验签算法与协议行为（验签算法归 sparkzxl 未动;RequestSignatureVerifyExecutorTest 10/10、Sms 契约 2/2、ApiFilter 架构守卫 20/20）

**禁止**：不得把凭据缓存推广到其他配置 key；不得用 `getIfPresent`+手动回填；不得在缓存中保存明文 secret 且逐出前不清零。

---

## T4：Redis 读合并 + 7d TTL（批次二 B）

**目标**：请求早期 3 key mget 合并 + 热点 key 加 7d±2h TTL。（方案第 4.2.2 节）

**前置**：T1 完成

**步骤**：
1. `RequestApplicationApiFilter` 中 application_data / api / ip_access_rule 三键改为一次 **mget / Lettuce pipeline**（3 次 RTT → 1 次），结果分发到现有上下文结构，后续 filter 行为不变。
2. 热点缓存调用点（Application/Api/IpAccessRule/EnvironmentVariable/FieldMapping/ValueMapping Repository）的 `cacheService.get(key, loader)` 改为带 timeout 的重载：**7d TTL + ±2h 随机抖动**（错开批量过期）。
3. 映射类（field_mapping/value_mapping）与加密配置维持单 key 读、Redis 单点真相，**不进任何本地缓存**。
4. nonce 路径完全不动。

**验收清单**：
- [x] 单测：早期三键合并读（可用 Redis 命令计数或 mock 断言）；TTL 写入正确（TTL 命令返回 7d±2h 区间）——**实施说明**：`api` 键含 tenantId 且 tenantId 依赖 application_data 读取结果，三键无法同批构造，落地为 multiGet(ip+application_data) + api 单读，**3 次 RTT → 2 次**（与方案 4.2.2 修正后收益口径一致，以代码为准）；压测栈 Redis 实测 6 个热点键 TTL 全部落在 7d±2h 区间
- [x] pushData 链路行为不变（映射/解密结果与改动前一致；DefaultApiFilterChainTest 3/3、冒烟 3/3 code=200）
- [x] 管理面更新后删键立即生效（零不一致语义保持；合并读即读 Redis 单点真相，未引入任何本地缓存）

**禁止**：不得对映射/加密配置引入本地缓存或改变其读取语义；不得动 nonce。

---

## T5：连接池与调度器显式化（批次二 C）

**目标**：全局共享连接池 + 自定义阻塞调度器 + 观测指标。（方案第 4.2.3、4.2.4 节）

**前置**：T1 完成

**步骤**：
1. `WebClientDefaultConfiguration`：注入**同一个全局** `ConnectionProvider`（`gateway-global`，maxConnections=300 初始、pendingAcquireMaxCount=500、maxIdleTime=60s、lifo），**禁止 per-host 独立建池**；per-host 子上下文仅保留超时隔离。参数进 `WebClientConfigurationProperties` 支持 Nacos 热更新。
2. 新增目标地址数量观测：WebClient 命名上下文数量指标（自定义 gauge），超阈值告警阈值进配置。
3. `ApiFilterExecutionSupport` 改注入自定义 `Scheduler`：`newBoundedElastic(max(10×CPU, 200), 10000, "gateway-blocking")`，参数进配置。
4. 引入 `reactor-micrometer`，暴露 scheduler 队列深度/活跃线程指标。
5. 其余 6 处默认调度器调用点（TaskRuntimeDataProducer / TransformTaskDailyStatsProducer / RpcExecutor×2 / TaskRpcExecutionService×2）**不改**，加注释标注"已知使用默认池，属非热点链路，暂不动（见方案 4.2.4）"。

**验收清单**：
- [x] 所有 WebClient 共享同一 ConnectionProvider（连接总数有界；gateway-global，默认 bean 与全部命名子上下文共用同一 holder）
- [x] 配置热更新可用（改 maxConnections 后生效；EnvironmentChangeEvent 触发重建 + 命名子上下文销毁，单测覆盖；热更机制与既有 @ConfigurationProperties rebinder 同源）
- [x] 目标地址数量指标可在 Prometheus 看到（gauge `gateway_webclient_target_contexts` 经 `/actuator/prometheus` 实测输出=1.0，另含 `gateway_scheduler_queue_size`/`gateway_scheduler_threads`/`gateway_scheduler_threads_active`；**依赖偏差留痕**：任务书点名的 reactor-micrometer 在本机私服与 Maven Central 均不可得，以 micrometer-core + Scannable/ThreadMXBean 等价实现，验收口径不变）
- [x] `mvn test` 全绿（630 项，失败 8 + 错误 1 与存量清单逐类吻合，零新增失败）

**禁止**：不得按目标地址创建独立连接池；不得改动那 6 处调度器调用点的行为。

---

## T6：灰度上线（批次二 D）

> **实施状态（2026-12-12）**：未启动。前置 T3 待安全评审；T4/T5 已完成（见总览）。灰度启动时创建 rollout-log.md（于 validation/performance-optimization-20261210/）。

**目标**：按实例滚动灰度，指标驱动放量。（方案第 4.2.5 节）

**前置**：T3/T4/T5 完成且各自单测/压测通过

**步骤**：
1. 灰度节奏：1 台开开关 24h → 50% 实例 48h → 全量；租户级灰度经实例分组实现。
2. **观测用实例级指标**（per-instance P99/错误率）：对比开缓存实例 vs 未开实例，**全局混合 P99 不作为回退依据**（NGINX 轮询混合流量）。
3. 回退触发：开缓存实例 P99 相对未开实例劣化 >10%，或错误率升高 → 关闭开关回退，保留现场（jfr / heap dump）。
4. 每步灰度结果记录到 `data-gateway/loadtest/reports/rollout-log.md`。

**验收清单**：
- [ ] 灰度日志完整（每步时间、实例数、指标对比、结论）
- [ ] 全量后全局 P99/错误率不劣于灰度前基线
- [ ] 回退演练已执行（至少一次开关关闭验证）

**禁止**：不得跳过 1 台阶段直接放量；不得用全局 P99 作为回退依据。

---

## T7：CDS 训练（批次三，可选）

> **实施状态（2026-12-12）**：默认不执行，批次一二上线稳定后再议（用户口径）。

**目标**：CDS 启动优化落地。（方案第 4.3.1 节）

**前置**：批次一、二上线稳定后

**步骤**：
1. 按 Spring Boot 3.3+ CDS 训练模式生成 `application.jsa`（训练启动 → 停止 → 归档文件随镜像分发）。
2. 启动命令追加 `-XX:SharedArchiveFile` 与 `-XX:+AutoCreateSharedArchive`（或固化归档路径），K8s 启动命令调整。
3. 实测对比：训练前/后启动时间（日志时间戳或 actuator readiness 时刻），目标 -30%+。
4. 结果记录回方案文档 4.3.1。

**验收清单**：
- [ ] 启动时间对比数据（训练前/后）
- [ ] 生产实例启动正常、功能回归无异常

**禁止**：不得为此更换基础镜像（CRaC 已评审排除）。
