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

@Slf4j
@Component
@RequiredArgsConstructor
public class TransformTaskDailyStatsProducer {

    private final StreamBridge streamBridge;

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
        log.info("生产任务每日统计消息开始，binding={}, statsCount={}",
                TaskRuntimeDataStreamBindings.TRANSFORM_TASK_DAILY_STATS_OUT,
                size(statsList));
        try {
            boolean sent = streamBridge.send(TaskRuntimeDataStreamBindings.TRANSFORM_TASK_DAILY_STATS_OUT, message);
            if (!sent) {
                throw new IllegalStateException("任务每日统计消息发送失败");
            }
            log.info("生产任务每日统计消息成功，binding={}, statsCount={}",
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

    private static int size(List<?> list) {
        return list == null ? 0 : list.size();
    }
}
