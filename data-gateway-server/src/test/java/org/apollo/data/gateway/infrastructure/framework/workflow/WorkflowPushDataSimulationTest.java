package org.apollo.data.gateway.infrastructure.framework.workflow;

import com.github.sparkzxl.core.context.RequestLocalContextHolder;
import org.apollo.data.gateway.infrastructure.entity.mongo.WorkflowInstanceDocument;
import org.apollo.data.gateway.infrastructure.entity.mongo.WorkflowNodeInstanceDocument;
import org.apollo.data.gateway.infrastructure.entity.mongo.TransformTaskInstanceDocument;
import org.apollo.data.gateway.infrastructure.entity.workflow.*;
import org.apollo.data.gateway.infrastructure.framework.constant.GatewayConstant;
import org.apollo.data.gateway.infrastructure.framework.entity.RequestBodyData;
import org.apollo.data.gateway.infrastructure.framework.entity.RequestDataParam;
import org.apollo.data.gateway.infrastructure.framework.web.ServerApiDataExchange;
import org.apollo.gateway.common.enums.TaskStatusEnum;
import org.bson.Document;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import com.mongodb.client.result.UpdateResult;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 模拟 /openapi/V2/pushData 推送数据的工作流机制端到端验证。
 * <p>
 * 使用真实的 {@link WorkflowExpressionExtractor} 解析请求体字段，
 * 验证从请求进入到节点准入的完整链路。
 *
 * @author zhouxinlei
 * @since 2026-06-21
 */
class WorkflowPushDataSimulationTest {

    private WorkflowRuntimeRouteService routeService;
    private WorkflowExpressionExtractor expressionExtractor;
    private WorkflowIdempotentService idempotentService;
    private MongoTemplate mongoTemplate;
    private WorkflowRuntimeResolveService resolveService;

    // 模拟配置数据
    private static final Long WORKFLOW_ID = 1001L;
    private static final String WORKFLOW_KEY = "project_push";
    private static final String TENANT_ID = "tenant-1";

    @BeforeEach
    void setUp() {
        routeService = mock(WorkflowRuntimeRouteService.class);
        expressionExtractor = new WorkflowExpressionExtractor(); // 真实实例
        idempotentService = mock(WorkflowIdempotentService.class);
        mongoTemplate = mock(MongoTemplate.class);
        resolveService = new WorkflowRuntimeResolveService(
                routeService, expressionExtractor, idempotentService, mongoTemplate);
        RequestLocalContextHolder.setTenantId(TENANT_ID);
    }

    @AfterEach
    void tearDown() {
        RequestLocalContextHolder.remove();
    }

    @Test
    @DisplayName("场景一：非工作流模型请求直接放行")
    void nonWorkflowModel_passesThrough() {
        ServerApiDataExchange exchange = buildPushDataExchange("unknown_model", Map.of("code", "P001"));
        when(routeService.getModelRoute("unknown_model")).thenReturn(WorkflowRuntimeModelRoute.empty());

        WorkflowTriggerResult result = resolveService.resolve(exchange);

        assertThat(result).isNull();
        WorkflowRuntimeContext context = exchange.getAttribute(GatewayConstant.GATEWAY_WORKFLOW_RUNTIME_CONTEXT);
        assertThat(context).isNull();
    }

