package org.apollo.data.gateway.infrastructure.framework.workflow;

import lombok.Getter;

/**
 * 工作流运行期路由决策。
 *
 * @author zhouxinlei
 * @since 2026-06-23
 */
@Getter
public enum WorkflowRouteDecision {

    /**
     * 工作流实例已存在，允许请求继续走普通任务链路。
     */
    WORKFLOW_INSTANCE_EXISTS("工作流实例已存在，不允许重复触发开始节点"),

    /**
     * 短期幂等锁被并发请求抢占，需要阻断当前链路。
     */
    SHORT_TERM_LOCK_CONFLICT("短期幂等锁已被其他请求抢占，请勿重复提交"),

    /**
     * 当前工作流任务节点已完成，允许请求继续走普通任务链路。
     */
    WORKFLOW_NODE_SUCCESS("工作流任务节点已完成，请勿重复提交");

    private final String reason;

    WorkflowRouteDecision(String reason) {
        this.reason = reason;
    }

    public boolean isBlocking() {
        return this == SHORT_TERM_LOCK_CONFLICT;
    }
}
