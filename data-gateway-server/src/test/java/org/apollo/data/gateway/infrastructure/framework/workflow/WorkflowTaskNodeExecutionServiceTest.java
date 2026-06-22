package org.apollo.data.gateway.infrastructure.framework.workflow;

import com.github.sparkzxl.core.support.BaseUncheckedException;
import com.mongodb.client.result.UpdateResult;
import org.apollo.data.gateway.infrastructure.entity.mongo.TransformTaskInstanceDocument;
import org.apollo.data.gateway.infrastructure.entity.mongo.WorkflowNodeInstanceDocument;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowTaskNode;
import org.junit.jupiter.api.Test;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class WorkflowTaskNodeExecutionServiceTest {

    @Test
    void bindCurrentNodeIfNecessarySkipsStartNode() {
        MongoTemplate mongoTemplate = mock(MongoTemplate.class);
        WorkflowMetricsService metricsService = mock(WorkflowMetricsService.class);
        WorkflowTaskNodeExecutionService service = new WorkflowTaskNodeExecutionService(mongoTemplate, metricsService);
        WorkflowRuntimeContext context = new WorkflowRuntimeContext()
                .setStartNodeRequest(true);

        service.bindCurrentNodeIfNecessary(context, List.of());

        verify(mongoTemplate, never()).updateFirst(any(Query.class), any(Update.class), eq(WorkflowNodeInstanceDocument.class));
    }

    @Test
    void bindCurrentNodeIfNecessaryMarksReadyNodeRunning() {
        MongoTemplate mongoTemplate = mock(MongoTemplate.class);
        WorkflowMetricsService metricsService = mock(WorkflowMetricsService.class);
        WorkflowTaskNodeExecutionService service = new WorkflowTaskNodeExecutionService(mongoTemplate, metricsService);
        WorkflowTaskNode currentNode = new WorkflowTaskNode()
                .setNodeKey("task")
                .setSourceModelCode("model-task");
        WorkflowRuntimeContext context = new WorkflowRuntimeContext()
                .setWorkflowInstanceId("wf-1")
                .setCurrentNode(currentNode)
                .setCurrentNodeInstance(new WorkflowNodeInstanceDocument())
                .setStartNodeRequest(false);
        TransformTaskInstanceDocument taskInstance = new TransformTaskInstanceDocument()
                .setSourceModelCode("model-task");
        taskInstance.setId(1001L);
        when(mongoTemplate.updateFirst(any(Query.class), any(Update.class), eq(WorkflowNodeInstanceDocument.class)))
                .thenReturn(UpdateResult.acknowledged(1, 1L, null));

        service.bindCurrentNodeIfNecessary(context, List.of(taskInstance));

        verify(mongoTemplate).updateFirst(any(Query.class), any(Update.class), eq(WorkflowNodeInstanceDocument.class));
        verify(metricsService, never()).recordIdempotentConflict("mongo");
    }

    @Test
    void bindCurrentNodeIfNecessaryThrowsWhenReadyNodeWasAlreadyClaimed() {
        MongoTemplate mongoTemplate = mock(MongoTemplate.class);
        WorkflowMetricsService metricsService = mock(WorkflowMetricsService.class);
        WorkflowTaskNodeExecutionService service = new WorkflowTaskNodeExecutionService(mongoTemplate, metricsService);
        WorkflowTaskNode currentNode = new WorkflowTaskNode()
                .setNodeKey("task")
                .setSourceModelCode("model-task");
        WorkflowRuntimeContext context = new WorkflowRuntimeContext()
                .setWorkflowInstanceId("wf-1")
                .setCurrentNode(currentNode)
                .setCurrentNodeInstance(new WorkflowNodeInstanceDocument())
                .setStartNodeRequest(false);
        TransformTaskInstanceDocument taskInstance = new TransformTaskInstanceDocument()
                .setSourceModelCode("model-task");
        taskInstance.setId(1001L);
        when(mongoTemplate.updateFirst(any(Query.class), any(Update.class), eq(WorkflowNodeInstanceDocument.class)))
                .thenReturn(UpdateResult.acknowledged(0, 0L, null));

        assertThatThrownBy(() -> service.bindCurrentNodeIfNecessary(context, List.of(taskInstance)))
                .isInstanceOf(BaseUncheckedException.class)
                .hasMessageContaining("工作流当前节点已被处理");
        verify(metricsService).recordIdempotentConflict("mongo");
    }
}
