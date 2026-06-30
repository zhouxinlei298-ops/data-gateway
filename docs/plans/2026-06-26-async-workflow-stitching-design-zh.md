# ApiFilter 异步工作流串联设计方案

> 类型：架构设计方案  
> 状态：建议方案  
> 适用范围：Data Gateway 后端、ApiFilter 主链路、MongoDB 运行态数据、工作流异步串联  
> 核心目标：主链路不触发工作流，不阻塞现有 ApiFilter；工作流实例由异步任务基于已落库任务实例自动串联生成。

## 1. 背景

当前 Apifilter 主链路的核心职责是：

1. 接收数据请求。
2. 完成请求解密、Schema 归一化和数据转换。
3. 根据转换任务调用目标系统。
4. 处理目标系统响应结果。
5. 异步持久化任务实例和任务日志。

系统当前使用 MongoDB 存储运行态数据，关键集合包括：

| 集合 | 当前职责 |
|------|----------|
| `transform_task_instance` | 存储转换任务实例、请求数据、目标数据、状态等 |
| `transform_task_log` | 存储请求日志、响应日志、错误信息和调用耗时 |
| `workflow_instance` | 存储工作流实例聚合态 |
| `workflow_node_instance` | 存储工作流节点实例聚合态 |
| `workflow_node_record` | 存储节点执行记录和任务实例绑定关系 |

同时，系统已经存在工作流定义模型：

| 表 | 当前职责 |
|----|----------|
| `sys_workflow_definition` | 工作流定义、版本、业务类型、是否启用编排 |
| `sys_workflow_trigger` | 工作流入口、业务标识表达式、触发配置 |
| `sys_workflow_task_node` | 工作流节点定义，关联 API 模型 |
| `sys_workflow_edge` | 工作流节点连线和条件 |

当前问题是：工作流触发和推进逻辑嵌入 ApiFilter 主链路中，主链路需要解析工作流路由、提取业务标识、查询工作流实例、处理幂等和节点绑定。随着业务演进，工作流需要支持基于历史任务实例和请求输入标识串的自动串联，这种能力更适合放到异步链路中，而不是继续放在同步请求链路中。

## 2. 目标与非目标

### 2.1 目标

1. Apifilter 主链路不再触发工作流机制。
2. 主链路只负责完成原有数据请求转换、映射、调用目标系统和响应处理。
3. 工作流串联完全异步执行，不影响主流程响应时间和稳定性。
4. 工作流串联必须基于已有 `transform_task_instance` 和 `transform_task_log` 数据。
5. 保留 MongoDB 作为运行态和血缘索引存储引擎。
6. 保留现有 `sys_workflow_*` 工作流定义模型，作为异步串联规则来源。
7. 支持针对某个请求输入标识串进行流式处理。
8. 支持基于历史输入、输出和预定义工作流配置自动串联完整工作流实例。
9. 避免重复扫描历史数据。
10. 单日 100 万任务量下具备可预期的性能保障。

### 2.2 非目标

1. 不改变 Apifilter 的核心业务逻辑。
2. 不要求在主链路同步返回工作流实例结果。
3. 不引入新的主存储引擎替代 MongoDB。
4. 不在第一阶段拆分为独立微服务，优先以模块化异步能力落地。
5. 不依赖 `transform_task_log` 做常规工作流查询，日志只作为必要时的补充数据源。

## 3. 现状分析

### 3.1 当前优点

1. 任务事实已经沉淀在 MongoDB 中，具备异步分析基础。
2. 任务实例和任务日志分集合存储，主事实与过程日志已经初步分离。
3. 工作流定义模型较完整，已有定义、触发、节点和连线配置。
4. 工作流运行态已有 `workflow_instance`、`workflow_node_instance`、`workflow_node_record` 三层结构，可继续复用。
5. 任务运行数据已经通过 MQ 异步持久化，具备扩展异步消费者的基础。

### 3.2 当前问题

