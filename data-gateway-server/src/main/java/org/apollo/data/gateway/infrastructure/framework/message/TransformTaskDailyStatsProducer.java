package org.apollo.data.gateway.infrastructure.framework.message;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.infrastructure.entity.task.TransformTaskDailyStats;
import org.springframework.cloud.stream.function.StreamBridge;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 转换任务每日统计消息生产者
 * <p>
 * 负责将任务每日统计数据（成功次数、失败次数、耗时等）通过 Spring Cloud Stream（RabbitMQ）异步投递，
 * 由 {@link TransformTaskDailyStatsConsumer} 消费后 upsert 到 MySQL 的 sys_transform_task_daily_stats 表。
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-10
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class TransformTaskDailyStatsProducer {

    /**
     * Spring Cloud Stream 桥接器，用于向 binding 发送消息
     */
    private final StreamBridge streamBridge;

    private static int size(List<?> list) {
        return list == null ? 0 : list.size();
    }

    /**
     * 异步发送每日统计数据，在 boundedElastic 调度器上执行发送操作
     *
     * @param statsList       每日统计实体列表
     * @param localContextMap 请求上下文信息（租户ID等），不能为 null
     * @return {@link Mono}，发送完成时_complete_，发送失败时_onError_
     */
    public Mono<Void> sendAsync(List<TransformTaskDailyStats> statsList,
                                Map<String, Object> localContextMap) {
        // 已知使用默认 boundedElastic 池，属非热点链路，暂不动（见方案 4.2.4，性能优化 T5 范围界定）
        return Mono.fromRunnable(() -> send(statsList, localContextMap))
                .subscribeOn(Schedulers.boundedElastic())
                .then();
    }

    /**
     * 同步发送每日统计数据到消息队列
     *
     * @param statsList       每日统计实体列表
     * @param localContextMap 请求上下文信息（租户ID等），为 null 时使用空 Map
     */
    public void send(List<TransformTaskDailyStats> statsList,
                     Map<String, Object> localContextMap) {
        TransformTaskDailyStatsMessage message = new TransformTaskDailyStatsMessage()
                .setStatsList(statsList)
                .setLocalContextMap(localContextMap == null ? new HashMap<>() : localContextMap);
        log.debug("生产任务每日统计消息开始，binding={}, statsCount={}",
                TaskRuntimeDataStreamBindings.TRANSFORM_TASK_DAILY_STATS_OUT,
                size(statsList));
        try {
            boolean sent = streamBridge.send(TaskRuntimeDataStreamBindings.TRANSFORM_TASK_DAILY_STATS_OUT, message);
            if (!sent) {
                throw new IllegalStateException("任务每日统计消息发送失败");
            }
            log.debug("生产任务每日统计消息成功，binding={}, statsCount={}",
                    TaskRuntimeDataStreamBindings.TRANSFORM_TASK_DAILY_STATS_OUT,
                    size(statsList));
        } catch (Exception e) {
            log.error("生产任务每日统计消息失败，binding={}, statsCount={}",
                    TaskRuntimeDataStreamBindings.TRANSFORM_TASK_DAILY_STATS_OUT,
                    size(statsList),
                    e);
            throw e;
        }
    }
}