    @Test
    @DisplayName("场景二：START 节点首次触发，创建新工作流实例")
    void startNode_firstTrigger_createsNewInstance() {
        Map<String, Object> requestBody = new LinkedHashMap<>();
        requestBody.put("projectCode", "PRJ-2026-001");
        requestBody.put("projectName", "智慧城市项目");
        requestBody.put("projectType", "INFRA");

        ServerApiDataExchange exchange = buildPushDataExchange("project_push_start", requestBody);

        setupRouteMock("project_push_start", "start", "START");
        when(mongoTemplate.findOne(any(Query.class), eq(WorkflowInstanceDocument.class))).thenReturn(null);
        when(idempotentService.tryAcquire(
                eq(TENANT_ID), eq(WORKFLOW_KEY), eq(1), eq("projectCode"),
                eq("PRJ-2026-001"), any(), eq("智慧城市项目")))
                .thenReturn(new WorkflowIdempotentService.WorkflowIdempotentResult(true, "wf-001", "redis-key-001"));

        WorkflowTriggerResult result = resolveService.resolve(exchange);

        // 首次触发不返回 duplicate result（交由后续 filter 处理）
        assertThat(result).isNull();

        WorkflowRuntimeContext context = exchange.getAttribute(GatewayConstant.GATEWAY_WORKFLOW_RUNTIME_CONTEXT);
        assertThat(context).isNotNull();
        assertThat(context.isNewInstance()).isTrue();
        assertThat(context.isLockHolder()).isTrue();
        assertThat(context.isStartNodeRequest()).isTrue();
        assertThat(context.getWorkflowInstanceId()).isEqualTo("wf-001");
        assertThat(context.getBusinessKeyCode()).isEqualTo("projectCode");
        assertThat(context.getBusinessKeyValue()).isEqualTo("PRJ-2026-001");
        assertThat(context.getBusinessObjectName()).isEqualTo("智慧城市项目");
        // 上下文数据应包含全部字段
        assertThat(context.getContextData()).containsEntry("projectCode", "PRJ-2026-001");
        assertThat(context.getContextData()).containsEntry("projectName", "智慧城市项目");
        assertThat(context.getContextData()).containsEntry("projectType", "INFRA");
    }

    @Test
    @DisplayName("场景二点一：请求体为集合时只使用第一个元素提取工作流业务标识")
    void startNode_arrayBody_usesFirstItemToResolveBusinessKey() {
        ServerApiDataExchange exchange = buildPushDataExchange("project_push_start", List.of(
                Map.of("projectCode", "PRJ-FIRST", "projectName", "第一个项目"),
                Map.of("projectCode", "PRJ-SECOND", "projectName", "第二个项目")
        ));

        setupRouteMock("project_push_start", "start", "START");
        when(mongoTemplate.findOne(any(Query.class), eq(WorkflowInstanceDocument.class))).thenReturn(null);
        when(idempotentService.tryAcquire(
                eq(TENANT_ID), eq(WORKFLOW_KEY), eq(1), eq("projectCode"),
                eq("PRJ-FIRST"), any(), eq("第一个项目")))
                .thenReturn(new WorkflowIdempotentService.WorkflowIdempotentResult(true, "wf-first", "redis-key-first"));

        WorkflowTriggerResult result = resolveService.resolve(exchange);

        assertThat(result).isNull();
        WorkflowRuntimeContext context = exchange.getAttribute(GatewayConstant.GATEWAY_WORKFLOW_RUNTIME_CONTEXT);
        assertThat(context).isNotNull();
        assertThat(context.getWorkflowInstanceId()).isEqualTo("wf-first");
        assertThat(context.getBusinessKeyValue()).isEqualTo("PRJ-FIRST");
        assertThat(context.getBusinessObjectName()).isEqualTo("第一个项目");
        assertThat(context.getContextData()).containsEntry("projectCode", "PRJ-FIRST");
        assertThat(context.getContextData()).doesNotContainValue("PRJ-SECOND");
    }

