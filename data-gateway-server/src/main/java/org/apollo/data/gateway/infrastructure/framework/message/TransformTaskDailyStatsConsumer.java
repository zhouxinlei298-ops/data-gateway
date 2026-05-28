package org.apollo.data.gateway.infrastructure.framework.message;

import com.github.sparkzxl.core.context.RequestLocalContextHolder;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.infrastructure.entity.task.TransformTaskDailyStats;
import org.apollo.data.gateway.infrastructure.mapper.TransformTaskDailyStatsMapper;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class TransformTaskDailyStatsConsumer {

    private final TransformTaskDailyStatsMapper statsMapper;

    @RabbitListener(queues = TaskRuntimeDataRabbitConfig.DAILY_STATS_QUEUE)
    public void consume(TransformTaskDailyStatsMessage message) {
        List<TransformTaskDailyStats> statsList = message.getStatsList();
        log.info("消费任务每日统计消息开始，queue={}, statsCount={}",
                TaskRuntimeDataRabbitConfig.DAILY_STATS_QUEUE,
                size(statsList));
        RequestLocalContextHolder.setLocalMap(message.getLocalContextMap());
        try {
            if (statsList != null) {
                for (TransformTaskDailyStats stats : statsList) {
                    statsMapper.upsertDailyStats(stats);
                }
            }
            log.info("消费任务每日统计消息成功，queue={}, statsCount={}",
                    TaskRuntimeDataRabbitConfig.DAILY_STATS_QUEUE,
                    size(statsList));
        } catch (Exception e) {
            log.error("消费任务每日统计消息失败，达到最大重试次数后将进入死信队列，queue={}, statsCount={}",
                    TaskRuntimeDataRabbitConfig.DAILY_STATS_QUEUE,
                    size(statsList),
                    e);
            throw new IllegalStateException("任务每日统计写入失败", e);
        } finally {
            RequestLocalContextHolder.remove();
        }
    }

    private static int size(List<?> list) {
        return list == null ? 0 : list.size();
    }
}
