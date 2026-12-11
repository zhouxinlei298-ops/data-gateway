# ApiFilter 中工作流触发机制说明

> 类型：执行机制说明 · 受众：后端开发 / 排障人员 / 工作流配置维护者 · 状态：活文档 · 真相源：代码（冲突时以代码为准）
>
> 关联主代码：
> - `WorkflowTriggerResolveApiFilter`
> - `WorkflowRuntimeResolveService`
> - `WorkflowRuntimeRouteService`
> - `WorkflowIdempotentService`
> - `WorkflowTaskNodeExecutionService`
> - `WorkflowRuntimeBootstrapService`
> - `WorkflowRuntimeStoreService`
> - `WorkflowRuntimeProgressService`

## 1. 总览图

![ApiFilter 工作流触发机制流程图](../process/export/api-filter-workflow.svg)

一句话概括：工作流不是独立入口触发的，而是嵌在 `/openapi/**` 推送与交换入口（pushData V1/V2/V3、exchangeData V4）的 ApiFilter 链路中。请求完成应用/API 鉴权、解密和 Schema 归一化后，`WorkflowTriggerResolveApiFilter` 根据本次请求的 `modelCode` 和业务标识判断它是否命中某个工作流节点；命中后把 `WorkflowRuntimeContext` 写入 `exchange.attributes`，后续转换任务创建、RPC 调用、运行态持久化和节点推进都围绕这个上下文继续执行。

## 2. 它在 ApiFilter 链路中的位置

工作流触发判断发生在第 6 个过滤器（第 5 个为 Schema 结构映射，`REQUEST_DATA_SCHEMA_MAPPING_FILTER`）：

```text
IP 校验
  -> 应用/API 鉴权
  -> 请求解密
  -> Schema 归一化
  -> WorkflowTriggerResolveApiFilter
  -> 转换任务创建
  -> 并行 RPC
  -> 异步运行态持久化
  -> 响应处理
```

它必须在 Schema 归一化之后执行，因为业务标识表达式读取的是结构化后的 `GATEWAY_SOURCE_REQUEST_SCHEMA_DATA_BODY`。

## 3. 触发依赖哪些配置

| 配置/运行态 | 关键字段 | 作用 |
|-------------|----------|------|
| `WorkflowTaskNode` | `sourceModelCode`、`nodeKey`、`nodeType`、`status` | 判断本次请求的 `modelCode` 属于哪个工作流节点 |
| `WorkflowTrigger` | `workflowId`、`startModelCode`、`triggerNodeKey`、`businessKeyCode`、`businessKeyExpr`、`businessObjectNameExpr`、`status` | 定义工作流入口、业务实例识别规则和实例展示名称来源 |
| `WorkflowDefinition` | `workflowKey`、`version`、`status`、`orchestrationEnabled` | 定义工作流版本与是否启用编排依赖 |
| `WorkflowInstanceDocument` | `workflowKey`、`workflowVersion`、`businessKeyCode`、`businessKeyValue`、`status` | 判断业务实例是否已存在 |
| `WorkflowNodeInstanceDocument` | `workflowInstanceId`、`nodeKey`、`status`、`currentTaskInstanceId` | 判断当前节点是否允许外部推送执行，并展示节点聚合态 |
| `WorkflowNodeRecordDocument` | `workflowInstanceId`、`nodeKey`、`recordKeyValue`、`taskInstanceIds`、`currentTaskInstanceId`、`status` | 记录节点下的单条业务记录，支持交易类节点多次推送形成多条记录 |

注意：当前运行时先按 `modelCode` 找“模型路由”，不是直接按 `WorkflowTrigger.startModelCode` 查询。这样 START、TASK、END 节点都可以由同一个 OpenAPI 入口推进。

## 3.1 统一节点记录模型与 Repeatable Node

节点实例和节点记录分两层：

| 层级 | 作用 | 粒度 |
|------|------|------|
| `WorkflowNodeInstanceDocument` | 节点聚合态，保存节点整体状态、当前任务实例和配置快照 | `workflowInstanceId + nodeKey` 一条 |
| `WorkflowNodeRecordDocument` | 节点业务记录，保存某个业务对象的状态、当前任务实例和任务实例历史 | `workflowInstanceId + nodeKey + recordKeyValue` 一条；`APPEND_VERSION` 会再叠加 `recordVersion` |

`WorkflowTaskNode` 增加记录配置：

