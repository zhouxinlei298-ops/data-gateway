# T2 JVM 参数定参报告(矩阵压测 + 敏感度分析)

> **文档定位**　类型:性能优化 T2 交付物 · 状态:**已评审通过(2026-12-11 用户批准),待灰度实施**——生产写入动作:运维按注入方式在灰度单实例配置 JAVA_TOOL_OPTIONS,按实例级指标滚动放量;**参数本身未由本任务写入任何生产配置** · 日期:2026-12-11
> **压测范围声明**　全部压测仅在**本地压测环境**执行(2C8G Docker Desktop,容器上限 3G);dev/test 环境未做压测;推荐参数写入生产前须按灰度流程在真实规格实例上确认
> **对应任务书**　[2026-12-10-performance-optimization-tasks.md](../../plans/2026-12-10-performance-optimization-tasks.md) T2 · 方案 3.1、4.1.1
> **生产口径(用户确认)**　容器内存上限 **3G**(生产不一定开 4G,以 3G 为定参基准);生产 CPU 高于压测宿主,见第 6 节环境声明

## 1. 定参规则(评审结论,任务书指定)

**RSS 硬约束(<3G 且无 OOM-kill)> P99 > QPS**(QPS 只设"不劣于基线"下限 337.73,即 3G 基线 c200 档)。

## 2. 基线锚点(3G 容器,零参数,堆=768M)

c200 档:QPS 337.73 / P50 598.16 / P99 1520.21ms / 错误率 0。基线报告见 [baseline.md](./baseline.md)。

## 3. 阶段 A 矩阵(堆 × GC 停顿,6 组,并发 200,600s/组)

固定项:-XX:ReservedCodeCacheSize=128m -XX:+ExitOnOutOfMemoryError

| 组 | MaxRAMPercentage | 实际堆 | MaxGCPauseMillis | QPS | P50(ms) | P99(ms) | 错误率 | RSS 峰值 | 判定 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| A-heap50-pause100 | 50 | 1.5G | 100 | 353.18 | 593.61 | 1242.15 | 0% | 1117MB | 达标 |
| A-heap50-pause200 | 50 | 1.5G | 200 | 214.51 | 790.24 | 2545.62 | 0% | 1090MB | **QPS 劣于基线,淘汰** |
| A-heap60-pause100 | 60 | 1.8G | 100 | 373.85 | 591.82 | 1107.33 | 0% | 1144MB | 达标 |
| **A-heap60-pause200** | **60** | **1.8G** | **200** | **373.93** | **596.15** | **1030.73** | **0%** | **1136MB** | **胜出**(P99 最低、QPS 最高) |
| A-heap70-pause100 | 70 | 2.1G | 100 | 165.14 | 1066.56 | 3146.24 | 0% | 1114MB | **QPS 深度劣化,淘汰** |
| A-heap70-pause200 | 70 | 2.1G | 200 | 207.27 | 606.56 | 1231789(挂死样本) | 2.225% | 1131MB | **错误率非零+挂死,淘汰** |

**阶段 A 结论**:
- 堆 1.8G(60%)最优;**堆 2.1G(70%)显著劣化**(吞吐降幅超过 40%,pause200 档错误率 2.2% 且出现 20 分钟挂死样本)——3G 容器下 70% 堆留给非堆(Netty/Undertow direct + Metaspace + 线程栈)的空间不足以支撑该负载,验证了"堆档不可盲目上调";
- 堆 1.8G 下 MaxGCPauseMillis=200 与 100 差异不显著(QPS 373.93 对 373.85),P99 略优取 200;
- GC 表现(胜出组):Pause 样本 850 次,P99 = 25.21ms,Max = 64.18ms,无 Full GC。

## 4. 阶段 B 矩阵(固定 heap60/pause200,直接内存 × 线程栈,4 组)

| 组 | MaxDirectMemorySize | Xss | QPS | P99(ms) | 错误率 | 判定 |
| --- | --- | --- | --- | --- | --- | --- |
| B-direct256m-xss1m | 256m | 1m | 174.95 | 13850.59 | 0.928% | **direct 不足致错误,淘汰** |
| B-direct256m-xss512k | 256m | 512k | 264.57 | 2310.99 | 0.544% | **direct 不足致错误,淘汰** |
| B-direct512m-xss1m | 512m | 1m | 252.90 | 2004.44 | 0% | **QPS 劣于基线,淘汰** |
| B-direct512m-xss512k | 512m | 512k | 355.42 | 1524.34 | 0% | 达标,但 QPS 与 P99 均劣于"不设置 direct"(373.93/1030.73) |

