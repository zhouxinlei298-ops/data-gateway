# 工作流运行期路由与外部触发执行计划

## 背景

当前工作流已经具备定义、节点、上下文字段、触发规则、节点连线和运行态实例的基础能力，但运行期只完成了入口触发识别：

- `/openapi/V2/pushData` 请求进入 `ApiFilter`。
- `WorkflowTriggerResolveApiFilter` 根据入口 `modelCode` 匹配触发规则。
- 命中 START 节点后创建工作流实例，并异步生成后续节点实例。

缺口是：后续 TASK/END 节点同样由外部请求触发，但当前 `ApiFilter` 没有根据请求 `modelCode + 业务标识` 匹配已有工作流实例和节点实例，因此外部提前请求后续节点时会绕开工作流连线约束，按普通任务执行。

## 最终目标

统一工作流运行期识别机制，让 `/openapi/V2/pushData` 同时支持：

- START 节点：触发工作流实例创建。
- TASK/END 节点：匹配已有工作流实例，并按节点状态和连线依赖准入执行。
- 非工作流模型：继续走普通转换任务。

核心规则：

```text
触发规则决定：这个请求如何识别业务实例
节点定义决定：这个请求对应工作流里的哪个节点
节点连线决定：这个节点当前是否允许执行
```

## 关键决策

### ADR-001：触发规则保留独立表，但改为工作流级一对一配置

触发规则不再理解为“节点级触发规则”，而是工作流级入口和业务实例识别规则。

保留 `sys_workflow_trigger`，原因：

- 与 `sys_workflow_definition` 的基础属性语义分离。
- 与前端配置步骤保持一致。
- 后续支持匹配条件、灰度入口、复制配置时更容易扩展。

约束：

```text
同一租户 + workflow_id 只能存在一条触发规则
```

运行期不再使用 `List<WorkflowTrigger>`，而是使用单个 `WorkflowTrigger`。

### ADR-002：工作流常规推进统一由 /openapi/V2/pushData 触发

当前业务诉求是 START/TASK/END 节点都由外部系统继续调用 `/openapi/V2/pushData` 推进，因此不新增 `execute_mode` 字段，也不设计 READY 节点自动执行机制。

节点 READY 后的行为：

```text
READY -> 等待外部请求命中该节点 -> ApiFilter 校验准入 -> 执行
```

项目已有 `taskInstanceExecuteService.executeData(executeDataDto)`，它是按已有任务实例 ID 单独执行任务的入口，不经过 `ApiFilter`，因此不作为工作流常规推进机制。若未来允许它推进工作流任务节点，必须显式补充工作流任务节点绑定和状态准入：

```text
executeData -> 查询 TransformTaskInstance -> 查询绑定的 workflow_node_instance -> 校验状态 -> 执行 -> 推进工作流
```

### ADR-003：第一版限制 sourceModelCode 在启用工作流任务节点中唯一

为了避免运行期歧义，第一版限制：

```text
同一租户下，所有启用工作流的启用节点中，source_model_code 只能出现一次
```

含义是一个 API 模型在运行期只能归属一个工作流任务节点。

如果未来允许多个工作流复用同一个 `sourceModelCode`，必须增加工作流级 `matchCondition` 做消歧；否则同一个请求可能匹配多个工作流实例，不能稳定判断应该推进哪个节点。

## 表结构方案

### sys_workflow_definition

基本保持不变：

```text
id
tenant_id
workflow_key
workflow_name
biz_type
version
orchestration_enabled
status
created_at
updated_at
```

状态规则：

```text
新建默认禁用
完成校验通过后自动启用
禁止手动启用
```

### sys_workflow_trigger

保留单独表，语义调整为工作流级入口规则。

建议字段：

```text
id
tenant_id
workflow_id
trigger_type
start_model_code
start_node_key
business_key_code
business_key_name
business_key_expr
business_name_expr
match_condition
priority
status
created_at
updated_at
```

字段说明：

- `start_model_code`：开始节点 API 模型编码，由 START 节点的 `source_model_code` 自动带出。
- `start_node_key`：START 节点编码。
- `business_key_code`：业务标识字段编码，来自上下文字段。
- `business_key_expr`：业务标识表达式，由上下文字段自动带出。
- `business_name_expr`：业务名称表达式，由上下文字段自动带出，可为空。
- `match_condition`：预留，用于未来多个工作流复用模型时消歧。

