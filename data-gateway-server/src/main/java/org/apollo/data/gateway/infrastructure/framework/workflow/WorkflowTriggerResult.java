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
                                    String duplicateReason,
                                    WorkflowRouteDecision decision) {

    public static final String REASON_SHORT_TERM_LOCK_CONFLICT = WorkflowRouteDecision.SHORT_TERM_LOCK_CONFLICT.getReason();
    public static final String REASON_WORKFLOW_INSTANCE_EXISTS = WorkflowRouteDecision.WORKFLOW_INSTANCE_EXISTS.getReason();
    public static final String REASON_WORKFLOW_NODE_SUCCESS = WorkflowRouteDecision.WORKFLOW_NODE_SUCCESS.getReason();

    public WorkflowTriggerResult(String workflowInstanceId,
                                 String businessKeyCode,
                                 String businessKeyValue,
                                 String businessObjectName,
                                 String status,
                                 boolean duplicate) {
        this(workflowInstanceId, businessKeyCode, businessKeyValue, businessObjectName,
                status, duplicate, null, null, null, null);
    }

    public static WorkflowTriggerResult duplicate(WorkflowRuntimeContext context,
                                                  String status,
                                                  WorkflowRouteDecision decision) {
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
                decision.getReason(),
                decision);
    }

}
