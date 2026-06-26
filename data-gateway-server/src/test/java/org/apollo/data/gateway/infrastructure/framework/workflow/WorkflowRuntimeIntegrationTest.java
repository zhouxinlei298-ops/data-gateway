package org.apollo.data.gateway.infrastructure.framework.workflow;

import com.github.sparkzxl.core.context.RequestLocalContextHolder;
import org.apollo.data.gateway.domain.repository.workflow.WorkflowEdgeRepository;
import org.apollo.data.gateway.domain.repository.workflow.WorkflowTaskNodeRepository;
import org.apollo.data.gateway.infrastructure.entity.mongo.TransformTaskInstanceDocument;
import org.apollo.data.gateway.infrastructure.entity.mongo.WorkflowInstanceDocument;
import org.apollo.data.gateway.infrastructure.entity.mongo.WorkflowNodeInstanceDocument;
import org.apollo.data.gateway.infrastructure.entity.mongo.WorkflowNodeRecordDocument;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowDefinition;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowEdge;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowTaskNode;
import org.bson.Document;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.mongodb.core.BulkOperations;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeast;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 工作流运行期集成测试：连接 StoreService（初始化）和 ProgressService（推进）的完整流程。
 *
 * @author zhouxinlei
 * @since 2026-06-21
 */
class WorkflowRuntimeIntegrationTest {

    private MongoTemplate mongoTemplate;
    private BulkOperations bulkOperations;
    private WorkflowTaskNodeRepository nodeRepository;
    private WorkflowEdgeRepository edgeRepository;
    private WorkflowRuntimeStoreService storeService;
    private WorkflowRuntimeProgressService progressService;

    @BeforeEach
    void setUp() {
        mongoTemplate = mock(MongoTemplate.class);
        bulkOperations = mock(BulkOperations.class);
        nodeRepository = mock(WorkflowTaskNodeRepository.class);
        edgeRepository = mock(WorkflowEdgeRepository.class);
        when(mongoTemplate.bulkOps(any(), eq(WorkflowNodeInstanceDocument.class))).thenReturn(bulkOperations);
        when(bulkOperations.upsert(any(Query.class), any(Update.class))).thenReturn(bulkOperations);
        when(bulkOperations.execute()).thenReturn(mock(com.mongodb.bulk.BulkWriteResult.class));
        storeService = new WorkflowRuntimeStoreService(nodeRepository, edgeRepository, mongoTemplate);
        progressService = new WorkflowRuntimeProgressService(mongoTemplate, mock(WorkflowMetricsService.class));
        RequestLocalContextHolder.setTenantId("tenant-1");
    }

    @AfterEach
    void tearDown() {
        RequestLocalContextHolder.remove();
    }

    /**
     * 场景一：关闭编排连线。
     * START 触发后，后续节点 b/c/d 全部初始化为 READY，外部请求可直接执行。
     */
    @Test
    void disabledOrchestration_allNodesReadyAfterInit() {
        WorkflowDefinition definition = definition(false);
        WorkflowTaskNode startNode = node("start", "START", "model-start");
        WorkflowTaskNode taskB = node("task_b", "TASK", "model-b");
        WorkflowTaskNode taskC = node("task_c", "TASK", "model-c");
        WorkflowTaskNode endNode = node("end", "END", "model-end");
        when(nodeRepository.listByWorkflowId(10L)).thenReturn(List.of(startNode, taskB, taskC, endNode));

        WorkflowRuntimeContext context = runtimeContext(definition, startNode);
        WorkflowNodeInstanceDocument startInstance = nodeInstance("start", WorkflowRuntimeProgressService.NODE_STATUS_SUCCESS);

        storeService.persistRuntime(context, startInstance);

        // Verify all non-START nodes are upserted with READY status
        List<Update> updates = captureUpserts();
        assertThat(findNodeUpdate(updates, "task_b").status()).isEqualTo(WorkflowRuntimeProgressService.NODE_STATUS_READY);
        assertThat(findNodeUpdate(updates, "task_c").status()).isEqualTo(WorkflowRuntimeProgressService.NODE_STATUS_READY);
        assertThat(findNodeUpdate(updates, "end").status()).isEqualTo(WorkflowRuntimeProgressService.NODE_STATUS_READY);
        // No edges queried
        verify(edgeRepository, org.mockito.Mockito.never()).listByWorkflowId(any());
    }