约束与索引：

```sql
UNIQUE KEY uk_workflow_trigger_workflow (tenant_id, workflow_id);
KEY idx_workflow_trigger_start_model (tenant_id, start_model_code, status);
```

如果当前代码暂不改列名，可先继续使用：

```text
start_model_code = START 节点 source_model_code
trigger_node_key = start_node_key
```

但代码和页面语义应按入口模型、开始节点理解。

### sys_workflow_task_node

保留节点 API 模型字段：

```text
source_model_code
source_model_name
```

索引建议：

```sql
KEY idx_workflow_node_model (tenant_id, source_model_code, status);
KEY idx_workflow_node_workflow (tenant_id, workflow_id, status);
```

第一版唯一性在完成校验里做，不建议直接用数据库唯一索引，因为 MySQL 难以表达“仅启用工作流 + 启用节点唯一”的部分唯一约束。

### sys_workflow_context_field

保持不变。业务标识和业务名称从上下文字段中选择，触发规则保存时由后端自动带出表达式。

### sys_workflow_edge

保持不变。仅在 `orchestration_enabled = true` 时参与依赖计算。

## Redis 路由缓存方案

只缓存配置态路由，不缓存运行态实例状态。

### modelCode 路由缓存

Key：

```text
data-gateway:workflow-route-model:{tenantId}:{modelCode}
```

第一版限制 `sourceModelCode` 唯一，因此值为单对象：

```json
{
  "workflowId": 1001,
  "nodeKey": "project_confirm",
  "nodeType": "TASK"
}
```

如果未匹配工作流任务节点，可以缓存空对象或特殊值，短 TTL，避免普通请求反复查 MySQL。

### workflow 定义路由缓存

Key：

```text
data-gateway:workflow-route-definition:{tenantId}:{workflowId}
```

值：

```json
{
  "workflowId": 1001,
  "workflowKey": "project_push",
  "workflowVersion": 1,
  "bizType": "PROJECT",
  "orchestrationEnabled": true,
  "trigger": {
    "startModelCode": "project_push_start",
    "startNodeKey": "project_push_start",
    "businessKeyCode": "projectCode",
    "businessKeyName": "项目编码",
    "businessKeyExpr": "/projectCode",
    "businessNameExpr": "/projectName"
  },
  "nodesBySourceModelCode": {
    "project_push_start": {
      "nodeKey": "project_push_start",
      "nodeType": "START",
      "sourceModelCode": "project_push_start"
    },
    "project_confirm": {
      "nodeKey": "project_confirm",
      "nodeType": "TASK",
      "sourceModelCode": "project_confirm"
    }
  }
}
```

### 缓存失效

这些配置变更时清理路由缓存：

- 工作流定义保存、更新、删除、完成校验启用。
- 触发规则保存、更新、删除。
- 节点定义保存、更新、删除。
- 上下文字段保存、更新、删除。
- 节点连线保存、更新、删除。

第一版采用租户级清理，简单可靠：

```text
data-gateway:workflow-route-model:{tenantId}:*
data-gateway:workflow-route-definition:{tenantId}:*
```

### 缓存写入时机

路由缓存采用读穿模式，不要求系统启动时全量预热。

请求进入 `/openapi/V2/pushData` 时：

```text
1. 先查 data-gateway:workflow-route-model:{tenantId}:{modelCode}。
2. Redis 命中有效路由：直接使用。
3. Redis 命中空路由：直接放行普通任务。
4. Redis 未命中：回源 MySQL 查询启用工作流任务节点和工作流定义。
5. MySQL 查到路由：写入 model route 缓存，再加载并写入 workflow route 缓存。
6. MySQL 未查到路由：写入短 TTL 空路由缓存，再放行普通任务。
```

`data-gateway:workflow-route-definition:{tenantId}:{workflowId}` 同样采用读穿模式：

```text
1. model route 命中 workflowId 后，读取 workflow route。
2. workflow route 未命中：回源 MySQL 查询 definition + trigger + nodes。
3. 组装成功后写入 workflow route 缓存。
4. 配置不完整或工作流未启用时不写有效路由，可写短 TTL 空路由。
```

空路由缓存建议使用较短 TTL，例如 30-60 秒，避免普通模型请求频繁回源 MySQL，同时避免新配置发布后长时间不生效。