| 字段 | 说明 |
|------|------|
| `triggerMode` | `ONCE` 单记录；`REPEATABLE` 可重复记录 |
| `recordKeyCode` / `recordKeyName` / `recordKeyExpr` | 记录标识配置，例如交易节点可配置 `tradeNo` / `交易号` / `$.tradeNo` |
| `repeatPolicy` | `UPSERT` 覆盖同记录、`REJECT_DUPLICATE` 拒绝重复、`APPEND_VERSION` 保留多版本 |
| `completionPolicy` | `FIRST_SUCCESS`、`ALL_SUCCESS`、`COUNT_REACHED`、`MANUAL` |
| `expectedCountExpr` / `completionSignalExpr` | 数量完成和显式完成信号的辅助表达式 |

默认单记录模式也走同一套模型：不配置时默认 `triggerMode=ONCE`，节点记录的 `recordKeyValue=__default__`，任务实例 ID 仍追加到该默认记录的 `taskInstanceIds`，最新任务实例写入 `currentTaskInstanceId`。因此原来的“一个节点一条记录”可以平滑迁移为“一个节点一个默认记录”。

START 节点由触发规则自动创建和维护：配置入口 API 模型、业务对象标识字段和可选业务对象名称字段后，后端会同步生成 `nodeKey=start` 的 START 节点。START 节点不再配置记录标识，节点记录统一写入默认记录 `__default__`；工作流实例唯一性只由触发规则的 `businessKeyCode/businessKeyExpr` 决定。

## 4. 第一层判断：modelCode 是否命中工作流节点

入口请求中的 `code` 会成为 `RequestDataParam.code`，即本次 API 模型编码 `modelCode`。

`WorkflowRuntimeRouteService#getModelRoute(modelCode)` 的规则：

1. 先查缓存 `WORKFLOW_ROUTE_MODEL`。
2. 缓存未命中时，查询启用的 `WorkflowTaskNode`：`sourceModelCode = modelCode` 且 `status = true`。
3. 对每个节点加载所属工作流路由，只有工作流定义、触发规则、节点列表均启用/存在时才成为有效候选。
4. 命中路由缓存 12 小时；未命中路由缓存 60 秒，避免普通 API 请求反复穿透数据库。

判断结果：

| 结果 | 行为 |
|------|------|
| 未命中任何候选 | 不写工作流上下文，后续按普通转换任务链路执行 |
| 命中单候选 | 直接加载候选所属工作流路由并解析 |
| 命中多候选 | 先用业务标识查已有工作流实例消歧；命中实例则按实例的 `workflowKey` 选候选，否则使用第一个候选作为首次 START 触发兜底 |

## 5. 第二层判断：当前请求命中 START 还是 TASK/END

`WorkflowRuntimeResolveService` 加载完整 `WorkflowRuntimeRoute` 后，用候选的 `sourceModelCode` 从 `nodesBySourceModelCode` 取到当前节点：

| 当前节点类型 | 进入分支 | 核心目的 |
|--------------|----------|----------|
| `START` | `resolveStartNode` | 创建或识别工作流实例，处理首次触发、重推和短期并发幂等 |
| 非 `START`（包括 `TASK`/`END`） | `resolveTaskNode` | 找到已有工作流实例和当前节点实例，按节点状态决定是否允许执行 |

当前代码按“是否为 START”分支，`END` 与普通任务节点在准入判断上走同一套非 START 逻辑。

## 6. START 节点如何触发

START 分支按下面顺序判断：

1. 校验触发规则与自动 START 节点一致：`currentNode.nodeKey == trigger.triggerNodeKey`，且 `currentNode.sourceModelCode == trigger.startModelCode`。
2. 用 `businessKeyExpr` 从 Schema 后请求体提取业务标识；为空时直接抛出“工作流业务标识不能为空”。
3. 用可选 `businessObjectNameExpr` 提取业务对象名称；为空时回落到 `businessKeyValue`。
4. 用 `tenantId + workflowKey + workflowVersion + businessKeyCode + businessKeyValue` 查询 Mongo 中是否已有工作流实例。
5. 如果实例不存在，则进入短期 Redis 幂等锁抢占。
6. 如果实例存在，则判断 START 节点实例是否可重推。

START 判断表：

| 条件 | 结果 | 是否继续后续 ApiFilter |
|------|------|------------------------|
| 业务标识为空 | 抛参数异常 | 否 |
| 已有实例，且 START 节点实例状态为 `READY`/`FAILED`/`SUCCESS` | 写入已有实例上下文，作为重推继续执行 | 是 |
| 已有实例，但 START 节点不可执行或不存在 | 写入 duplicate 上下文，返回 `WORKFLOW_INSTANCE_EXISTS` 决策 | 是，当前过滤器不会阻断；后续继续转换任务链路，但不会新建工作流实例 |
| 无实例，Redis 锁抢占成功 | 写入新实例上下文，`newInstance=true`、`lockHolder=true` | 是 |
| 无实例，Redis 锁抢占失败 | 返回 `SHORT_TERM_LOCK_CONFLICT` 决策 | 否，过滤器抛 `WorkflowIdempotentException` |

