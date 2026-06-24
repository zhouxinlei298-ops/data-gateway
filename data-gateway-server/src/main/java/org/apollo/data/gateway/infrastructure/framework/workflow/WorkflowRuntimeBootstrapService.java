package org.apollo.data.gateway.infrastructure.framework.workflow;

import cn.hutool.core.util.IdUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.apollo.data.gateway.infrastructure.entity.mongo.TransformTaskInstanceDocument;
import org.apollo.data.gateway.infrastructure.entity.mongo.WorkflowNodeInstanceDocument;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowTaskNode;
import org.apollo.data.gateway.infrastructure.framework.entity.BatchTaskExecutionResult;
import org.apollo.data.gateway.infrastructure.framework.entity.TaskExecutionResult;
import org.apollo.data.gateway.infrastructure.framework.message.WorkflowRuntimeInitMessage;
import org.apollo.data.gateway.infrastructure.framework.message.WorkflowRuntimeInitProducer;
import org.apollo.gateway.common.enums.TaskStatusEnum;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * 工作流运行态消息分发服务：根据本次命中的工作流节点构建当前节点实例，并异步投递运行态持久化消息。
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
     * 构建本次请求对应的工作流节点实例并发送运行态持久化消息。
     * <p>消费端以 Mongo 中工作流实例是否存在为准：不存在则初始化工作流实例与节点实例，已存在则更新当前节点执行结果。</p>
     * <p>发送失败仅记录日志，不阻断主请求链路；消费端按工作流实例ID + 节点键保证幂等。</p>
     *
     * @param context         工作流运行期上下文
     * @param taskInstances   本次请求生成的转换任务实例
     * @param batchResult     批量任务执行结果，用于回填当前节点输出
     * @param localContextMap 请求上下文快照，随持久化消息传播到异步持久化链路
     */
    public void dispatchRuntimeMessageIfNecessary(WorkflowRuntimeContext context,
                                     List<TransformTaskInstanceDocument> taskInstances,
                                     BatchTaskExecutionResult batchResult,
                                     Map<String, Object> localContextMap) {
        if (context == null) {
            return;
        }
        WorkflowNodeInstanceDocument currentNodeInstance = buildCurrentNodeInstance(context, taskInstances, batchResult);
        if (currentNodeInstance == null) {
            return;
        }
        WorkflowRuntimeInitMessage message = new WorkflowRuntimeInitMessage()
                .setRuntimeContext(context)
                .setCurrentNodeInstance(currentNodeInstance)
                .setLocalContextMap(localContextMap);
        workflowRuntimeInitProducer.sendAsync(message)
                .subscribe(
                        unused -> {
                        },
                        e -> log.error("工作流运行态持久化消息发送失败，消费端按幂等去重即可 workflowInstanceId={}",
                                context.getWorkflowInstanceId(), e));
    }

    private WorkflowNodeInstanceDocument buildCurrentNodeInstance(WorkflowRuntimeContext workflowContext,
                                                                 List<TransformTaskInstanceDocument> taskInstances,
                                                                 BatchTaskExecutionResult batchResult) {
        WorkflowTaskNode currentNode = currentNode(workflowContext);
        if (workflowContext == null || currentNode == null || taskInstances == null) {
            return null;
        }
        return taskInstances.stream()
                .filter(instance -> isCurrentNodeTaskInstance(workflowContext, currentNode, instance))
                .min(Comparator.comparing(TransformTaskInstanceDocument::getId))
                .map(instance -> {
                    WorkflowNodeInstanceDocument nodeInstance = new WorkflowNodeInstanceDocument();
                    nodeInstance.setId(IdUtil.getSnowflakeNextId());
                    nodeInstance.setTenantId(instance.getTenantId());
                    nodeInstance.setWorkflowInstanceId(workflowContext.getWorkflowInstanceId());
                    nodeInstance.setNodeKey(currentNode.getNodeKey());
                    nodeInstance.setNodeName(currentNode.getNodeName());
                    nodeInstance.setNodeType(currentNode.getNodeType());
                    nodeInstance.setSourceModelCode(currentNode.getSourceModelCode());
                    nodeInstance.setSourceModelName(currentNode.getSourceModelName());
                    nodeInstance.setTaskId(instance.getTaskId());
                    nodeInstance.setTransformTaskInstanceIds(List.of(instance.getId()));
                    nodeInstance.setStatus(WorkflowRuntimeProgressService.NODE_STATUS_RUNNING);
                    nodeInstance.setFailStrategy(currentNode.getFailStrategy());
                    nodeInstance.setRetryPolicy(currentNode.getRetryPolicy());
                    nodeInstance.setTriggerMode(currentNode.getTriggerMode());
                    nodeInstance.setRecordKeyCode(currentNode.getRecordKeyCode());
                    nodeInstance.setRecordKeyName(currentNode.getRecordKeyName());
                    nodeInstance.setRecordKeyExpr(currentNode.getRecordKeyExpr());
                    nodeInstance.setRecordKeyValue(currentRecordKeyValue(workflowContext));
                    nodeInstance.setRepeatPolicy(currentNode.getRepeatPolicy());
                    nodeInstance.setCompletionPolicy(currentNode.getCompletionPolicy());
                    nodeInstance.setExpectedCountExpr(currentNode.getExpectedCountExpr());
                    nodeInstance.setCompletionSignalExpr(currentNode.getCompletionSignalExpr());
                    nodeInstance.setSort(currentNode.getSort());
                    if (TaskStatusEnum.SUCCESS.getCode().equals(instance.getStatus())) {
                        nodeInstance.setStatus(WorkflowRuntimeProgressService.NODE_STATUS_SUCCESS);
                    } else if (TaskStatusEnum.FAILED.getCode().equals(instance.getStatus())) {
                        nodeInstance.setStatus(WorkflowRuntimeProgressService.NODE_STATUS_FAILED);
                    }
                    nodeInstance.setInput(currentNodeInput(workflowContext));
                    applyCurrentNodeOutput(nodeInstance, instance, batchResult);
                    nodeInstance.setRetryCount(0);
                    nodeInstance.setStartedAt(LocalDateTime.now());
                    nodeInstance.setFinishedAt(LocalDateTime.now());
                    return nodeInstance;
                })
                .orElse(null);
    }

    private String currentRecordKeyValue(WorkflowRuntimeContext workflowContext) {
        WorkflowNodeInstanceDocument currentNodeInstance = workflowContext.getCurrentNodeInstance();
        return currentNodeInstance == null ? null : currentNodeInstance.getRecordKeyValue();
    }

    private Map<String, Object> currentNodeInput(WorkflowRuntimeContext workflowContext) {
        if (workflowContext.getCurrentRequestData() != null) {
            return workflowContext.getCurrentRequestData();
        }
        return workflowContext.getContextData();
    }

    private WorkflowTaskNode currentNode(WorkflowRuntimeContext workflowContext) {
        if (workflowContext == null) {
            return null;
        }
        return workflowContext.getCurrentNode() == null
                ? workflowContext.getTriggerNode()
                : workflowContext.getCurrentNode();
    }

    private boolean isCurrentNodeTaskInstance(WorkflowRuntimeContext workflowContext,
                                              WorkflowTaskNode currentNode,
                                              TransformTaskInstanceDocument instance) {
        WorkflowNodeInstanceDocument currentNodeInstance = workflowContext.getCurrentNodeInstance();
        if (currentNodeInstance != null
                && StringUtils.isNotBlank(currentNodeInstance.getTaskId())
                && currentNodeInstance.getTaskId().equals(instance.getTaskId())) {
            return true;
        }
        return currentNode.getSourceModelCode().equals(instance.getSourceModelCode());
    }

    private void applyCurrentNodeOutput(WorkflowNodeInstanceDocument nodeInstance,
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
