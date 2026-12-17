# 热点链路 log.info 清单（T1 实施留痕）

> **生成口径**　性能优化任务书 T1 步骤 1：`grep -rn "log.info" data-gateway-server/src/main/java/org/apollo/data/gateway/infrastructure/framework/ data-gateway-server/src/main/java/org/apollo/data/gateway/application/service/openapi/`
> **快照时间**　2026-12-11（降级前快照；行号为改动前位置）
> **改动结果**　清单内全部 `log.info` → `log.debug`，例外仅 HttpRequestLogHandler（SLS 访问日志来源，保留 info + 入参脱敏）；改动后两目录内剩余 `log.info` = 1（即该例外）
> **与任务书 56 处的差异说明**　实际 grep 命中 55 处（任务书编写时口径为 56；本轮以逐行清单为准并全部覆盖，无遗漏； SmsApiServiceImpl 验证码明文日志位于 domain/service/openapi/，不在本 grep 范围，作为独立修复项直接移除，见报告正文）

| # | 文件:行号 | 内容摘要 |
| --- | --- | --- |
| 1 | infrastructure/framework/datasource/HttpRpcExecutor.java:136 | `log.info("准备发送HTTP请求 - 方法: {}, URI: {}", method, uri);` |
| 2 | infrastructure/framework/datasource/HttpRpcExecutor.java:197 | `log.info("HTTP请求响应 - 状态码: {}", status);` |
| 3 | infrastructure/framework/datasource/HttpRpcExecutor.java:207 | `log.info(errorMessage);` |
| 4 | infrastructure/framework/config/AutoMetaDataHandler.java:27 | `log.info("AutoMetaDataHandler constructor is deprecated");` |
| 5 | infrastructure/framework/config/MongoIndexAutoConfig.java:55 | `log.info("MongoDB未启用，跳过TTL索引创建");` |
| 6 | infrastructure/framework/config/MongoIndexAutoConfig.java:70 | `log.info("MongoDB TTL索引创建成功");` |
| 7 | infrastructure/framework/config/MongoIndexAutoConfig.java:179 | `log.info("创建索引 {} 成功", indexName);` |
| 8 | infrastructure/framework/config/MongoIndexAutoConfig.java:182 | `log.info("索引 {} 已存在，跳过创建", indexName);` |
| 9 | infrastructure/framework/config/MongoIndexAutoConfig.java:236 | `log.info("创建{}复合索引 {} 成功", unique ? "唯一" : "", indexName);` |
| 10 | infrastructure/framework/config/MongoIndexAutoConfig.java:238 | `log.info("复合索引 {} 已存在，跳过创建", indexName);` |
| 11 | infrastructure/framework/config/MongoIndexAutoConfig.java:291 | `log.info("索引 {} 已存在且配置正确", indexName);` |
| 12 | infrastructure/framework/config/MongoIndexAutoConfig.java:306 | `log.info("索引 {} 删除成功，将重新创建", indexName);` |
| 13 | infrastructure/framework/config/HttpRequestLogHandler.java:51 | `log.info("请求接口名【{}】,请求IP【{}】,请求接口：【{}】请求耗时：【{}】,请求入参【{}】",` |
| 14 | infrastructure/framework/message/TransformTaskDailyStatsProducer.java:64 | `log.info("生产任务每日统计消息开始，binding={}, statsCount={}",` |
| 15 | infrastructure/framework/message/TransformTaskDailyStatsProducer.java:72 | `log.info("生产任务每日统计消息成功，binding={}, statsCount={}",` |
| 16 | infrastructure/framework/message/TaskRuntimeDataProducer.java:93 | `log.info("发送【转换任务数据持久化】保存消息开始，binding={}, taskInstanceCount={}, taskLogCount={}, hasWorkflow={}, workflowInstanceId={}, ` |
| 17 | infrastructure/framework/message/TaskRuntimeDataProducer.java:106 | `log.info("发送【转换任务数据持久化】保存消息成功，binding={}, taskInstanceCount={}, taskLogCount={}, hasWorkflow={}, workflowInstanceId={}",` |
| 18 | infrastructure/framework/message/TransformTaskDailyStatsConsumer.java:55 | `log.info("消费任务每日统计消息开始，binding=transformTaskDailyStatsConsumer-in-0, statsCount={}",` |
| 19 | infrastructure/framework/message/TransformTaskDailyStatsConsumer.java:64 | `log.info("消费任务每日统计消息成功，binding=transformTaskDailyStatsConsumer-in-0, statsCount={}",` |
| 20 | infrastructure/framework/message/TaskRuntimeDataConsumer.java:46 | `log.info("taskRuntimeDataConsumer 已注册，等待消费任务运行数据消息");` |
| 21 | infrastructure/framework/message/TaskRuntimeDataConsumer.java:73 | `log.info("处理【转换任务数据持久化】保存消息开始，taskInstanceCount={}, taskLogCount={}, hasWorkflow={}, workflowInstanceId={}, nodeKey={}, ` |
| 22 | infrastructure/framework/message/TaskRuntimeDataConsumer.java:93 | `log.info("处理【转换任务数据持久化】保存消息成功，taskInstanceCount={}, taskLogCount={}",` |
| 23 | infrastructure/framework/workflow/WorkflowRuntimeProgressService.java:129 | `log.info("工作流节点记录结果同步 workflowInstanceId={}, nodeKey={}, taskInstanceId={}, status={}, matched={}, modified={}",` |
| 24 | infrastructure/framework/workflow/WorkflowRuntimeProgressService.java:147 | `log.info("工作流节点实例结果同步 workflowInstanceId={}, nodeKey={}, taskInstanceId={}, status={}, matched={}, modified={}",` |
| 25 | infrastructure/framework/workflow/WorkflowRuntimeProgressService.java:402 | `log.info("工作流任务节点实例状态推进跳过，节点状态已变更，workflowInstanceId={}, nodeKey={}, expectedStatus={}",` |
| 26 | infrastructure/framework/workflow/WorkflowRuntimeProgressService.java:406 | `log.info("工作流任务节点实例状态推进，workflowInstanceId={}, nodeKey={}, status={}, reason={}",` |
| 27 | infrastructure/framework/workflow/WorkflowRuntimeProgressService.java:449 | `log.info("工作流实例状态刷新，workflowInstanceId={}, status={}",` |
| 28 | infrastructure/framework/workflow/WorkflowTaskNodeExecutionService.java:68 | `log.info("工作流节点实例绑定任务实例 workflowInstanceId={}, nodeKey={}, taskInstanceId={}, matched={}, modified={}",` |
| 29 | infrastructure/framework/workflow/WorkflowRuntimeResolveService.java:252 | `log.info("工作流实例不存在，跳过工作流处理，按普通任务执行 workflowKey={}, businessKeyCode={}, businessKeyValue={}",` |
| 30 | infrastructure/framework/workflow/WorkflowRuntimeStoreService.java:62 | `log.info("工作流运行态持久化开始 workflowInstanceId={}, workflowKey={}, nodeKey={}, taskInstanceId={}, status={}",` |
| 31 | infrastructure/framework/workflow/WorkflowRuntimeStoreService.java:76 | `log.info("工作流运行态初始化完成 workflowInstanceId={}, currentNodeKey={}",` |
| 32 | infrastructure/framework/workflow/WorkflowRuntimeStoreService.java:133 | `log.info("工作流节点实例更新成功（重推）workflowInstanceId={}, nodeKey={}, taskInstanceId={}, status={}, matched={}, modified={}",` |
| 33 | infrastructure/framework/workflow/WorkflowRuntimeStoreService.java:142 | `log.info("工作流节点实例更新未命中（任务实例已不是当前执行）workflowInstanceId={}, nodeKey={}, taskInstanceId={}",` |
| 34 | infrastructure/framework/workflow/WorkflowRuntimeStoreService.java:249 | `log.info("工作流实例保存 workflowInstanceId={}, workflowKey={}, status={}, matched={}, modified={}",` |
| 35 | infrastructure/framework/workflow/WorkflowRuntimeStoreService.java:325 | `log.info("工作流节点实例批量保存 workflowInstanceId={}, count={}, matched={}, modified={}",` |
| 36 | infrastructure/framework/workflow/WorkflowRuntimeStoreService.java:344 | `log.info("工作流节点实例保存 workflowInstanceId={}, nodeKey={}, status={}, matched={}, modified={}",` |
| 37 | infrastructure/framework/workflow/WorkflowRuntimeStoreService.java:424 | `log.info("工作流节点记录保存 workflowInstanceId={}, nodeKey={}, taskInstanceId={}, status={}, matched={}, modified={}",` |
| 38 | infrastructure/framework/workflow/WorkflowRouteWarmUpRunner.java:35 | `log.info("工作流路由缓存预热：没有已启用的工作流定义，跳过预热");` |
| 39 | infrastructure/framework/workflow/WorkflowRouteWarmUpRunner.java:47 | `log.info("工作流路由缓存预热完成：成功 {} / 共 {} 个工作流", success, enabledWorkflows.size());` |
| 40 | infrastructure/framework/workflow/WorkflowRuntimeReconcileService.java:109 | `log.info("工作流补偿对账：发现 {} 个超时 RUNNING 节点，阈值={} 分钟", staleNodes.size(), TIMEOUT_MINUTES);` |
| 41 | infrastructure/framework/workflow/WorkflowRuntimeReconcileService.java:151 | `log.info("工作流补偿对账：节点任务实例已终态但节点仍 RUNNING，待批量推进 " +` |
| 42 | infrastructure/framework/workflow/WorkflowRuntimeReconcileService.java:190 | `log.info("工作流补偿对账完成：修正 {} / {} 个节点", reconciled, staleNodes.size());` |
| 43 | infrastructure/framework/workflow/WorkflowRuntimeReconcileService.java:230 | `log.info("工作流补偿对账：节点标记失败结果 workflowInstanceId={}, nodeKey={}, matched={}, modified={}",` |
| 44 | infrastructure/framework/executor/DataTransformFieldMappingExecutor.java:123 | `log.info("请求字段映射执行完成: taskId={}, taskName={}, executor={}, requestMappingId={}, fieldCount={}, bodyType={}, reEncrypt={}` |
| 45 | infrastructure/framework/executor/DataTransformFieldMappingExecutor.java:158 | `log.info("响应字段映射执行完成: taskId={}, taskName={}, executor={}, responseMappingId={}, fieldCount={}",` |
| 46 | infrastructure/framework/executor/DataTransformPassThroughExecutor.java:47 | `log.info("请求透传执行完成: taskId={}, taskName={}, executor={}, reEncrypt={}",` |
| 47 | infrastructure/framework/executor/DataTransformPassThroughExecutor.java:104 | `log.info("响应透传执行完成: taskId={}, taskName={}, executor={}",` |
| 48 | infrastructure/framework/filter/WorkflowTriggerResolveApiFilter.java:101 | `log.info("命中工作流路由，workflowKey={}, nodeKey={}, businessKeyCode={}, businessKeyValue={}, workflowInstanceId={}, routeDecis` |
| 49 | infrastructure/framework/filter/TransformTaskInstanceCreateApiFilter.java:103 | `log.info("开始构建任务实例列表，任务请求数量: {}", taskRpcInvocationList.size());` |
| 50 | infrastructure/framework/filter/TransformTaskInstanceCreateApiFilter.java:110 | `log.info("任务实例列表构建完成，任务实例数量: {}", transformTaskInstanceList.size());` |
| 51 | infrastructure/framework/filter/TransformTaskInstancePersistFilter.java:72 | `log.info("工作流运行态消息构建 workflowInstanceId={}, currentNodeKey={}, currentNodeInstanceId={}, taskInstanceId={}",` |
| 52 | infrastructure/framework/service/BatchTaskExecutionService.java:114 | `log.info("批次任务执行完成: 成功={}, 失败={}, 总耗时={}ms",` |
| 53 | infrastructure/framework/service/TaskRuntimeStoreService.java:109 | `log.info("开始关闭告警通知线程池...");` |
| 54 | infrastructure/framework/service/TaskRuntimeStoreService.java:121 | `log.info("告警通知线程池已成功关闭");` |
| 55 | infrastructure/framework/resolver/DataMappingRequestResolver.java:172 | `log.info("requestFields:{}", JsonUtils.getJson().toJsonPretty(requestFields));` |

合计：55 处（降级 54 处，例外保留 1 处）
