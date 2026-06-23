package org.apollo.data.gateway.infrastructure.framework.message;

/**
 * Spring Cloud Stream binding 常量定义
 * <p>
 * 集中管理消息通道名称，与 application.yaml 中 spring.cloud.stream.bindings 配置对应。
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-10
 */
public final class TaskRuntimeDataStreamBindings {

    /**
     * 转换任务运行数据输出通道（任务实例 + 任务日志 → MongoDB 持久化）
     */
    public static final String TASK_RUNTIME_DATA_OUT = "taskRuntimeData-out-0";

    /**
     * 转换任务每日统计输出通道（统计数据 → MySQL upsert）
     */
    public static final String TRANSFORM_TASK_DAILY_STATS_OUT = "transformTaskDailyStats-out-0";

    /**
     * 工作流运行态持久化输出通道（工作流实例 + 节点实例 → MongoDB upsert）
     */
    public static final String WORKFLOW_RUNTIME_INIT_OUT = "workflowRuntimeInit-out-0";

    private TaskRuntimeDataStreamBindings() {
    }
}