## 7. 短期幂等锁如何判断

`WorkflowIdempotentService` 只用于 START 首次创建实例的短窗口并发保护：

| 项 | 当前实现 |
|----|----------|
| Redis key 维度 | `tenantId + workflowKey + workflowVersion + businessKeyCode + businessKeyValue` |
| 写入方式 | `setIfAbsent` |
| TTL | 30 秒 |
| value | `workflowInstanceId`、`status=CREATING`、`businessObjectName`、`createdAt` |
| 抢占成功 | 当前请求持有锁，继续执行后续链路 |
| 抢占失败 | 读取已有 `workflowInstanceId`，返回短期锁冲突 |
| 释放时机 | `WorkflowTriggerResolveApiFilter` 的 `onErrorResume` / `doFinally` 兜底释放，仅释放当前请求真实持有的锁 |

短期锁不是最终幂等来源。最终幂等由运行态持久化阶段的 Mongo upsert 兜底：工作流实例按 `tenantId + workflowKey + workflowVersion + businessKeyCode + businessKeyValue` 创建，重复消息不会覆盖首次冻结的上下文和实例标识。

## 8. TASK/END 节点如何判断能否触发

非 START 节点不会创建工作流实例。它必须通过业务标识找到已有实例，再查当前节点实例。

判断顺序：

1. 用同一条 `WorkflowTrigger.businessKeyExpr` 从本次请求体提取业务标识。
2. 查询 `WorkflowInstanceDocument`。
3. 如果实例不存在，跳过工作流处理，按普通任务链路执行，兼容历史数据或未先触发 START 的场景。
4. 如果实例存在，按 `workflowInstanceId + currentNode.nodeKey` 查询 `WorkflowNodeInstanceDocument`。
5. 按节点状态准入。

节点状态准入表：

| 节点状态 | 行为 | 原因 |
|----------|------|------|
| `WAITING` | 抛错：“前置节点未完成” | 依赖还未满足 |
| `RUNNING` | 抛错：“正在执行，请勿重复提交” | 防止并发重复推送 |
| `READY` | 放行 | 前置依赖已满足，等待外部请求触发 |
| `FAILED` | 放行 | 允许失败节点重试 |
| `SUCCESS` | 放行 | 允许外部重推修复下游数据 |
| 其他状态 | 抛错：“状态不允许执行” | 状态机未定义为可执行 |

放行时会写入 `WorkflowRuntimeContext`，包含已有工作流实例、当前节点、当前节点实例和业务标识。

## 9. 放行后如何和转换任务绑定

工作流过滤器只做“识别与准入”。真正生成转换任务实例发生在后续 `TransformTaskInstanceCreateApiFilter`：

1. 如果存在 `WorkflowRuntimeContext.currentNode`，则优先按当前节点的 `sourceModelCode` 查询转换任务。
2. 每个转换任务生成 `TaskRpcInvocation` 和 `TransformTaskInstanceDocument`。
3. `WorkflowTaskNodeExecutionService#bindCurrentNodeIfNecessary` 会在非新建 START 场景下，把已有节点实例从 `READY`/`FAILED`/`SUCCESS` 原子更新为 `RUNNING`，并追加本次生成的转换任务实例 ID。
4. 如果原子更新影响行数为 0，说明节点已被其他请求抢占或状态已变化，抛出“工作流当前节点已被处理，请勿重复提交”。

这一步是 TASK/END 节点的 Mongo 级并发保护，和 START 的 Redis 短期锁互补。

## 10. 执行完成后如何推进后续节点

工作流运行态不在主请求里同步落库，而是在第 8 个过滤器 `TransformTaskInstancePersistFilter` 中异步投递消息：

1. `WorkflowRuntimeBootstrapService` 根据当前上下文、本次任务实例和批量 RPC 结果构造 `WorkflowNodeInstanceDocument`。
2. 发送 `WorkflowRuntimeInitMessage`。
3. `WorkflowRuntimeInitConsumer` 消费消息。
4. `WorkflowRuntimeStoreService` 持久化或更新工作流实例、当前节点实例、其余节点实例。
5. `WorkflowRuntimeProgressService` 扫描节点依赖，释放满足条件的 `WAITING` 节点为 `READY`，并刷新工作流实例状态。

首次 START 创建实例时：

| 步骤 | 行为 |
|------|------|
| 当前 START 节点 | 写入当前节点实例，状态来自 RPC 结果：成功为 `SUCCESS`，失败为 `FAILED` |
| 其余节点 | 根据编排边初始化为 `READY` 或 `WAITING` |
| 无依赖节点 | 直接 `READY` |
| 只依赖成功 START 的节点 | START 成功后直接 `READY` |
| 其他依赖未满足节点 | `WAITING` |