启动预热不是第一版必须能力。后续如果普通请求量很大，可以在应用启动或配置完成校验通过后，对已启用工作流主动预热：

```text
已启用 workflow -> 启用 nodes -> 写 model route -> 写 workflow route
```

## 运行期执行机制

### 统一解析入口

新增或重构为统一解析服务：

```text
WorkflowRuntimeResolveService
```

职责：

```text
输入：ServerApiDataExchange
输出：WorkflowRuntimeResolveResult / WorkflowRuntimeContext
```

解析流程：

```text
1. 获取请求 modelCode。
2. 查 data-gateway:workflow-route-model:{tenantId}:{modelCode}。
3. Redis 未命中时回源 MySQL 构建路由。
4. Redis 和 MySQL 都无有效路由时，才放行普通任务。
5. 有路由：根据 workflowId 查 workflow route。
6. workflow route 未命中时回源 MySQL 组装 definition + trigger + nodes。
7. 使用 workflow.trigger.businessKeyExpr 从请求 schemaBody 提取 businessKeyValue。
8. 根据 nodeType 分流 START 或 TASK/END。
```

### START 节点请求

```text
1. 判断当前 modelCode 是否等于 trigger.startModelCode。
2. 提取 businessKeyValue。
3. 提取 contextData。
4. Redis 幂等获取 workflowInstanceId。
5. 设置 currentNode = START 节点。
6. 主链路执行 START 节点转换任务。
7. 持久化当前 TransformTaskInstance。
8. 发送 MQ 异步初始化 workflow_instance 和全部 workflow_node_instance。
```

重复 START 请求：

```text
Redis 命中已有 workflowInstanceId -> 返回重复触发结果，不重复执行。
Mongo upsert 作为最终幂等。
```

### TASK/END 后续节点请求

```text
1. 根据 workflow route 和 businessKeyValue 查询 workflow_instance。
2. 根据 workflowInstanceId + nodeKey 查询 workflow_node_instance。
3. 校验节点状态。
4. READY 才允许执行。
5. 执行前使用 Mongo 条件更新抢占 READY -> RUNNING。
6. 主链路执行当前节点转换任务。
7. 持久化 TransformTaskInstance 并绑定 workflow_node_instance。
8. 任务完成后推进 workflow_instance。
```

状态准入：

```text
没有 workflow_instance -> 返回工作流未触发
没有 node_instance -> 返回工作流任务节点实例不存在
WAITING -> 返回前置节点未完成
READY -> 允许执行
RUNNING -> 返回节点正在执行
SUCCESS -> 返回节点已完成
FAILED -> 第一版默认拒绝，后续结合重试策略开放
SKIPPED -> 返回节点已跳过
```

并发抢占：

```text
Query: workflowInstanceId + nodeKey + status = READY
Update: status = RUNNING, transformTaskInstanceId = 当前任务实例ID
```

更新失败表示已被其他请求处理，返回重复执行结果。

### 连线推进

开启编排连线：

```text
b -> c -> d
```

初始化：

```text
b: READY
c: WAITING, dependsOnNodeKeys = ["b"]
d: WAITING, dependsOnNodeKeys = ["c"]
```

外部先请求 d：

```text
d.status = WAITING
返回：前置节点未完成
```

b 成功后：

```text
WorkflowRuntimeProgressService 发现 c 的依赖满足
c: WAITING -> READY
```

关闭编排连线：

```text
非 START 节点实例可直接 READY
外部请求命中后即可执行
```

## 后端实施步骤

### 阶段一：表结构和模型语义收敛

- 更新最终 DDL。
- `sys_workflow_trigger` 增加一对一唯一约束。
- 触发规则字段语义调整为 `startModelCode/startNodeKey`。
- DTO/VO/entity/convert 同步调整，或先保持字段名但改页面和代码语义。

### 阶段二：触发规则单对象化

- `WorkflowTriggerRepository` 增加：

```java
WorkflowTrigger getByWorkflowId(Long workflowId);
```

- 保存/更新时保证同一工作流只能有一条触发规则。
- 完成校验从 `List<WorkflowTrigger>` 改为单对象。
- 运行期 route 不再持有 trigger 集合。

### 阶段三：运行期路由缓存

新增：

```text
WorkflowRuntimeRoute
WorkflowRuntimeNodeRoute
WorkflowRuntimeTriggerRoute
WorkflowRuntimeRouteService
```

