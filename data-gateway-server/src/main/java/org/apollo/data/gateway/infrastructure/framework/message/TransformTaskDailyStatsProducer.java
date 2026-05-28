package org.apollo.data.gateway.infrastructure.framework.message;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.infrastructure.entity.task.TransformTaskDailyStats;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class TransformTaskDailyStatsProducer {

    private final RabbitTemplate rabbitTemplate;

    public Mono<Void> sendAsync(List<TransformTaskDailyStats> statsList,
                                Map<String, Object> localContextMap) {
        return Mono.fromRunnable(() -> send(statsList, localContextMap))
                .subscribeOn(Schedulers.boundedElastic())
                .then();
    }

    public void send(List<TransformTaskDailyStats> statsList,
                     Map<String, Object> localContextMap) {
        TransformTaskDailyStatsMessage message = new TransformTaskDailyStatsMessage()
                .setStatsList(statsList)
                .setLocalContextMap(localContextMap == null ? new HashMap<>() : localContextMap);
        log.info("生产任务每日统计消息开始，exchange={}, routingKey={}, statsCount={}",
                TaskRuntimeDataRabbitConfig.DAILY_STATS_EXCHANGE,
                TaskRuntimeDataRabbitConfig.DAILY_STATS_ROUTING_KEY,
                size(statsList));
        try {
            rabbitTemplate.convertAndSend(
                    TaskRuntimeDataRabbitConfig.DAILY_STATS_EXCHANGE,
                    TaskRuntimeDataRabbitConfig.DAILY_STATS_ROUTING_KEY,
                    message);
            log.info("生产任务每日统计消息成功，exchange={}, routingKey={}, statsCount={}",
                    TaskRuntimeDataRabbitConfig.DAILY_STATS_EXCHANGE,
                    TaskRuntimeDataRabbitConfig.DAILY_STATS_ROUTING_KEY,
                    size(statsList));
        } catch (Exception e) {
            log.error("生产任务每日统计消息失败，exchange={}, routingKey={}, statsCount={}",
                    TaskRuntimeDataRabbitConfig.DAILY_STATS_EXCHANGE,
                    TaskRuntimeDataRabbitConfig.DAILY_STATS_ROUTING_KEY,
                    size(statsList),
                    e);
            throw e;
        }
    }

    private static int size(List<?> list) {
        return list == null ? 0 : list.size();
    }
}
