package org.apollo.data.gateway.infrastructure.framework.message;

import com.github.sparkzxl.core.context.RequestLocalContextHolder;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.infrastructure.framework.service.TaskRuntimeStoreService;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class TaskRuntimeDataConsumer {

    private final TaskRuntimeStoreService taskRuntimeStoreService;

    @RabbitListener(queues = TaskRuntimeDataRabbitConfig.QUEUE)
    public void consume(TaskRuntimeDataMessage message) {
        log.info("消费运行时数据持久化消息开始，queue={}, hasOrderData={}, taskInstanceCount={}, taskLogCount={}",
                TaskRuntimeDataRabbitConfig.QUEUE,
                message.getOrderData() != null,
                size(message.getTaskInstances()),
                size(message.getTaskLogs()));
        RequestLocalContextHolder.setLocalMap(message.getLocalContextMap());
        try {
            taskRuntimeStoreService.saveRuntimeData(
                    message.getOrderData(),
                    message.getTaskInstances(),
                    message.getTaskLogs());
            log.info("消费运行时数据持久化消息成功，queue={}, taskInstanceCount={}, taskLogCount={}",
                    TaskRuntimeDataRabbitConfig.QUEUE,
                    size(message.getTaskInstances()),
                    size(message.getTaskLogs()));
        } catch (Exception e) {
            log.error("消费运行时数据持久化消息失败，达到最大重试次数后将进入死信队列，queue={}, taskInstanceCount={}, taskLogCount={}",
                    TaskRuntimeDataRabbitConfig.QUEUE,
                    size(message.getTaskInstances()),
                    size(message.getTaskLogs()),
                    e);
            throw new IllegalStateException("运行时数据持久化失败", e);
        } finally {
            RequestLocalContextHolder.remove();
        }
    }

    private static int size(List<?> list) {
        return list == null ? 0 : list.size();
    }
}
