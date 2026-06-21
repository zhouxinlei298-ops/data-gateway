package org.apollo.data.gateway.infrastructure.framework.workflow;

/**
 * 工作流触发结果，重复触发短路响应使用。
 *
 * @author zhouxinlei
 * @since 2026-06-19
 */
public record WorkflowTriggerResult(String workflowInstanceId,
                                    String businessKeyCode,
                                    String businessKeyValue,
                                    String businessObjectName,
                                    String status, boolean duplicate) {

}
