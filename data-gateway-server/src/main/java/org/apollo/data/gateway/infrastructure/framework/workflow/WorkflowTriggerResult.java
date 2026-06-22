package org.apollo.data.gateway.infrastructure.framework.workflow;

import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowTaskNode;

/**
 * 工作流触发结果，用于向过滤器统一表达重复请求和幂等冲突。
 *
 * @author zhouxinlei
 * @since 2026-06-19
 */
public record WorkflowTriggerResult(String workflowInstanceId,
                                    String businessKeyCode,
                                    String businessKeyValue,
                                    String businessObjectName,
                                    String status,
                                    boolean duplicate,
                                    String sourceModelCode,
                                    String sourceModelName,
                                    String duplicateReason) {

    public static final String REASON_SHORT_TERM_LOCK_CONFLICT = "短期幂等锁已被其他请求抢占，请勿重复提交";
    public static final String REASON_WORKFLOW_INSTANCE_EXISTS = "工作流实例已存在，不允许重复触发开始节点";
    public static final String REASON_WORKFLOW_NODE_SUCCESS = "工作流任务节点已完成，请勿重复提交";

    public WorkflowTriggerResult(String workflowInstanceId,
                                 String businessKeyCode,
                                 String businessKeyValue,
                                 String businessObjectName,
                                 String status,
                                 boolean duplicate) {
        this(workflowInstanceId, businessKeyCode, businessKeyValue, businessObjectName,
                status, duplicate, null, null, null);
    }

    public static WorkflowTriggerResult duplicate(WorkflowRuntimeContext context, String status, String reason) {
        WorkflowTaskNode currentNode = context.getCurrentNode();
        return new WorkflowTriggerResult(
                context.getWorkflowInstanceId(),
                context.getBusinessKeyCode(),
                context.getBusinessKeyValue(),
                context.getBusinessObjectName(),
                status,
                true,
                currentNode == null ? null : currentNode.getSourceModelCode(),
                currentNode == null ? null : currentNode.getSourceModelName(),
                reason);
    }

}
