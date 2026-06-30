# 工作流多路由匹配方案

> 类型：实施计划 · 状态：已完成 · 真相源：代码（冲突时以代码为准）
>
> 目标：同一个 modelCode 可以对应多个启用工作流，请求进来时按业务标识匹配到正确的工作流。

## 核心矛盾

- **START 节点**：需要提取 `businessKeyValue` 后查实例才能确定走哪个工作流
- **非 START 节点**：已有工作流实例，按 `transformTaskInstanceId` 绑定节点，不受影响

## 改动范围

### 1. 缓存结构演进

`WorkflowRuntimeModelRoute` 从单对象改为 **List 候选**：

```java
// 改前：单个匹配结果
boolean matched;
Long workflowId;
String nodeKey;
String nodeType;

// 改后：多个候选
boolean matched;
List<ModelRouteCandidate> candidates;

// 候选项
record ModelRouteCandidate(Long workflowId, String nodeKey, String nodeType, String sourceModelCode) {}
```

缓存 key 不变：`data-gateway:workflow-route-model:{tenantId}:{modelCode}`，值从单对象变成候选列表。

### 2. 路由加载逻辑

`loadModelRoute`：
- 查 `sourceModelCode = modelCode` 的所有启用节点（不再断言 size == 1）
- 每个节点检查所属工作流是否启用，筛选出有效候选列表
- 缓存候选列表（含空列表短 TTL 缓存）

`warmUpWorkflowRoute`：
- 预热时，一个 modelCode 对应多个工作流节点都要写入候选列表
- 从 modelCode 缓存改为收集所有工作流的候选后合并写入

### 3. 匹配引擎

`WorkflowRuntimeResolveService.resolve` 改为两阶段：

**阶段一：START 节点匹配**
- modelCode 对应多个候选 START 节点时，遍历候选工作流
- 每个候选提取 `businessKeyValue`（各工作流的 businessKeyExpr 可能不同）
- 按 `(workflowKey, businessKeyCode, businessKeyValue)` 查实例
- 命中已有实例 → 走那个工作流（重复推送场景）
- 未命中任何实例 → 走优先级最高（priority 字段）或第一个候选（首次触发场景）

**阶段二：非 START 节点**
- 不变：已有实例按 `transformTaskInstanceId` 绑定节点
- 但 modelCode → workflowId 的映射也需要从候选列表中选取

### 4. 配置校验调整

`validateSourceModelRouteUnique`：
- 移除"节点API模型已被其他启用工作流使用"的冲突校验
- 改为检查同一 modelCode 的多个工作流是否有不同的 `businessKeyCode`（避免歧义）
- 或者允许相同 businessKeyCode，但首次触发时走优先级最高的

### 5. 测试调整

- `WorkflowRuntimeRouteServiceTest`：候选列表加载、空列表、多候选
- `WorkflowRuntimeResolveServiceTest`：多候选 START 匹配、命中已有实例、首次触发走优先级
- `WorkflowPushDataSimulationTest`：多工作流场景模拟

## 实施顺序

1. 缓存结构改造（WorkflowRuntimeModelRoute → List 候选）
2. 路由加载逻辑（loadModelRoute / warmUpWorkflowRoute）
3. 匹配引擎（resolve 方法两阶段）
4. 配置校验调整
5. 测试修复和补充
