package org.apollo.data.gateway.infrastructure.framework.workflow;

import org.apollo.data.gateway.domain.repository.workflow.WorkflowEdgeRepository;
import org.apollo.data.gateway.domain.repository.workflow.WorkflowTaskNodeRepository;
import org.apollo.data.gateway.infrastructure.entity.mongo.WorkflowInstanceDocument;
import org.apollo.data.gateway.infrastructure.entity.mongo.WorkflowNodeInstanceDocument;
import org.apollo.data.gateway.infrastructure.entity.mongo.WorkflowNodeRecordDocument;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowDefinition;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowEdge;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowTaskNode;
import org.apollo.data.gateway.infrastructure.framework.message.WorkflowRuntimeInitMessage;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;

import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class WorkflowRuntimeStoreServiceTest {

    @Test
    void resolveAppendRecordVersionGeneratesVersionWhenSourceVersionIsNull() throws Exception {
        WorkflowRuntimeStoreService service = new WorkflowRuntimeStoreService(null, null, null);
        Method method = WorkflowRuntimeStoreService.class.getDeclaredMethod("resolveAppendRecordVersion", Long.class);
        method.setAccessible(true);

        Object recordVersion = method.invoke(service, (Long) null);

        assertThat(recordVersion).isInstanceOf(Long.class);
        assertThat((Long) recordVersion).isPositive();
    }

    @Test
    void resolveAppendRecordVersionKeepsSourceVersionWhenPresent() throws Exception {
        WorkflowRuntimeStoreService service = new WorkflowRuntimeStoreService(null, null, null);
        Method method = WorkflowRuntimeStoreService.class.getDeclaredMethod("resolveAppendRecordVersion", Long.class);
        method.setAccessible(true);

        Object recordVersion = method.invoke(service, 1001L);

        assertThat(recordVersion).isEqualTo(1001L);
    }

    @Test
    void setRecordVersionOnInsertSkipsNullVersion() throws Exception {
        WorkflowRuntimeStoreService service = new WorkflowRuntimeStoreService(null, null, null);
        Method method = WorkflowRuntimeStoreService.class.getDeclaredMethod("setRecordVersionOnInsert", Update.class, Long.class);
        method.setAccessible(true);
        Update update = new Update().setOnInsert("recordKeyValue", "T001");

        method.invoke(service, update, null);

        org.bson.Document setOnInsert = (org.bson.Document) update.getUpdateObject().get("$setOnInsert");
        assertThat(setOnInsert).doesNotContainKey("recordVersion");
    }

    @Test
    void setRecordVersionOnInsertWritesNonNullVersion() throws Exception {
        WorkflowRuntimeStoreService service = new WorkflowRuntimeStoreService(null, null, null);
        Method method = WorkflowRuntimeStoreService.class.getDeclaredMethod("setRecordVersionOnInsert", Update.class, Long.class);
        method.setAccessible(true);
        Update update = new Update().setOnInsert("recordKeyValue", "T001");

        method.invoke(service, update, 1001L);

        org.bson.Document setOnInsert = (org.bson.Document) update.getUpdateObject().get("$setOnInsert");
        assertThat(setOnInsert.getLong("recordVersion")).isEqualTo(1001L);
    }

    @Test
    void persistRuntimeBuildsReadyNodeInputFromContextData() {
        WorkflowTaskNodeRepository nodeRepository = mock(WorkflowTaskNodeRepository.class);
        WorkflowEdgeRepository edgeRepository = mock(WorkflowEdgeRepository.class);
        MongoTemplate mongoTemplate = mock(MongoTemplate.class);
        WorkflowRuntimeStoreService service = new WorkflowRuntimeStoreService(
                nodeRepository,
                edgeRepository,
                mongoTemplate);

        WorkflowDefinition definition = new WorkflowDefinition()
                .setId(10L)
                .setWorkflowKey("wf-key")
                .setVersion(1)
                .setBizType("PROJECT")
                .setOrchestrationEnabled(Boolean.TRUE);
        WorkflowTaskNode triggerNode = new WorkflowTaskNode()
                .setNodeKey("start")
                .setSourceModelCode("model-start")
                .setSourceModelName("Start Model");
        WorkflowRuntimeContext context = new WorkflowRuntimeContext()
                .setWorkflowDefinition(definition)
                .setWorkflowInstanceId("wf-1")
                .setNewInstance(true)
                .setTriggerNode(triggerNode)
                .setBusinessKeyCode("projectCode")
                .setBusinessKeyValue("P001")
                .setContextData(Map.of("projectCode", "P001"));
        WorkflowNodeInstanceDocument currentNodeInstance = new WorkflowNodeInstanceDocument()
                .setTenantId("tenant-1")
                .setWorkflowInstanceId("wf-1")
                .setNodeKey("start")
                .setStatus(WorkflowRuntimeProgressService.NODE_STATUS_SUCCESS)
                .setOutput(Map.of("projectName", "Project A"));
        WorkflowTaskNode nextNode = new WorkflowTaskNode()
                .setNodeKey("next")
                .setNodeName("Next")
                .setNodeType("TASK")
                .setSourceModelCode("model-next")
                .setSourceModelName("Next Model");
        WorkflowEdge edge = new WorkflowEdge()
                .setFromNodeKey("start")
                .setToNodeKey("next");
        when(nodeRepository.listByWorkflowId(10L)).thenReturn(List.of(triggerNode, nextNode));
        when(edgeRepository.listByWorkflowId(10L)).thenReturn(List.of(edge));

        service.persistRuntime(new WorkflowRuntimeInitMessage()
                .setRuntimeContext(context)
                .setCurrentNodeInstance(currentNodeInstance));

        ArgumentCaptor<Update> updateCaptor = ArgumentCaptor.forClass(Update.class);
        verify(mongoTemplate, atLeastOnce()).upsert(any(Query.class), updateCaptor.capture(), eq(WorkflowNodeInstanceDocument.class));
        assertThat(updateCaptor.getAllValues())
                .anySatisfy(update -> assertThat(inputOnInsert(update))
                        .containsEntry("projectCode", "P001")
                        .doesNotContainKey("projectName")
                        .doesNotContainKey("upstreamOutputs"));
    }

    @Test
    void persistRuntimeIgnoresEdgesWhenOrchestrationDisabled() {
        WorkflowTaskNodeRepository nodeRepository = mock(WorkflowTaskNodeRepository.class);
        WorkflowEdgeRepository edgeRepository = mock(WorkflowEdgeRepository.class);
        MongoTemplate mongoTemplate = mock(MongoTemplate.class);
        WorkflowRuntimeStoreService service = new WorkflowRuntimeStoreService(
                nodeRepository,
                edgeRepository,
                mongoTemplate);

        WorkflowDefinition definition = new WorkflowDefinition()
                .setId(10L)
                .setWorkflowKey("wf-key")
                .setVersion(1)
                .setBizType("PROJECT")
                .setOrchestrationEnabled(Boolean.FALSE);
        WorkflowTaskNode triggerNode = new WorkflowTaskNode()
                .setNodeKey("start")
                .setSourceModelCode("model-start");
        WorkflowRuntimeContext context = new WorkflowRuntimeContext()
                .setWorkflowDefinition(definition)
                .setWorkflowInstanceId("wf-1")
                .setNewInstance(true)
                .setTriggerNode(triggerNode)
                .setBusinessKeyCode("projectCode")
                .setBusinessKeyValue("P001")
                .setContextData(Map.of("projectCode", "P001"));
        WorkflowNodeInstanceDocument currentNodeInstance = new WorkflowNodeInstanceDocument()
                .setTenantId("tenant-1")
                .setWorkflowInstanceId("wf-1")
                .setNodeKey("start")
                .setStatus(WorkflowRuntimeProgressService.NODE_STATUS_SUCCESS)
                .setOutput(Map.of("projectName", "Project A"));
        WorkflowTaskNode nextNode = new WorkflowTaskNode()
                .setNodeKey("next")
                .setNodeName("Next")
                .setNodeType("TASK")
                .setSourceModelCode("model-next");
        when(nodeRepository.listByWorkflowId(10L)).thenReturn(List.of(triggerNode, nextNode));

        service.persistRuntime(new WorkflowRuntimeInitMessage()
                .setRuntimeContext(context)
                .setCurrentNodeInstance(currentNodeInstance));

        ArgumentCaptor<Update> updateCaptor = ArgumentCaptor.forClass(Update.class);
        verify(mongoTemplate, atLeastOnce()).upsert(any(Query.class), updateCaptor.capture(), eq(WorkflowNodeInstanceDocument.class));
        assertThat(updateCaptor.getAllValues())
                .anySatisfy(update -> {
                    Map<String, Object> input = inputOnInsert(update);
                    assertThat(input).containsEntry("projectCode", "P001");
                    assertThat(input).doesNotContainKey("upstreamOutputs");
                    assertThat(statusOnInsert(update)).isEqualTo(WorkflowRuntimeProgressService.NODE_STATUS_READY);
                });
        verify(edgeRepository, org.mockito.Mockito.never()).listByWorkflowId(10L);
    }

    @Test
    void persistRuntimeUpdatesExistingStartRetryNodeResultWithoutReinitializingWorkflow() {
        WorkflowTaskNodeRepository nodeRepository = mock(WorkflowTaskNodeRepository.class);
        WorkflowEdgeRepository edgeRepository = mock(WorkflowEdgeRepository.class);
        MongoTemplate mongoTemplate = mock(MongoTemplate.class);
        WorkflowRuntimeStoreService service = new WorkflowRuntimeStoreService(
                nodeRepository,
                edgeRepository,
                mongoTemplate);

        WorkflowDefinition definition = new WorkflowDefinition()
                .setId(10L)
                .setWorkflowKey("wf-key")
                .setVersion(1)
                .setBizType("PROJECT")
                .setOrchestrationEnabled(Boolean.TRUE);
        WorkflowTaskNode triggerNode = new WorkflowTaskNode()
                .setNodeKey("start")
                .setNodeType("START")
                .setSourceModelCode("model-start");
        WorkflowNodeInstanceDocument failedNode = new WorkflowNodeInstanceDocument()
                .setWorkflowInstanceId("wf-1")
                .setNodeKey("start")
                .setStatus(WorkflowRuntimeProgressService.NODE_STATUS_FAILED)
                .setTransformTaskInstanceIds(List.of(1001L));
        WorkflowRuntimeContext context = new WorkflowRuntimeContext()
                .setWorkflowDefinition(definition)
                .setWorkflowInstanceId("wf-1")
                .setTriggerNode(triggerNode)
                .setCurrentNode(triggerNode)
                .setCurrentNodeInstance(failedNode)
                .setNewInstance(false)
                .setStartNodeRequest(false)
                .setBusinessKeyCode("projectCode")
                .setBusinessKeyValue("P001")
                .setContextData(Map.of("projectCode", "P001"));
        WorkflowNodeInstanceDocument retryNodeInstance = new WorkflowNodeInstanceDocument()
                .setTenantId("tenant-1")
                .setWorkflowInstanceId("wf-1")
                .setNodeKey("start")
                .setStatus(WorkflowRuntimeProgressService.NODE_STATUS_SUCCESS)
                .setOutput(Map.of("ok", 1))
                .setTransformTaskInstanceIds(List.of(1002L));
        when(mongoTemplate.findOne(any(Query.class), eq(WorkflowInstanceDocument.class)))
                .thenReturn(new WorkflowInstanceDocument().setWorkflowInstanceId("wf-1"));

        service.persistRuntime(new WorkflowRuntimeInitMessage()
                .setRuntimeContext(context)
                .setCurrentNodeInstance(retryNodeInstance));

        ArgumentCaptor<Update> updateCaptor = ArgumentCaptor.forClass(Update.class);
        verify(mongoTemplate).updateFirst(any(Query.class), updateCaptor.capture(), eq(WorkflowNodeInstanceDocument.class));
        org.bson.Document set = (org.bson.Document) updateCaptor.getValue().getUpdateObject().get("$set");
        assertThat(set.getString("status")).isEqualTo(WorkflowRuntimeProgressService.NODE_STATUS_SUCCESS);
        assertThat(set.get("output")).isEqualTo(Map.of("ok", 1));
        assertThat(updateCaptor.getValue().getUpdateObject()).doesNotContainKey("$setOnInsert");
        verify(nodeRepository, org.mockito.Mockito.never()).listByWorkflowId(10L);
        verify(edgeRepository, org.mockito.Mockito.never()).listByWorkflowId(10L);
    }

    @Test
    void persistRuntimeUpdatesExistingTaskRetryNodeResultWithoutReinitializingWorkflow() {
        WorkflowTaskNodeRepository nodeRepository = mock(WorkflowTaskNodeRepository.class);
        WorkflowEdgeRepository edgeRepository = mock(WorkflowEdgeRepository.class);
        MongoTemplate mongoTemplate = mock(MongoTemplate.class);
        WorkflowRuntimeStoreService service = new WorkflowRuntimeStoreService(
                nodeRepository,
                edgeRepository,
                mongoTemplate);

        WorkflowDefinition definition = new WorkflowDefinition()
                .setId(10L)
                .setWorkflowKey("wf-key")
                .setVersion(1)
                .setBizType("PROJECT");
        WorkflowTaskNode taskNode = new WorkflowTaskNode()
                .setNodeKey("task")
                .setNodeType("TASK")
                .setSourceModelCode("model-task");
        WorkflowNodeInstanceDocument failedNode = new WorkflowNodeInstanceDocument()
                .setWorkflowInstanceId("wf-1")
                .setNodeKey("task")
                .setStatus(WorkflowRuntimeProgressService.NODE_STATUS_FAILED)
                .setTransformTaskInstanceIds(List.of(1001L));
        WorkflowRuntimeContext context = new WorkflowRuntimeContext()
                .setWorkflowDefinition(definition)
                .setWorkflowInstanceId("wf-1")
                .setCurrentNode(taskNode)
                .setCurrentNodeInstance(failedNode)
                .setNewInstance(false)
                .setBusinessKeyCode("projectCode")
                .setBusinessKeyValue("P001");
        WorkflowNodeInstanceDocument retryNodeInstance = new WorkflowNodeInstanceDocument()
                .setTenantId("tenant-1")
                .setWorkflowInstanceId("wf-1")
                .setNodeKey("task")
                .setStatus(WorkflowRuntimeProgressService.NODE_STATUS_FAILED)
                .setOutput(Map.of())
                .setErrorCode("A0415")
                .setErrorMessage("缺少必填字段")
                .setTransformTaskInstanceIds(List.of(1002L));
        when(mongoTemplate.findOne(any(Query.class), eq(WorkflowInstanceDocument.class)))
                .thenReturn(new WorkflowInstanceDocument().setWorkflowInstanceId("wf-1"));

        service.persistRuntime(new WorkflowRuntimeInitMessage()
                .setRuntimeContext(context)
                .setCurrentNodeInstance(retryNodeInstance));

        ArgumentCaptor<Update> updateCaptor = ArgumentCaptor.forClass(Update.class);
        verify(mongoTemplate).updateFirst(any(Query.class), updateCaptor.capture(), eq(WorkflowNodeInstanceDocument.class));
        org.bson.Document set = (org.bson.Document) updateCaptor.getValue().getUpdateObject().get("$set");
        assertThat(set.getString("status")).isEqualTo(WorkflowRuntimeProgressService.NODE_STATUS_FAILED);
        assertThat(set.getString("errorCode")).isEqualTo("A0415");
        assertThat(set.getString("errorMessage")).isEqualTo("缺少必填字段");
        assertThat(updateCaptor.getValue().getUpdateObject()).doesNotContainKey("$setOnInsert");
        ArgumentCaptor<Update> workflowUpdateCaptor = ArgumentCaptor.forClass(Update.class);
        verify(mongoTemplate).updateFirst(any(Query.class), workflowUpdateCaptor.capture(), eq(WorkflowInstanceDocument.class));
        org.bson.Document workflowSet = (org.bson.Document) workflowUpdateCaptor.getValue().getUpdateObject().get("$set");
        assertThat(workflowSet.getString("currentNodeKey")).isEqualTo("task");
        assertThat(workflowSet).doesNotContainKey("currentNodeKeys");
        verify(nodeRepository, org.mockito.Mockito.never()).listByWorkflowId(10L);
        verify(edgeRepository, org.mockito.Mockito.never()).listByWorkflowId(10L);
    }

    @Test
    void persistRuntimeUpsertsRepeatableNodeRecordForEachBusinessRecord() {
        WorkflowTaskNodeRepository nodeRepository = mock(WorkflowTaskNodeRepository.class);
        WorkflowEdgeRepository edgeRepository = mock(WorkflowEdgeRepository.class);
        MongoTemplate mongoTemplate = mock(MongoTemplate.class);
        WorkflowRuntimeStoreService service = new WorkflowRuntimeStoreService(
                nodeRepository,
                edgeRepository,
                mongoTemplate);

        WorkflowDefinition definition = new WorkflowDefinition()
                .setId(10L)
                .setWorkflowKey("wf-key")
                .setVersion(1)
                .setBizType("PROJECT");
        WorkflowTaskNode tradeNode = new WorkflowTaskNode()
                .setNodeKey("trade")
                .setNodeType("TASK")
                .setSourceModelCode("model-trade");
        WorkflowRuntimeContext context = new WorkflowRuntimeContext()
                .setWorkflowDefinition(definition)
                .setWorkflowInstanceId("wf-1")
                .setCurrentNode(tradeNode)
                .setCurrentNodeInstance(new WorkflowNodeInstanceDocument()
                        .setWorkflowInstanceId("wf-1")
                        .setNodeKey("trade")
                        .setStatus(WorkflowRuntimeProgressService.NODE_STATUS_SUCCESS)
                        .setTransformTaskInstanceIds(List.of(1001L)))
                .setNewInstance(false)
                .setBusinessKeyCode("projectCode")
                .setBusinessKeyValue("P001");
        WorkflowNodeInstanceDocument tradeRecordResult = new WorkflowNodeInstanceDocument()
                .setTenantId("tenant-1")
                .setWorkflowInstanceId("wf-1")
                .setNodeKey("trade")
                .setNodeName("交易")
                .setNodeType("TASK")
                .setStatus(WorkflowRuntimeProgressService.NODE_STATUS_SUCCESS)
                .setTriggerMode("REPEATABLE")
                .setRecordKeyCode("tradeNo")
                .setRecordKeyName("交易号")
                .setRecordKeyExpr("$.tradeNo")
                .setRecordKeyValue("T001")
                .setRepeatPolicy("UPSERT")
                .setCompletionPolicy("ALL_SUCCESS")
                .setInput(Map.of("tradeNo", "T001", "amount", 100))
                .setOutput(Map.of("accepted", true))
                .setTransformTaskInstanceIds(List.of(1002L));
        when(mongoTemplate.findOne(any(Query.class), eq(WorkflowInstanceDocument.class)))
                .thenReturn(new WorkflowInstanceDocument().setWorkflowInstanceId("wf-1"));

        service.persistRuntime(new WorkflowRuntimeInitMessage()
                .setRuntimeContext(context)
                .setCurrentNodeInstance(tradeRecordResult));

        ArgumentCaptor<Query> queryCaptor = ArgumentCaptor.forClass(Query.class);
        ArgumentCaptor<Update> updateCaptor = ArgumentCaptor.forClass(Update.class);
        verify(mongoTemplate).upsert(queryCaptor.capture(), updateCaptor.capture(), eq(WorkflowNodeRecordDocument.class));
        assertThat(queryCaptor.getValue().getQueryObject().toJson())
                .contains("wf-1")
                .contains("trade")
                .contains("T001");
        org.bson.Document update = updateCaptor.getValue().getUpdateObject();
        org.bson.Document set = (org.bson.Document) update.get("$set");
        assertThat(set.getString("status")).isEqualTo(WorkflowRuntimeProgressService.NODE_STATUS_SUCCESS);
        assertThat(set.get("output")).isEqualTo(Map.of("accepted", true));
        assertThat((org.bson.Document) update.get("$addToSet")).containsKey("transformTaskInstanceIds");
    }

    @Test
    void persistRuntimeUpdatesExistingNodeAndBindsTaskHistoryWhenContextNodeInstanceMissing() {
        WorkflowTaskNodeRepository nodeRepository = mock(WorkflowTaskNodeRepository.class);
        WorkflowEdgeRepository edgeRepository = mock(WorkflowEdgeRepository.class);
        MongoTemplate mongoTemplate = mock(MongoTemplate.class);
        WorkflowRuntimeStoreService service = new WorkflowRuntimeStoreService(
                nodeRepository,
                edgeRepository,
                mongoTemplate);

        WorkflowDefinition definition = new WorkflowDefinition()
                .setId(10L)
                .setWorkflowKey("wf-key")
                .setVersion(1)
                .setBizType("PROJECT");
        WorkflowTaskNode taskNode = new WorkflowTaskNode()
                .setNodeKey("task")
                .setNodeType("TASK")
                .setSourceModelCode("model-task");
        WorkflowRuntimeContext context = new WorkflowRuntimeContext()
                .setWorkflowDefinition(definition)
                .setWorkflowInstanceId("wf-1")
                .setCurrentNode(taskNode)
                .setNewInstance(false)
                .setBusinessKeyCode("projectCode")
                .setBusinessKeyValue("P001");
        WorkflowNodeInstanceDocument retryNodeInstance = new WorkflowNodeInstanceDocument()
                .setTenantId("tenant-1")
                .setWorkflowInstanceId("wf-1")
                .setNodeKey("task")
                .setStatus(WorkflowRuntimeProgressService.NODE_STATUS_SUCCESS)
                .setOutput(Map.of("ok", 1))
                .setTransformTaskInstanceIds(List.of(1002L));
        when(mongoTemplate.findOne(any(Query.class), eq(WorkflowInstanceDocument.class)))
                .thenReturn(new WorkflowInstanceDocument().setWorkflowInstanceId("wf-1"));

        service.persistRuntime(new WorkflowRuntimeInitMessage()
                .setRuntimeContext(context)
                .setCurrentNodeInstance(retryNodeInstance));

        ArgumentCaptor<Query> queryCaptor = ArgumentCaptor.forClass(Query.class);
        ArgumentCaptor<Update> updateCaptor = ArgumentCaptor.forClass(Update.class);
        verify(mongoTemplate).updateFirst(queryCaptor.capture(), updateCaptor.capture(), eq(WorkflowNodeInstanceDocument.class));
        assertThat(queryCaptor.getValue().getQueryObject().toJson())
                .contains("\"workflowInstanceId\": \"wf-1\"")
                .contains("\"nodeKey\": \"task\"")
                .doesNotContain("$size");
        org.bson.Document update = updateCaptor.getValue().getUpdateObject();
        assertThat((org.bson.Document) update.get("$addToSet")).isNotNull();
        assertThat(((org.bson.Document) update.get("$set")).getString("status"))
                .isEqualTo(WorkflowRuntimeProgressService.NODE_STATUS_SUCCESS);
        verify(nodeRepository, never()).listByWorkflowId(10L);
        verify(edgeRepository, never()).listByWorkflowId(10L);
    }

    @Test
    void persistRuntimeInitializesWhenContextSaysExistingButWorkflowInstanceMissing() {
        WorkflowTaskNodeRepository nodeRepository = mock(WorkflowTaskNodeRepository.class);
        WorkflowEdgeRepository edgeRepository = mock(WorkflowEdgeRepository.class);
        MongoTemplate mongoTemplate = mock(MongoTemplate.class);
        WorkflowRuntimeStoreService service = new WorkflowRuntimeStoreService(
                nodeRepository,
                edgeRepository,
                mongoTemplate);

        WorkflowDefinition definition = new WorkflowDefinition()
                .setId(10L)
                .setWorkflowKey("wf-key")
                .setVersion(1)
                .setBizType("PROJECT")
                .setOrchestrationEnabled(Boolean.FALSE);
        WorkflowTaskNode startNode = new WorkflowTaskNode()
                .setNodeKey("start")
                .setNodeType("START")
                .setSourceModelCode("model-start");
        WorkflowRuntimeContext context = new WorkflowRuntimeContext()
                .setWorkflowDefinition(definition)
                .setWorkflowInstanceId("wf-1")
                .setTriggerNode(startNode)
                .setCurrentNode(startNode)
                .setNewInstance(false)
                .setBusinessKeyCode("projectCode")
                .setBusinessKeyValue("P001")
                .setContextData(Map.of("projectCode", "P001"));
        WorkflowNodeInstanceDocument startNodeInstance = new WorkflowNodeInstanceDocument()
                .setTenantId("tenant-1")
                .setWorkflowInstanceId("wf-1")
                .setNodeKey("start")
                .setStatus(WorkflowRuntimeProgressService.NODE_STATUS_SUCCESS)
                .setTransformTaskInstanceIds(List.of(1001L));
        WorkflowTaskNode nextNode = new WorkflowTaskNode()
                .setNodeKey("next")
                .setNodeName("Next")
                .setNodeType("TASK")
                .setSourceModelCode("model-next");
        when(mongoTemplate.findOne(any(Query.class), eq(WorkflowInstanceDocument.class))).thenReturn(null);
        when(nodeRepository.listByWorkflowId(10L)).thenReturn(List.of(startNode, nextNode));

        service.persistRuntime(new WorkflowRuntimeInitMessage()
                .setRuntimeContext(context)
                .setCurrentNodeInstance(startNodeInstance));

        verify(mongoTemplate, atLeastOnce()).upsert(any(Query.class), any(Update.class), eq(WorkflowInstanceDocument.class));
        verify(mongoTemplate, atLeastOnce()).upsert(any(Query.class), any(Update.class), eq(WorkflowNodeInstanceDocument.class));
        verify(mongoTemplate, never()).updateFirst(any(Query.class), any(Update.class), eq(WorkflowNodeInstanceDocument.class));
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> inputOnInsert(Update update) {
        Object setOnInsert = update.getUpdateObject().get("$setOnInsert");
        if (setOnInsert instanceof org.bson.Document document) {
            Object input = document.get("input");
            if (input instanceof Map<?, ?> map) {
                return (Map<String, Object>) map;
            }
        }
        return Map.of();
    }

    private Object statusOnInsert(Update update) {
        Object setOnInsert = update.getUpdateObject().get("$setOnInsert");
        if (setOnInsert instanceof org.bson.Document document) {
            return document.get("status");
        }
        return null;
    }
}