    @Test
    @DisplayName("场景三：START 节点重复触发，返回幂等结果")
    void startNode_duplicateTrigger_returnsIdempotentResult() {
        Map<String, Object> requestBody = new LinkedHashMap<>();
        requestBody.put("projectCode", "PRJ-2026-001");
        requestBody.put("projectName", "智慧城市项目");

        ServerApiDataExchange exchange = buildPushDataExchange("project_push_start", requestBody);

        setupRouteMock("project_push_start", "start", "START");

        WorkflowInstanceDocument existingInstance = new WorkflowInstanceDocument()
                .setWorkflowInstanceId("wf-existing-001")
                .setBusinessObjectName("智慧城市项目");
        when(mongoTemplate.findOne(any(Query.class), eq(WorkflowInstanceDocument.class))).thenReturn(existingInstance);

        WorkflowTriggerResult result = resolveService.resolve(exchange);

        assertThat(result).isNotNull();
        assertThat(result.duplicate()).isTrue();
        assertThat(result.workflowInstanceId()).isEqualTo("wf-existing-001");
        assertThat(result.businessKeyCode()).isEqualTo("projectCode");
        assertThat(result.businessKeyValue()).isEqualTo("PRJ-2026-001");
        assertThat(result.sourceModelCode()).isEqualTo("project_push_start");
        assertThat(result.decision()).isEqualTo(WorkflowRouteDecision.WORKFLOW_INSTANCE_EXISTS);
        assertThat(result.duplicateReason()).contains("工作流实例已存在");

        WorkflowRuntimeContext context = exchange.getAttribute(GatewayConstant.GATEWAY_WORKFLOW_RUNTIME_CONTEXT);
        assertThat(context).isNotNull();
        assertThat(context.isDuplicate()).isTrue();
        assertThat(context.getRouteDecision()).isEqualTo(WorkflowRouteDecision.WORKFLOW_INSTANCE_EXISTS);
        assertThat(context.isNewInstance()).isFalse();
        assertThat(context.isLockHolder()).isFalse();
        assertThat(context.getWorkflowInstanceId()).isEqualTo("wf-existing-001");
        assertThat(context.getBusinessKeyValue()).isEqualTo("PRJ-2026-001");
    }

    @Test
    @DisplayName("场景四：TASK 节点 READY 状态允许执行")
    void taskNode_readyStatus_allowsExecution() {
        Map<String, Object> requestBody = new LinkedHashMap<>();
        requestBody.put("projectCode", "PRJ-2026-001");
        requestBody.put("taskData", "some-data");

        ServerApiDataExchange exchange = buildPushDataExchange("project_confirm", requestBody);

        setupRouteWithTaskNode();

        WorkflowInstanceDocument instance = new WorkflowInstanceDocument()
                .setWorkflowInstanceId("wf-001")
                .setBusinessObjectName("智慧城市项目");
        when(mongoTemplate.findOne(any(Query.class), eq(WorkflowInstanceDocument.class))).thenReturn(instance);

        WorkflowNodeInstanceDocument nodeInstance = new WorkflowNodeInstanceDocument()
                .setStatus(WorkflowRuntimeProgressService.NODE_STATUS_READY);
        when(mongoTemplate.findOne(any(Query.class), eq(WorkflowNodeInstanceDocument.class))).thenReturn(nodeInstance);

        WorkflowTriggerResult result = resolveService.resolve(exchange);

        // READY 节点允许执行，不返回 duplicate result
        assertThat(result).isNull();

        WorkflowRuntimeContext context = exchange.getAttribute(GatewayConstant.GATEWAY_WORKFLOW_RUNTIME_CONTEXT);
        assertThat(context).isNotNull();
        assertThat(context.isStartNodeRequest()).isFalse();
        assertThat(context.getCurrentNodeInstance()).isNotNull();
        assertThat(context.getCurrentNodeInstance().getStatus()).isEqualTo(WorkflowRuntimeProgressService.NODE_STATUS_READY);
    }

