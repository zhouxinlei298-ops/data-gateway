# 工作流后续开发实施计划

> 基于 `2026-06-21-workflow-runtime-route-plan-zh.md` 的落地进度梳理，聚焦剩余待完成项与演进方向。

## 当前进度基线（已完成）

### 后端

- 表结构：`sys_workflow_definition / sys_workflow_trigger / sys_workflow_task_node / sys_workflow_context_field / sys_workflow_edge` DDL 完成，`sys_workflow_trigger.start_model_code` 已定名，唯一约束 `uk_workflow_trigger_workflow (tenant_id, workflow_id)` 到位。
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
4. 启用工作流任务节点的 `source_model_code` 第一版全局唯一（已有，补跨工作流重复用例）。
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

1. **多工作流复用同一 modelCode**：推迟到有多灰度需求时评估（灰度触发已被版本不可变约束替代）。
5. **灰度触发**：已被"版本不可变约束"替代——已上线工作流锁定，修改需创建新版本，新版本校验通过启用时旧版本自动停用。不再需要 matchCondition 匹配引擎。

### 阶段八：工作流版本不可变约束

> 后端 1-6 已完成（2026-06-21，52 个测试通过）。前端 7-9 已完成（2026-06-21，vue-tsc 类型检查通过）。

> 目标：已启用（status=1）的工作流定义配置锁定，修改必须创建新版本，新版本启用时旧版本自动停用。替代灰度触发的 matchCondition 方案。

#### 后端

1. **DDL 约束**：`sys_workflow_definition` 加 `active_version` 标记列（同一 workflowKey 只有一个 active_version=1 的记录），或用唯一索引保障。
2. ~~**创建新版本接口**~~：`WorkflowDefinitionService.createNewVersion(workflowId)` —— 基于当前工作流复制出 version+1 的草稿（status=false），连同触发规则、节点、上下文字段、连线一并复制。
3. ~~**子配置编辑锁定**~~：Node / Trigger / ContextField / Edge 的 saveCheck / updateCheck / deleteCheck 增加"已启用工作流不可编辑"约束（通过 workflowId 反查 WorkflowDefinition.status，status=true 拒绝）。
4. ~~**启用时自动停用旧版本**~~：`validateConfig` 校验通过启用新版本时，自动将同 workflowKey 的其他版本 status 置 false + 清缓存重建。
5. ~~**工作流定义更新锁定**~~：已启用的工作流定义本身也不允许 update（workflowName/bizType 等基本属性也锁定）。
6. ~~**删除约束**~~：已启用的工作流定义不允许删除。

#### 前端

7. **工作流定义列表**：已启用工作流的"编辑""删除"按钮隐藏或禁用，增加"创建新版本"按钮。
8. **配置弹框**：已启用工作流的配置步骤（触发规则、上下文字段、节点定义、节点连线）只读，只显示数据不允许编辑。
9. **版本信息展示**：列表和详情展示 version 和 status，区分草稿/已启用。
2. ~~**executeData 推进工作流**~~
   - ✅ `TaskInstanceExecuteServiceImpl.executeData()` 在 `handleExecutionResult` 之后调用 `workflowRuntimeProgressService.progressByTaskInstances(List.of(instance))`。任务实例已通过 `WorkflowNodeInstanceDocument.transformTaskInstanceId` 绑定节点实例，推进服务按此反查并更新节点状态。未绑定工作流的普通任务会被安全跳过。（2026-06-21 完成，52 个测试通过）
   - 注意：`executeData` 作为管理后台手动执行入口，不走 ApiFilter 准入校验，不校验节点 READY 状态和连线依赖，管理员手动执行时绕过依赖约束是预期行为。
3. **节点重试策略**：FAILED 节点第一版拒绝，后续结合重试次数、重试间隔开放。
4. ~~**节点失败策略**~~
   - ✅ STOP / CONTINUE 两种策略已闭环。默认行为改为 CONTINUE（`isContinueOnFailure` 反向判断：只有显式 STOP 才阻断）。COMPENSATE 移除。新建节点默认 `failStrategy = CONTINUE`。（2026-06-21 完成）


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

## 阶段七：ApiFilter 热路径优化（运行期性能治理）

> 专项针对 `/openapi/V2/pushData` 每次请求的 DB / Mongo 查询和重复计算做减法，把配置态数据全部收敛到路由缓存，运行态查询尽量合并或加索引。

### 已完成