1. 工作流触发仍在 ApiFilter 主链路执行，主链路会承担工作流路由、实例查询、幂等判断和上下文写入。
2. 非 START 节点如果找不到工作流实例，会按普通任务执行，导致历史任务和乱序任务无法自然串联。
3. `transform_task_instance` 当前更偏执行记录，缺少面向血缘串联的输入标识、输出标识和索引状态字段。
4. 请求主体、请求输入、目标输出、转换数据和日志数据没有统一的数据维度定义。
5. 如果未来依赖历史扫描 `transform_task_instance` 或 `transform_task_log` 串联工作流，在 100 万任务/日规模下会产生持续扫描成本。
6. 主链路工作流和异步血缘工作流如果并存，容易出现两套状态机和两套实例构建逻辑，增加一致性风险。

### 3.3 关键结论

工作流机制需要从“主链路触发”调整为“任务事实驱动的异步串联”：

```text
旧模式：
请求进入 ApiFilter
  -> 主链路解析工作流
  -> 主链路写工作流上下文
  -> 异步持久化任务和工作流运行态

新模式：
请求进入 ApiFilter
  -> 主链路只执行转换任务
  -> 异步持久化任务事实
  -> 异步消费者基于任务事实串联工作流
```

## 4. 总体架构

### 4.1 目标架构图

```mermaid
flowchart LR
    A["外部请求"] --> B["ApiFilter 主链路"]
    B --> C["请求转换 / 映射 / RPC 调用 / 响应处理"]
    C --> D["TaskRuntimeDataProducer"]
    D --> E["TaskRuntimeDataConsumer"]
    E --> F[("transform_task_instance")]
    E --> G[("transform_task_log")]
    E --> H["TaskRuntimePersistedEvent"]

    H --> I["WorkflowAsyncStitchConsumer"]
    I --> J["WorkflowIdentityExtractor"]
    J --> K[("transform_task_identity_index")]
    I --> L["WorkflowDefinition / Trigger / Node / Edge"]
    L --> M["WorkflowStitchEngine"]
    K --> M
    M --> N[("workflow_instance")]
    M --> O[("workflow_node_instance")]
    M --> P[("workflow_node_record")]

    Q["Backfill Job"] --> J
    Q --> K
    Q --> M
```

### 4.2 主链路职责边界

主链路保留以下职责：

1. 请求解析。
2. 请求解密。
3. Schema 归一化。
4. 请求转换。
5. 目标系统调用。
6. 响应处理。
7. 任务实例和任务日志异步投递。

主链路移除以下职责：

1. 工作流路由解析。
2. 工作流实例查询。
3. 工作流业务键幂等锁。
4. 工作流节点状态准入。
5. 工作流节点实例绑定。
6. 工作流进度推进。

### 4.3 异步工作流职责边界

异步工作流链路负责：

1. 消费任务事实事件。
2. 根据任务实例和日志提取请求输入标识串。
3. 根据 `sys_workflow_*` 配置判断任务属于哪个工作流节点。
4. 写入任务标识索引。
5. 基于标识串和工作流定义 upsert 工作流实例。
6. upsert 工作流节点实例。
7. upsert 工作流节点记录。
8. 根据工作流连线计算实例和节点聚合状态。
9. 支持历史任务 backfill。

## 5. 数据维度定义

### 5.1 数据维度枚举

建议将任务运行数据拆成稳定维度，便于索引、分析和后续归档。

| 维度 | 代码 | 说明 | 建议存储 |
|------|------|------|----------|
| 请求主体数据 | `REQUEST_BODY` | 外部系统原始请求体 | `transform_task_log.requestBody` 或 payload 集合 |
| 请求输入 | `REQUEST_INPUT` | Schema 归一化后的业务输入 | `transform_task_identity_index` + payload 引用 |
| 结果输出 | `RESULT_OUTPUT` | 目标系统响应后的业务输出 | `transform_task_identity_index` + payload 引用 |
| 请求转换 | `REQUEST_TRANSFORM` | 源数据到目标请求数据的转换结果 | `transform_task_instance.targetData` 或 payload 集合 |
| 响应转换 | `RESPONSE_TRANSFORM` | 目标响应到标准响应的转换结果 | payload 集合或日志 |
| 任务日志 | `TASK_LOG` | 调用耗时、状态码、异常等过程日志 | `transform_task_log` |

