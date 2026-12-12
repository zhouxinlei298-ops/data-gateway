# T0 基线压测报告(JVM 零参数基线,容器上限 3G)

> **文档定位**　类型:性能优化 T0 交付物 · 状态:基线完成(2026-12-11) · 作为 T2 全部对比的锚点
> **压测范围声明**　本报告全部数据来自**本地压测环境**(2C8G Docker Desktop,容器上限 3G);dev/test 环境未做压测,数据不外推至任何共享环境
> **资产位置说明**　压测资产(脚本/compose/种子/客户端)留存于 loadtest/(本地,不入版本库);原始运行数据在 loadtest/results/(本地)
> **对应任务书**　[2026-12-10-performance-optimization-tasks.md](../../plans/2026-12-10-performance-optimization-tasks.md) T0
> **容器规格变更留痕**　原任务书口径为 2G;2026-12-11 用户批准放宽为 **3G**,本报告全部数据按 3G 口径采集,候选堆档位(MaxRAMPercentage 50/60/70)对应实际堆 1.5G/1.8G/2.1G。2G 时代的历史数据归档于 results/baseline-2g-archive/,其 c100-c400 受 WireMock 内存膨胀污染,仅作过程留痕。

## 1. 压测环境

- **拓扑**:docker compose(data-gateway/loadtest/env/docker-compose.yaml),压测直连单实例(绕过 NGINX,与方案 3.1 一致)
- **组件**:MySQL 8.4 + Redis 8.6 + MongoDB 5.0 + RabbitMQ 3.13 + Nacos 2.5.5(压测专用 namespace,4 个 dataId 与开发配置同构)+ WireMock 3.13(模拟目标应用)+ data-gateway-server(JRE 21)+ 压测客户端
- **容器限制**:mem_limit: 2g + memswap_limit: 2g(复刻生产容器上限,可观测 cgroup OOM-kill)
- **JVM 语义(基线)**:零内存/GC 参数,仅注入 GC 日志(观测必需,不影响内存语义);容器感知默认堆 = 2G × 25% = 512M,与方案 4.1.1 描述的"参数完全缺失"现状一致
- **与生产镜像差异声明**:生产 Dockerfile 基于私有 registry 自定义基础镜像(eclipse-temurin:21-jre-jammy-diy-env + artifactoryfiles),本地不可复刻;压测采用官方 eclipse-temurin:21-jre-jammy + 挂载 jar 启动。该基础镜像若内置额外 JVM 参数,基线与生产会有偏差——T2 定参依赖"相对基线"对比,此差异不影响矩阵对比有效性,但写入生产前的最终参数仍需灰度实测(方案 4.1.1 流程第 4 步)
- **宿主资源限制声明(用户 2026-12-11 确认)**:Docker Desktop 被限制为 **2 核 8G**。全部压测组件(server/WireMock/MySQL/Redis/Mongo/Nacos/RabbitMQ)共享该 2 核——基线饱和点(约 360-380 QPS)主要受 CPU 共享上限约束,**绝对吞吐不代表生产容量**;内存 8G 是压测期间 mongo/WireMock 被杀的根源(已用 restart 策略、内存上限与 journal 上限缓解)。矩阵的相对比较(参数淘汰、RSS/错误率硬约束判定)在同资源约束下依然有效

## 2. 数据准备(链路真实走通)

- 库表:开发库 apollo_local_data_gateway 只读导出全量 36 张表(env/mysql/init/01-schema.sql;权威 DDL sql/gateway-full-idempotent-mysql-ddl.sql 仅覆盖 12 张基线表,其余表结构由开发库导出补齐,留痕于此)
- 种子(env/mysql/init/02-seed.sql):压测租户 + 源应用(LOADTEST_SOURCE_APP)+ 目标应用(LOADTEST_TARGET_APP,endpoint=WireMock)+ V3 签名凭据(AK=LOADTEST-AK-001,secret 为 AES-GCM 加密存储,走服务端 SignatureSecretCipher.decrypt 生产路径)+ SM4 加密配置(key/iv 各 16 字节)+ 源 API(SOURCE,启用请求加密)+ 目标 API(TARGET,POST /api/echo)+ 数据映射 + 2 条 SOURCE_VALUE 字段映射 + 转换任务(标准入参规则)
- WireMock:固定 JSON 响应,延迟分布 lognormal(median=30ms, sigma=0.99),即 P50 约 30ms / P99 约 300ms(P99 = median × exp(2.326σ)),参数可调(scripts/set-wiremock-delay.sh)

## 3. 冒烟验证(验收项 1)

压测客户端(独立构建,未加入根 pom modules)复用 data-gateway-sdk-core 的 RequestSigner(Spark Signature v1,每请求安全随机 nonce)与 Sm4PayloadCipher 构造合法 V3 报文,3 条请求全部 code=200,WireMock journal 确认收到 POST /api/echo(ReactorNetty,appId=LOADTEST_TARGET_APP)——服务端验签通过,映射链路真实走通。

