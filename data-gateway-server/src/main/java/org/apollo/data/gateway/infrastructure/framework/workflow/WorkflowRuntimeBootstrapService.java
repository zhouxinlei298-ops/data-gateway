package org.apollo.data.gateway.infrastructure.framework.workflow;

import cn.hutool.core.util.IdUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.infrastructure.entity.mongo.TransformTaskInstanceDocument;
import org.apollo.data.gateway.infrastructure.entity.mongo.WorkflowNodeInstanceDocument;
import org.apollo.data.gateway.infrastructure.framework.entity.BatchTaskExecutionResult;
import org.apollo.data.gateway.infrastructure.framework.entity.TaskExecutionResult;
import org.apollo.data.gateway.infrastructure.framework.message.WorkflowRuntimeInitMessage;
import org.apollo.data.gateway.infrastructure.framework.message.WorkflowRuntimeInitProducer;
import org.apollo.gateway.common.enums.TaskStatusEnum;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * 工作流运行态引导服务：负责 START 节点首触发时构建触发节点实例、投递运行态初始化消息，并在完成后释放短期幂等锁。
 *
 * @author zhouxinlei
 * @since 2026-06-22
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class WorkflowRuntimeBootstrapService {

    private final WorkflowRuntimeInitProducer workflowRuntimeInitProducer;
    private final WorkflowIdempotentService workflowIdempotentService;

    /**
     * 仅当当前请求新建了工作流实例时，构建触发节点实例并发送运行态初始化消息，随后释放幂等锁。
     * <p>消息发送失败时仍会释放幂等锁并抛出异常，由上层响应式链路转为错误响应。</p>
     *
     * @param context         工作流运行期上下文
     * @param taskInstances   本次请求生成的转换任务实例
     * @param batchResult     批量任务执行结果，用于回填触发节点输出
     * @param localContextMap 请求上下文快照，随初始化消息传播到异步持久化链路
     */
    public void bootstrapIfStartNode(WorkflowRuntimeContext context,
                                     List<TransformTaskInstanceDocument> taskInstances,
                                     BatchTaskExecutionResult batchResult,
                                     Map<String, Object> localContextMap) {
        if (context == null || !context.isNewInstance()) {
            return;
        }
        WorkflowNodeInstanceDocument triggerNodeInstance = buildTriggerNodeInstance(context, taskInstances, batchResult);
        WorkflowRuntimeInitMessage message = new WorkflowRuntimeInitMessage()
                .setRuntimeContext(context)
                .setTriggerNodeInstance(triggerNodeInstance)
                .setLocalContextMap(localContextMap);
        try {
            workflowRuntimeInitProducer.send(message);
            // 消息发送成功 = 实例已通过 MQ 异步持久化，幂等锁使命完成，立即释放
            workflowIdempotentService.releaseHeldLock(context);
        } catch (Exception e) {
            // 消息发送失败也要释放锁，避免 TTL 内同业务键无法重试
            workflowIdempotentService.releaseHeldLock(context);
            log.error("工作流运行态初始化消息发送失败，已释放幂等锁 workflowInstanceId={}",
                    context.getWorkflowInstanceId(), e);
            throw e;
        }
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
                    nodeInstance.setStatus(WorkflowRuntimeProgressService.NODE_STATUS_RUNNING);
                    nodeInstance.setFailStrategy(workflowContext.getCurrentNode().getFailStrategy());
                    nodeInstance.setRetryPolicy(workflowContext.getCurrentNode().getRetryPolicy());
                    if (TaskStatusEnum.SUCCESS.getCode().equals(instance.getStatus())) {
                        nodeInstance.setStatus(WorkflowRuntimeProgressService.NODE_STATUS_SUCCESS);
                    } else if (TaskStatusEnum.FAILED.getCode().equals(instance.getStatus())) {
                        nodeInstance.setStatus(WorkflowRuntimeProgressService.NODE_STATUS_FAILED);
                    }
                    nodeInstance.setInput(workflowContext.getContextData());
                    applyTriggerNodeOutput(nodeInstance, instance, batchResult);
                    nodeInstance.setRetryCount(0);
                    nodeInstance.setStartedAt(java.time.LocalDateTime.now());
                    nodeInstance.setFinishedAt(java.time.LocalDateTime.now());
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
}
