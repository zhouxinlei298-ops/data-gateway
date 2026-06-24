package org.apollo.data.gateway.infrastructure.framework.workflow;

import com.github.sparkzxl.core.support.BaseUncheckedException;
import com.mongodb.client.result.UpdateResult;
import org.apollo.data.gateway.infrastructure.entity.mongo.TransformTaskInstanceDocument;
import org.apollo.data.gateway.infrastructure.entity.mongo.WorkflowInstanceDocument;
import org.apollo.data.gateway.infrastructure.entity.mongo.WorkflowNodeInstanceDocument;
import org.apollo.data.gateway.infrastructure.entity.mongo.WorkflowNodeRecordDocument;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowTaskNode;
import org.apollo.data.gateway.infrastructure.framework.enums.WorkflowNodeRepeatPolicyEnum;
import org.apollo.data.gateway.infrastructure.framework.enums.WorkflowNodeTriggerModeEnum;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.bson.Document;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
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
                .setStartNodeRequest(true)
                .setNewInstance(true);

        service.bindCurrentNodeIfNecessary(context, List.of());

        verify(mongoTemplate, never()).updateFirst(any(Query.class), any(Update.class), eq(WorkflowNodeInstanceDocument.class));
    }

    @Test
    void bindCurrentNodeIfNecessaryBindsExistingStartNodeRetryEvenWhenStartNodeRequest() {
        MongoTemplate mongoTemplate = mock(MongoTemplate.class);
        WorkflowMetricsService metricsService = mock(WorkflowMetricsService.class);
        WorkflowTaskNodeExecutionService service = new WorkflowTaskNodeExecutionService(mongoTemplate, metricsService);
        WorkflowTaskNode startNode = new WorkflowTaskNode()
                .setNodeKey("start")
                .setSourceModelCode("model-start");
        WorkflowNodeInstanceDocument startNodeInstance = new WorkflowNodeInstanceDocument()
                .setWorkflowInstanceId("wf-1")
                .setNodeKey("start")
                .setStatus(WorkflowRuntimeProgressService.NODE_STATUS_SUCCESS)
                .setCurrentTaskInstanceId(1001L);
        WorkflowRuntimeContext context = new WorkflowRuntimeContext()
                .setWorkflowInstanceId("wf-1")
                .setCurrentNode(startNode)
                .setCurrentNodeInstance(startNodeInstance)
                .setStartNodeRequest(true)
                .setNewInstance(false);
        TransformTaskInstanceDocument retryTaskInstance = new TransformTaskInstanceDocument()
                .setSourceModelCode("model-start");
        retryTaskInstance.setId(1002L);
        when(mongoTemplate.updateFirst(any(Query.class), any(Update.class), eq(WorkflowNodeInstanceDocument.class)))
                .thenReturn(UpdateResult.acknowledged(1, 1L, null));

        service.bindCurrentNodeIfNecessary(context, List.of(retryTaskInstance));

        ArgumentCaptor<Update> updateCaptor = ArgumentCaptor.forClass(Update.class);
        verify(mongoTemplate).updateFirst(any(Query.class), updateCaptor.capture(), eq(WorkflowNodeInstanceDocument.class));
        Document update = updateCaptor.getValue().getUpdateObject();
        assertThat(((Document) update.get("$set")).getLong("currentTaskInstanceId"))
                .isEqualTo(1002L);
        assertThat(((Document) update.get("$set")).getString("status"))
                .isEqualTo(WorkflowRuntimeProgressService.NODE_STATUS_RUNNING);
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
        ArgumentCaptor<Query> recordQueryCaptor = ArgumentCaptor.forClass(Query.class);
        ArgumentCaptor<Update> recordUpdateCaptor = ArgumentCaptor.forClass(Update.class);
        verify(mongoTemplate).upsert(recordQueryCaptor.capture(), recordUpdateCaptor.capture(), eq(WorkflowNodeRecordDocument.class));
        assertThat(recordQueryCaptor.getValue().getQueryObject().toJson())
                .contains("recordKeyValue", "__default__");
        Document recordUpdate = recordUpdateCaptor.getValue().getUpdateObject();
        assertThat(((Document) recordUpdate.get("$set")).getString("status"))
                .isEqualTo(WorkflowRuntimeProgressService.NODE_STATUS_RUNNING);
        assertThat(((Document) recordUpdate.get("$addToSet")).getLong("taskInstanceIds"))
                .isEqualTo(1001L);
        verify(metricsService, never()).recordIdempotentConflict("mongo");
    }

    @Test
    void bindCurrentNodeIfNecessaryAllowsTerminalNodeRepushAndKeepsTaskInstanceHistory() {
        MongoTemplate mongoTemplate = mock(MongoTemplate.class);
        WorkflowMetricsService metricsService = mock(WorkflowMetricsService.class);
        WorkflowTaskNodeExecutionService service = new WorkflowTaskNodeExecutionService(mongoTemplate, metricsService);
        WorkflowTaskNode currentNode = new WorkflowTaskNode()
                .setNodeKey("task")
                .setSourceModelCode("model-task");
        WorkflowNodeInstanceDocument successNode = new WorkflowNodeInstanceDocument()
                .setStatus(WorkflowRuntimeProgressService.NODE_STATUS_SUCCESS)
                .setCurrentTaskInstanceId(1001L);
        WorkflowRuntimeContext context = new WorkflowRuntimeContext()
                .setWorkflowInstanceId("wf-1")
                .setCurrentNode(currentNode)
                .setCurrentNodeInstance(successNode)
                .setStartNodeRequest(false);
        TransformTaskInstanceDocument retryTaskInstance = new TransformTaskInstanceDocument()
                .setSourceModelCode("model-task");
        retryTaskInstance.setId(1002L);
        when(mongoTemplate.updateFirst(any(Query.class), any(Update.class), eq(WorkflowNodeInstanceDocument.class)))
                .thenReturn(UpdateResult.acknowledged(1, 1L, null));

        service.bindCurrentNodeIfNecessary(context, List.of(retryTaskInstance));

        ArgumentCaptor<Query> queryCaptor = ArgumentCaptor.forClass(Query.class);
        ArgumentCaptor<Update> updateCaptor = ArgumentCaptor.forClass(Update.class);
        verify(mongoTemplate).updateFirst(queryCaptor.capture(), updateCaptor.capture(), eq(WorkflowNodeInstanceDocument.class));
        assertThat(queryCaptor.getValue().getQueryObject().toJson())
                .contains(WorkflowRuntimeProgressService.NODE_STATUS_READY)
                .contains(WorkflowRuntimeProgressService.NODE_STATUS_FAILED)
                .contains(WorkflowRuntimeProgressService.NODE_STATUS_SUCCESS);
        Document update = updateCaptor.getValue().getUpdateObject();
        assertThat(((Document) update.get("$set")).getString("status"))
                .isEqualTo(WorkflowRuntimeProgressService.NODE_STATUS_RUNNING);
        assertThat((Document) update.get("$set")).doesNotContainKey("taskInstanceIds");
        assertThat(((Document) update.get("$set")).getLong("currentTaskInstanceId"))
                .isEqualTo(1002L);
        assertThat((Document) update.get("$set")).doesNotContainKey("transformTaskInstanceId");
        ArgumentCaptor<Update> workflowUpdateCaptor = ArgumentCaptor.forClass(Update.class);
        verify(mongoTemplate).updateFirst(any(Query.class), workflowUpdateCaptor.capture(), eq(WorkflowInstanceDocument.class));
        assertThat(((Document) workflowUpdateCaptor.getValue().getUpdateObject().get("$set")).getString("status"))
                .isEqualTo(WorkflowRuntimeProgressService.INSTANCE_STATUS_RUNNING);
        Document workflowSet = (Document) workflowUpdateCaptor.getValue().getUpdateObject().get("$set");
        assertThat(workflowSet.getString("currentNodeKey")).isEqualTo("task");
        assertThat(workflowSet).doesNotContainKey("currentNodeKeys");
        verify(metricsService, never()).recordIdempotentConflict("mongo");
    }

    @Test
    void bindCurrentNodeIfNecessaryAllowsRepeatableNodeWhenAggregateStatusRunning() {
        MongoTemplate mongoTemplate = mock(MongoTemplate.class);
        WorkflowMetricsService metricsService = mock(WorkflowMetricsService.class);
        WorkflowTaskNodeExecutionService service = new WorkflowTaskNodeExecutionService(mongoTemplate, metricsService);
        WorkflowTaskNode currentNode = new WorkflowTaskNode()
                .setNodeKey("trade")
                .setSourceModelCode("model-trade")
                .setTriggerMode(WorkflowNodeTriggerModeEnum.REPEATABLE.getCode());
        WorkflowNodeInstanceDocument runningNode = new WorkflowNodeInstanceDocument()
                .setStatus(WorkflowRuntimeProgressService.NODE_STATUS_RUNNING)
                .setTriggerMode(WorkflowNodeTriggerModeEnum.REPEATABLE.getCode())
                .setRecordKeyValue("T002")
                .setCurrentTaskInstanceId(1001L);
        WorkflowRuntimeContext context = new WorkflowRuntimeContext()
                .setWorkflowInstanceId("wf-1")
                .setCurrentNode(currentNode)
                .setCurrentNodeInstance(runningNode)
                .setContextData(Map.of("projectCode", "P001"))
                .setCurrentRequestData(Map.of("projectCode", "P001", "tradeNo", "T002", "amount", 100))
                .setStartNodeRequest(false);
        TransformTaskInstanceDocument taskInstance = new TransformTaskInstanceDocument()
                .setSourceModelCode("model-trade");
        taskInstance.setId(1002L);
        when(mongoTemplate.updateFirst(any(Query.class), any(Update.class), eq(WorkflowNodeInstanceDocument.class)))
                .thenReturn(UpdateResult.acknowledged(1, 1L, null));

        service.bindCurrentNodeIfNecessary(context, List.of(taskInstance));

        ArgumentCaptor<Query> queryCaptor = ArgumentCaptor.forClass(Query.class);
        ArgumentCaptor<Update> updateCaptor = ArgumentCaptor.forClass(Update.class);
        verify(mongoTemplate).updateFirst(queryCaptor.capture(), updateCaptor.capture(), eq(WorkflowNodeInstanceDocument.class));
        assertThat(queryCaptor.getValue().getQueryObject().toJson())
                .contains(WorkflowRuntimeProgressService.NODE_STATUS_READY)
                .contains(WorkflowRuntimeProgressService.NODE_STATUS_RUNNING)
                .contains(WorkflowRuntimeProgressService.NODE_STATUS_FAILED)
                .contains(WorkflowRuntimeProgressService.NODE_STATUS_SUCCESS);
        assertThat(((Document) updateCaptor.getValue().getUpdateObject().get("$set")).getLong("currentTaskInstanceId"))
                .isEqualTo(1002L);
        ArgumentCaptor<Query> recordQueryCaptor = ArgumentCaptor.forClass(Query.class);
        ArgumentCaptor<Update> recordUpdateCaptor = ArgumentCaptor.forClass(Update.class);
        verify(mongoTemplate).upsert(recordQueryCaptor.capture(), recordUpdateCaptor.capture(), eq(WorkflowNodeRecordDocument.class));
        assertThat(recordQueryCaptor.getValue().getQueryObject().toJson())
                .contains("recordKeyValue", "T002");
        Document recordUpdate = recordUpdateCaptor.getValue().getUpdateObject();
        assertThat(((Document) recordUpdate.get("$addToSet")).getLong("taskInstanceIds"))
                .isEqualTo(1002L);
        assertThat((Document) recordUpdate.get("$set")).doesNotContainKeys("input", "output");
        verify(metricsService, never()).recordIdempotentConflict("mongo");
    }

    @Test
    void bindCurrentNodeIfNecessaryUsesTaskInstanceIdAsRecordVersionForAppendVersion() {
        MongoTemplate mongoTemplate = mock(MongoTemplate.class);
        WorkflowMetricsService metricsService = mock(WorkflowMetricsService.class);
        WorkflowTaskNodeExecutionService service = new WorkflowTaskNodeExecutionService(mongoTemplate, metricsService);
        WorkflowTaskNode currentNode = new WorkflowTaskNode()
                .setNodeKey("trade")
                .setSourceModelCode("model-trade")
                .setTriggerMode(WorkflowNodeTriggerModeEnum.REPEATABLE.getCode())
                .setRepeatPolicy(WorkflowNodeRepeatPolicyEnum.APPEND_VERSION.getCode());
        WorkflowNodeInstanceDocument runningNode = new WorkflowNodeInstanceDocument()
                .setStatus(WorkflowRuntimeProgressService.NODE_STATUS_RUNNING)
                .setTriggerMode(WorkflowNodeTriggerModeEnum.REPEATABLE.getCode())
                .setRepeatPolicy(WorkflowNodeRepeatPolicyEnum.APPEND_VERSION.getCode())
                .setRecordKeyValue("T002");
        WorkflowRuntimeContext context = new WorkflowRuntimeContext()
                .setWorkflowInstanceId("wf-1")
                .setCurrentNode(currentNode)
                .setCurrentNodeInstance(runningNode)
                .setStartNodeRequest(false);
        TransformTaskInstanceDocument taskInstance = new TransformTaskInstanceDocument()
                .setTenantId("tenant-1")
                .setSourceModelCode("model-trade");
        taskInstance.setId(1002L);
        when(mongoTemplate.updateFirst(any(Query.class), any(Update.class), eq(WorkflowNodeInstanceDocument.class)))
                .thenReturn(UpdateResult.acknowledged(1, 1L, null));

        service.bindCurrentNodeIfNecessary(context, List.of(taskInstance));

        ArgumentCaptor<Query> recordQueryCaptor = ArgumentCaptor.forClass(Query.class);
        ArgumentCaptor<Update> recordUpdateCaptor = ArgumentCaptor.forClass(Update.class);
        verify(mongoTemplate).upsert(recordQueryCaptor.capture(), recordUpdateCaptor.capture(), eq(WorkflowNodeRecordDocument.class));
        assertThat(recordQueryCaptor.getValue().getQueryObject().toJson())
                .contains("recordKeyValue", "T002")
                .contains("recordVersion", "1002");
        Document setOnInsert = (Document) recordUpdateCaptor.getValue().getUpdateObject().get("$setOnInsert");
        assertThat(setOnInsert.getLong("recordVersion")).isEqualTo(1002L);
    }

    @Test
    void bindCurrentNodeIfNecessaryWritesCurrentNodeKeyFromContextNodeInstance() {
        MongoTemplate mongoTemplate = mock(MongoTemplate.class);
        WorkflowMetricsService metricsService = mock(WorkflowMetricsService.class);
        WorkflowTaskNodeExecutionService service = new WorkflowTaskNodeExecutionService(mongoTemplate, metricsService);
        WorkflowRuntimeContext context = new WorkflowRuntimeContext()
                .setWorkflowInstanceId("wf-1")
                .setCurrentNode(new WorkflowTaskNode()
                        .setNodeKey("route-task")
                        .setSourceModelCode("model-task"))
                .setCurrentNodeInstance(new WorkflowNodeInstanceDocument()
                        .setNodeKey("instance-task")
                        .setStatus(WorkflowRuntimeProgressService.NODE_STATUS_READY))
                .setStartNodeRequest(false);
        TransformTaskInstanceDocument taskInstance = new TransformTaskInstanceDocument()
                .setSourceModelCode("model-task");
        taskInstance.setId(1002L);
        when(mongoTemplate.updateFirst(any(Query.class), any(Update.class), eq(WorkflowNodeInstanceDocument.class)))
                .thenReturn(UpdateResult.acknowledged(1, 1L, null));

        service.bindCurrentNodeIfNecessary(context, List.of(taskInstance));

        ArgumentCaptor<Update> workflowUpdateCaptor = ArgumentCaptor.forClass(Update.class);
        verify(mongoTemplate).updateFirst(any(Query.class), workflowUpdateCaptor.capture(), eq(WorkflowInstanceDocument.class));
        Document workflowSet = (Document) workflowUpdateCaptor.getValue().getUpdateObject().get("$set");
        assertThat(workflowSet.getString("currentNodeKey")).isEqualTo("instance-task");
    }

    @Test
    void bindCurrentNodeIfNecessaryBindsRetryByNodeInstanceTaskIdWhenSourceModelCodeMissing() {
        MongoTemplate mongoTemplate = mock(MongoTemplate.class);
        WorkflowMetricsService metricsService = mock(WorkflowMetricsService.class);
        WorkflowTaskNodeExecutionService service = new WorkflowTaskNodeExecutionService(mongoTemplate, metricsService);
        WorkflowTaskNode currentNode = new WorkflowTaskNode()
                .setNodeKey("start")
                .setSourceModelCode("model-start");
        WorkflowNodeInstanceDocument failedNode = new WorkflowNodeInstanceDocument()
                .setStatus(WorkflowRuntimeProgressService.NODE_STATUS_FAILED)
                .setTaskId("task-start")
                .setCurrentTaskInstanceId(1001L);
        WorkflowRuntimeContext context = new WorkflowRuntimeContext()
                .setWorkflowInstanceId("wf-1")
                .setCurrentNode(currentNode)
                .setCurrentNodeInstance(failedNode)
                .setStartNodeRequest(false);
        TransformTaskInstanceDocument retryTaskInstance = new TransformTaskInstanceDocument()
                .setTaskId("task-start");
        retryTaskInstance.setId(1002L);
        when(mongoTemplate.updateFirst(any(Query.class), any(Update.class), eq(WorkflowNodeInstanceDocument.class)))
                .thenReturn(UpdateResult.acknowledged(1, 1L, null));

        service.bindCurrentNodeIfNecessary(context, List.of(retryTaskInstance));

        ArgumentCaptor<Update> updateCaptor = ArgumentCaptor.forClass(Update.class);
        verify(mongoTemplate).updateFirst(any(Query.class), updateCaptor.capture(), eq(WorkflowNodeInstanceDocument.class));
        assertThat(((Document) updateCaptor.getValue().getUpdateObject().get("$set")).getLong("currentTaskInstanceId"))
                .isEqualTo(1002L);
    }

    @Test
    void bindCurrentNodeIfNecessaryAllowsSuccessfulNodeEvenWhenContextWasPreviouslyDuplicate() {
        MongoTemplate mongoTemplate = mock(MongoTemplate.class);
        WorkflowMetricsService metricsService = mock(WorkflowMetricsService.class);
        WorkflowTaskNodeExecutionService service = new WorkflowTaskNodeExecutionService(mongoTemplate, metricsService);
        TransformTaskInstanceDocument taskInstance = new TransformTaskInstanceDocument()
                .setSourceModelCode("model-task");
        taskInstance.setId(1002L);
        WorkflowRuntimeContext context = new WorkflowRuntimeContext()
                .setWorkflowInstanceId("wf-1")
                .setCurrentNode(new WorkflowTaskNode().setNodeKey("task").setSourceModelCode("model-task"))
                .setCurrentNodeInstance(new WorkflowNodeInstanceDocument()
                        .setStatus(WorkflowRuntimeProgressService.NODE_STATUS_SUCCESS)
                        .setCurrentTaskInstanceId(1001L))
                .setDuplicate(true);
        when(mongoTemplate.updateFirst(any(Query.class), any(Update.class), eq(WorkflowNodeInstanceDocument.class)))
                .thenReturn(UpdateResult.acknowledged(1, 1L, null));

        service.bindCurrentNodeIfNecessary(context, List.of(taskInstance));

        ArgumentCaptor<Update> updateCaptor = ArgumentCaptor.forClass(Update.class);
        verify(mongoTemplate).updateFirst(any(Query.class), updateCaptor.capture(), eq(WorkflowNodeInstanceDocument.class));
        assertThat(((Document) updateCaptor.getValue().getUpdateObject().get("$set")).getLong("currentTaskInstanceId"))
                .isEqualTo(1002L);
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