    @Test
    void persistRuntimeScopesExistingInstanceAndNodeUpsertsByTenant() {
        WorkflowDefinition definition = definition(false);
        WorkflowTaskNode startNode = node("start", "START", "model-start");
        WorkflowTaskNode taskB = node("task_b", "TASK", "model-b");
        when(nodeRepository.listByWorkflowId(10L)).thenReturn(List.of(startNode, taskB));

        WorkflowRuntimeContext context = runtimeContext(definition, startNode);
        WorkflowNodeInstanceDocument startInstance = nodeInstance("start", WorkflowRuntimeProgressService.NODE_STATUS_SUCCESS);

        storeService.persistRuntime(context, startInstance);

        ArgumentCaptor<Query> existsQueryCaptor = ArgumentCaptor.forClass(Query.class);
        verify(mongoTemplate).exists(existsQueryCaptor.capture(), eq(WorkflowInstanceDocument.class));
        assertThat(existsQueryCaptor.getValue().getQueryObject().toJson())
                .contains("\"tenantId\": \"tenant-1\"")
                .contains("\"workflowInstanceId\": \"wf-1\"");

        ArgumentCaptor<Query> nodeUpsertQueryCaptor = ArgumentCaptor.forClass(Query.class);
        verify(mongoTemplate).upsert(nodeUpsertQueryCaptor.capture(), any(Update.class), eq(WorkflowNodeInstanceDocument.class));
        assertThat(nodeUpsertQueryCaptor.getValue().getQueryObject().toJson())
                .contains("\"tenantId\": \"tenant-1\"")
                .contains("\"workflowInstanceId\": \"wf-1\"")
                .contains("\"nodeKey\": \"start\"");

        ArgumentCaptor<Query> bulkQueryCaptor = ArgumentCaptor.forClass(Query.class);
        verify(bulkOperations).upsert(bulkQueryCaptor.capture(), any(Update.class));
        assertThat(bulkQueryCaptor.getValue().getQueryObject().toJson())
                .contains("\"tenantId\": \"tenant-1\"")
                .contains("\"workflowInstanceId\": \"wf-1\"")
                .contains("\"nodeKey\": \"task_b\"");
    }

    @Test
    void progressByTaskInstancesFindsNodeRecordsByTenantAndTaskInstance() {
        TransformTaskInstanceDocument taskInstance = new TransformTaskInstanceDocument()
                .setTenantId("tenant-2");
        taskInstance.setId(1002L);
        when(mongoTemplate.find(any(Query.class), eq(WorkflowNodeRecordDocument.class)))
                .thenReturn(List.of());

        progressService.progressByTaskInstances(List.of(taskInstance), List.of());

        ArgumentCaptor<Query> queryCaptor = ArgumentCaptor.forClass(Query.class);
        verify(mongoTemplate).find(queryCaptor.capture(), eq(WorkflowNodeRecordDocument.class));
        assertThat(queryCaptor.getValue().getQueryObject().toJson())
                .contains("\"tenantId\": \"tenant-2\"")
                .contains("\"taskInstanceId\": 1002");
    }

