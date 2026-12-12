package org.apollo.data.gateway.infrastructure.framework.message;

import com.github.sparkzxl.core.context.RequestLocalContextHolder;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.infrastructure.entity.task.TransformTaskDailyStats;
import org.apollo.data.gateway.infrastructure.mapper.TransformTaskDailyStatsMapper;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.function.Consumer;

/**
 * 转换任务每日统计消息消费者
 * <p>
 * 消费 RabbitMQ 中由 {@link TransformTaskDailyStatsProducer} 投递的每日统计消息，
 * 逐条调用 {@link TransformTaskDailyStatsMapper#upsertDailyStats} 将统计数据原子递增写入 MySQL。
 * 消费失败时会抛出异常触发消息重试，达到最大重试次数后进入死信队列。
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-10
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class TransformTaskDailyStatsConsumer implements Consumer<TransformTaskDailyStatsMessage> {

    /**
     * 转换任务每日统计 MyBatis Mapper
     */
    private final TransformTaskDailyStatsMapper statsMapper;

    private static int size(List<?> list) {
        return list == null ? 0 : list.size();
    }

    /**
     * Spring Cloud Stream 函数式消费者入口
     *
     * @param message 每日统计消息
     */
    @Override
    public void accept(TransformTaskDailyStatsMessage message) {
        consume(message);
    }

    /**
     * 消费每日统计消息，恢复上下文后逐条 upsert 到 MySQL
     *
     * @param message 包含统计列表和请求上下文的消息对象
     */
    public void consume(TransformTaskDailyStatsMessage message) {
        List<TransformTaskDailyStats> statsList = message.getStatsList();
        log.debug("消费任务每日统计消息开始，binding=transformTaskDailyStatsConsumer-in-0, statsCount={}",
                size(statsList));
        RequestLocalContextHolder.setLocalMap(message.getLocalContextMap());
        try {
            if (statsList != null) {
                for (TransformTaskDailyStats stats : statsList) {
                    statsMapper.upsertDailyStats(stats);
                }
            }
            log.debug("消费任务每日统计消息成功，binding=transformTaskDailyStatsConsumer-in-0, statsCount={}",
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
}
