package org.apollo.data.gateway.infrastructure.framework.workflow;

import cn.hutool.core.util.IdUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.apollo.data.gateway.infrastructure.entity.mongo.TransformTaskInstanceDocument;
import org.apollo.data.gateway.infrastructure.entity.mongo.WorkflowNodeInstanceDocument;
import org.apollo.data.gateway.infrastructure.framework.entity.BatchTaskExecutionResult;
import org.apollo.data.gateway.infrastructure.framework.entity.TaskExecutionResult;
import org.apollo.data.gateway.infrastructure.framework.enums.WorkflowNodeTypeEnum;
import org.apollo.data.gateway.infrastructure.framework.message.WorkflowRuntimeInitMessage;
import org.apollo.data.gateway.infrastructure.framework.message.WorkflowRuntimeInitProducer;
import org.apollo.gateway.common.enums.TaskStatusEnum;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * 工作流运行态引导服务：START 节点首触发时构建触发节点实例，并异步投递运行态初始化消息。
 * <p>消息发送采用 fire-and-forget 模式：生产端不关心是否发送成功，消费端按业务标识保证幂等去重；
 * 短期幂等锁的释放统一由 {@code WorkflowTriggerResolveApiFilter.doFinally} 兜底完成。</p>
 *
 * @author zhouxinlei
 * @since 2026-06-22
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class WorkflowRuntimeBootstrapService {

    private final WorkflowRuntimeInitProducer workflowRuntimeInitProducer;

    /**
     * 新实例首次触发时创建运行态；已有 START 节点失败重推时更新对应节点执行结果。
     * <p>发送失败仅记录日志，不阻断主请求链路；消费端按工作流实例ID + 节点键保证幂等。</p>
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
        if (context == null || !shouldSendRuntimeMessage(context)) {
            return;
        }
        WorkflowNodeInstanceDocument triggerNodeInstance = buildTriggerNodeInstance(context, taskInstances, batchResult);
        WorkflowRuntimeInitMessage message = new WorkflowRuntimeInitMessage()
                .setRuntimeContext(context)
                .setTriggerNodeInstance(triggerNodeInstance)
                .setLocalContextMap(localContextMap);
        workflowRuntimeInitProducer.sendAsync(message)
                .subscribe(
                        unused -> {
                        },
                        e -> log.error("工作流运行态初始化消息发送失败，消费端按幂等去重即可 workflowInstanceId={}",
                                context.getWorkflowInstanceId(), e));
    }

    private boolean shouldSendRuntimeMessage(WorkflowRuntimeContext context) {
        if (context.isNewInstance()) {
            return true;
        }
        return context.getCurrentNodeInstance() != null
                && context.getCurrentNode() != null
                && WorkflowNodeTypeEnum.START.getCode().equals(context.getCurrentNode().getNodeType());
    }

    private WorkflowNodeInstanceDocument buildTriggerNodeInstance(WorkflowRuntimeContext workflowContext,
                                                                  List<TransformTaskInstanceDocument> taskInstances,
                                                                  BatchTaskExecutionResult batchResult) {
        if (workflowContext == null || workflowContext.getCurrentNode() == null || taskInstances == null) {
            return null;
        }
        return taskInstances.stream()
                .filter(instance -> isCurrentNodeTaskInstance(workflowContext, instance))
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
                    nodeInstance.setTransformTaskInstanceIds(List.of(instance.getId()));
                    nodeInstance.setStatus(WorkflowRuntimeProgressService.NODE_STATUS_RUNNING);
                    nodeInstance.setFailStrategy(workflowContext.getCurrentNode().getFailStrategy());
                    nodeInstance.setRetryPolicy(workflowContext.getCurrentNode().getRetryPolicy());
                    nodeInstance.setSort(workflowContext.getCurrentNode().getSort());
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

    private boolean isCurrentNodeTaskInstance(WorkflowRuntimeContext workflowContext,
                                              TransformTaskInstanceDocument instance) {
        WorkflowNodeInstanceDocument currentNodeInstance = workflowContext.getCurrentNodeInstance();
        if (currentNodeInstance != null
                && StringUtils.isNotBlank(currentNodeInstance.getTaskId())
                && currentNodeInstance.getTaskId().equals(instance.getTaskId())) {
            return true;
        }
        return workflowContext.getCurrentNode().getSourceModelCode().equals(instance.getSourceModelCode());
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
