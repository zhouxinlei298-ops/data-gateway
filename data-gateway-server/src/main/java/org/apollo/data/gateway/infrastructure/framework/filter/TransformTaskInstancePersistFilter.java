package org.apollo.data.gateway.infrastructure.framework.filter;

import cn.hutool.core.util.IdUtil;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.infrastructure.entity.mongo.TransformTaskInstanceDocument;
import org.apollo.data.gateway.infrastructure.entity.mongo.TransformTaskLogDocument;
import org.apollo.data.gateway.infrastructure.entity.mongo.WorkflowNodeInstanceDocument;
import org.apollo.data.gateway.infrastructure.framework.chain.ApiFilterChain;
import org.apollo.data.gateway.infrastructure.framework.constant.GatewayConstant;
import org.apollo.data.gateway.infrastructure.framework.context.ReactorRequestContextHolder;
import org.apollo.data.gateway.infrastructure.framework.entity.BatchTaskExecutionResult;
import org.apollo.data.gateway.infrastructure.framework.entity.TaskExecutionResult;
import org.apollo.data.gateway.infrastructure.framework.enums.SortedApiEnum;
import org.apollo.data.gateway.infrastructure.framework.message.TaskRuntimeDataProducer;
import org.apollo.data.gateway.infrastructure.framework.message.WorkflowRuntimeInitMessage;
import org.apollo.data.gateway.infrastructure.framework.message.WorkflowRuntimeInitProducer;
import org.apollo.data.gateway.infrastructure.framework.web.ServerApiDataExchange;
import org.apollo.data.gateway.infrastructure.framework.workflow.WorkflowIdempotentService;
import org.apollo.data.gateway.infrastructure.framework.workflow.WorkflowRuntimeContext;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.Ordered;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * 数据转换任务实例持久化过滤器，链路中第七个执行的过滤器，负责通过消息队列异步持久化运行时数据（任务实例和日志）。
 * <p>
 * 本过滤器从 TransformTaskInstanceRpcApiFilter 中拆分而来，遵循单一职责原则，专注于运行时数据的持久化。
 * 主要完成以下工作：
 * <ul>
 *   <li>从 ServerApiDataExchange 上下文中获取任务实例列表（TransformTaskInstanceDocument）和任务日志列表（TransformTaskLogDocument）</li>
 *   <li>通过 {@link org.apollo.data.gateway.infrastructure.framework.message.TaskRuntimeDataProducer} 将数据异步投递到 RabbitMQ 消息队列</li>
 *   <li>消息发送采用 fire-and-forget 模式，发送失败仅记录日志不影响主请求链路的响应返回</li>
 * </ul>
 * <p>
 * 设计意图：将持久化操作从主请求链路中剥离，通过消息队列异步化，避免 MongoDB 写入延迟影响接口响应时间。
 * 执行顺序位于 RPC 执行之后、响应处理之前，确保持久化失败不会阻断响应数据的返回。
 *
 * @author zhouxinlei
 * @since 2026-04-17
 */
@Slf4j
@Component
public class TransformTaskInstancePersistFilter implements ApiFilter, Ordered {

    @Autowired
    private TaskRuntimeDataProducer taskRuntimeDataProducer;
    @Autowired
    private WorkflowRuntimeInitProducer workflowRuntimeInitProducer;
    @Autowired
    private WorkflowIdempotentService workflowIdempotentService;

    /**
     * 执行过滤器核心逻辑：从上下文中获取任务实例和任务日志，通过消息队列异步投递到后端进行持久化。
     * <p>
     * 持久化操作采用异步非阻塞模式，发送失败仅记录错误日志，不会阻断过滤器链的执行。
     *
     * @param exchange 服务端API数据交换上下文，包含任务实例列表和任务日志列表
     * @param chain    过滤器链，用于继续执行后续过滤器
     * @return {@link Mono}&lt;Object&gt; 异步执行结果，由下游过滤器链决定最终返回值
     */
    @Override
    public Mono<Object> filter(ServerApiDataExchange exchange, ApiFilterChain chain) {
        return Mono.deferContextual(contextView -> {
            WorkflowRuntimeContext workflowContext = exchange.getAttribute(GatewayConstant.GATEWAY_WORKFLOW_RUNTIME_CONTEXT);
            List<TransformTaskInstanceDocument> taskInstances = exchange.getAttribute(GatewayConstant.GATEWAY_CURRENT_TRANSFORM_TASK_INSTANCE_LIST);
            List<TransformTaskLogDocument> taskLogs = exchange.getAttribute(GatewayConstant.GATEWAY_CURRENT_TASK_LOG_LIST);
            BatchTaskExecutionResult batchResult = exchange.getAttribute(GatewayConstant.GATEWAY_CURRENT_CLIENT_RESPONSE_ATTR);
            Map<String, Object> localContextMap = ReactorRequestContextHolder.getContextMap(contextView);

            taskRuntimeDataProducer.sendAsync(taskInstances, taskLogs, localContextMap)
                    .subscribe(
                            unused -> {
                            },
                            e -> log.error("运行时数据消息发送失败，不影响响应返回", e));
            if (workflowContext != null && workflowContext.isNewInstance()) {
                WorkflowNodeInstanceDocument triggerNodeInstance = buildTriggerNodeInstance(workflowContext, taskInstances, batchResult);
                WorkflowRuntimeInitMessage message = new WorkflowRuntimeInitMessage()
                        .setRuntimeContext(workflowContext)
                        .setTriggerNodeInstance(triggerNodeInstance)
                        .setLocalContextMap(localContextMap);
                try {
                    workflowRuntimeInitProducer.send(message);
                    // 消息发送成功 = 实例已通过 MQ 异步持久化，幂等锁使命完成，立即释放
                    releaseWorkflowIdempotentLock(workflowContext);
                } catch (Exception e) {
                    releaseWorkflowIdempotentLock(workflowContext);
                    log.error("工作流运行态初始化消息发送失败，已释放幂等锁", e);
                    return Mono.error(e);
                }
            }
            return chain.filter(exchange);
        });
    }

