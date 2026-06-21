# 工作流后续开发实施计划

> 基于 `2026-06-21-workflow-runtime-route-plan-zh.md` 的落地进度梳理，聚焦剩余待完成项与演进方向。

## 当前进度基线（已完成）

### 后端

- 表结构：`sys_workflow_definition / sys_workflow_trigger / sys_workflow_node / sys_workflow_context_field / sys_workflow_edge` DDL 完成，`sys_workflow_trigger.start_model_code` 已定名，唯一约束 `uk_workflow_trigger_workflow (tenant_id, workflow_id)` 到位。
- 实体 / DTO / VO / Convert / Repository / Service / Controller 六层骨架齐全；触发规则、节点、上下文字段、连线均支持标准 CRUD。
- 运行期核心服务：`WorkflowRuntimeRouteService`（modelCode / workflowId 双缓存 + 读穿）、`WorkflowRuntimeResolveService`（统一解析入口）、`WorkflowRuntimeStoreService`（实例初始化）、`WorkflowRuntimeProgressService`（连线推进）已落地。
- ApiFilter 链：`WorkflowTriggerResolveApiFilter`（START 识别 + Redis 幂等）、`TransformTaskInstanceCreateApiFilter`（非 START READY 节点抢占）、`TransformTaskInstancePersistFilter`（START 用 `currentNode` 构建实例）已接入。
- MQ：`WorkflowRuntimeInitProducer/Consumer` 异步初始化工作流实例和节点实例；`TaskRuntimeDataConsumer` 处理运行时数据。
- 完成校验：`WorkflowDefinitionServiceImpl.validateConfig` 校验触发规则唯一性、START 节点匹配、`sourceModelCode` 全局唯一、启用工作流 + 预热缓存。
- Mongo Document：`WorkflowInstanceDocument`、`WorkflowNodeInstanceDocument`、`TransformTaskInstanceDocument` 就绪。
- 测试：`WorkflowDefinitionServiceImplTest`、`WorkflowRuntimeStoreServiceTest`、`WorkflowRuntimeProgressServiceTest`、`WorkflowNodeTaskInstanceBuilderTest`、`WorkflowReadyNodeExecutorTest`、`TaskRuntimeDataProducerConsumerTest`、`DefaultApiFilterChainTest` 等通过。

### 前端

- 工作流定义列表页、配置弹框（步骤条：触发规则 / 上下文字段 / 节点定义 / 节点连线 / 配置完成）。
- 触发规则步骤已改为内联表单（非按钮打开二级弹框），字段从上下文字段下拉选择。
- 工作流实例列表 + 详情（含节点实例列表）页面就绪。
- `pnpm exec vue-tsc --noEmit --skipLibCheck` 通过。

## 后续实施计划

### 阶段一：运行期路由与解析补强（高优先）【已完成】

目标：让后续节点请求稳定命中工作流实例，补齐 `WorkflowRuntimeResolveApiFilter` 的完整匹配闭环。

1. ~~**补 `WorkflowRuntimeRouteService` / `WorkflowRuntimeResolveService` 单元测试**~~
   - ✅ modelCode 命中有效路由、命中空路由、未命中回源 MySQL 三条路径（14 个测试）。
   - ✅ workflowId 缓存读穿、组装失败写短 TTL 空路由。
   - ✅ 缓存清理：租户级清理后再次读穿能重建。
2. **TASK/END 节点准入端到端验证
   - 无 `workflow_instance` → 返回工作流未触发。
   - 无 `workflow_node_instance` → 返回节点实例不存在。
   - WAITING → 前置节点未完成；READY → 允许执行。
   - RUNNING → 正在执行；SUCCESS → 已完成；FAILED → 第一版拒绝。
3. **并发抢占回归**
   - Mongo 条件更新 `READY -> RUNNING` 只能成功一次，重复请求返回幂等结果。
4. **连线推进场景验证**
   - 开启编排：`b -> c -> d`，先请求 d 被拒，b 成功后 c READY，c 成功后 d READY。
   - 关闭编排：非 START 节点实例直接 READY，外部请求命中即执行。

### 阶段二：配置完成校验增强【已完成】

