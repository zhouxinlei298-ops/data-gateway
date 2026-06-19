package org.apollo.data.gateway.infrastructure.framework.workflow;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 工作流触发结果，重复触发短路响应使用。
 *
 * @author zhouxinlei
 * @since 2026-06-19
 */
@Getter
@AllArgsConstructor
public class WorkflowTriggerResult {

    private final String workflowInstanceId;
    private final String businessKeyCode;
    private final String businessKeyValue;
    private final String businessObjectName;
    private final String status;
    private final boolean duplicate;
}
