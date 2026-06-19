package org.apollo.data.gateway.infrastructure.framework.workflow;

import com.github.sparkzxl.core.context.RequestLocalContextHolder;
import com.mongodb.client.result.UpdateResult;
import org.apollo.data.gateway.infrastructure.entity.mongo.TransformTaskInstanceDocument;
import org.apollo.data.gateway.infrastructure.entity.mongo.TransformTaskLogDocument;
import org.apollo.data.gateway.infrastructure.entity.mongo.WorkflowInstanceDocument;
import org.apollo.data.gateway.infrastructure.entity.mongo.WorkflowNodeInstanceDocument;
import org.apollo.data.gateway.infrastructure.framework.entity.TaskExecutionResult;
import org.apollo.data.gateway.infrastructure.framework.message.TaskRuntimeDataProducer;
import org.apollo.data.gateway.infrastructure.framework.service.TaskRpcExecutionService;
import org.apollo.gateway.common.enums.TaskStatusEnum;
import org.bson.BsonValue;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import reactor.core.publisher.Mono;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class WorkflowReadyNodeExecutorTest {

    @AfterEach
    void tearDown() {
        RequestLocalContextHolder.remove();
    }

    @SuppressWarnings("unchecked")
    @Test
    void executesReadyNodeAndSendsTaskRuntimeData() {
        MongoTemplate mongoTemplate = mock(MongoTemplate.class);
        WorkflowNodeTaskInstanceBuilder builder = mock(WorkflowNodeTaskInstanceBuilder.class);
        TaskRpcExecutionService rpcExecutionService = mock(TaskRpcExecutionService.class);
        TaskRuntimeDataProducer runtimeDataProducer = mock(TaskRuntimeDataProducer.class);
        WorkflowReadyNodeExecutor executor = new WorkflowReadyNodeExecutor(
                mongoTemplate, builder, rpcExecutionService, runtimeDataProducer);

        WorkflowNodeInstanceDocument readyNode = new WorkflowNodeInstanceDocument()
                .setTenantId("tenant-1")
                .setWorkflowInstanceId("wf-1")
                .setNodeKey("next")
                .setTaskId("task-next")
                .setStatus(WorkflowRuntimeProgressService.NODE_STATUS_READY)
                .setInput(Map.of("projectCode", "P001"));
        WorkflowInstanceDocument workflowInstance = new WorkflowInstanceDocument()
                .setWorkflowInstanceId("wf-1")
                .setContextData(Map.of("projectCode", "P001"));
        TransformTaskInstanceDocument taskInstance = new TransformTaskInstanceDocument()
                .setTenantId("tenant-1")
                .setTaskId("task-next")
                .setStatus(TaskStatusEnum.IN_HAND.getCode());
        taskInstance.setId(1001L);
        TransformTaskLogDocument taskLog = new TransformTaskLogDocument();
        TaskExecutionResult result = new TaskExecutionResult(
                "task-next",
                "target-model",
                "Target Model",
                true,
                null,
                null,
                Map.of("ok", true),
                12,
                LocalDateTime.now(),
                LocalDateTime.now());

        when(mongoTemplate.find(any(Query.class), eq(WorkflowNodeInstanceDocument.class))).thenReturn(List.of(readyNode));
        when(mongoTemplate.findOne(any(Query.class), eq(WorkflowInstanceDocument.class))).thenReturn(workflowInstance);
        when(builder.build(workflowInstance, readyNode)).thenReturn(taskInstance);
        when(mongoTemplate.updateFirst(any(Query.class), any(Update.class), eq(WorkflowNodeInstanceDocument.class)))
                .thenReturn(UpdateResult.acknowledged(1L, 1L, (BsonValue) null));
        when(rpcExecutionService.execute(taskInstance, "workflow-runtime"))
                .thenReturn(Mono.just(new TaskRpcExecutionService.TaskExecutionOutcome(result, taskLog)));
        RequestLocalContextHolder.setTenantId("tenant-1");

        executor.drainReadyNodes("wf-1");

        ArgumentCaptor<List<TransformTaskInstanceDocument>> taskCaptor = ArgumentCaptor.forClass(List.class);
        ArgumentCaptor<List<TransformTaskLogDocument>> logCaptor = ArgumentCaptor.forClass(List.class);
        verify(runtimeDataProducer).send(taskCaptor.capture(), logCaptor.capture(), any(Map.class));
        assertThat(taskCaptor.getValue()).containsExactly(taskInstance);
        assertThat(logCaptor.getValue()).containsExactly(taskLog);
        verify(rpcExecutionService).execute(taskInstance, "workflow-runtime");
        verify(mongoTemplate, atLeastOnce()).updateFirst(any(Query.class), any(Update.class), eq(WorkflowNodeInstanceDocument.class));
    }
}