1. ~~**上下文字段随路由缓存加载**~~：`List<WorkflowContextField>` 移入 `WorkflowRuntimeRoute`，由 `WorkflowRuntimeRouteService.loadWorkflowRoute()` 在缓存构建时一次性加载；`WorkflowRuntimeResolveService.extractContextData()` 改为从 `route.getContextFields()` 取字段，不再每次请求查 MySQL。（2026-06-21 完成，51 个测试通过）
2. ~~**transformTaskInstanceId 索引**~~：`WorkflowNodeInstanceDocument.transformTaskInstanceId` 已有 `@Indexed`，由 `MongoIndexAutoConfig` 管理，无需新增。

### 待完成

3. **非 START 节点实例查询合并（评估后推迟）**
   - 现状：`resolveTaskNode` 先 `findWorkflowInstance` 再 `findNodeInstance`，两次 Mongo 查询串行。
   - 评估结论：两次查询各自走唯一复合索引（`workflow_instance_biz_unique_idx` 5字段 + `workflow_node_instance_unique_idx` 2字段），等值精确匹配，单次延迟在毫秒级。`` 聚合虽省一次往返，但引入新的查询模式、结果映射复杂度，可读性和维护成本明显上升，性价比不足。
   - 决策：推迟到实例量增长后出现实际性能瓶颈时再做。

4. ~~**业务标识索引复核**~~
   - ✅ 已确认全部到位：`WorkflowInstanceDocument` 有唯一复合索引 `workflow_instance_biz_unique_idx (tenantId, workflowKey, workflowVersion, businessKeyCode, businessKeyValue)` 完美覆盖 `findWorkflowInstance` 查询；`WorkflowNodeInstanceDocument` 有唯一复合索引 `workflow_node_instance_unique_idx (workflowInstanceId, nodeKey)` 完美覆盖 `findNodeInstance` 查询；`transformTaskInstanceId` 单字段索引也已存在。无需新增。（2026-06-21 完成）
5. **START 节点幂等查询 Redis 短路（评估后推迟）**
   - 现状：每次 START 请求先查 Mongo `findWorkflowInstance` 判断实例是否存在，再查 Redis `tryAcquire` 幂等锁。
   - 评估结论：优化方向是把 Redis 幂等锁查询提到 Mongo 之前，命中（`acquired=false`）直接返回 DUPLICATE。但 Redis 锁 TTL 仅 5 分钟，过期后仍需查 Mongo 做最终判定，且锁提前获取后若发现 Mongo 实例已存在需额外释放锁，边界处理变复杂。当前 Mongo 查询走唯一复合索引，等值匹配延迟很低。
   - 决策：推迟。收益场景特定（5分钟内并发重复推送），当前 Mongo 查询开销可控。若后续上游高频重试成为瓶颈再做。

6. ~~**`buildBaseContext` 重复表达式求值（非 START 节点跳过上下文重复提取）**~~
   - ✅ `buildBaseContext` 改为接收 `contextData` 参数，由调用方决定来源。非 START 节点和 START 重复场景直接用 `workflowInstance.getContextData()`（START 时已固化的上下文），只有 START 新建实例场景才调用 `extractContextData()` 从请求体提取。非 START 节点不再每次请求跑全量上下文字段表达式解析。（2026-06-21 完成，51 个测试通过）
7. **过滤器短路顺序（评估后推迟）**
   - 现状：`WorkflowTriggerResolveApiFilter` 对非工作流请求也会 `callBlocking` 切到 `boundedElastic`，内部做 Redis 查询才发现不匹配。
   - 评估结论：优化需要把 `getModelRoute` 的 Redis 查询提到 `callBlocking` 之前，但 `RequestLocalContextHolder`（租户上下文）只在 `callBlocking` 内部恢复，而缓存 key 构造依赖 `getTenantId()`。要实现提前判断需重构租户上下文传递方式，改动面大。
   - 决策：推迟。当前 `callBlocking` 内部对未命中路由的请求逻辑很轻（一次 Redis GET 返回 null），线程切换开销可控。若后续非工作流请求占比高且出现实际瓶颈，再重构 `RequestLocalContextHolder` 在 reactive 线程上的获取方式。


### 推荐执行顺序与完成状态

| 项 | 内容 | 状态 |
|---|---|---|
| 1 | 上下文字段随路由缓存加载 | ✅ 完成 |
| 2 | transformTaskInstanceId 索引 | ✅ 已存在 |
| 3 | 非 START 节点查询合并 | 推迟（性价比不足） |
| 4 | 业务标识索引复核 | ✅ 确认到位 |
| 5 | START 节点幂等 Redis 短路 | 推迟（收益场景特定） |
| 6 | 非 START 节点跳过上下文重复提取 | ✅ 完成 |
| 7 | 过滤器短路顺序 | 推迟（需重构上下文传递） |

高性价比项（索引复核 + 上下文优化）已完成，剩余项需结合实际业务场景和流量特征评估后再决策。
