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
import org.apollo.gateway.common.enums.TaskStatusEnum;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

/**
 * 工作流运行态构建服务：根据本次命中的工作流节点构建当前节点实例，供调用方随任务持久化消息一起异步投递。
 *
 * @author zhouxinlei
 * @since 2026-06-22
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class WorkflowRuntimeBootstrapService {

    /**
     * 构建本次请求命中的工作流当前节点实例，携带本次同步执行的状态与异常。
     * <p>非工作流请求或未命中节点时返回 {@code null}；调用方将返回值随任务持久化消息一起异步投递，
     * 消费端据此 upsert 节点实例与记录。</p>
     *
     * @param workflowContext 工作流运行期上下文
     * @param taskInstances   本次请求生成的转换任务实例
     * @param batchResult     批量任务执行结果，用于回填当前节点异常
     * @return 当前节点实例；非工作流请求或未匹配任务实例时返回 {@code null}
     */
    public WorkflowNodeInstanceDocument buildCurrentNodeInstance(WorkflowRuntimeContext workflowContext,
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
                    nodeInstance.setId(currentNodeInstanceId(workflowContext));
                    nodeInstance.setTenantId(instance.getTenantId());
                    nodeInstance.setWorkflowInstanceId(workflowContext.getWorkflowInstanceId());
                    nodeInstance.setNodeKey(currentNode.getNodeKey());
                    nodeInstance.setNodeName(currentNode.getNodeName());
                    nodeInstance.setNodeType(currentNode.getNodeType());
                    nodeInstance.setSourceModelCode(currentNode.getSourceModelCode());
                    nodeInstance.setSourceModelName(currentNode.getSourceModelName());
                    nodeInstance.setTaskId(instance.getTaskId());
                    nodeInstance.setCurrentTaskInstanceId(instance.getId());
                    nodeInstance.setStatus(WorkflowRuntimeProgressService.NODE_STATUS_RUNNING);
                    nodeInstance.setFailStrategy(currentNode.getFailStrategy());
                    nodeInstance.setRetryPolicy(currentNode.getRetryPolicy());
                    nodeInstance.setSort(currentNode.getSort());
                    if (TaskStatusEnum.SUCCESS.getCode().equals(instance.getStatus())) {
                        nodeInstance.setStatus(WorkflowRuntimeProgressService.NODE_STATUS_SUCCESS);
                    } else if (TaskStatusEnum.FAILED.getCode().equals(instance.getStatus())) {
                        nodeInstance.setStatus(WorkflowRuntimeProgressService.NODE_STATUS_FAILED);
                    }
                    applyCurrentNodeResult(nodeInstance, instance, batchResult);
                    nodeInstance.setRetryCount(0);
                    nodeInstance.setStartedAt(LocalDateTime.now());
                    nodeInstance.setFinishedAt(LocalDateTime.now());
                    return nodeInstance;
                })
                .orElse(null);
    }

    private Long currentNodeInstanceId(WorkflowRuntimeContext workflowContext) {
        WorkflowNodeInstanceDocument currentNodeInstance = workflowContext.getCurrentNodeInstance();
        return currentNodeInstance == null || currentNodeInstance.getId() == null
                ? IdUtil.getSnowflakeNextId()
                : currentNodeInstance.getId();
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

    private void applyCurrentNodeResult(WorkflowNodeInstanceDocument nodeInstance,
                                        TransformTaskInstanceDocument instance,
                                        BatchTaskExecutionResult batchResult) {
        if (batchResult == null || batchResult.results() == null) {
            return;
        }
        TaskExecutionResult result = batchResult.results().get(instance.getTaskId());
        if (result == null) {
            return;
        }
        if (!result.success()) {
            nodeInstance.setErrorCode(result.errorCode());
            nodeInstance.setErrorMessage(result.errorMessage());
        }
    }
}