第一阶段可以不强制新增 payload 集合，但必须先建立 `transform_task_identity_index`，把参与串联的轻量字段抽出来，避免每次扫描大字段。

### 5.2 请求输入标识串

工作流异步串联以请求输入标识串为核心。

推荐格式：

```text
{tenantId}:{bizType}:{workflowKey}:{workflowVersion}:{businessKeyCode}:{businessKeyValue}
```

示例：

```text
tenantA:PROJECT:project_workflow:1:projectCode:P20260626001
```

字段来源：

| 字段 | 来源 |
|------|------|
| `tenantId` | 请求上下文或任务实例 |
| `bizType` | `WorkflowDefinition.bizType` |
| `workflowKey` | `WorkflowDefinition.workflowKey` |
| `workflowVersion` | `WorkflowDefinition.version` |
| `businessKeyCode` | `WorkflowTrigger.businessKeyCode` |
| `businessKeyValue` | 通过 `WorkflowTrigger.businessKeyExpr` 从请求输入中提取 |

设计原则：

1. 标识串必须稳定，不使用随机请求 ID。
2. 标识串必须可归一化，避免大小写、空格、日期格式导致同一业务对象被拆成多个实例。
3. 标识串必须包含租户、业务域和工作流版本，避免跨租户或跨工作流误串。
4. 一个任务实例可以产生多个标识串，支持批量对象和多业务键场景。
5. 标识串用于串联，`payloadHash` 用于内容去重和变更判断，两者不能混用。

## 6. MongoDB 数据模型设计

### 6.1 transform_task_instance 优化

`transform_task_instance` 继续作为任务事实表。建议新增或调整以下字段：

```json
{
  "tenantId": "tenantA",
  "taskId": "task_xxx",
  "taskName": "推送项目标段",
  "sourceModelCode": "xe_push_project_section",
  "sourceModelName": "项目标段信息推送",
  "targetModelCode": "target_project_section",
  "targetModelName": "目标项目标段",
  "status": 3,
  "requestTime": "2026-06-26T10:00:00",
  "finishedAt": "2026-06-26T10:00:01",
  "lineageStatus": "PENDING",
  "lineageUpdatedAt": null
}
```

说明：

1. `sourceModelCode` 和 `targetModelCode` 必须持久化，不能只作为查询辅助字段。
2. `lineageStatus` 用于标记异步血缘处理状态，可选值建议为 `PENDING`、`INDEXED`、`STITCHED`、`FAILED`、`IGNORED`。
3. 大字段仍可保留在原字段中，但异步串联流程只读取必要字段。

### 6.2 transform_task_identity_index

新增任务标识索引集合，用于避免重复扫描历史任务。

```json
{
  "_id": "snowflake_or_object_id",
  "tenantId": "tenantA",
  "taskInstanceId": 123456,
  "taskId": "task_xxx",
  "taskStatus": 3,
  "modelCode": "xe_push_project_section",
  "workflowId": 2068869436156674050,
  "workflowKey": "project_workflow",
  "workflowVersion": 1,
  "bizType": "PROJECT",
  "nodeKey": "xe_push_project_section",
  "nodeType": "START",
  "dimension": "REQUEST_INPUT",
  "businessKeyCode": "projectCode",
  "businessKeyValue": "P20260626001",
  "identityKey": "tenantA:PROJECT:project_workflow:1:projectCode:P20260626001",
  "payloadHash": "sha256_xxx",
  "occurredAt": "2026-06-26T10:00:00",
  "createdAt": "2026-06-26T10:00:02",
  "updatedAt": "2026-06-26T10:00:02"
}
```

核心用途：

1. 按标识串查询同一业务对象的所有任务实例。
2. 按任务实例查询已提取的工作流候选。
3. 支持幂等消费和断点续跑。
4. 支持历史分析，避免直接扫 `transform_task_log`。

### 6.3 workflow_lineage_cursor

新增游标集合，用于 backfill 和增量任务处理。

```json
{
  "_id": "workflow-async-stitcher",
  "consumerName": "workflow-async-stitcher",
  "lastTaskInstanceId": 123456,
  "lastOccurredAt": "2026-06-26T10:00:00",
  "status": "RUNNING",
  "updatedAt": "2026-06-26T10:00:05"
}
```