    /**
     * 场景二：开启编排连线 b -> c -> d。
     * 初始化后 b=READY, c=WAITING(dependsOn=b), d=WAITING(dependsOn=c)。
     * b 完成后推进，c 变 READY；c 完成后推进，d 变 READY。
     */
    @Test
    void enabledOrchestration_dependencyChainPropagatesReadyStatus() {
        WorkflowDefinition definition = definition(true);
        WorkflowTaskNode startNode = node("start", "START", "model-start");
        WorkflowTaskNode taskB = node("task_b", "TASK", "model-b");
        WorkflowTaskNode taskC = node("task_c", "TASK", "model-c");
        WorkflowTaskNode taskD = node("task_d", "TASK", "model-d");
        WorkflowEdge edgeBC = edge("task_b", "task_c");
        WorkflowEdge edgeCD = edge("task_c", "task_d");
        when(nodeRepository.listByWorkflowId(10L)).thenReturn(List.of(startNode, taskB, taskC, taskD));
        when(edgeRepository.listByWorkflowId(10L)).thenReturn(List.of(edgeBC, edgeCD));

        WorkflowRuntimeContext context = runtimeContext(definition, startNode);
        WorkflowNodeInstanceDocument startInstance = nodeInstance("start", WorkflowRuntimeProgressService.NODE_STATUS_SUCCESS);

        storeService.persistRuntime(context, startInstance);

        List<Update> initUpdates = captureUpserts();
        // After init: b=READY, c=WAITING, d=WAITING
        NodeStatusCapture bCapture = findNodeUpdate(initUpdates, "task_b");
        NodeStatusCapture cCapture = findNodeUpdate(initUpdates, "task_c");
        NodeStatusCapture dCapture = findNodeUpdate(initUpdates, "task_d");
        assertThat(bCapture.status()).isEqualTo(WorkflowRuntimeProgressService.NODE_STATUS_READY);
        assertThat(cCapture.status()).isEqualTo(WorkflowRuntimeProgressService.NODE_STATUS_WAITING);
        assertThat(dCapture.status()).isEqualTo(WorkflowRuntimeProgressService.NODE_STATUS_WAITING);
        assertThat(cCapture.dependsOn()).containsExactly("task_b");
        assertThat(dCapture.dependsOn()).containsExactly("task_c");

        // Simulate b completing -> progressWorkflowInstance should make c READY
        when(mongoTemplate.findOne(any(Query.class), eq(WorkflowInstanceDocument.class)))
                .thenReturn(new WorkflowInstanceDocument().setWorkflowInstanceId("wf-1").setStatus("RUNNING"));
        when(mongoTemplate.find(any(Query.class), eq(WorkflowNodeInstanceDocument.class)))
                .thenReturn(List.of(
                        new WorkflowNodeInstanceDocument().setNodeKey("task_b").setStatus(WorkflowRuntimeProgressService.NODE_STATUS_SUCCESS),
                        cCapture.toDocument(),
                        dCapture.toDocument()));

        progressService.progressWorkflowInstance("wf-1");

        // Verify c was updated to READY via updateFirst
        org.mockito.ArgumentCaptor<Query> progressQueryCaptor = org.mockito.ArgumentCaptor.forClass(Query.class);
        org.mockito.ArgumentCaptor<Update> progressCaptor = org.mockito.ArgumentCaptor.forClass(Update.class);
        verify(mongoTemplate, atLeast(1)).updateFirst(progressQueryCaptor.capture(), progressCaptor.capture(), eq(WorkflowNodeInstanceDocument.class));
        assertThat(progressQueryCaptor.getAllValues())
                .anySatisfy(query -> assertThat(query.getQueryObject().toJson())
                        .contains("\"tenantId\": \"tenant-1\"")
                        .contains("\"workflowInstanceId\": \"wf-1\"")
                        .contains("\"nodeKey\": \"task_c\""));
        boolean cBecameReady = progressCaptor.getAllValues().stream()
                .anyMatch(u -> {
                    Object set = u.getUpdateObject().get("$set");
                    if (set instanceof Document doc) {
                        return WorkflowRuntimeProgressService.NODE_STATUS_READY.equals(doc.get("status"));
                    }
                    return false;
                });
        assertThat(cBecameReady).isTrue();
    }

    /**
     * 场景三：关闭编排时重复初始化幂等。
     * 重复调用 persistRuntime 不会报错，通过 upsert 幂等。
     */
    @Test
    void repeatedInitialize_isIdempotentViaUpsert() {
        WorkflowDefinition definition = definition(false);
        WorkflowTaskNode startNode = node("start", "START", "model-start");
        WorkflowTaskNode taskB = node("task_b", "TASK", "model-b");
        when(nodeRepository.listByWorkflowId(10L)).thenReturn(List.of(startNode, taskB));

        WorkflowRuntimeContext context = runtimeContext(definition, startNode);
        WorkflowNodeInstanceDocument startInstance = nodeInstance("start", WorkflowRuntimeProgressService.NODE_STATUS_SUCCESS);

        // Call twice
        storeService.persistRuntime(context, startInstance);
        storeService.persistRuntime(context, startInstance);

        // Both calls use upsert, no exception
        verify(mongoTemplate, atLeast(2)).upsert(any(Query.class), any(Update.class), eq(WorkflowNodeInstanceDocument.class));
    }

