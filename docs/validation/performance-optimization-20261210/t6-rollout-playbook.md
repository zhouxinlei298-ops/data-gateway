# T6 灰度操作手册(rollout playbook)

> **文档定位**　类型:灰度执行手册 · 状态:就绪(2026-12-12),生产操作由用户/运维按本手册执行 · 对应任务书 T6 · 方案 4.2.5 · 执行日志见 [rollout-log.md](./rollout-log.md)
> **分工**　用户/运维:注入 JVM 参数、部署新版本实例、Nacos 开关操作、放量决策 · 实施方(AI):开关检查清单、PromQL 观测模板、rollout-log 留痕、异常判读支持

## 1. 灰度对象与语义(先读)

- **灰度单位 = 新版本 jar 的部署范围**:批次二代码(T3/T4/T5)随版本发布,开关默认全开。部署 1 台新版本实例即为"1 台开开关"阶段;其余旧版本实例保持现状行为,对比天然成立。
- **开关的作用是回退而非灰度粒度**:所有开关走 Nacos 全局配置(`data-gateway-server-3.x.yaml`),生效粒度为全部新版本实例;按实例的差异化只能靠部署范围控制。
- **回退语义**:任一异常 → 关闭对应开关(Nacos 热更新,秒级生效,新版本实例行为回到现状)→ 无需回滚版本;JVM 参数回退 = 移除实例的 JAVA_TOOL_OPTIONS 并重启。

## 2. 灰度前置检查清单(部署前逐项核对)

| # | 检查项 | 期望 | 核对方式 |
| --- | --- | --- | --- |
| 1 | JVM 参数注入(灰度实例) | JAVA_TOOL_OPTIONS=-XX:MaxRAMPercentage=60 -XX:MaxGCPauseMillis=200 -XX:ReservedCodeCacheSize=128m -XX:+ExitOnOutOfMemoryError(即 T2 推荐参数,回滚=移除并重启) | 实例启动日志头部 "Picked up JAVA_TOOL_OPTIONS" |
| 2 | 版本一致性 | 灰度实例 jar = feature-otel 批次二版本(含 T3/T4/T5) | 部署记录 + 启动日志版本 |
| 3 | T3 开关 | data-gateway.performance.credential-cache.enabled=true(默认,回退置 false) | Nacos data-gateway-server-3.x.yaml |
| 4 | T4 开关 | data-gateway.performance.read-merge.enabled=true(默认,回退置 false) | 同上 |
| 5 | T4 开关 | data-gateway.performance.hotspot-ttl.enabled=true(默认,回退置 false) | 同上 |
| 6 | T5 连接池 | webclient.pool.enabled=true(默认,回退置 false=回 Reactor Netty 默认池) | 同上 |
| 7 | T5 调度器 | data-gateway.performance.blocking-scheduler.thread-cap-floor=200(无独立开关,异常时热调小线程数) | 同上 |
| 8 | 指标端点 | 灰度实例 /actuator/prometheus 可抓取,含 gateway_scheduler_* / gateway_webclient_target_contexts / http_server_requests_seconds | curl 实例:8090/actuator/prometheus |
| 9 | 验签冒烟 | 灰度实例处理 V3 请求正常(code=200) | 灰度实例访问日志 / SLS |

## 3. 放量节奏(任务书 T6 拍板,不得跳过 1 台阶段)

| 阶段 | 时长 | 实例数 | 动作 |
| --- | --- | --- | --- |
| 阶段 1 | 24h | 1 台新版本(注入 JVM 参数) | 部署 1 台,观察实例级指标 |
| 阶段 2 | 48h | 50% 实例 | 部署新版本至一半实例 |
| 阶段 3 | — | 全量 | 其余实例部署,移除 JAVA_TOOL_OPTIONS 注入改为固化配置(可选) |

## 4. 观测口径(任务书拍板:只看实例级指标,全局混合 P99 不作为回退依据)

PromQL 模板(按 instance 分组,开缓存实例 vs 未开实例对比;Grafana 直接可用):

```promql
# 实例级 P99(5m 窗口)
histogram_quantile(0.99, sum by (le, instance) (rate(http_server_requests_seconds_bucket{job="data-gateway"}[5m])))

# 实例级错误率(5xx)
sum by (instance) (rate(http_server_requests_seconds_count{job="data-gateway", status=~"5.."}[5m]))
  / sum by (instance) (rate(http_server_requests_seconds_count{job="data-gateway"}[5m]))

# 实例级 QPS
sum by (instance) (rate(http_server_requests_seconds_count{job="data-gateway"}[5m]))

# T5 调度器与连接池观测
gateway_scheduler_queue_size / gateway_scheduler_threads / gateway_scheduler_threads_active
gateway_webclient_target_contexts
```

**回退触发(任一即回退)**:开缓存实例 P99 相对未开实例劣化 >10%,或错误率升高 → 关开关回退,保留现场(jfr/heap dump)。

## 5. 回退动作与现场保留命令模板

```text
# 1. 行为回退(Nacos 热更新,秒级):按异常项关闭对应开关
#    验签异常      → data-gateway.performance.credential-cache.enabled=false
#    读合并异常    → data-gateway.performance.read-merge.enabled=false
#    TTL 回填异常  → data-gateway.performance.hotspot-ttl.enabled=false
#    连接池异常    → webclient.pool.enabled=false
# 2. JVM 参数回退:移除灰度实例 JAVA_TOOL_OPTIONS 并重启实例
# 3. 现场保留(回退前执行,灰度实例上):
#    jcmd <pid> JFR.start duration=120s filename=/tmp/gateway-live.jfr
#    jcmd <pid> GC.heap_dump /tmp/gateway-heap.hprof
#    docker logs <instance> --since 30m > /tmp/gateway-instance.log
```

## 6. 回退演练(任务书验收项:至少一次)

阶段 1(1 台)期间执行一次:关闭 T3 开关(credential-cache.enabled=false)→ 观察灰度实例行为回到直查路径(验签正常、指标平稳)→ 恢复 true。演练记录写入 rollout-log.md。

## 7. 判定与放行

- 每阶段结束:对比开/未开实例 P99 与错误率 → 结论(继续放量/回退)写入 [rollout-log.md](./rollout-log.md);
- 全量后:全局 P99/错误率不劣于灰度前基线(T2 锚点口径)→ T6 验收通过,任务书 T6 清单勾选;
- 任何阶段异常:按第 5 节回退,rollout-log 记录时间线与现场文件路径。

## 8. 已知环境注意事项(来自 T0-T2 留痕)

- 本地压测宿主 2C8G 的绝对吞吐不代表生产容量,灰度以生产实例级相对对比为准;
- 本轮压测发现宿主 CPU 竞争会使 P99 显著抬升(见 t4-t5-implementation-report.md 6.1),灰度观测时留意生产宿主是否共享负载;
- dev/test 环境不做压测;压测只在本地压测栈(已收尾,数据卷保留,恢复路径见 resume-notes)。