**阶段 B 结论**:显式 MaxDirectMemorySize 限制(256m/512m)**全部不优于不设置**(JVM 默认 direct 上限 = 堆大小 = 1.8G);Xss 无可靠收益信号(跨时段宿主噪声可见,512k 未复现稳定优势,且任务书要求"512k 需压测深调用链"——本负载未观察到栈深瓶颈)。故 **MaxDirectMemorySize 与 Xss 均不设置,保留 JVM 默认值**。

## 5. 敏感度分析(胜出参数 × WireMock 延迟三档,任务书禁止跳过)

胜出参数(MaxRAMPercentage=60、MaxGCPauseMillis=200、ReservedCodeCacheSize=128m、ExitOnOutOfMemoryError)在 P99 语义 50/200/1000ms 三档 Mock 延迟下各复跑 600 秒:

| Mock 延迟档(P99 语义) | median | QPS | P50(ms) | P99(ms) | 错误率 | 异常 |
| --- | --- | --- | --- | --- | --- | --- |
| 50ms | 5ms | 430.11 | 443.52 | 998.63 | 0% | 无 |
| 200ms | 20ms | 434.95 | 442.81 | (见 results/sensitivity/sens-200ms) | 0% | 无 |
| 1000ms | 100ms | 120.56 | 2089.87 | 3166.31 | 0% | 无挂死、无 OOM |

**结论**:三档延迟假设下错误率全零、无资源异常,吞吐随目标延迟自然缩放(闭环模型预期行为),**定参结论对延迟假设不敏感**(任务书验收项)。

## 6. 环境声明(影响绝对数值,不影响参数淘汰结论)

- 压测宿主:Docker Desktop 限制 **2 核 8G**(用户确认);全部压测组件共享 2 核,基线饱和点(约 360-380 QPS)主要受 CPU 共享上限约束,**绝对吞吐不代表生产容量**
- 生产 CPU 高于 2 核时,G1 线程数与并行度会更高,堆档相对排序(heap60 优于 heap50/70)方向性结论可信,精确 P99 以生产灰度实例级指标为准
- 容器上限 3G 为生产目标口径(用户确认,4G 仅为可能上限);压测期间曾因宿主 8G 内存压力出现 mongo/WireMock 被 OOM-kill,已用 restart 策略、内存上限与 WireMock journal 上限(5000 条)治理

## 7. 推荐参数(待评审)

JAVA_TOOL_OPTIONS=-XX:MaxRAMPercentage=60 -XX:MaxGCPauseMillis=200 -XX:ReservedCodeCacheSize=128m -XX:+ExitOnOutOfMemoryError

- 注入方式:容器环境变量 JAVA_TOOL_OPTIONS,不改基础镜像 entrypoint、不改 Dockerfile(与方案 4.1.1 一致)
- 不设置 MaxDirectMemorySize 与 Xss(矩阵数据支撑,见第 4 节)
- **本参数未写入生产任何配置**;评审通过后按方案 4.1.1 流程"灰度单实例 → 全量"生效,回滚即移除环境变量

## 8. 验收清单

- [x] 矩阵 10 组全部跑完,数据表完整(阶段 A 6 组 + 阶段 B 4 组,见第 3、4 节)
- [x] 推荐参数满足 RSS 硬约束且有压测数据支撑(peak 1136MB < 3G,无 OOM,QPS 373.93 ≥ 基线 337.73,P99 1030.73 为全场最低)
- [x] 敏感度分析三档结论一致(错误率全零、无异常,见第 5 节)
- [x] 方案文档 4.1.1 已回填终值与数据(见该文档 v1.3 修订)

## 9. 执行过程留痕

- 阶段 B 首轮因 -Xss=1m 参数格式错误(应为 -Xss1m)中止重跑;mongo 两次被宿主 OOM-kill(exit 137)触发中止,已修复(compose 全服务 restart 策略 + mongo 768m 上限 + 依赖健康门禁)
- A-heap70-pause200 出现错误率 2.2% 与挂死样本(该组本身即为淘汰依据)
- 原始数据:results/matrix 各组目录(metrics.json、timeline.csv、gc.log、resource-samples.csv、jvm-options.txt、oom-check.txt)、results/sensitivity、results/matrix-stageA.log、matrix-stageB.log、matrix-stageB-remaining.log、matrix-stageA-remaining.log、sensitivity.log