1. 触发规则必须存在且唯一（已有，补充边界用例）。
2. 触发节点必须是 START（已有，补充节点缺失场景）。
3. `startModelCode` 必须等于 START 节点 `source_model_code`（已有，补充多 START 场景）。
4. 启用工作流节点的 `source_model_code` 第一版全局唯一（已有，补跨工作流重复用例）。
5. 开启编排时连线不能成环（拓扑排序校验）。
6. 开启编排时 TASK/END 节点必须从 START 可达。
7. END 节点必须可达。
8. 业务标识名称不能为空（前端 + 后端双重校验）。

### 阶段三：前端配置体验收敛【已完成】

1. **步骤条跳转约束**：当前步骤未保存或校验未通过时，限制跳转下一步（或给提示）。
2. **节点定义排序**：节点列表增加排序字段，前端支持拖拽或上下移动。
3. **节点编码 / 节点名称**：统一使用 API 模型的模型编码和模型名称，减少重复录入。
4. **业务标识名称 / 业务标识表达式 / 业务名称表达式**：全部从上下文字段下拉选择，表达式自动带出。
5. **完成校验结果展示**：`errors` 和 `warnings` 在完成步骤完整渲染（当前 `errors` 未显示问题修复）。
6. **配置弹框组件抽离**：`WorkflowConfigModal.vue` 已较大，按步骤拆分子组件（触发规则、上下文字段、节点定义、节点连线、完成校验）。
7. **分页列表与配置弹框隔离**：避免打开配置弹框时触发分页列表变更。

### 阶段四：数据字典与业务类型治理【已完成】

1. **业务类型字典化**：`biz_type`（如 PROJECT）纳入数据字典，前端下拉选择而非手填。
2. **节点类型字典化**：START / TASK / END。
3. **触发类型字典化**：当前固定 API 模型，预留扩展点。
4. **字段类型字典化**：上下文字段 `field_type`（STRING / NUMBER / BOOLEAN / DATE）。
5. **提取来源字典化**：`extract_source`（请求体 / 请求头 / 路径参数等）。

### 阶段五：可观测性与运维【已完成】

1. **路由缓存命中率监控**：`workflow-route-model` / `workflow-route-definition` 命中、未命中、空路由计数。
2. **工作流实例状态埋点**：实例创建、节点 READY/RUNNING/SUCCESS/FAILED 状态流转指标。
3. **幂等冲突告警**：Redis 幂等命中、Mongo 抢占失败次数突增时告警。
4. **缓存手动失效入口**：管理后台提供按租户 / 按 workflowId 手动清理路由缓存的运维接口。
5. **启动预热**（可选）：应用启动或配置启用后主动预热已启用工作流的路由缓存。

### 阶段六：扩展能力预留

1. **多工作流复用同一 modelCode**：第一版限制 `sourceModelCode` 唯一，后续通过 `matchCondition` 消歧，需要路由缓存值从单对象改为集合 + 匹配引擎。
2. **executeData 推进工作流**：当前 `taskInstanceExecuteService.executeData` 不走 ApiFilter，未来若允许它推进节点，需补充 `TransformTaskInstance -> workflow_node_instance` 绑定查询 + 状态准入。
3. **节点重试策略**：FAILED 节点第一版拒绝，后续结合重试次数、重试间隔开放。
4. **节点失败策略**：失败后是否阻断整条工作流、是否允许跳过。
5. **灰度触发**：触发规则 `matchCondition` 支持按比例、按租户子集灰度匹配。

## 推荐执行顺序

1. 阶段一（路由与解析补强 + 测试）— 当前最高优先，直接决定后续节点能否正确执行。
2. 阶段二（完成校验增强）— 防止错误配置进入运行期。
3. 阶段三（前端体验收敛）— 提升配置效率，降低配错概率。
4. 阶段四（数据字典治理）— 规范化录入。
5. 阶段五（可观测性）— 生产可运维。
6. 阶段六（扩展能力）— 按业务需求演进。

## 技能调度参考

- 阶段一 / 二：`spring-boot-engineer` + `architecture-designer` + `database-optimizer` + `test-master` + `systematic-debugging` + `verification-before-completion`
- 阶段三：`vue-expert` + `typescript-pro` + `verification-before-completion`
- 阶段四：`database-optimizer` + `sql-pro` + `vue-expert`
- 阶段五：`monitoring-expert` + `sre-engineer` + `spring-boot-engineer`
- 阶段六：`architecture-designer` + `brainstorming` + `writing-plans`
