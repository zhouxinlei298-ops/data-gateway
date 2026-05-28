package org.apollo.data.gateway.infrastructure.framework.message;

import com.github.sparkzxl.core.context.RequestLocalContextHolder;
import org.apollo.data.gateway.infrastructure.entity.mongo.TransformTaskInstanceDocument;
import org.apollo.data.gateway.infrastructure.entity.mongo.TransformTaskLogDocument;
import org.apollo.data.gateway.infrastructure.entity.task.TransformTaskDailyStats;
import org.apollo.data.gateway.infrastructure.mapper.TransformTaskDailyStatsMapper;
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
        List<TransformTaskInstanceDocument> taskInstances = Collections.singletonList(new TransformTaskInstanceDocument());
        List<TransformTaskLogDocument> taskLogs = Collections.singletonList(new TransformTaskLogDocument());
        RequestLocalContextHolder.setTenantId("tenant-1");

        producer.send(taskInstances, taskLogs);

        ArgumentCaptor<TaskRuntimeDataMessage> messageCaptor = ArgumentCaptor.forClass(TaskRuntimeDataMessage.class);
        verify(rabbitTemplate).convertAndSend(
                eq(TaskRuntimeDataRabbitConfig.EXCHANGE),
                eq(TaskRuntimeDataRabbitConfig.ROUTING_KEY),
                messageCaptor.capture());
        TaskRuntimeDataMessage message = messageCaptor.getValue();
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

        assertThatThrownBy(() -> producer.send(null, null))
                .isSameAs(failure);
    }

    @Test
    void consumerRestoresContextAndPersistsRuntimeData() {
        TaskRuntimeStoreService storeService = mock(TaskRuntimeStoreService.class);
        TaskRuntimeDataConsumer consumer = new TaskRuntimeDataConsumer(storeService);
        List<TransformTaskInstanceDocument> taskInstances = Collections.singletonList(new TransformTaskInstanceDocument());
        List<TransformTaskLogDocument> taskLogs = Collections.singletonList(new TransformTaskLogDocument());
        TaskRuntimeDataMessage message = new TaskRuntimeDataMessage()
                .setTaskInstances(taskInstances)
                .setTaskLogs(taskLogs)
                .setLocalContextMap(Map.of("tenant_id", "tenant-1"));

        consumer.consume(message);

        verify(storeService).saveRuntimeData(taskInstances, taskLogs);
        assertThat(RequestLocalContextHolder.getLocalMap()).isEmpty();
    }

    @Test
    void consumerWrapsStoreFailureForRabbitRetry() {
        TaskRuntimeStoreService storeService = mock(TaskRuntimeStoreService.class);
        RuntimeException failure = new RuntimeException("mongo unavailable");
        doThrow(failure).when(storeService).saveRuntimeData(null, null);
        TaskRuntimeDataConsumer consumer = new TaskRuntimeDataConsumer(storeService);
        TaskRuntimeDataMessage message = new TaskRuntimeDataMessage();

        assertThatThrownBy(() -> consumer.consume(message))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("运行时数据持久化失败")
                .hasCause(failure);
        assertThat(RequestLocalContextHolder.getLocalMap()).isEmpty();
    }

    @Test
    void dailyStatsProducerSendsStatsMessageWithLocalContext() {
        RabbitTemplate rabbitTemplate = mock(RabbitTemplate.class);
        TransformTaskDailyStatsProducer producer = new TransformTaskDailyStatsProducer(rabbitTemplate);
        List<TransformTaskDailyStats> statsList = Collections.singletonList(new TransformTaskDailyStats());

        producer.send(statsList, Map.of("tenantId", "tenant-1"));

        ArgumentCaptor<TransformTaskDailyStatsMessage> messageCaptor =
                ArgumentCaptor.forClass(TransformTaskDailyStatsMessage.class);
        verify(rabbitTemplate).convertAndSend(
                eq(TaskRuntimeDataRabbitConfig.DAILY_STATS_EXCHANGE),
                eq(TaskRuntimeDataRabbitConfig.DAILY_STATS_ROUTING_KEY),
                messageCaptor.capture());
        TransformTaskDailyStatsMessage message = messageCaptor.getValue();
        assertThat(message.getStatsList()).isSameAs(statsList);
        assertThat(message.getLocalContextMap()).containsEntry("tenantId", "tenant-1");
    }

    @Test
    void dailyStatsConsumerRestoresContextAndUpsertsStats() {
        TransformTaskDailyStatsMapper statsMapper = mock(TransformTaskDailyStatsMapper.class);
        TransformTaskDailyStatsConsumer consumer = new TransformTaskDailyStatsConsumer(statsMapper);
        TransformTaskDailyStats stats = new TransformTaskDailyStats();
        TransformTaskDailyStatsMessage message = new TransformTaskDailyStatsMessage()
                .setStatsList(Collections.singletonList(stats))
                .setLocalContextMap(Map.of("tenantId", "tenant-1"));

        consumer.consume(message);

        verify(statsMapper).upsertDailyStats(stats);
        assertThat(RequestLocalContextHolder.getLocalMap()).isEmpty();
    }

    @Test
    void dailyStatsConsumerWrapsMapperFailureForRabbitRetry() {
        TransformTaskDailyStatsMapper statsMapper = mock(TransformTaskDailyStatsMapper.class);
        TransformTaskDailyStats stats = new TransformTaskDailyStats();
        RuntimeException failure = new RuntimeException("mysql unavailable");
        doThrow(failure).when(statsMapper).upsertDailyStats(stats);
        TransformTaskDailyStatsConsumer consumer = new TransformTaskDailyStatsConsumer(statsMapper);
        TransformTaskDailyStatsMessage message = new TransformTaskDailyStatsMessage()
                .setStatsList(Collections.singletonList(stats));

        assertThatThrownBy(() -> consumer.consume(message))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("任务每日统计写入失败")
                .hasCause(failure);
        assertThat(RequestLocalContextHolder.getLocalMap()).isEmpty();
    }
}