**实施留痕(经用户批准的桥接修复)**:冒烟期间发现服务端既有缺陷——pushData 链路缺少 raw body attribute 桥接(RequestSignatureVerifyExecutor 121 行读取恒 null,指标 signature_failures_total{internal_error}=3 佐证;短信链路 SmsRequestSignatureVerifyFilter 80-83 行有同类桥接),经用户批准后于 RequestAPIServiceImpl.transformRequest 补 3 行桥接(与短信 filter 同语义,仅复制已存在 attribute,正常链路零行为变化)。修复后冒烟 3/3 通过。

## 4. 基线数据表(并发阶梯 × 指标)

每轮 600 秒 + 30 秒预热(不计入统计);客户端闭环模型;压测直连 server:8090。

| 并发 | QPS | P50(ms) | P90(ms) | P99(ms) | Max(ms) | 错误率 | 总请求 | 成功 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 50 | 344.12 | 135.40 | 245.13 | 459.36 | 3916.54 | 0.000% | 206473 | 206473 |
| 100 | 363.37 | 288.63 | 420.42 | 699.17 | 2098.21 | 0.000% | 218028 | 218028 |
| 200 | 337.73 | 598.16 | 859.00 | 1520.21 | 3805.27 | 0.000% | 202638 | 202638 |
| 400 | 382.74 | 1183.91 | 1346.69 | 1601.34 | 4385.71 | 0.000% | 229648 | 229648 |

> 全部四档在 WireMock 健康窗口完成(c400 首轮受 WireMock journal 内存膨胀污染、错误率 94%,已修复——compose 增加 --max-request-journal-entries 5000——并单档重跑;污染轮数据作废留痕于 results/baseline-run3.log)。原始产物:results/baseline-*-metrics.json、results/baseline-run3.log、results/baseline-run4-c400.log。

### GC(3G 基线窗口累计)

- Pause 样本 4499 次:P50 = 7.61ms,P99 = 45.57ms,Max = 145.73ms
- Full GC:0 次
- 提取命令见 scripts/summarize-gc.sh(容器 /tmp/gc.log 轮转 5×20M)

### 容器内存(cgroup 观测,验收"必须同时监控 cgroup")

- 容器 RSS(docker stats):典型 870-996 MiB / 3 GiB
- cgroup memory.current:典型 900-1117 MB;memory.peak = 1148 MB,距 3G 上限余量充足
- OOM-kill:0 次(OOMKilled=false 已 inspect 核验)
- 留痕:results/baseline-3g/resource-samples.csv(2G 时代数据归档于 results/baseline-2g-archive/)

## 5. 观察结论

1. **吞吐饱和点约 360-380 QPS**:50 到 400 并发,吞吐稳定在约 340-380 QPS 区间,加压不再提升——瓶颈在请求处理链路(每请求 5-6 次串行 Redis 往返 + 验签直查 MySQL + boundedElastic 串行段),与方案第 1 节问题清单吻合;吞吐提升要靠批次二(P1/P2)而非加并发
2. **延迟随并发上升**(闭环排队效应):P99 从 459ms(c50)升至 1.6s(c400);T2 定参以 **c200 为固定并发档**(任务书指定),其 QPS=337.73、P99=1520.21ms 即矩阵各组对比的锚点;QPS 验收下限="不劣于基线",即矩阵组 QPS 需 ≥337.73×(1-容差)
3. **内存画像**:RSS 约 0.9-1.0G / cgroup peak 1148MB,零参数堆(3G × 25% = 768M)下运行稳定;3G 预算内堆候选(1.5/1.8/2.1G)与非堆(约 0.9-1.1G)兼容性由矩阵实测判定
4. **零错误**:全档错误率 0%,熔断/限流未触发
5. **压测环境可靠性教训**:WireMock 默认请求 journal 无上限,长压测累计约 60 万请求时内存膨胀(2.2GiB)引发连接超时,已用 --max-request-journal-entries 5000 根治;矩阵脚本已内置每组前重启 WireMock

## 6. 验收清单

- [x] loadtest 模块可独立构建并成功发出合法 V3 签名请求(服务端验签通过)——冒烟 3/3 + WireMock journal 证据
- [x] docker-compose 一键起整套环境,data-gateway 容器受 2G 限制(mem_limit/memswap_limit + inspect 留痕)
- [x] 基线数据表产出(并发阶梯 × 指标),作为后续全部对比锚点(见第 4 节)
- [x] 报告交付至 docs/validation/performance-optimization-20261210/baseline.md(2026-12-11 依用户指示自 loadtest/reports/ 迁出)

## 7. 禁止事项遵守情况

- 未修改 data-gateway-server 业务代码,除经用户逐项批准的 2 处:①T0 桥接修复(冒烟前置缺陷,用户批准方案①);②T1 日志相关改动(T1 任务范围)。压测 jar 与基线/T2 口径一致
- loadtest 模块未加入根 pom modules(已核对根 pom,单独构建)