### 6.4 workflow_lineage_edge

可选新增血缘边集合。第一阶段如果只需要展示工作流实例和节点记录，可以不建；如果需要明确展示“哪个任务输出连接到哪个任务输入”，建议新增。

```json
{
  "_id": "edge_xxx",
  "tenantId": "tenantA",
  "workflowInstanceId": "wf_inst_xxx",
  "workflowKey": "project_workflow",
  "workflowVersion": 1,
  "identityKey": "tenantA:PROJECT:project_workflow:1:projectCode:P20260626001",
  "fromTaskInstanceId": 1001,
  "toTaskInstanceId": 1002,
  "fromNodeKey": "project_start",
  "toNodeKey": "project_notice",
  "matchType": "BUSINESS_KEY",
  "createdAt": "2026-06-26T10:00:05"
}
```

## 7. 异步工作流串联机制

### 7.1 增量处理流程

```text
任务运行数据消息
  -> TaskRuntimeDataConsumer 保存 transform_task_instance / transform_task_log
  -> 发布 TaskRuntimePersistedEvent
  -> WorkflowAsyncStitchConsumer 消费事件
  -> 读取任务实例和必要日志
  -> 匹配 workflow route
  -> 提取 businessKeyValue
  -> 写 transform_task_identity_index
  -> upsert workflow_instance
  -> upsert workflow_node_instance
  -> upsert workflow_node_record
  -> 根据 workflow_edge 刷新聚合状态
```

### 7.2 工作流匹配规则

异步消费者根据任务实例的 `sourceModelCode` 匹配 `WorkflowTaskNode.sourceModelCode`。

匹配步骤：

1. 查询启用的工作流节点候选。
2. 加载候选节点所属工作流定义、触发规则和连线。
3. 使用 `WorkflowTrigger.businessKeyExpr` 从请求输入维度提取 `businessKeyValue`。
4. 如果提取为空，标记任务血缘状态为 `IGNORED` 或 `FAILED`，不影响主链路。
5. 生成 `identityKey`。
6. 按 `tenantId + workflowKey + workflowVersion + businessKeyCode + businessKeyValue` upsert 工作流实例。

### 7.3 工作流实例生成规则

工作流实例唯一键：

```text
tenantId + workflowKey + workflowVersion + businessKeyCode + businessKeyValue
```

upsert 规则：

1. 不存在实例时创建 `workflow_instance`。
2. 已存在实例时只刷新 `updatedAt`、`currentNodeKey` 和必要聚合状态。
3. 不覆盖首次创建时的 `businessObjectName` 和 `contextData`，避免后续乱序任务覆盖入口上下文。

### 7.4 节点实例生成规则

节点实例唯一键：

```text
tenantId + workflowInstanceId + nodeKey
```

upsert 规则：

1. 不存在节点实例时创建。
2. 已存在节点实例时更新节点聚合状态和当前任务实例。
3. 节点状态由该节点下的 `workflow_node_record` 聚合得到。

### 7.5 节点记录生成规则

节点记录唯一键：

```text
tenantId + workflowInstanceId + nodeKey + taskInstanceId
```

如果后续支持 repeatable node，可以扩展为：

```text
tenantId + workflowInstanceId + nodeKey + recordKeyValue + recordVersion
```

### 7.6 乱序任务处理

异步串联必须允许任务乱序到达。

处理规则：

1. 非 START 节点先到达时，也允许创建 `workflow_instance`。
2. START 节点后到达时，补齐入口节点记录和业务对象名称。
3. 节点状态不再作为主链路准入条件，只作为异步展示和分析结果。
4. 工作流连线用于计算依赖状态，但不阻断任务事实写入。

## 8. 代码改造建议

### 8.1 移除主链路工作流触发

建议从 ApiFilter 链路移除或配置禁用：

1. `WorkflowTriggerResolveApiFilter`
2. 主链路中的 `GATEWAY_WORKFLOW_RUNTIME_CONTEXT` 写入逻辑
3. `WorkflowTaskNodeExecutionService.bindCurrentNodeIfNecessary`
4. `TransformTaskInstancePersistFilter` 中的当前节点实例构建

