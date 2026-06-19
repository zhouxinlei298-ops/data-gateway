package org.apollo.data.gateway.infrastructure.framework.workflow;

import org.apollo.data.gateway.infrastructure.entity.mongo.TransformTaskInstanceDocument;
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
    void progressByTaskInstancesMarksBoundNodeSuccessAndReleasesDownstreamNode() {
        MongoTemplate mongoTemplate = mock(MongoTemplate.class);
        WorkflowRuntimeProgressService service = newService(mongoTemplate);
        TransformTaskInstanceDocument taskInstance = new TransformTaskInstanceDocument()
                .setStatus(TaskStatusEnum.SUCCESS.getCode());
        taskInstance.setId(1001L);
        WorkflowNodeInstanceDocument startNode = new WorkflowNodeInstanceDocument()
                .setWorkflowInstanceId("wf-1")
                .setNodeKey("start")
                .setStatus(WorkflowRuntimeProgressService.NODE_STATUS_RUNNING)
                .setTransformTaskInstanceId(1001L);
        WorkflowNodeInstanceDocument successStartNode = new WorkflowNodeInstanceDocument()
                .setWorkflowInstanceId("wf-1")
                .setNodeKey("start")
                .setStatus(WorkflowRuntimeProgressService.NODE_STATUS_SUCCESS)
                .setOutput(Map.of("projectName", "Project A"))
                .setTransformTaskInstanceId(1001L);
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

        service.progressByTaskInstances(List.of(taskInstance));

        ArgumentCaptor<Update> updateCaptor = ArgumentCaptor.forClass(Update.class);
        verify(mongoTemplate, atLeastOnce()).updateFirst(any(Query.class), updateCaptor.capture(), any(Class.class));
        assertThat(updateCaptor.getAllValues())
                .anySatisfy(update -> assertThat(statusOf(update)).isEqualTo(WorkflowRuntimeProgressService.NODE_STATUS_SUCCESS))
                .anySatisfy(update -> assertThat(statusOf(update)).isEqualTo(WorkflowRuntimeProgressService.NODE_STATUS_READY));
        assertThat(updateCaptor.getAllValues())
                .anySatisfy(update -> assertThat(inputOf(update))
                        .containsEntry("projectCode", "P001")
                        .containsEntry("projectName", "Project A")
                        .containsKey("upstreamOutputs"));
    }

    @Test
    void failedNodeMarksWorkflowInstanceFailed() {
        MongoTemplate mongoTemplate = mock(MongoTemplate.class);
        WorkflowRuntimeProgressService service = newService(mongoTemplate);
        TransformTaskInstanceDocument taskInstance = new TransformTaskInstanceDocument()
                .setStatus(TaskStatusEnum.FAILED.getCode());
        taskInstance.setId(1001L);
        WorkflowNodeInstanceDocument failedNode = new WorkflowNodeInstanceDocument()
                .setWorkflowInstanceId("wf-1")
                .setNodeKey("start")
                .setStatus(WorkflowRuntimeProgressService.NODE_STATUS_RUNNING)
                .setTransformTaskInstanceId(1001L);
        when(mongoTemplate.findOne(any(Query.class), eq(WorkflowNodeInstanceDocument.class))).thenReturn(failedNode);
        when(mongoTemplate.find(any(Query.class), eq(WorkflowNodeInstanceDocument.class)))
                .thenReturn(List.of(failedNode.setStatus(WorkflowRuntimeProgressService.NODE_STATUS_FAILED)));

        service.progressByTaskInstances(List.of(taskInstance));

        ArgumentCaptor<Update> updateCaptor = ArgumentCaptor.forClass(Update.class);
        verify(mongoTemplate, atLeastOnce()).updateFirst(any(Query.class), updateCaptor.capture(), any(Class.class));
        assertThat(updateCaptor.getAllValues())
                .anySatisfy(update -> assertThat(statusOf(update)).isEqualTo(WorkflowRuntimeProgressService.NODE_STATUS_FAILED));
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
    void inputMappingsBuildDedicatedReadyNodeInput() {
        MongoTemplate mongoTemplate = mock(MongoTemplate.class);
        WorkflowRuntimeProgressService service = newService(mongoTemplate);
        WorkflowNodeInstanceDocument successStartNode = new WorkflowNodeInstanceDocument()
                .setWorkflowInstanceId("wf-1")
                .setNodeKey("start")
                .setStatus(WorkflowRuntimeProgressService.NODE_STATUS_SUCCESS)
                .setOutput(Map.of("orderId", "O1001"));
        WorkflowNodeInstanceDocument nextNode = new WorkflowNodeInstanceDocument()
                .setWorkflowInstanceId("wf-1")
                .setNodeKey("next")
                .setStatus(WorkflowRuntimeProgressService.NODE_STATUS_WAITING)
                .setDependsOnNodeKeys(List.of("start"))
                .setInputMappings("{\"targetOrderId\":\"$.upstreamOutputs.start.orderId\",\"project\":\"$.projectCode\"}");
        WorkflowNodeInstanceDocument readyNextNode = new WorkflowNodeInstanceDocument()
                .setWorkflowInstanceId("wf-1")
                .setNodeKey("next")
                .setStatus(WorkflowRuntimeProgressService.NODE_STATUS_READY)
                .setDependsOnNodeKeys(List.of("start"));
        when(mongoTemplate.findOne(any(Query.class), eq(WorkflowInstanceDocument.class)))
                .thenReturn(new WorkflowInstanceDocument().setContextData(Map.of("projectCode", "P001")));
        when(mongoTemplate.find(any(Query.class), eq(WorkflowNodeInstanceDocument.class)))
                .thenReturn(List.of(successStartNode, nextNode))
                .thenReturn(List.of(successStartNode, readyNextNode));

        service.progressWorkflowInstance("wf-1");

        ArgumentCaptor<Update> updateCaptor = ArgumentCaptor.forClass(Update.class);
        verify(mongoTemplate, atLeastOnce()).updateFirst(any(Query.class), updateCaptor.capture(), any(Class.class));
        assertThat(updateCaptor.getAllValues())
                .anySatisfy(update -> assertThat(inputOf(update))
                        .containsEntry("targetOrderId", "O1001")
                        .containsEntry("project", "P001")
                        .doesNotContainKey("upstreamOutputs"));
    }

    @Test
    void retryPolicyInputMappingsStillSupportedForCompatibility() {
        MongoTemplate mongoTemplate = mock(MongoTemplate.class);
        WorkflowRuntimeProgressService service = newService(mongoTemplate);
        WorkflowNodeInstanceDocument successStartNode = new WorkflowNodeInstanceDocument()
                .setWorkflowInstanceId("wf-1")
                .setNodeKey("start")
                .setStatus(WorkflowRuntimeProgressService.NODE_STATUS_SUCCESS)
                .setOutput(Map.of("orderId", "O1001"));
        WorkflowNodeInstanceDocument nextNode = new WorkflowNodeInstanceDocument()
                .setWorkflowInstanceId("wf-1")
                .setNodeKey("next")
                .setStatus(WorkflowRuntimeProgressService.NODE_STATUS_WAITING)
                .setDependsOnNodeKeys(List.of("start"))
                .setRetryPolicy("{\"inputMappings\":{\"targetOrderId\":\"$.upstreamOutputs.start.orderId\"}}");
        WorkflowNodeInstanceDocument readyNextNode = new WorkflowNodeInstanceDocument()
                .setWorkflowInstanceId("wf-1")
                .setNodeKey("next")
                .setStatus(WorkflowRuntimeProgressService.NODE_STATUS_READY)
                .setDependsOnNodeKeys(List.of("start"));
        when(mongoTemplate.findOne(any(Query.class), eq(WorkflowInstanceDocument.class)))
                .thenReturn(new WorkflowInstanceDocument().setContextData(Map.of("projectCode", "P001")));
        when(mongoTemplate.find(any(Query.class), eq(WorkflowNodeInstanceDocument.class)))
                .thenReturn(List.of(successStartNode, nextNode))
                .thenReturn(List.of(successStartNode, readyNextNode));

        service.progressWorkflowInstance("wf-1");

        ArgumentCaptor<Update> updateCaptor = ArgumentCaptor.forClass(Update.class);
        verify(mongoTemplate, atLeastOnce()).updateFirst(any(Query.class), updateCaptor.capture(), any(Class.class));
        assertThat(updateCaptor.getAllValues())
                .anySatisfy(update -> assertThat(inputOf(update))
                        .containsEntry("targetOrderId", "O1001")
                        .doesNotContainKey("upstreamOutputs"));
    }

    private String statusOf(Update update) {
        Object set = update.getUpdateObject().get("$set");
        if (set instanceof org.bson.Document document) {
            return document.getString("status");
        }
        return null;
    }

    private WorkflowRuntimeProgressService newService(MongoTemplate mongoTemplate) {
        return new WorkflowRuntimeProgressService(
                mongoTemplate,
                new WorkflowNodeInputMappingService(new WorkflowExpressionExtractor()));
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
}