    @Test
    @DisplayName("场景四点一：TASK 节点 FAILED 状态通过 pushData 重推后绑定新任务实例并推进成功")
    void taskNode_failedStatus_pushDataRetry_bindsNewTaskInstanceAndProgressesSuccess() {
        Map<String, Object> requestBody = new LinkedHashMap<>();
        requestBody.put("projectCode", "PRJ-2026-001");
        requestBody.put("taskData", "retry-data");

        ServerApiDataExchange exchange = buildPushDataExchange("project_confirm", requestBody);
        setupRouteWithTaskNode();

        WorkflowInstanceDocument instance = new WorkflowInstanceDocument()
                .setWorkflowInstanceId("wf-001")
                .setBusinessObjectName("智慧城市项目")
                .setContextData(Map.of("projectCode", "PRJ-2026-001"));
        WorkflowNodeInstanceDocument failedNode = new WorkflowNodeInstanceDocument()
                .setWorkflowInstanceId("wf-001")
                .setNodeKey("project_confirm")
                .setNodeType("TASK")
                .setStatus(WorkflowRuntimeProgressService.NODE_STATUS_FAILED)
                .setTransformTaskInstanceIds(List.of(1001L));
        WorkflowNodeInstanceDocument runningRetryNode = new WorkflowNodeInstanceDocument()
                .setWorkflowInstanceId("wf-001")
                .setNodeKey("project_confirm")
                .setNodeType("TASK")
                .setStatus(WorkflowRuntimeProgressService.NODE_STATUS_RUNNING)
                .setTransformTaskInstanceIds(List.of(1001L, 1002L));
        WorkflowNodeInstanceDocument successRetryNode = new WorkflowNodeInstanceDocument()
                .setWorkflowInstanceId("wf-001")
                .setNodeKey("project_confirm")
                .setNodeType("TASK")
                .setStatus(WorkflowRuntimeProgressService.NODE_STATUS_SUCCESS)
                .setTransformTaskInstanceIds(List.of(1001L, 1002L));

        when(mongoTemplate.findOne(any(Query.class), eq(WorkflowInstanceDocument.class))).thenReturn(instance);
        when(mongoTemplate.findOne(any(Query.class), eq(WorkflowNodeInstanceDocument.class)))
                .thenReturn(failedNode)
                .thenReturn(runningRetryNode);
        when(mongoTemplate.updateFirst(any(Query.class), any(Update.class), eq(WorkflowNodeInstanceDocument.class)))
                .thenReturn(UpdateResult.acknowledged(1, 1L, null));
        when(mongoTemplate.updateFirst(any(Query.class), any(Update.class), eq(WorkflowInstanceDocument.class)))
                .thenReturn(UpdateResult.acknowledged(1, 1L, null));
        when(mongoTemplate.find(any(Query.class), eq(WorkflowNodeInstanceDocument.class)))
                .thenReturn(List.of(successRetryNode));

        WorkflowTriggerResult result = resolveService.resolve(exchange);

        assertThat(result).isNull();
        WorkflowRuntimeContext context = exchange.getAttribute(GatewayConstant.GATEWAY_WORKFLOW_RUNTIME_CONTEXT);
        assertThat(context).isNotNull();
        assertThat(context.getCurrentNodeInstance().getStatus()).isEqualTo(WorkflowRuntimeProgressService.NODE_STATUS_FAILED);

        WorkflowTaskNodeExecutionService bindService = new WorkflowTaskNodeExecutionService(
                mongoTemplate, mock(WorkflowMetricsService.class));
        TransformTaskInstanceDocument retryTaskInstance = new TransformTaskInstanceDocument()
                .setSourceModelCode("project_confirm")
                .setStatus(TaskStatusEnum.SUCCESS.getCode());
        retryTaskInstance.setId(1002L);
        bindService.bindCurrentNodeIfNecessary(context, List.of(retryTaskInstance));

        WorkflowRuntimeProgressService progressService = new WorkflowRuntimeProgressService(
                mongoTemplate, mock(WorkflowMetricsService.class));
        progressService.progressByTaskInstances(List.of(retryTaskInstance), List.of());

        ArgumentCaptor<Update> updateCaptor = ArgumentCaptor.forClass(Update.class);
        verify(mongoTemplate, atLeastOnce()).updateFirst(any(Query.class), updateCaptor.capture(), eq(WorkflowNodeInstanceDocument.class));
        assertThat(updateCaptor.getAllValues())
                .anySatisfy(update -> assertThat(((Document) update.getUpdateObject().get("$addToSet")).getLong("transformTaskInstanceIds"))
                        .isEqualTo(1002L))
                .anySatisfy(update -> assertThat(statusOf(update)).isEqualTo(WorkflowRuntimeProgressService.NODE_STATUS_SUCCESS));
    }