    // --- Helpers ---

    private List<Update> capturedUpdates = new ArrayList<>();

    private List<Update> captureUpserts() {
        org.mockito.ArgumentCaptor<Update> captor = org.mockito.ArgumentCaptor.forClass(Update.class);
        verify(bulkOperations, atLeast(0)).upsert(any(Query.class), captor.capture());
        return captor.getAllValues();
    }

    private NodeStatusCapture findNodeUpdate(List<Update> updates, String nodeKey) {
        for (Update update : updates) {
            Object setOnInsert = update.getUpdateObject().get("$setOnInsert");
            if (setOnInsert instanceof Document doc) {
                Object nk = doc.get("nodeKey");
                if (nodeKey.equals(nk)) {
                    return NodeStatusCapture.fromDocument(doc);
                }
            }
            Object set = update.getUpdateObject().get("$set");
            if (set instanceof Document doc) {
                Object status = doc.get("status");
                if (status != null) {
                    return new NodeStatusCapture(nodeKey, (String) status, null);
                }
            }
        }
        throw new AssertionError("No update found for nodeKey: " + nodeKey);
    }

    private WorkflowDefinition definition(boolean orchestrationEnabled) {
        return new WorkflowDefinition()
                .setId(10L)
                .setWorkflowKey("wf-test")
                .setVersion(1)
                .setBizType("PROJECT")
                .setOrchestrationEnabled(orchestrationEnabled);
    }

    private WorkflowTaskNode node(String key, String type, String modelCode) {
        return new WorkflowTaskNode()
                .setWorkflowId(10L)
                .setNodeKey(key)
                .setNodeName(key)
                .setNodeType(type)
                .setSourceModelCode(modelCode)
                .setStatus(Boolean.TRUE);
    }

    private WorkflowEdge edge(String from, String to) {
        return new WorkflowEdge()
                .setWorkflowId(10L)
                .setFromNodeKey(from)
                .setToNodeKey(to);
    }

    private WorkflowRuntimeContext runtimeContext(WorkflowDefinition definition, WorkflowTaskNode triggerNode) {
        return new WorkflowRuntimeContext()
                .setTenantId("tenant-1")
                .setWorkflowDefinition(definition)
                .setWorkflowInstanceId("wf-1")
                .setNewInstance(true)
                .setTriggerNode(triggerNode)
                .setBusinessKeyCode("projectCode")
                .setBusinessKeyValue("P001")
                .setContextData(Map.of("projectCode", "P001"));
    }

    private WorkflowNodeInstanceDocument nodeInstance(String nodeKey, String status) {
        return new WorkflowNodeInstanceDocument()
                .setTenantId("tenant-1")
                .setWorkflowInstanceId("wf-1")
                .setNodeKey(nodeKey)
                .setNodeType("TASK")
                .setStatus(status);
    }

    private record NodeStatusCapture(String nodeKey, String status, List<String> dependsOn) {
        static NodeStatusCapture fromDocument(Document doc) {
            String nk = doc.getString("nodeKey");
            String st = doc.getString("status");
            Object deps = doc.get("dependsOnNodeKeys");
            List<String> depList = null;
            if (deps instanceof List<?> list) {
                depList = list.stream().map(String::valueOf).toList();
            }
            return new NodeStatusCapture(nk, st, depList);
        }

        WorkflowNodeInstanceDocument toDocument() {
            return new WorkflowNodeInstanceDocument()
                    .setTenantId("tenant-1")
                    .setNodeKey(nodeKey)
                    .setStatus(status)
                    .setDependsOnNodeKeys(dependsOn)
                    .setWorkflowInstanceId("wf-1");
        }
    }
}