短期可以增加配置开关：

```yaml
data-gateway:
  workflow:
    trigger-mode: async
```

可选值：

| 值 | 行为 |
|----|------|
| `inline` | 兼容旧模式，主链路触发工作流 |
| `async` | 目标模式，主链路不触发工作流 |

上线稳定后删除 `inline` 模式。

### 8.2 拆分任务持久化和工作流串联

`TaskRuntimeDataConsumer` 只保留任务运行数据持久化：

```text
saveRuntimeData(taskInstances, taskLogs)
publish TaskRuntimePersistedEvent
```

移除直接调用：

```text
workflowRuntimeStoreService.persistRuntime(...)
workflowRuntimeProgressService.progressByTaskInstances(...)
```

新增：

```text
WorkflowAsyncStitchConsumer
WorkflowIdentityExtractor
WorkflowIdentityIndexService
WorkflowStitchEngine
WorkflowLineageBackfillJob
```

### 8.3 复用现有能力

可复用组件：

| 组件 | 复用方式 |
------|----------|
| `WorkflowRuntimeRouteService` | 改造为既支持主链路旧模式，也支持异步按 modelCode 加载路由 |
| `WorkflowExpressionExtractor` | 继续用于 `businessKeyExpr` 提取 |
| `WorkflowRuntimeStoreService` | 抽出 upsert workflow instance/node/record 的纯存储能力 |
| `WorkflowRuntimeProgressService` | 改造成异步聚合刷新能力 |
| `WorkflowMetricsService` | 增加异步串联指标 |

### 8.4 新增推荐包结构

```text
org.apollo.data.gateway.infrastructure.framework.workflow.async
  WorkflowAsyncStitchConsumer
  WorkflowAsyncStitchMessage
  WorkflowAsyncStitchProducer

org.apollo.data.gateway.infrastructure.framework.workflow.lineage
  WorkflowIdentityExtractor
  WorkflowIdentityIndexService
  WorkflowLineageCursorService
  WorkflowLineageBackfillJob
  WorkflowLineageEdgeService

org.apollo.data.gateway.infrastructure.entity.mongo
  TransformTaskIdentityIndexDocument
  WorkflowLineageCursorDocument
  WorkflowLineageEdgeDocument
```

## 9. MongoDB 索引设计

### 9.1 transform_task_instance

```js
db.transform_task_instance.createIndex({ tenantId: 1, taskId: 1 })
db.transform_task_instance.createIndex({ tenantId: 1, status: 1, expireAt: 1 })
db.transform_task_instance.createIndex({ tenantId: 1, sourceModelCode: 1, status: 1 })
db.transform_task_instance.createIndex({ tenantId: 1, lineageStatus: 1, id: 1 })
```

如果 `createdAt` 字段来自基类或后续补齐，建议增加：

```js
db.transform_task_instance.createIndex({ tenantId: 1, createdAt: 1, _id: 1 })
```

### 9.2 transform_task_log

```js
db.transform_task_log.createIndex({ tenantId: 1, instanceId: 1 })
db.transform_task_log.createIndex({ tenantId: 1, taskId: 1 })
db.transform_task_log.createIndex({ tenantId: 1, modelCode: 1, requestTime: -1 })
```

### 9.3 transform_task_identity_index

```js
db.transform_task_identity_index.createIndex(
  { tenantId: 1, taskInstanceId: 1, workflowKey: 1, nodeKey: 1, identityKey: 1 },
  { unique: true }
)

db.transform_task_identity_index.createIndex(
  { tenantId: 1, identityKey: 1, occurredAt: -1 }
)

db.transform_task_identity_index.createIndex(
  { tenantId: 1, workflowKey: 1, workflowVersion: 1, businessKeyCode: 1, businessKeyValue: 1 }
)

db.transform_task_identity_index.createIndex(
  { tenantId: 1, workflowKey: 1, nodeKey: 1, occurredAt: -1 }
)
```

### 9.4 workflow_instance