后续 TASK/END 重推时：

| 步骤 | 行为 |
|------|------|
| 主链路准入 | 将节点抢占为 `RUNNING` 并追加任务实例 ID |
| 异步消费 | 写回本次执行结果、输出、错误信息和任务实例历史 |
| 进度推进 | 当前节点成功或允许失败继续时，释放下游 `WAITING` 节点 |

## 11. “如何触发”的完整时序

### 11.1 首次 START 触发

```text
外部系统推送 startModelCode
  -> Schema 后请求体提取 businessKeyValue
  -> 未找到 WorkflowInstance
  -> Redis setIfAbsent 成功
  -> 写 WorkflowRuntimeContext(newInstance=true)
  -> 创建转换任务实例并 RPC
  -> 异步 upsert WorkflowInstance + START NodeInstance + 其余 NodeInstance
  -> ProgressService 释放满足依赖的节点为 READY
  -> 释放 Redis 短期锁
```

### 11.2 START 并发重复提交

```text
外部系统几乎同时推送同一 startModelCode + businessKeyValue
  -> Mongo 暂未有实例
  -> Redis setIfAbsent 失败
  -> 返回 SHORT_TERM_LOCK_CONFLICT
  -> WorkflowTriggerResolveApiFilter 抛 WorkflowIdempotentException
  -> 不进入后续转换/RPC
```

### 11.3 START 已有实例重推

```text
外部系统再次推送 startModelCode + businessKeyValue
  -> Mongo 找到 WorkflowInstance
  -> 找 START NodeInstance
  -> 若节点状态 READY/FAILED/SUCCESS，则作为重推继续执行
  -> 否则标记 WORKFLOW_INSTANCE_EXISTS，但当前过滤器不阻断，继续后续转换任务链路
```

### 11.4 TASK/END 节点推进

```text
外部系统推送 task/end 节点 sourceModelCode
  -> modelCode 命中 WorkflowTaskNode
  -> 用触发规则 businessKeyExpr 提取同一个业务标识
  -> 找 WorkflowInstance
  -> 找当前 WorkflowNodeInstance
  -> READY/FAILED/SUCCESS 放行
  -> 转换任务创建阶段抢占为 RUNNING
  -> RPC 完成后异步写回节点结果并推进后续节点
```

## 12. 排障速查

| 现象 | 优先检查 |
|------|----------|
| 请求完全没进工作流 | `WorkflowTaskNode.sourceModelCode` 是否等于请求 `code`，节点和工作流是否启用，路由缓存是否刷新 |
| START 触发提示业务标识为空 | `WorkflowTrigger.businessKeyExpr` 是否能从 Schema 后请求体取到值 |
| START 并发提交被拦 | Redis 短期幂等锁是否已存在，TTL 30 秒内是否有同业务键请求 |
| START 重复推送没有新建实例 | Mongo 中是否已有相同 `workflowKey + version + businessKeyCode + businessKeyValue` 实例 |
| TASK 节点提示前置未完成 | 当前节点实例状态是否仍为 `WAITING`，上游节点是否已成功或失败策略允许继续 |
| TASK 节点提示正在执行 | 节点状态为 `RUNNING`，可能已有请求抢占或上次异步结果未写回 |
| TASK 节点按普通任务执行 | 没找到工作流实例，通常是未先触发 START 或业务标识不一致 |
| 节点执行成功但下游未 READY | 查看 `WorkflowRuntimeInitConsumer`、`WorkflowRuntimeStoreService`、`WorkflowRuntimeProgressService` 消费日志和消息队列 |

## 13. 关键源码入口

| 机制 | 源码 |
|------|------|
| ApiFilter 内触发与幂等锁释放 | `data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/filter/WorkflowTriggerResolveApiFilter.java` |
| START/TASK 判断主逻辑 | `data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/workflow/WorkflowRuntimeResolveService.java` |
| 模型路由和工作流路由缓存 | `data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/workflow/WorkflowRuntimeRouteService.java` |
| Redis 短期幂等锁 | `data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/workflow/WorkflowIdempotentService.java` |
| 已有节点抢占为 RUNNING | `data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/workflow/WorkflowTaskNodeExecutionService.java` |
| 运行态消息构造 | `data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/workflow/WorkflowRuntimeBootstrapService.java` |
| 运行态持久化 | `data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/workflow/WorkflowRuntimeStoreService.java` |
| 依赖释放和实例状态刷新 | `data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/workflow/WorkflowRuntimeProgressService.java` |