    private void releaseWorkflowIdempotentLock(WorkflowRuntimeContext workflowContext) {
        if (workflowContext == null || workflowContext.getIdempotentRedisKey() == null) {
            return;
        }
        workflowIdempotentService.release(workflowContext.getIdempotentRedisKey());
        workflowContext.setIdempotentRedisKey(null);
    }

    private WorkflowNodeInstanceDocument buildTriggerNodeInstance(WorkflowRuntimeContext workflowContext,
                                                                  List<TransformTaskInstanceDocument> taskInstances,
                                                                  BatchTaskExecutionResult batchResult) {
        if (workflowContext == null || workflowContext.getCurrentNode() == null || taskInstances == null) {
            return null;
        }
        return taskInstances.stream()
                .filter(instance -> workflowContext.getCurrentNode().getSourceModelCode().equals(instance.getSourceModelCode()))
                .min(Comparator.comparing(TransformTaskInstanceDocument::getId))
                .map(instance -> {
                    WorkflowNodeInstanceDocument nodeInstance = new WorkflowNodeInstanceDocument();
                    nodeInstance.setId(IdUtil.getSnowflakeNextId());
                    nodeInstance.setTenantId(instance.getTenantId());
                    nodeInstance.setWorkflowInstanceId(workflowContext.getWorkflowInstanceId());
                    nodeInstance.setNodeKey(workflowContext.getCurrentNode().getNodeKey());
                    nodeInstance.setNodeName(workflowContext.getCurrentNode().getNodeName());
                    nodeInstance.setNodeType(workflowContext.getCurrentNode().getNodeType());
                    nodeInstance.setSourceModelCode(workflowContext.getCurrentNode().getSourceModelCode());
                    nodeInstance.setSourceModelName(workflowContext.getCurrentNode().getSourceModelName());
                    nodeInstance.setTaskId(instance.getTaskId());
                    nodeInstance.setTransformTaskInstanceId(instance.getId());
                    nodeInstance.setStatus("RUNNING");
                    nodeInstance.setFailStrategy(workflowContext.getCurrentNode().getFailStrategy());
                    nodeInstance.setRetryPolicy(workflowContext.getCurrentNode().getRetryPolicy());
                    if (Integer.valueOf(3).equals(instance.getStatus())) {
                        nodeInstance.setStatus("SUCCESS");
                    } else if (Integer.valueOf(4).equals(instance.getStatus())) {
                        nodeInstance.setStatus("FAILED");
                    }
                    nodeInstance.setInput(workflowContext.getContextData());
                    applyTriggerNodeOutput(nodeInstance, instance, batchResult);
                    nodeInstance.setRetryCount(0);
                    nodeInstance.setStartedAt(LocalDateTime.now());
                    nodeInstance.setFinishedAt(LocalDateTime.now());
                    return nodeInstance;
                })
                .orElse(null);
    }

    private void applyTriggerNodeOutput(WorkflowNodeInstanceDocument nodeInstance,
                                        TransformTaskInstanceDocument instance,
                                        BatchTaskExecutionResult batchResult) {
        if (batchResult == null || batchResult.results() == null) {
            return;
        }
        TaskExecutionResult result = batchResult.results().get(instance.getTaskId());
        if (result == null) {
            return;
        }
        nodeInstance.setOutput(normalizeOutput(result.data()));
        if (!result.success()) {
            nodeInstance.setErrorCode(result.errorCode());
            nodeInstance.setErrorMessage(result.errorMessage());
        }
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> normalizeOutput(Object data) {
        if (data instanceof Map<?, ?> map) {
            return (Map<String, Object>) map;
        }
        if (data == null) {
            return Map.of();
        }
        return Map.of("data", data);
    }

    /**
     * 获取过滤器的执行顺序。
     * <p>
     * 返回 {@link SortedApiEnum#TRANSFORM_TASK_INSTANCE_PERSIST_FILTER} 对应的排序值，
     * 确保本过滤器在过滤器链中按第七个顺序执行，位于 RPC 执行之后、响应处理之前。
     *
     * @return 过滤器的排序值
     */
    @Override
    public int getOrder() {
        return SortedApiEnum.TRANSFORM_TASK_INSTANCE_PERSIST_FILTER.getOrder();
    }
}
