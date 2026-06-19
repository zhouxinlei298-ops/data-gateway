package org.apollo.data.gateway.infrastructure.framework.message;

import com.github.sparkzxl.core.context.RequestLocalContextHolder;
import org.apollo.data.gateway.infrastructure.entity.mongo.TransformTaskInstanceDocument;
import org.apollo.data.gateway.infrastructure.entity.mongo.TransformTaskLogDocument;
import org.apollo.data.gateway.infrastructure.entity.task.TransformTaskDailyStats;
import org.apollo.data.gateway.infrastructure.framework.service.TaskRuntimeStoreService;
import org.apollo.data.gateway.infrastructure.framework.workflow.WorkflowReadyNodeExecutor;
import org.apollo.data.gateway.infrastructure.framework.workflow.WorkflowRuntimeProgressService;
import org.apollo.data.gateway.infrastructure.mapper.TransformTaskDailyStatsMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.cloud.stream.function.StreamBridge;
import org.springframework.data.mongodb.core.MongoTemplate;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class TaskRuntimeDataProducerConsumerTest {

    @AfterEach
    void tearDown() {
        RequestLocalContextHolder.remove();
    }

    @Test
    void producerSendsRuntimeDataMessageWithLocalContext() {
        StreamBridge streamBridge = mock(StreamBridge.class);
        when(streamBridge.send(eq(TaskRuntimeDataStreamBindings.TASK_RUNTIME_DATA_OUT),
                org.mockito.ArgumentMatchers.any(TaskRuntimeDataMessage.class))).thenReturn(true);
        TaskRuntimeDataProducer producer = new TaskRuntimeDataProducer(streamBridge);
        List<TransformTaskInstanceDocument> taskInstances = Collections.singletonList(new TransformTaskInstanceDocument());
        List<TransformTaskLogDocument> taskLogs = Collections.singletonList(new TransformTaskLogDocument());
        RequestLocalContextHolder.setTenantId("tenant-1");

        producer.send(taskInstances, taskLogs);

        ArgumentCaptor<TaskRuntimeDataMessage> messageCaptor = ArgumentCaptor.forClass(TaskRuntimeDataMessage.class);
        verify(streamBridge).send(
                eq(TaskRuntimeDataStreamBindings.TASK_RUNTIME_DATA_OUT),
                messageCaptor.capture());
        TaskRuntimeDataMessage message = messageCaptor.getValue();
        assertThat(message.getTaskInstances()).isSameAs(taskInstances);
        assertThat(message.getTaskLogs()).isSameAs(taskLogs);
        assertThat(message.getLocalContextMap()).containsEntry("tenantId", "tenant-1");
    }

    @Test
    void producerRethrowsStreamBridgeFailure() {
        StreamBridge streamBridge = mock(StreamBridge.class);
        RuntimeException failure = new RuntimeException("stream unavailable");
        doThrow(failure).when(streamBridge).send(
                eq(TaskRuntimeDataStreamBindings.TASK_RUNTIME_DATA_OUT),
                org.mockito.ArgumentMatchers.any(TaskRuntimeDataMessage.class));
        TaskRuntimeDataProducer producer = new TaskRuntimeDataProducer(streamBridge);

        assertThatThrownBy(() -> producer.send(null, null))
                .isSameAs(failure);
    }

    @SuppressWarnings("unchecked")
    @Test
    void consumerRestoresContextAndPersistsRuntimeData() {
        TaskRuntimeStoreService storeService = mock(TaskRuntimeStoreService.class);
        WorkflowRuntimeProgressService progressService = mock(WorkflowRuntimeProgressService.class);
        WorkflowReadyNodeExecutor readyNodeExecutor = mock(WorkflowReadyNodeExecutor.class);
        MongoTemplate mongoTemplate = mock(MongoTemplate.class);
        TaskRuntimeDataConsumer consumer = new TaskRuntimeDataConsumer(
                storeService, progressService, readyNodeExecutor, mongoTemplate);
        List<TransformTaskInstanceDocument> taskInstances = Collections.singletonList(new TransformTaskInstanceDocument());
        List<TransformTaskLogDocument> taskLogs = Collections.singletonList(new TransformTaskLogDocument());
        TaskRuntimeDataMessage message = new TaskRuntimeDataMessage()
                .setTaskInstances(taskInstances)
                .setTaskLogs(taskLogs)
                .setLocalContextMap(Map.of("tenant_id", "tenant-1"));

        ((Consumer<TaskRuntimeDataMessage>) consumer).accept(message);

        verify(storeService).saveRuntimeData(taskInstances, taskLogs);
        verify(progressService).progressByTaskInstances(taskInstances);
        assertThat(RequestLocalContextHolder.getLocalMap()).isEmpty();
    }

    @Test
    void consumerWrapsStoreFailureForRabbitRetry() {
        TaskRuntimeStoreService storeService = mock(TaskRuntimeStoreService.class);
        WorkflowRuntimeProgressService progressService = mock(WorkflowRuntimeProgressService.class);
        WorkflowReadyNodeExecutor readyNodeExecutor = mock(WorkflowReadyNodeExecutor.class);
        MongoTemplate mongoTemplate = mock(MongoTemplate.class);
        RuntimeException failure = new RuntimeException("mongo unavailable");
        doThrow(failure).when(storeService).saveRuntimeData(null, null);
        TaskRuntimeDataConsumer consumer = new TaskRuntimeDataConsumer(
                storeService, progressService, readyNodeExecutor, mongoTemplate);
        TaskRuntimeDataMessage message = new TaskRuntimeDataMessage();

        assertThatThrownBy(() -> consumer.consume(message))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("【转换任务数据持久化】保存失败")
                .hasCause(failure);
        assertThat(RequestLocalContextHolder.getLocalMap()).isEmpty();
    }

    @Test
    void dailyStatsProducerSendsStatsMessageWithLocalContext() {
        StreamBridge streamBridge = mock(StreamBridge.class);
        when(streamBridge.send(eq(TaskRuntimeDataStreamBindings.TRANSFORM_TASK_DAILY_STATS_OUT),
                org.mockito.ArgumentMatchers.any(TransformTaskDailyStatsMessage.class))).thenReturn(true);
        TransformTaskDailyStatsProducer producer = new TransformTaskDailyStatsProducer(streamBridge);
        List<TransformTaskDailyStats> statsList = Collections.singletonList(new TransformTaskDailyStats());

        producer.send(statsList, Map.of("tenantId", "tenant-1"));

        ArgumentCaptor<TransformTaskDailyStatsMessage> messageCaptor =
                ArgumentCaptor.forClass(TransformTaskDailyStatsMessage.class);
        verify(streamBridge).send(
                eq(TaskRuntimeDataStreamBindings.TRANSFORM_TASK_DAILY_STATS_OUT),
                messageCaptor.capture());
        TransformTaskDailyStatsMessage message = messageCaptor.getValue();
        assertThat(message.getStatsList()).isSameAs(statsList);
        assertThat(message.getLocalContextMap()).containsEntry("tenantId", "tenant-1");
    }

    @SuppressWarnings("unchecked")
    @Test
    void dailyStatsConsumerRestoresContextAndUpsertsStats() {
        TransformTaskDailyStatsMapper statsMapper = mock(TransformTaskDailyStatsMapper.class);
        TransformTaskDailyStatsConsumer consumer = new TransformTaskDailyStatsConsumer(statsMapper);
        TransformTaskDailyStats stats = new TransformTaskDailyStats();
        TransformTaskDailyStatsMessage message = new TransformTaskDailyStatsMessage()
                .setStatsList(Collections.singletonList(stats))
                .setLocalContextMap(Map.of("tenantId", "tenant-1"));

        ((Consumer<TransformTaskDailyStatsMessage>) consumer).accept(message);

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