    @Test
    @DisplayName("场景五：TASK 节点 WAITING 状态拒绝执行（前置未完成）")
    void taskNode_waitingStatus_rejectsExecution() {
        Map<String, Object> requestBody = Map.of("projectCode", "PRJ-2026-001");

        ServerApiDataExchange exchange = buildPushDataExchange("project_confirm", requestBody);

        setupRouteWithTaskNode();

        WorkflowInstanceDocument instance = new WorkflowInstanceDocument().setWorkflowInstanceId("wf-001");
        when(mongoTemplate.findOne(any(Query.class), eq(WorkflowInstanceDocument.class))).thenReturn(instance);

        WorkflowNodeInstanceDocument nodeInstance = new WorkflowNodeInstanceDocument()
                .setStatus(WorkflowRuntimeProgressService.NODE_STATUS_WAITING);
        when(mongoTemplate.findOne(any(Query.class), eq(WorkflowNodeInstanceDocument.class))).thenReturn(nodeInstance);

        org.assertj.core.api.Assertions.assertThatThrownBy(() -> resolveService.resolve(exchange))
                .hasMessageContaining("前置节点未完成");
    }

    @Test
    @DisplayName("场景六：TASK 节点 SUCCESS 状态返回幂等结果")
    void taskNode_successStatus_returnsIdempotent() {
        Map<String, Object> requestBody = Map.of("projectCode", "PRJ-2026-001");

        ServerApiDataExchange exchange = buildPushDataExchange("project_confirm", requestBody);

        setupRouteWithTaskNode();

        WorkflowInstanceDocument instance = new WorkflowInstanceDocument()
                .setWorkflowInstanceId("wf-001")
                .setBusinessObjectName("智慧城市项目");
        when(mongoTemplate.findOne(any(Query.class), eq(WorkflowInstanceDocument.class))).thenReturn(instance);

        WorkflowNodeInstanceDocument nodeInstance = new WorkflowNodeInstanceDocument()
                .setStatus(WorkflowRuntimeProgressService.NODE_STATUS_SUCCESS);
        when(mongoTemplate.findOne(any(Query.class), eq(WorkflowNodeInstanceDocument.class))).thenReturn(nodeInstance);

        WorkflowTriggerResult result = resolveService.resolve(exchange);

        assertThat(result).isNotNull();
        assertThat(result.duplicate()).isTrue();
        assertThat(result.workflowInstanceId()).isEqualTo("wf-001");
        assertThat(result.businessKeyCode()).isEqualTo("projectCode");
        assertThat(result.businessKeyValue()).isEqualTo("PRJ-2026-001");
        assertThat(result.sourceModelCode()).isEqualTo("project_confirm");
        assertThat(result.decision()).isEqualTo(WorkflowRouteDecision.WORKFLOW_NODE_SUCCESS);
        assertThat(result.duplicateReason()).contains("工作流任务节点已完成");

        WorkflowRuntimeContext context = exchange.getAttribute(GatewayConstant.GATEWAY_WORKFLOW_RUNTIME_CONTEXT);
        assertThat(context).isNotNull();
        assertThat(context.isDuplicate()).isTrue();
        assertThat(context.getRouteDecision()).isEqualTo(WorkflowRouteDecision.WORKFLOW_NODE_SUCCESS);
    }

    @Test
    @DisplayName("场景七：TASK 节点请求但工作流实例不存在，跳过工作流按普通任务执行")
    void taskNode_noInstance_skipsWorkflow() {
        Map<String, Object> requestBody = Map.of("projectCode", "PRJ-2026-001");

        ServerApiDataExchange exchange = buildPushDataExchange("project_confirm", requestBody);

        setupRouteWithTaskNode();

        when(mongoTemplate.findOne(any(Query.class), eq(WorkflowInstanceDocument.class))).thenReturn(null);

        // 历史数据/未先触发开始节点：实例不存在时跳过工作流，按普通任务执行
        WorkflowTriggerResult result = resolveService.resolve(exchange);

        org.assertj.core.api.Assertions.assertThat(result).isNull();
    }

