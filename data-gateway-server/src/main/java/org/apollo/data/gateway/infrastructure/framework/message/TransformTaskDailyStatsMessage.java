package org.apollo.data.gateway.infrastructure.framework.message;

import lombok.Data;
import lombok.experimental.Accessors;
import org.apollo.data.gateway.infrastructure.entity.task.TransformTaskDailyStats;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 转换任务每日统计消息载体
 * <p>
 * 封装需要通过 RabbitMQ 异步传递的每日统计数据和请求上下文信息，
 * 由 {@link TransformTaskDailyStatsProducer} 发送、{@link TransformTaskDailyStatsConsumer} 消费。
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-10
 */
@Data
@Accessors(chain = true)
public class TransformTaskDailyStatsMessage {

    /**
     * 每日统计实体列表
     */
    private List<TransformTaskDailyStats> statsList;

    /**
     * 请求上下文信息（包含租户ID等），用于在消费端恢复上下文
     */
    private Map<String, Object> localContextMap = new HashMap<>();
}
