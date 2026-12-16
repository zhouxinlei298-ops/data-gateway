# 后端文档索引

> **📌 文档定位**　类型：导航索引（后端模块）· 受众：后端开发 · 状态：活文档 · 真相源：代码（冲突时以代码为准）
>
> 本目录按类别组织后端文档。全仓库文档总索引见仓库根 [`docs/README.md`](../../docs/README.md)。

## 接口契约（活文档）

- [`contract/mapping-field-save-contract.md`](./contract/mapping-field-save-contract.md) — 任务字段映射保存接口契约
- [`contract/openapi-v3-signature-encryption-protocol-zh.md`](./contract/openapi-v3-signature-encryption-protocol-zh.md) — OpenAPI V3 请求签名与加密协议

## 术语与架构决策（活文档）

- [`../GLOSSARY.md`](../GLOSSARY.md) — 领域术语表（数据面/管理面、读缓存模型、失效传播延迟、单飞等）
- [`adr/0001-local-read-cache-consistency.md`](./adr/0001-local-read-cache-consistency.md) — ADR-0001 数据面配置读缓存的最终一致语义
- [`adr/0002-exchange-data-api-naming.md`](./adr/0002-exchange-data-api-naming.md) — ADR-0002 开放接口命名演进：V4 exchangeData 与多 path 兼容

## 操作指南（活文档）

- [`operations/mongodb-config.md`](./operations/mongodb-config.md) — MongoDB 动态数据源配置
- [`operations/sdk-integration-zh.md`](./operations/sdk-integration-zh.md) — Data Gateway SDK 接入与配置指南
- [`operations/api-filter-data-exchange-flow.md`](./operations/api-filter-data-exchange-flow.md) — ApiFilter 数据交换执行链路说明
- [`operations/api-filter-workflow.md`](./operations/api-filter-workflow.md) — ApiFilter 中工作流触发机制说明（含 SVG 流程图）
- [`operations/mapping-plan-execution-flow.md`](./operations/mapping-plan-execution-flow.md) — 字段映射执行链路说明

## 验证记录

- [`validation/spark-signature-security-fixes-20261112.md`](./validation/spark-signature-security-fixes-20261112.md) — Spark Signature 消费方安全修复与本地聚焦测试
- [`validation/performance-optimization-20261210/baseline.md`](./validation/performance-optimization-20261210/baseline.md) — 性能优化 T0 本地压测基线(3G 容器口径,含环境限制声明)
- [`validation/performance-optimization-20261210/jvm-tuning.md`](./validation/performance-optimization-20261210/jvm-tuning.md) — 性能优化 T2 JVM 定参报告(10 组矩阵 + 敏感度分析,参数已评审待灰度)
- [`validation/performance-optimization-20261210/info-log-inventory.md`](./validation/performance-optimization-20261210/info-log-inventory.md) — 性能优化 T1 热点链路 log.info 清单(55 处留痕)
- [`validation/performance-optimization-20261210/t1-preexisting-test-failures.md`](./validation/performance-optimization-20261210/t1-preexisting-test-failures.md) — 性能优化批次一存量测试失败对照(git stash 证实与改动无关)
- [`validation/performance-optimization-20261210/t3-credential-cache-security-review.md`](./validation/performance-optimization-20261210/t3-credential-cache-security-review.md) — 性能优化 T3 凭据缓存安全评审材料(送审稿,待安全侧确认)
- [`validation/performance-optimization-20261210/t4-t5-implementation-report.md`](./validation/performance-optimization-20261210/t4-t5-implementation-report.md) — 性能优化 T4/T5 实施报告(读合并+TTL 兜底、连接池与调度器显式化,含全量测试与压测对比)
- [`validation/performance-optimization-20261210/t6-rollout-playbook.md`](./validation/performance-optimization-20261210/t6-rollout-playbook.md) — 性能优化 T6 灰度操作手册(开关盘点/放量节奏/回退动作/PromQL 模板)
- [`validation/performance-optimization-20261210/rollout-log.md`](./validation/performance-optimization-20261210/rollout-log.md) — 性能优化 T6 灰度执行日志(骨架就绪,灰度启动后逐步记录)

## 技术分析（历史快照 · 已归档）

> 订单功能下线前的历史快照，**已归档至** `archive/analysis/`，不再更新；**订单相关内容已废弃**，以 [`../AGENTS.md`](../AGENTS.md) 与 [`../README.md`](../README.md) 的 ApiFilter 章节为准。

- [`archive/analysis/apifilter-analysis.md`](./archive/analysis/apifilter-analysis.md) — ApiFilter 责任链深度剖析

## 规划记录（历史规划 · 已归档）

> 已归档至 `archive/plans/`，不再更新；实施情况以代码为准。`plans/` 活文档区仅保留"进行中"规划。

- [`plans/2026-09-05-openapi-v3-signature-encryption-plan-zh.md`](./plans/2026-09-05-openapi-v3-signature-encryption-plan-zh.md) — OpenAPI V3 全 body 签名与加密实施计划
- [`plans/2026-12-10-performance-optimization-plan-zh.md`](./plans/2026-12-10-performance-optimization-plan-zh.md) — 性能优化实施方案 v1.2（已评审通过：JVM/日志/缓存/连接池/冷启动）
- [`plans/2026-12-10-performance-optimization-tasks.md`](./plans/2026-12-10-performance-optimization-tasks.md) — 实施任务提示词（T0-T7 自包含任务书，可整段分发执行）
- [`plans/2026-12-12-signature-provider-lifecycle-plan-zh.md`](./plans/2026-12-12-signature-provider-lifecycle-plan-zh.md) — sparkzxl 签名密钥提供者生命周期收窄计划（T3 评审 Q6 立项,待排期）
- [`plans/2026-06-14-mapping-mode-pluginization-plan.md`](./plans/2026-06-14-mapping-mode-pluginization-plan.md) — 映射模式与规则插件化实施计划
- [`archive/plans/request-transform-mono-migration-plan.md`](./archive/plans/request-transform-mono-migration-plan.md) — 请求转换 Mono 化迁移
- [`archive/plans/api-filter-blocking-optimization-plan.md`](./archive/plans/api-filter-blocking-optimization-plan.md) — ApiFilter 阻塞隔离优化
- [`archive/plans/2026-06-09-mapping-plan-extension.md`](./archive/plans/2026-06-09-mapping-plan-extension.md) — 字段映射能力扩展

## 其他

- [`../sql/`](../sql/) — 建表与数据初始化 SQL 脚本（DDL/DML，独立于 docs）

## 上级与关联

- 后端总览：[`../README.md`](../README.md)
- 权威开发约定：[`../AGENTS.md`](../AGENTS.md)
- 仓库文档总索引：[`../../docs/README.md`](../../docs/README.md)