    @Test
    @DisplayName("场景八：START 节点触发但业务标识为空，拒绝执行")
    void startNode_emptyBusinessKey_rejectsExecution() {
        Map<String, Object> requestBody = new LinkedHashMap<>();
        requestBody.put("projectName", "智慧城市项目");
        // 缺少 projectCode

        ServerApiDataExchange exchange = buildPushDataExchange("project_push_start", requestBody);

        setupRouteMock("project_push_start", "start", "START");

        org.assertj.core.api.Assertions.assertThatThrownBy(() -> resolveService.resolve(exchange))
                .hasMessageContaining("业务标识不能为空");
    }

    @Test
    @DisplayName("场景九：上下文字段使用默认值填充")
    void contextField_usesDefaultValue() {
        Map<String, Object> requestBody = new LinkedHashMap<>();
        requestBody.put("projectCode", "PRJ-2026-001");
        // projectType 不在请求体中，应使用默认值

        ServerApiDataExchange exchange = buildPushDataExchange("project_push_start", requestBody);

        setupRouteMock("project_push_start", "start", "START");
        when(mongoTemplate.findOne(any(Query.class), eq(WorkflowInstanceDocument.class))).thenReturn(null);
        when(idempotentService.tryAcquire(any(), any(), any(), any(), any(), any(), any()))
                .thenReturn(new WorkflowIdempotentService.WorkflowIdempotentResult(true, "wf-001", "redis-key"));

        resolveService.resolve(exchange);

        WorkflowRuntimeContext context = exchange.getAttribute(GatewayConstant.GATEWAY_WORKFLOW_RUNTIME_CONTEXT);
        // projectType 不在请求中，应使用默认值 DEFAULT
        assertThat(context.getContextData()).containsEntry("projectType", "DEFAULT");
    }

    // ========== 构建辅助方法 ==========

    /**
     * 模拟构建 pushData 请求的 ServerApiDataExchange。
     */
    private ServerApiDataExchange buildPushDataExchange(String modelCode, Object body) {
        ServerApiDataExchange exchange = mock(ServerApiDataExchange.class);
        Map<String, Object> attributes = new HashMap<>();

        RequestDataParam requestDataParam = new RequestDataParam();
        requestDataParam.setCode(modelCode);
        when(exchange.getRequestDataParam()).thenReturn(requestDataParam);
        when(exchange.getAttributes()).thenReturn(attributes);

        RequestBodyData bodyData = new RequestBodyData();
        bodyData.setBody(body);
        attributes.put(GatewayConstant.GATEWAY_SOURCE_REQUEST_SCHEMA_DATA_BODY, bodyData);
        when(exchange.getAttribute(GatewayConstant.GATEWAY_SOURCE_REQUEST_SCHEMA_DATA_BODY)).thenReturn(bodyData);
        when(exchange.getAttribute(eq(GatewayConstant.GATEWAY_WORKFLOW_RUNTIME_CONTEXT)))
                .thenAnswer(inv -> attributes.get(GatewayConstant.GATEWAY_WORKFLOW_RUNTIME_CONTEXT));

        return exchange;
    }

    /**
     * 设置路由 mock：modelCode → workflow → START 节点。
     */
    private void setupRouteMock(String modelCode, String nodeKey, String nodeType) {
        WorkflowDefinition definition = new WorkflowDefinition()
                .setId(WORKFLOW_ID)
                .setWorkflowKey(WORKFLOW_KEY)
                .setVersion(1)
                .setStatus(Boolean.TRUE);

        WorkflowTrigger trigger = new WorkflowTrigger()
                .setWorkflowId(WORKFLOW_ID)
                .setTriggerNodeKey("start")
                .setStartModelCode("project_push_start")
                .setBusinessKeyCode("projectCode")
                .setBusinessKeyExpr("projectCode")
                .setBusinessNameExpr("projectName")
                .setStatus(Boolean.TRUE);

        WorkflowTaskNode startNode = new WorkflowTaskNode()
                .setNodeKey(nodeKey)
                .setNodeType(nodeType)
                .setSourceModelCode(modelCode)
                .setSourceModelName(modelCode + "名称");

        Map<String, WorkflowTaskNode> byModel = new HashMap<>();
        byModel.put(modelCode, startNode);
        Map<String, WorkflowTaskNode> byKey = new HashMap<>();
        byKey.put(nodeKey, startNode);

        WorkflowRuntimeRoute route = new WorkflowRuntimeRoute()
                .setMatched(true)
                .setWorkflowDefinition(definition)
                .setWorkflowTrigger(trigger)
                .setNodesBySourceModelCode(byModel)
                .setNodesByNodeKey(byKey)
                .setContextFields(contextFields());

        when(routeService.getModelRoute(modelCode)).thenReturn(
                new WorkflowRuntimeModelRoute().setMatched(true)
                .setCandidates(java.util.List.of(new ModelRouteCandidate(WORKFLOW_ID, WORKFLOW_KEY, 1, nodeKey, nodeType, modelCode, "projectCode", "projectCode"))));
        when(routeService.getWorkflowRoute(WORKFLOW_ID)).thenReturn(route);
    }