实现：

```text
getByModelCode(modelCode)
getByWorkflowId(workflowId)
clearTenantRouteCache()
clearWorkflowRouteCache(workflowId)
```

缓存 key 使用：

```text
data-gateway:workflow-route-model
data-gateway:workflow-route-definition
```

### 阶段四：统一工作流解析

新增或重构：

```text
WorkflowRuntimeResolveService
```

替换 `WorkflowTriggerResolveApiFilter` 内部逻辑，或新增统一的 `WorkflowRuntimeResolveApiFilter`。

输出统一上下文：

```text
WorkflowRuntimeContext.currentNode
WorkflowRuntimeContext.startTrigger
WorkflowRuntimeContext.nodeInstance
WorkflowRuntimeContext.workflowInstance
```

`TransformTaskInstanceCreateApiFilter` 从 `triggerNode` 改为使用 `currentNode`。

### 阶段五：后续节点准入与绑定

- TASK/END 请求匹配已有 `workflow_instance`。
- 查询 `workflow_node_instance`。
- 状态准入校验。
- READY 节点执行前抢占 `READY -> RUNNING`。
- 持久化时绑定 `transformTaskInstanceId` 到节点实例。
- 执行完成后调用 `WorkflowRuntimeProgressService` 推进依赖。

### 阶段六：连线和配置完成校验增强

完成校验增加：

- 触发规则必须存在且唯一。
- 触发节点必须是 START。
- 开始节点模型必须等于 START 节点 `source_model_code`。
- 启用工作流任务节点的 `source_model_code` 第一版必须全局唯一。
- 开启编排时，连线不能成环。
- 开启编排时，TASK/END 节点必须从 START 可达。
- END 节点必须可达。

### 阶段七：前端配置页调整

触发规则步骤从分页表格改为单表单：

- 进入步骤时按 `workflowId` 查询触发规则。
- 有记录则回填。
- 无记录则新建。
- 保存时有 `id` 调 update，无 `id` 调 save。
- 移除新增、删除、分页、多条列表。

字段展示：

- 触发节点：只允许选择 START 节点。
- 入口模型：由 START 节点自动带出，前端只展示或隐藏。
- 业务标识字段：从上下文字段选择。
- 业务标识表达式：后端自动带出。
- 业务名称字段：从上下文字段选择，可选。

## 测试计划

### 单元测试

- 触发规则一对一校验。
- 完成校验缺少触发规则。
- 触发节点不是 START。
- startModelCode 与 START 节点模型不一致。
- sourceModelCode 重复时完成校验失败。
- TASK 节点 WAITING 时拒绝执行。
- TASK 节点 READY 时允许执行。
- READY 并发抢占只能成功一次。

### 集成验证

场景一：关闭编排连线。

```text
a START 触发
b/c/d 生成 READY
外部请求 d 可以执行
```

场景二：开启编排连线。

```text
a START 触发
b -> c -> d
先请求 d 返回前置节点未完成
请求 b 成功后 c READY
请求 c 成功后 d READY
请求 d 成功后工作流完成
```

场景三：重复请求。

```text
START 重复请求命中 Redis 幂等
READY 节点并发请求只有一个进入 RUNNING
SUCCESS 节点再次请求返回已完成
```

## 风险与缓解

- 风险：运行期路由缓存失效不及时，导致旧配置仍被使用。
  - 缓解：配置变更后租户级清理路由缓存，缓存加 TTL。

- 风险：多个工作流复用同一 API 模型造成歧义。
  - 缓解：第一版完成校验限制启用节点 `source_model_code` 唯一。

- 风险：后续节点请求与异步初始化存在竞态。
  - 缓解：后续节点请求如果找不到实例或节点实例，返回工作流未初始化完成/未触发；START 初始化使用 Mongo upsert 最终幂等。

- 风险：READY 节点并发请求重复执行。
  - 缓解：使用 Mongo 条件更新 `READY -> RUNNING` 抢占。

## 推荐实施顺序

1. 表结构和 DTO/VO/entity 语义调整。
2. 触发规则单对象化。
3. 前端触发规则步骤改为单表单。
4. 运行期路由缓存服务。
5. 统一工作流解析服务。
6. 后续节点状态准入和绑定。
7. 连线图校验增强。
8. 补测试和整体回归。
