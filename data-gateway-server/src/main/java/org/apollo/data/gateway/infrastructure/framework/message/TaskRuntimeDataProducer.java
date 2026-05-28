package org.apollo.data.gateway.infrastructure.framework.message;

import com.github.sparkzxl.core.context.RequestLocalContextHolder;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.infrastructure.entity.mongo.TransformTaskInstanceDocument;
import org.apollo.data.gateway.infrastructure.entity.mongo.TransformTaskLogDocument;
import org.apollo.data.gateway.infrastructure.entity.order.OrderData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class TaskRuntimeDataProducer {

    private final RabbitTemplate rabbitTemplate;

    public void send(OrderData orderData,
                     List<TransformTaskInstanceDocument> taskInstances,
                     List<TransformTaskLogDocument> taskLogs) {
        TaskRuntimeDataMessage message = new TaskRuntimeDataMessage()
                .setOrderData(orderData)
                .setTaskInstances(taskInstances)
                .setTaskLogs(taskLogs)
                .setLocalContextMap(RequestLocalContextHolder.getLocalMap());
        log.info("生产运行时数据持久化消息开始，exchange={}, routingKey={}, hasOrderData={}, taskInstanceCount={}, taskLogCount={}",
                TaskRuntimeDataRabbitConfig.EXCHANGE,
                TaskRuntimeDataRabbitConfig.ROUTING_KEY,
                orderData != null,
                size(taskInstances),
                size(taskLogs));
        try {
            rabbitTemplate.convertAndSend(
                    TaskRuntimeDataRabbitConfig.EXCHANGE,
                    TaskRuntimeDataRabbitConfig.ROUTING_KEY,
                    message);
            log.info("生产运行时数据持久化消息成功，exchange={}, routingKey={}, taskInstanceCount={}, taskLogCount={}",
                    TaskRuntimeDataRabbitConfig.EXCHANGE,
                    TaskRuntimeDataRabbitConfig.ROUTING_KEY,
                    size(taskInstances),
                    size(taskLogs));
        } catch (Exception e) {
            log.error("生产运行时数据持久化消息失败，exchange={}, routingKey={}, taskInstanceCount={}, taskLogCount={}",
                    TaskRuntimeDataRabbitConfig.EXCHANGE,
                    TaskRuntimeDataRabbitConfig.ROUTING_KEY,
                    size(taskInstances),
                    size(taskLogs),
                    e);
            throw e;
        }
    }

    private static int size(List<?> list) {
        return list == null ? 0 : list.size();
    }
}