```js
db.workflow_instance.createIndex(
  { tenantId: 1, workflowKey: 1, workflowVersion: 1, businessKeyCode: 1, businessKeyValue: 1 },
  { unique: true }
)

db.workflow_instance.createIndex({ tenantId: 1, workflowInstanceId: 1 })
db.workflow_instance.createIndex({ tenantId: 1, status: 1, updatedAt: -1 })
```

### 9.5 workflow_node_instance

```js
db.workflow_node_instance.createIndex(
  { tenantId: 1, workflowInstanceId: 1, nodeKey: 1 },
  { unique: true }
)

db.workflow_node_instance.createIndex({ tenantId: 1, currentTaskInstanceId: 1 })
db.workflow_node_instance.createIndex({ tenantId: 1, status: 1, updatedAt: -1 })
```

### 9.6 workflow_node_record

```js
db.workflow_node_record.createIndex(
  { tenantId: 1, workflowInstanceId: 1, nodeKey: 1, taskInstanceId: 1 },
  { unique: true }
)

db.workflow_node_record.createIndex({ tenantId: 1, taskInstanceId: 1 })
db.workflow_node_record.createIndex({ tenantId: 1, workflowInstanceId: 1, nodeKey: 1 })
```

## 10. 如何避免重复扫描历史数据

核心策略是：历史数据只 backfill 一次，后续全部依赖增量事件和物化索引。

### 10.1 增量事件

任务运行数据持久化完成后发布轻量事件：

```json
{
  "eventId": "evt_xxx",
  "tenantId": "tenantA",
  "taskInstanceIds": [123456],
  "occurredAt": "2026-06-26T10:00:01"
}
```

异步消费者按事件读取任务实例，不扫描全表。

### 10.2 游标处理

如果 MQ 事件缺失或需要补偿，使用 `workflow_lineage_cursor` 按游标扫描：

```text
where tenantId = ?
  and id > lastTaskInstanceId
order by id asc
limit 1000
```

如果存在可靠 `createdAt`，可使用：

```text
where createdAt > lastOccurredAt
   or (createdAt = lastOccurredAt and id > lastTaskInstanceId)
```

### 10.3 幂等写入

所有关键写入使用 upsert：

| 数据 | 幂等键 |
|------|--------|
| 标识索引 | `tenantId + taskInstanceId + workflowKey + nodeKey + identityKey` |
| 工作流实例 | `tenantId + workflowKey + workflowVersion + businessKeyCode + businessKeyValue` |
| 节点实例 | `tenantId + workflowInstanceId + nodeKey` |
| 节点记录 | `tenantId + workflowInstanceId + nodeKey + taskInstanceId` |

### 10.4 状态标记

任务实例增加 `lineageStatus` 后，消费者只处理 `PENDING` 或 `FAILED_RETRYABLE` 状态。

建议状态流转：

```text
PENDING -> INDEXED -> STITCHED
        -> IGNORED
        -> FAILED
```

## 11. 单日 100 万任务量性能保障

### 11.1 规模估算

单日 100 万任务：

```text
平均吞吐：约 12 TPS
10 倍峰值：约 120 TPS
30 倍峰值：约 360 TPS
```

这个规模下，关键风险不是单点写入吞吐，而是无索引历史扫描、大字段读取和重复计算。

### 11.2 性能措施

1. 主链路完全不查询工作流实例。
2. 主链路不持有工作流 Redis 锁。
3. 主链路不执行工作流节点状态判断。
4. 异步消费者批量读取任务实例，批量 `bulkWrite`。
5. 异步串联只读取必要字段，避免读取完整请求体和响应体。
6. 常规查询基于 `transform_task_identity_index`，不基于 `transform_task_log`。
7. 高频 `identityKey` 增加最大节点数和最大时间窗口保护。
8. 消费失败进入重试，超过阈值进入 dead-letter 或 `FAILED` 状态，避免阻塞整体队列。
9. 历史 backfill 按租户、时间窗口和任务 ID 分片执行。
10. 日志集合继续使用 TTL 或冷热归档，工作流索引集合保留更长周期。

### 11.3 分片建议

如果后续单集合增长明显，可考虑：

