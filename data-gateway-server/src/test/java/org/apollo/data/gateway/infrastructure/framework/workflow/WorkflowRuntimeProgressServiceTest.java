package org.apollo.data.gateway.infrastructure.framework.workflow;

import org.apollo.data.gateway.infrastructure.entity.mongo.TransformTaskInstanceDocument;
import org.apollo.data.gateway.infrastructure.entity.mongo.TransformTaskLogDocument;
import org.apollo.data.gateway.infrastructure.entity.mongo.WorkflowInstanceDocument;
import org.apollo.data.gateway.infrastructure.entity.mongo.WorkflowNodeInstanceDocument;
import org.apollo.gateway.common.enums.TaskStatusEnum;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class WorkflowRuntimeProgressServiceTest {

    @Test
    void progressByTaskInstancesOnlyAdvancesStateMachineAfterNodeResultWasWritten() {
        MongoTemplate mongoTemplate = mock(MongoTemplate.class);
        WorkflowRuntimeProgressService service = newService(mongoTemplate);
        TransformTaskInstanceDocument taskInstance = new TransformTaskInstanceDocument()
                .setStatus(TaskStatusEnum.SUCCESS.getCode());
        taskInstance.setId(1001L);
        WorkflowNodeInstanceDocument startNode = new WorkflowNodeInstanceDocument()
                .setWorkflowInstanceId("wf-1")
                .setNodeKey("start")
                .setStatus(WorkflowRuntimeProgressService.NODE_STATUS_RUNNING)
                .setTransformTaskInstanceIds(List.of(1001L));
        WorkflowNodeInstanceDocument successStartNode = new WorkflowNodeInstanceDocument()
                .setWorkflowInstanceId("wf-1")
                .setNodeKey("start")
                .setStatus(WorkflowRuntimeProgressService.NODE_STATUS_SUCCESS)
                .setOutput(Map.of("projectName", "Project A"))
                .setTransformTaskInstanceIds(List.of(1001L));
        WorkflowNodeInstanceDocument nextNode = new WorkflowNodeInstanceDocument()
                .setWorkflowInstanceId("wf-1")
                .setNodeKey("next")
                .setStatus(WorkflowRuntimeProgressService.NODE_STATUS_WAITING)
                .setDependsOnNodeKeys(List.of("start"));
        WorkflowNodeInstanceDocument readyNextNode = new WorkflowNodeInstanceDocument()
                .setWorkflowInstanceId("wf-1")
                .setNodeKey("next")
                .setStatus(WorkflowRuntimeProgressService.NODE_STATUS_READY)
                .setDependsOnNodeKeys(List.of("start"));
        when(mongoTemplate.findOne(any(Query.class), eq(WorkflowNodeInstanceDocument.class))).thenReturn(startNode);
        when(mongoTemplate.findOne(any(Query.class), eq(WorkflowInstanceDocument.class)))
                .thenReturn(new WorkflowInstanceDocument().setContextData(Map.of("projectCode", "P001")));
        when(mongoTemplate.find(any(Query.class), eq(WorkflowNodeInstanceDocument.class)))
                .thenReturn(List.of(successStartNode, nextNode))
                .thenReturn(List.of(successStartNode, readyNextNode));

        service.progressByTaskInstances(List.of(taskInstance), List.of());

        ArgumentCaptor<Update> updateCaptor = ArgumentCaptor.forClass(Update.class);
        verify(mongoTemplate, atLeastOnce()).updateFirst(any(Query.class), updateCaptor.capture(), any(Class.class));
        assertThat(updateCaptor.getAllValues())
                .anySatisfy(update -> assertThat(statusOf(update)).isEqualTo(WorkflowRuntimeProgressService.NODE_STATUS_READY))
                .noneSatisfy(update -> assertThat(statusOf(update)).isEqualTo(WorkflowRuntimeProgressService.NODE_STATUS_SUCCESS));
        assertThat(updateCaptor.getAllValues())
                .anySatisfy(update -> assertThat(inputOf(update))
                        .containsEntry("projectCode", "P001")
                        .doesNotContainKey("projectName")
                        .doesNotContainKey("upstreamOutputs"));
    }

    @Test
    void failedNodeOnlyRefreshesWorkflowInstanceFailed() {
        MongoTemplate mongoTemplate = mock(MongoTemplate.class);
        WorkflowRuntimeProgressService service = newService(mongoTemplate);
        TransformTaskInstanceDocument taskInstance = new TransformTaskInstanceDocument()
                .setStatus(TaskStatusEnum.FAILED.getCode());
        taskInstance.setId(1001L);
        WorkflowNodeInstanceDocument failedNode = new WorkflowNodeInstanceDocument()
                .setWorkflowInstanceId("wf-1")
                .setNodeKey("start")
                .setStatus(WorkflowRuntimeProgressService.NODE_STATUS_RUNNING)
                .setTransformTaskInstanceIds(List.of(1001L));
        // 默认行为改为 CONTINUE，STOP 需显式设置
        failedNode.setFailStrategy(WorkflowRuntimeProgressService.FAIL_STRATEGY_STOP);
        WorkflowNodeInstanceDocument failedNodeResult = new WorkflowNodeInstanceDocument()
                .setWorkflowInstanceId("wf-1")
                .setNodeKey("start")
                .setStatus(WorkflowRuntimeProgressService.NODE_STATUS_FAILED)
                .setTransformTaskInstanceIds(List.of(1001L))
                .setFailStrategy(WorkflowRuntimeProgressService.FAIL_STRATEGY_STOP);
        when(mongoTemplate.findOne(any(Query.class), eq(WorkflowNodeInstanceDocument.class))).thenReturn(failedNode);
        when(mongoTemplate.find(any(Query.class), eq(WorkflowNodeInstanceDocument.class)))
                .thenReturn(List.of(failedNodeResult));

        service.progressByTaskInstances(List.of(taskInstance), List.of());

        ArgumentCaptor<Query> queryCaptor = ArgumentCaptor.forClass(Query.class);
        ArgumentCaptor<Update> updateCaptor = ArgumentCaptor.forClass(Update.class);
        verify(mongoTemplate, atLeastOnce()).updateFirst(queryCaptor.capture(), updateCaptor.capture(), any(Class.class));
        assertThat(updateCaptor.getAllValues())
                .anySatisfy(update -> assertThat(statusOf(update)).isEqualTo(WorkflowRuntimeProgressService.INSTANCE_STATUS_FAILED));
        assertThat(queryCaptor.getAllValues())
                .map(query -> query.getQueryObject().toJson())
                .noneSatisfy(queryJson -> assertThat(queryJson).contains("\"nodeKey\": \"start\""));
    }

    @Test
    void progressByTaskInstancesDoesNotWriteNodeResultOrErrorInfo() {
        MongoTemplate mongoTemplate = mock(MongoTemplate.class);
        WorkflowRuntimeProgressService service = newService(mongoTemplate);
        TransformTaskInstanceDocument taskInstance = new TransformTaskInstanceDocument()
                .setStatus(TaskStatusEnum.FAILED.getCode());
        taskInstance.setId(1001L);
        TransformTaskLogDocument taskLog = new TransformTaskLogDocument()
                .setInstanceId(1001L)
                .setErrorCode("A0415")
                .setErrorMessage("缺少必填字段: sectionsList.bondType (item 0)");
        WorkflowNodeInstanceDocument latestNode = new WorkflowNodeInstanceDocument()
                .setWorkflowInstanceId("wf-1")
                .setNodeKey("task")
                .setNodeType("TASK")
                .setStatus(WorkflowRuntimeProgressService.NODE_STATUS_FAILED)
                .setTransformTaskInstanceIds(List.of(1001L));
        WorkflowNodeInstanceDocument failedNode = new WorkflowNodeInstanceDocument()
                .setWorkflowInstanceId("wf-1")
                .setNodeKey("task")
                .setNodeType("TASK")
                .setStatus(WorkflowRuntimeProgressService.NODE_STATUS_FAILED)
                .setTransformTaskInstanceIds(List.of(1001L));
        when(mongoTemplate.findOne(any(Query.class), eq(WorkflowNodeInstanceDocument.class))).thenReturn(latestNode);
        when(mongoTemplate.find(any(Query.class), eq(WorkflowNodeInstanceDocument.class)))
                .thenReturn(List.of(failedNode));

        service.progressByTaskInstances(List.of(taskInstance), List.of(taskLog));

        ArgumentCaptor<Update> updateCaptor = ArgumentCaptor.forClass(Update.class);
        verify(mongoTemplate, atLeastOnce()).updateFirst(any(Query.class), updateCaptor.capture(), any(Class.class));
        assertThat(updateCaptor.getAllValues())
                .noneSatisfy(update -> assertThat(errorCodeOf(update)).isEqualTo("A0415"))
                .noneSatisfy(update -> assertThat(errorMessageOf(update)).isEqualTo("缺少必填字段: sectionsList.bondType (item 0)"));
    }

    @Test
    void progressByTaskInstancesDoesNotRegressSucceededNodeByStaleTaskInstance() {
        MongoTemplate mongoTemplate = mock(MongoTemplate.class);
        WorkflowRuntimeProgressService service = newService(mongoTemplate);
        TransformTaskInstanceDocument staleFailedTaskInstance = new TransformTaskInstanceDocument()
                .setStatus(TaskStatusEnum.FAILED.getCode());
        staleFailedTaskInstance.setId(1001L);
        WorkflowNodeInstanceDocument retryingNode = new WorkflowNodeInstanceDocument()
                .setWorkflowInstanceId("wf-1")
                .setNodeKey("task")
                .setStatus(WorkflowRuntimeProgressService.NODE_STATUS_RUNNING)
                .setTransformTaskInstanceIds(List.of(1001L, 1002L));
        when(mongoTemplate.findOne(any(Query.class), eq(WorkflowNodeInstanceDocument.class))).thenReturn(retryingNode);

        service.progressByTaskInstances(List.of(staleFailedTaskInstance), List.of());

        ArgumentCaptor<Query> queryCaptor = ArgumentCaptor.forClass(Query.class);
        verify(mongoTemplate).findOne(queryCaptor.capture(), eq(WorkflowNodeInstanceDocument.class));
        assertThat(queryCaptor.getValue().getQueryObject().toJson())
                .contains("transformTaskInstanceIds")
                .doesNotContain("currentTransformTaskInstanceId");
        ArgumentCaptor<Update> updateCaptor = ArgumentCaptor.forClass(Update.class);
        verify(mongoTemplate, org.mockito.Mockito.never()).updateFirst(any(Query.class), updateCaptor.capture(), any(Class.class));
        assertThat(updateCaptor.getAllValues())
                .noneSatisfy(update -> assertThat(statusOf(update)).isEqualTo(WorkflowRuntimeProgressService.NODE_STATUS_FAILED));
    }

    @Test
    void progressByTaskInstancesAdvancesWhenTaskInstanceIsLatestRetry() {
        MongoTemplate mongoTemplate = mock(MongoTemplate.class);
        WorkflowRuntimeProgressService service = newService(mongoTemplate);
        TransformTaskInstanceDocument retryTaskInstance = new TransformTaskInstanceDocument()
                .setStatus(TaskStatusEnum.SUCCESS.getCode());
        retryTaskInstance.setId(1002L);
        WorkflowNodeInstanceDocument retryingNode = new WorkflowNodeInstanceDocument()
                .setWorkflowInstanceId("wf-1")
                .setNodeKey("task")
                .setNodeType("TASK")
                .setStatus(WorkflowRuntimeProgressService.NODE_STATUS_RUNNING)
                .setTransformTaskInstanceIds(List.of(1001L, 1002L));
        WorkflowNodeInstanceDocument successNode = new WorkflowNodeInstanceDocument()
                .setWorkflowInstanceId("wf-1")
                .setNodeKey("task")
                .setNodeType("TASK")
                .setStatus(WorkflowRuntimeProgressService.NODE_STATUS_SUCCESS)
                .setTransformTaskInstanceIds(List.of(1001L, 1002L));
        when(mongoTemplate.findOne(any(Query.class), eq(WorkflowNodeInstanceDocument.class))).thenReturn(retryingNode);
        when(mongoTemplate.find(any(Query.class), eq(WorkflowNodeInstanceDocument.class))).thenReturn(List.of(successNode));

        service.progressByTaskInstances(List.of(retryTaskInstance), List.of());

        ArgumentCaptor<Update> updateCaptor = ArgumentCaptor.forClass(Update.class);
        verify(mongoTemplate, atLeastOnce()).updateFirst(any(Query.class), updateCaptor.capture(), any(Class.class));
        assertThat(updateCaptor.getAllValues())
                .anySatisfy(update -> assertThat(statusOf(update)).isEqualTo(WorkflowRuntimeProgressService.NODE_STATUS_SUCCESS));
    }

    @Test
    void progressByTaskInstancesDoesNotWriteNodeResultForLatestRetry() {
        MongoTemplate mongoTemplate = mock(MongoTemplate.class);
        WorkflowRuntimeProgressService service = newService(mongoTemplate);
        TransformTaskInstanceDocument retryTaskInstance = new TransformTaskInstanceDocument()
                .setStatus(TaskStatusEnum.SUCCESS.getCode());
        retryTaskInstance.setId(1002L);
        WorkflowNodeInstanceDocument retryingNode = new WorkflowNodeInstanceDocument()
                .setWorkflowInstanceId("wf-1")
                .setNodeKey("task")
                .setNodeType("TASK")
                .setStatus(WorkflowRuntimeProgressService.NODE_STATUS_RUNNING)
                .setTransformTaskInstanceIds(List.of(1001L, 1002L));
        WorkflowNodeInstanceDocument successNode = new WorkflowNodeInstanceDocument()
                .setWorkflowInstanceId("wf-1")
                .setNodeKey("task")
                .setNodeType("TASK")
                .setStatus(WorkflowRuntimeProgressService.NODE_STATUS_SUCCESS)
                .setTransformTaskInstanceIds(List.of(1001L, 1002L));
        when(mongoTemplate.findOne(any(Query.class), eq(WorkflowNodeInstanceDocument.class))).thenReturn(retryingNode);
        when(mongoTemplate.find(any(Query.class), eq(WorkflowNodeInstanceDocument.class))).thenReturn(List.of(successNode));

        service.progressByTaskInstances(List.of(retryTaskInstance), List.of());

        ArgumentCaptor<Query> queryCaptor = ArgumentCaptor.forClass(Query.class);
        verify(mongoTemplate, atLeastOnce()).updateFirst(queryCaptor.capture(), any(Update.class), any(Class.class));
        assertThat(queryCaptor.getAllValues())
                .map(query -> query.getQueryObject().toJson())
                .noneSatisfy(queryJson -> assertThat(queryJson).contains("\"nodeKey\": \"task\""));
    }

    @Test
    void continueFailureStrategyAllowsDownstreamNodeToBeReady() {
        MongoTemplate mongoTemplate = mock(MongoTemplate.class);
        WorkflowRuntimeProgressService service = newService(mongoTemplate);
        WorkflowNodeInstanceDocument failedStartNode = new WorkflowNodeInstanceDocument()
                .setWorkflowInstanceId("wf-1")
                .setNodeKey("start")
                .setStatus(WorkflowRuntimeProgressService.NODE_STATUS_FAILED)
                .setFailStrategy(WorkflowRuntimeProgressService.FAIL_STRATEGY_CONTINUE)
                .setOutput(Map.of("errorIgnored", true));
        WorkflowNodeInstanceDocument nextNode = new WorkflowNodeInstanceDocument()
                .setWorkflowInstanceId("wf-1")
                .setNodeKey("next")
                .setStatus(WorkflowRuntimeProgressService.NODE_STATUS_WAITING)
                .setDependsOnNodeKeys(List.of("start"));
        WorkflowNodeInstanceDocument readyNextNode = new WorkflowNodeInstanceDocument()
                .setWorkflowInstanceId("wf-1")
                .setNodeKey("next")
                .setStatus(WorkflowRuntimeProgressService.NODE_STATUS_READY)
                .setDependsOnNodeKeys(List.of("start"));
        when(mongoTemplate.findOne(any(Query.class), eq(WorkflowInstanceDocument.class)))
                .thenReturn(new WorkflowInstanceDocument().setContextData(Map.of("projectCode", "P001")));
        when(mongoTemplate.find(any(Query.class), eq(WorkflowNodeInstanceDocument.class)))
                .thenReturn(List.of(failedStartNode, nextNode))
                .thenReturn(List.of(failedStartNode, readyNextNode));

        service.progressWorkflowInstance("wf-1");

        ArgumentCaptor<Update> updateCaptor = ArgumentCaptor.forClass(Update.class);
        verify(mongoTemplate, atLeastOnce()).updateFirst(any(Query.class), updateCaptor.capture(), any(Class.class));
        assertThat(updateCaptor.getAllValues())
                .anySatisfy(update -> assertThat(statusOf(update)).isEqualTo(WorkflowRuntimeProgressService.NODE_STATUS_READY))
                .noneSatisfy(update -> assertThat(statusOf(update)).isEqualTo(WorkflowRuntimeProgressService.INSTANCE_STATUS_FAILED));
    }

    @Test
    void refreshWorkflowInstanceDoesNotOverrideCurrentNodeKeyFromExecutionContext() {
        MongoTemplate mongoTemplate = mock(MongoTemplate.class);
        WorkflowRuntimeProgressService service = newService(mongoTemplate);
        WorkflowNodeInstanceDocument startNode = new WorkflowNodeInstanceDocument()
                .setWorkflowInstanceId("wf-1")
                .setNodeKey("start")
                .setStatus(WorkflowRuntimeProgressService.NODE_STATUS_SUCCESS);
        WorkflowNodeInstanceDocument readyNode = new WorkflowNodeInstanceDocument()
                .setWorkflowInstanceId("wf-1")
                .setNodeKey("task_b")
                .setStatus(WorkflowRuntimeProgressService.NODE_STATUS_READY);
        WorkflowNodeInstanceDocument runningNode = new WorkflowNodeInstanceDocument()
                .setWorkflowInstanceId("wf-1")
                .setNodeKey("task_c")
                .setStatus(WorkflowRuntimeProgressService.NODE_STATUS_RUNNING);
        when(mongoTemplate.findOne(any(Query.class), eq(WorkflowInstanceDocument.class)))
                .thenReturn(new WorkflowInstanceDocument().setContextData(Map.of("projectCode", "P001")));
        when(mongoTemplate.find(any(Query.class), eq(WorkflowNodeInstanceDocument.class)))
                .thenReturn(List.of(startNode, readyNode, runningNode));

        service.progressWorkflowInstance("wf-1");

        ArgumentCaptor<Update> updateCaptor = ArgumentCaptor.forClass(Update.class);
        verify(mongoTemplate).updateFirst(any(Query.class), updateCaptor.capture(), eq(WorkflowInstanceDocument.class));
        org.bson.Document set = (org.bson.Document) updateCaptor.getValue().getUpdateObject().get("$set");
        assertThat(set.getString("status")).isEqualTo(WorkflowRuntimeProgressService.INSTANCE_STATUS_RUNNING);
        assertThat(set).doesNotContainKey("currentNodeKey");
        assertThat(set).doesNotContainKey("currentNodeKeys");
    }

    private String statusOf(Update update) {
        Object set = update.getUpdateObject().get("$set");
        if (set instanceof org.bson.Document document) {
            return document.getString("status");
        }
        return null;
    }

    private String errorCodeOf(Update update) {
        Object set = update.getUpdateObject().get("$set");
        if (set instanceof org.bson.Document document) {
            return document.getString("errorCode");
        }
        return null;
    }

    private String errorMessageOf(Update update) {
        Object set = update.getUpdateObject().get("$set");
        if (set instanceof org.bson.Document document) {
            return document.getString("errorMessage");
        }
        return null;
    }

    private WorkflowRuntimeProgressService newService(MongoTemplate mongoTemplate) {
        return new WorkflowRuntimeProgressService(mongoTemplate, mock(WorkflowMetricsService.class));
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> inputOf(Update update) {
        Object set = update.getUpdateObject().get("$set");
        if (set instanceof org.bson.Document document) {
            Object input = document.get("input");
            if (input instanceof Map<?, ?> map) {
                return (Map<String, Object>) map;
            }
        }
        return Map.of();
    }

    @Test
    void defaultFailStrategyIsContinueWhenNotSpecified() {
        MongoTemplate mongoTemplate = mock(MongoTemplate.class);
        WorkflowRuntimeProgressService service = newService(mongoTemplate);
        // 不设 failStrategy，验证默认行为是 CONTINUE：实例不会变 FAILED，下游节点被释放
        WorkflowNodeInstanceDocument failedStartNode = new WorkflowNodeInstanceDocument()
                .setWorkflowInstanceId("wf-1")
                .setNodeKey("start")
                .setStatus(WorkflowRuntimeProgressService.NODE_STATUS_FAILED);
        WorkflowNodeInstanceDocument nextNode = new WorkflowNodeInstanceDocument()
                .setWorkflowInstanceId("wf-1")
                .setNodeKey("next")
                .setStatus(WorkflowRuntimeProgressService.NODE_STATUS_WAITING)
                .setDependsOnNodeKeys(List.of("start"));
        WorkflowNodeInstanceDocument readyNextNode = new WorkflowNodeInstanceDocument()
                .setWorkflowInstanceId("wf-1")
                .setNodeKey("next")
                .setStatus(WorkflowRuntimeProgressService.NODE_STATUS_READY)
                .setDependsOnNodeKeys(List.of("start"));
        when(mongoTemplate.findOne(any(Query.class), eq(WorkflowInstanceDocument.class)))
                .thenReturn(new WorkflowInstanceDocument().setContextData(Map.of("projectCode", "P001")));
        when(mongoTemplate.find(any(Query.class), eq(WorkflowNodeInstanceDocument.class)))
                .thenReturn(List.of(failedStartNode, nextNode))
                .thenReturn(List.of(failedStartNode, readyNextNode));

        service.progressWorkflowInstance("wf-1");

        ArgumentCaptor<Update> updateCaptor = ArgumentCaptor.forClass(Update.class);
        verify(mongoTemplate, atLeastOnce()).updateFirst(any(Query.class), updateCaptor.capture(), any(Class.class));
        assertThat(updateCaptor.getAllValues())
                .anySatisfy(update -> assertThat(statusOf(update)).isEqualTo(WorkflowRuntimeProgressService.NODE_STATUS_READY))
                .noneSatisfy(update -> assertThat(statusOf(update)).isEqualTo(WorkflowRuntimeProgressService.INSTANCE_STATUS_FAILED));
    }
}
