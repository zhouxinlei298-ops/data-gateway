package org.apollo.data.gateway.infrastructure.framework.message;

import com.github.sparkzxl.core.context.RequestLocalContextHolder;
import org.apollo.data.gateway.infrastructure.entity.mongo.TransformTaskInstanceDocument;
import org.apollo.data.gateway.infrastructure.entity.mongo.TransformTaskLogDocument;
import org.apollo.data.gateway.infrastructure.entity.order.OrderData;
import org.apollo.data.gateway.infrastructure.framework.service.TaskRuntimeStoreService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class TaskRuntimeDataProducerConsumerTest {

    @AfterEach
    void tearDown() {
        RequestLocalContextHolder.remove();
    }

    @Test
    void producerSendsRuntimeDataMessageWithLocalContext() {
        RabbitTemplate rabbitTemplate = mock(RabbitTemplate.class);
        TaskRuntimeDataProducer producer = new TaskRuntimeDataProducer(rabbitTemplate);
        OrderData orderData = new OrderData();
        List<TransformTaskInstanceDocument> taskInstances = Collections.singletonList(new TransformTaskInstanceDocument());
        List<TransformTaskLogDocument> taskLogs = Collections.singletonList(new TransformTaskLogDocument());
        RequestLocalContextHolder.setTenantId("tenant-1");

        producer.send(orderData, taskInstances, taskLogs);

        ArgumentCaptor<TaskRuntimeDataMessage> messageCaptor = ArgumentCaptor.forClass(TaskRuntimeDataMessage.class);
        verify(rabbitTemplate).convertAndSend(
                eq(TaskRuntimeDataRabbitConfig.EXCHANGE),
                eq(TaskRuntimeDataRabbitConfig.ROUTING_KEY),
                messageCaptor.capture());
        TaskRuntimeDataMessage message = messageCaptor.getValue();
        assertThat(message.getOrderData()).isSameAs(orderData);
        assertThat(message.getTaskInstances()).isSameAs(taskInstances);
        assertThat(message.getTaskLogs()).isSameAs(taskLogs);
        assertThat(message.getLocalContextMap()).containsEntry("tenantId", "tenant-1");
    }

    @Test
    void producerRethrowsRabbitTemplateFailure() {
        RabbitTemplate rabbitTemplate = mock(RabbitTemplate.class);
        RuntimeException failure = new RuntimeException("rabbit unavailable");
        doThrow(failure).when(rabbitTemplate).convertAndSend(
                eq(TaskRuntimeDataRabbitConfig.EXCHANGE),
                eq(TaskRuntimeDataRabbitConfig.ROUTING_KEY),
                org.mockito.ArgumentMatchers.any(TaskRuntimeDataMessage.class));
        TaskRuntimeDataProducer producer = new TaskRuntimeDataProducer(rabbitTemplate);

        assertThatThrownBy(() -> producer.send(null, null, null))
                .isSameAs(failure);
    }

    @Test
    void consumerRestoresContextAndPersistsRuntimeData() {
        TaskRuntimeStoreService storeService = mock(TaskRuntimeStoreService.class);
        TaskRuntimeDataConsumer consumer = new TaskRuntimeDataConsumer(storeService);
        OrderData orderData = new OrderData();
        List<TransformTaskInstanceDocument> taskInstances = Collections.singletonList(new TransformTaskInstanceDocument());
        List<TransformTaskLogDocument> taskLogs = Collections.singletonList(new TransformTaskLogDocument());
        TaskRuntimeDataMessage message = new TaskRuntimeDataMessage()
                .setOrderData(orderData)
                .setTaskInstances(taskInstances)
                .setTaskLogs(taskLogs)
                .setLocalContextMap(Map.of("tenant_id", "tenant-1"));

        consumer.consume(message);

        verify(storeService).saveRuntimeData(orderData, taskInstances, taskLogs);
        assertThat(RequestLocalContextHolder.getLocalMap()).isEmpty();
    }

    @Test
    void consumerWrapsStoreFailureForRabbitRetry() {
        TaskRuntimeStoreService storeService = mock(TaskRuntimeStoreService.class);
        RuntimeException failure = new RuntimeException("mongo unavailable");
        doThrow(failure).when(storeService).saveRuntimeData(null, null, null);
        TaskRuntimeDataConsumer consumer = new TaskRuntimeDataConsumer(storeService);
        TaskRuntimeDataMessage message = new TaskRuntimeDataMessage();

        assertThatThrownBy(() -> consumer.consume(message))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("运行时数据持久化失败")
                .hasCause(failure);
        assertThat(RequestLocalContextHolder.getLocalMap()).isEmpty();
    }
}