| 集合 | 分片键建议 |
|------|------------|
| `transform_task_instance` | `{ tenantId: 1, _id: "hashed" }` 或 `{ tenantId: 1, createdAt: 1 }` |
| `transform_task_identity_index` | `{ tenantId: 1, identityKey: "hashed" }` |
| `workflow_node_record` | `{ tenantId: 1, workflowInstanceId: "hashed" }` |

第一阶段可以先通过复合索引和归档控制，不急于分片。

## 12. 实施计划

### 12.1 第一阶段：主链路解耦

目标：Apifilter 不再触发工作流。

工作项：

1. 增加 `data-gateway.workflow.trigger-mode=async` 配置。
2. 在 async 模式下禁用 `WorkflowTriggerResolveApiFilter`。
3. 在 async 模式下跳过 `WorkflowTaskNodeExecutionService.bindCurrentNodeIfNecessary`。
4. `TaskRuntimeDataConsumer` 不再直接调用工作流运行态存储和进度推进。
5. `TransformTaskInstanceDocument` 持久化 `sourceModelCode`、`targetModelCode` 等模型字段。

验收标准：

1. 普通数据请求结果不变。
2. 任务实例和任务日志仍正常落库。
3. 主链路不再产生新的工作流上下文。
4. 主链路响应耗时不因工作流逻辑增加。

### 12.2 第二阶段：标识索引建设

目标：建立可增量处理的请求输入标识索引。

工作项：

1. 新增 `TransformTaskIdentityIndexDocument`。
2. 新增 `WorkflowIdentityExtractor`。
3. 复用 `WorkflowExpressionExtractor` 提取 `businessKeyValue`。
4. 新增 `WorkflowIdentityIndexService`。
5. 增加索引和幂等 upsert。

验收标准：

1. 每个可匹配工作流节点的任务实例都能生成标识索引。
2. 重复消费不会产生重复索引。
3. 标识索引可以按 `identityKey` 查询完整历史任务。

### 12.3 第三阶段：异步实例串联

目标：基于标识索引物化工作流运行态。

工作项：

1. 新增 `WorkflowAsyncStitchConsumer`。
2. 新增 `WorkflowStitchEngine`。
3. upsert `workflow_instance`。
4. upsert `workflow_node_instance`。
5. upsert `workflow_node_record`。
6. 根据 `sys_workflow_edge` 聚合节点和实例状态。

验收标准：

1. 不经过主链路触发，也能生成工作流实例。
2. 乱序任务可以被归并到同一工作流实例。
3. 节点记录能追溯到原始 `taskInstanceId`。
4. 工作流查询接口能展示异步串联后的结果。

### 12.4 第四阶段：历史 backfill

目标：将已有任务实例补建为工作流实例。

工作项：

1. 新增 `WorkflowLineageBackfillJob`。
2. 新增 `workflow_lineage_cursor`。
3. 按租户和任务 ID 分批处理历史任务。
4. 支持暂停、恢复、失败重试。
5. 输出 backfill 进度和失败明细。

验收标准：

1. 历史数据只扫描一次。
2. backfill 可断点续跑。
3. backfill 不影响主链路。
4. backfill 结果和增量消费结果使用同一套幂等规则。

### 12.5 第五阶段：旧逻辑下线

目标：删除主链路工作流触发旧模式。

工作项：

1. 删除或废弃 `WorkflowTriggerResolveApiFilter`。
2. 删除主链路工作流上下文依赖。
3. 清理旧的工作流幂等锁逻辑。
4. 更新运维文档和排障手册。

验收标准：

1. 工作流实例全部由异步链路生成。
2. 主链路代码不再依赖工作流运行上下文。
3. 监控和告警覆盖异步串联失败率、积压量和处理延迟。

## 13. 风险与应对