    /**
     * 设置包含 TASK 节点的路由 mock。
     */
    private void setupRouteWithTaskNode() {
        WorkflowDefinition definition = new WorkflowDefinition()
                .setId(WORKFLOW_ID)
                .setWorkflowKey(WORKFLOW_KEY)
                .setVersion(1)
                .setStatus(Boolean.TRUE);

        WorkflowTrigger trigger = new WorkflowTrigger()
                .setWorkflowId(WORKFLOW_ID)
                .setTriggerNodeKey("start")
                .setStartModelCode("project_push_start")
                .setBusinessKeyCode("projectCode")
                .setBusinessKeyExpr("projectCode")
                .setBusinessNameExpr("projectName")
                .setStatus(Boolean.TRUE);

        WorkflowTaskNode startNode = new WorkflowTaskNode()
                .setNodeKey("start")
                .setNodeType("START")
                .setSourceModelCode("project_push_start")
                .setSourceModelName("project_push_start名称");
        WorkflowTaskNode taskNode = new WorkflowTaskNode()
                .setNodeKey("project_confirm")
                .setNodeType("TASK")
                .setSourceModelCode("project_confirm")
                .setSourceModelName("project_confirm名称");

        Map<String, WorkflowTaskNode> byModel = new HashMap<>();
        byModel.put("project_confirm", taskNode);
        Map<String, WorkflowTaskNode> byKey = new HashMap<>();
        byKey.put("start", startNode);
        byKey.put("project_confirm", taskNode);

        WorkflowRuntimeRoute route = new WorkflowRuntimeRoute()
                .setMatched(true)
                .setWorkflowDefinition(definition)
                .setWorkflowTrigger(trigger)
                .setNodesBySourceModelCode(byModel)
                .setNodesByNodeKey(byKey)
                .setContextFields(contextFields());

        when(routeService.getModelRoute("project_confirm")).thenReturn(
                new WorkflowRuntimeModelRoute().setMatched(true)
                .setCandidates(java.util.List.of(new ModelRouteCandidate(WORKFLOW_ID, WORKFLOW_KEY, 1, "project_confirm", "TASK", "project_confirm", "projectCode", "projectCode"))));
        when(routeService.getWorkflowRoute(WORKFLOW_ID)).thenReturn(route);
    }

    /**
     * 设置上下文字段 mock：projectCode、projectName、projectType（带默认值）。
     */
    private java.util.List<WorkflowContextField> contextFields() {
        return java.util.List.of(
                new WorkflowContextField()
                        .setFieldKey("projectCode")
                        .setFieldName("项目编码")
                        .setSourceExpr("projectCode"),
                new WorkflowContextField()
                        .setFieldKey("projectName")
                        .setFieldName("项目名称")
                        .setSourceExpr("projectName"),
                new WorkflowContextField()
                        .setFieldKey("projectType")
                        .setFieldName("项目类型")
                        .setSourceExpr("projectType")
                        .setDefaultValue("DEFAULT")
        );
    }

    private String statusOf(Update update) {
        Object set = update.getUpdateObject().get("$set");
        if (set instanceof Document document) {
            return document.getString("status");
        }
        return null;
    }
}
