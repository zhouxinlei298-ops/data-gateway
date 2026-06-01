package org.apollo.data.gateway.infrastructure.framework.message;

import com.github.sparkzxl.core.context.RequestLocalContextHolder;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.infrastructure.entity.task.TransformTaskDailyStats;
import org.apollo.data.gateway.infrastructure.mapper.TransformTaskDailyStatsMapper;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.function.Consumer;

@Slf4j
@Component
@RequiredArgsConstructor
public class TransformTaskDailyStatsConsumer implements Consumer<TransformTaskDailyStatsMessage> {

    private final TransformTaskDailyStatsMapper statsMapper;

    @Override
    public void accept(TransformTaskDailyStatsMessage message) {
        consume(message);
    }

    public void consume(TransformTaskDailyStatsMessage message) {
        List<TransformTaskDailyStats> statsList = message.getStatsList();
        log.info("消费任务每日统计消息开始，binding=transformTaskDailyStatsConsumer-in-0, statsCount={}",
                size(statsList));
        RequestLocalContextHolder.setLocalMap(message.getLocalContextMap());
        try {
            if (statsList != null) {
                for (TransformTaskDailyStats stats : statsList) {
                    statsMapper.upsertDailyStats(stats);
                }
            }
            log.info("消费任务每日统计消息成功，binding=transformTaskDailyStatsConsumer-in-0, statsCount={}",
                    size(statsList));
        } catch (Exception e) {
            log.error("消费任务每日统计消息失败，达到最大重试次数后将进入死信队列，binding=transformTaskDailyStatsConsumer-in-0, statsCount={}",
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