| 风险 | 影响 | 应对 |
|------|------|------|
| 业务标识表达式提取失败 | 任务无法串联工作流 | 标记 `FAILED`，记录失败原因，支持人工重试 |
| 历史数据请求体不完整 | 部分历史任务无法补建 | 优先使用任务实例字段，日志作为补充，允许 `IGNORED` |
| 同一 modelCode 匹配多个工作流 | 串联歧义 | 使用 `businessKeyCode`、`matchCondition`、优先级消歧 |
| MQ 重复消费 | 重复节点记录 | 所有写入使用唯一键和 upsert |
| 高频业务键导致链路过长 | 查询和聚合变慢 | 限制最大节点数、最大记录数、最大时间窗口 |
| backfill 压力过大 | MongoDB 负载升高 | 限速、分批、低峰执行、支持暂停恢复 |
| 主链路与异步结果延迟 | 查询端短时间看不到工作流 | UI 展示异步状态和最后串联时间 |

## 14. 监控指标

建议新增以下指标：

| 指标 | 说明 |
|------|------|
| `workflow.async.event.received.count` | 接收任务事实事件数 |
| `workflow.async.identity.indexed.count` | 成功生成标识索引数 |
| `workflow.async.stitched.count` | 成功串联任务数 |
| `workflow.async.failed.count` | 串联失败数 |
| `workflow.async.ignored.count` | 不匹配工作流或无法提取标识的任务数 |
| `workflow.async.lag.seconds` | 当前消费延迟 |
| `workflow.async.backfill.progress` | 历史补建进度 |
| `workflow.async.bulk.write.duration` | 批量写入耗时 |

告警建议：

1. 消费延迟超过 5 分钟告警。
2. 串联失败率超过 1% 告警。
3. backfill 连续失败超过阈值告警。
4. MongoDB 慢查询中出现 `transform_task_log` 全表扫描告警。

## 15. 架构决策记录

### ADR-001：工作流触发从主链路迁移到异步链路

状态：建议采纳。

背景：主链路工作流触发会增加请求链路复杂度，并且无法自然支持乱序任务和历史任务自动串联。

决策：Apifilter 主链路不再触发工作流，只生成任务事实；异步消费者基于任务事实物化工作流运行态。

影响：

1. 主链路稳定性提高。
2. 工作流展示存在异步延迟。
3. 工作流状态从“准入控制结果”转为“事实分析结果”。

### ADR-002：复用现有工作流定义模型

状态：建议采纳。

背景：系统已经存在 `sys_workflow_definition`、`sys_workflow_trigger`、`sys_workflow_task_node` 和 `sys_workflow_edge`。

决策：不新增另一套工作流配置模型，异步串联继续使用现有定义表。

影响：

1. 前端配置和定义管理改动较小。
2. 需要调整配置语义，从“主链路触发规则”转为“异步串联规则”。

### ADR-003：新增任务标识索引集合

状态：建议采纳。

背景：直接扫描任务实例和日志无法支撑长期实时串联与历史分析。

决策：新增 `transform_task_identity_index`，物化请求输入标识串和工作流节点候选。

影响：

1. 避免重复扫描历史数据。
2. 增加一份轻量冗余数据。
3. 所有工作流查询优先走索引集合。

### ADR-004：MongoDB 继续作为运行态和血缘索引存储

状态：约束采纳。

背景：系统运行态数据已经使用 MongoDB，且请求、响应、转换数据结构变化较大。

决策：保持 MongoDB 作为存储引擎，通过索引、幂等 upsert、TTL 和归档保障性能。

影响：

1. 避免引入新的存储复杂度。
2. 需要严格控制索引设计和大字段读取。

## 16. 最终结论

异步工作流串联方案的核心是将工作流从“同步触发机制”改造成“任务事实驱动的异步物化机制”。

最终形态：

```text
Apifilter 主链路只负责完成任务执行和事实沉淀。
异步工作流链路基于 transform_task_instance、transform_task_log、请求输入标识串和 sys_workflow_* 配置，自动串联 workflow_instance、workflow_node_instance 和 workflow_node_record。
```

该方案满足：

1. 保持 MongoDB 作为存储引擎。
2. 兼顾实时性和历史数据分析。
3. 不改变现有 Apifilter 核心业务逻辑。
4. 工作流串联完全异步执行。
5. 通过标识索引和游标机制避免重复扫描历史数据。
6. 在单日 100 万任务量下，通过索引、批量写入、幂等 upsert 和异步消费保障性能。
