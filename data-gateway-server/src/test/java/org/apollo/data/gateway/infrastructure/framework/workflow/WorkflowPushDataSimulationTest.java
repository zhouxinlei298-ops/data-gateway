package org.apollo.data.gateway.infrastructure.framework.workflow;

import com.github.sparkzxl.core.context.RequestLocalContextHolder;
import org.apollo.data.gateway.domain.repository.workflow.WorkflowContextFieldRepository;
import org.apollo.data.gateway.infrastructure.entity.mongo.WorkflowInstanceDocument;
import org.apollo.data.gateway.infrastructure.entity.mongo.WorkflowNodeInstanceDocument;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowContextField;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowDefinition;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowNode;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowTrigger;
import org.apollo.data.gateway.infrastructure.framework.constant.GatewayConstant;
import org.apollo.data.gateway.infrastructure.framework.entity.RequestBodyData;
import org.apollo.data.gateway.infrastructure.framework.entity.RequestDataParam;
import org.apollo.data.gateway.infrastructure.framework.web.ServerApiDataExchange;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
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
    private WorkflowContextFieldRepository contextFieldRepository;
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
        contextFieldRepository = mock(WorkflowContextFieldRepository.class);
        expressionExtractor = new WorkflowExpressionExtractor(); // 真实实例
        idempotentService = mock(WorkflowIdempotentService.class);
        mongoTemplate = mock(MongoTemplate.class);
        resolveService = new WorkflowRuntimeResolveService(
                routeService, contextFieldRepository, expressionExtractor, idempotentService, mongoTemplate);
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
        setupContextFields();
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
    @DisplayName("场景三：START 节点重复触发，返回幂等结果")
    void startNode_duplicateTrigger_returnsIdempotentResult() {
        Map<String, Object> requestBody = new LinkedHashMap<>();
        requestBody.put("projectCode", "PRJ-2026-001");
        requestBody.put("projectName", "智慧城市项目");

        ServerApiDataExchange exchange = buildPushDataExchange("project_push_start", requestBody);

        setupRouteMock("project_push_start", "start", "START");
        setupContextFields();

        WorkflowInstanceDocument existingInstance = new WorkflowInstanceDocument()
                .setWorkflowInstanceId("wf-existing-001")
                .setBusinessObjectName("智慧城市项目");
        when(mongoTemplate.findOne(any(Query.class), eq(WorkflowInstanceDocument.class))).thenReturn(existingInstance);

        WorkflowTriggerResult result = resolveService.resolve(exchange);

        assertThat(result).isNotNull();
        assertThat(result.duplicate()).isTrue();
        assertThat(result.status()).isEqualTo("DUPLICATE");
        assertThat(result.workflowInstanceId()).isEqualTo("wf-existing-001");
        assertThat(result.businessKeyValue()).isEqualTo("PRJ-2026-001");

        WorkflowRuntimeContext context = exchange.getAttribute(GatewayConstant.GATEWAY_WORKFLOW_RUNTIME_CONTEXT);
        assertThat(context.isNewInstance()).isFalse();
    }

    @Test
    @DisplayName("场景四：TASK 节点 READY 状态允许执行")
    void taskNode_readyStatus_allowsExecution() {
        Map<String, Object> requestBody = new LinkedHashMap<>();
        requestBody.put("projectCode", "PRJ-2026-001");
        requestBody.put("taskData", "some-data");

        ServerApiDataExchange exchange = buildPushDataExchange("project_confirm", requestBody);

        setupRouteWithTaskNode();
        setupContextFields();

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
    @DisplayName("场景五：TASK 节点 WAITING 状态拒绝执行（前置未完成）")
    void taskNode_waitingStatus_rejectsExecution() {
        Map<String, Object> requestBody = Map.of("projectCode", "PRJ-2026-001");

        ServerApiDataExchange exchange = buildPushDataExchange("project_confirm", requestBody);

        setupRouteWithTaskNode();
        setupContextFields();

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
        setupContextFields();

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
        assertThat(result.status()).isEqualTo("SUCCESS");
    }

    @Test
    @DisplayName("场景七：TASK 节点请求但工作流实例不存在，拒绝执行")
    void taskNode_noInstance_rejectsExecution() {
        Map<String, Object> requestBody = Map.of("projectCode", "PRJ-2026-001");

        ServerApiDataExchange exchange = buildPushDataExchange("project_confirm", requestBody);

        setupRouteWithTaskNode();
        setupContextFields();

        when(mongoTemplate.findOne(any(Query.class), eq(WorkflowInstanceDocument.class))).thenReturn(null);

        org.assertj.core.api.Assertions.assertThatThrownBy(() -> resolveService.resolve(exchange))
                .hasMessageContaining("工作流实例不存在");
    }

    @Test
    @DisplayName("场景八：START 节点触发但业务标识为空，拒绝执行")
    void startNode_emptyBusinessKey_rejectsExecution() {
        Map<String, Object> requestBody = new LinkedHashMap<>();
        requestBody.put("projectName", "智慧城市项目");
        // 缺少 projectCode

        ServerApiDataExchange exchange = buildPushDataExchange("project_push_start", requestBody);

        setupRouteMock("project_push_start", "start", "START");
        setupContextFields();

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
        setupContextFields();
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
    private ServerApiDataExchange buildPushDataExchange(String modelCode, Map<String, Object> body) {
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
                .setTenantId(TENANT_ID)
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

        WorkflowNode startNode = new WorkflowNode()
                .setNodeKey(nodeKey)
                .setNodeType(nodeType)
                .setSourceModelCode(modelCode);

        Map<String, WorkflowNode> byModel = new HashMap<>();
        byModel.put(modelCode, startNode);
        Map<String, WorkflowNode> byKey = new HashMap<>();
        byKey.put(nodeKey, startNode);

        WorkflowRuntimeRoute route = new WorkflowRuntimeRoute()
                .setMatched(true)
                .setWorkflowDefinition(definition)
                .setWorkflowTrigger(trigger)
                .setNodesBySourceModelCode(byModel)
                .setNodesByNodeKey(byKey);

        when(routeService.getModelRoute(modelCode)).thenReturn(
                new WorkflowRuntimeModelRoute().setMatched(true).setWorkflowId(WORKFLOW_ID)
                        .setNodeKey(nodeKey).setNodeType(nodeType).setSourceModelCode(modelCode));
        when(routeService.getWorkflowRoute(WORKFLOW_ID)).thenReturn(route);
    }

    /**
     * 设置包含 TASK 节点的路由 mock。
     */
    private void setupRouteWithTaskNode() {
        WorkflowDefinition definition = new WorkflowDefinition()
                .setId(WORKFLOW_ID)
                .setTenantId(TENANT_ID)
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

        WorkflowNode startNode = new WorkflowNode().setNodeKey("start").setNodeType("START").setSourceModelCode("project_push_start");
        WorkflowNode taskNode = new WorkflowNode().setNodeKey("project_confirm").setNodeType("TASK").setSourceModelCode("project_confirm");

        Map<String, WorkflowNode> byModel = new HashMap<>();
        byModel.put("project_confirm", taskNode);
        Map<String, WorkflowNode> byKey = new HashMap<>();
        byKey.put("start", startNode);
        byKey.put("project_confirm", taskNode);

        WorkflowRuntimeRoute route = new WorkflowRuntimeRoute()
                .setMatched(true)
                .setWorkflowDefinition(definition)
                .setWorkflowTrigger(trigger)
                .setNodesBySourceModelCode(byModel)
                .setNodesByNodeKey(byKey);

        when(routeService.getModelRoute("project_confirm")).thenReturn(
                new WorkflowRuntimeModelRoute().setMatched(true).setWorkflowId(WORKFLOW_ID)
                        .setNodeKey("project_confirm").setNodeType("TASK").setSourceModelCode("project_confirm"));
        when(routeService.getWorkflowRoute(WORKFLOW_ID)).thenReturn(route);
    }

    /**
     * 设置上下文字段 mock：projectCode、projectName、projectType（带默认值）。
     */
    private void setupContextFields() {
        WorkflowContextField codeField = new WorkflowContextField()
                .setFieldKey("projectCode")
                .setFieldName("项目编码")
                .setSourceExpr("projectCode");
        WorkflowContextField nameField = new WorkflowContextField()
                .setFieldKey("projectName")
                .setFieldName("项目名称")
                .setSourceExpr("projectName");
        WorkflowContextField typeField = new WorkflowContextField()
                .setFieldKey("projectType")
                .setFieldName("项目类型")
                .setSourceExpr("projectType")
                .setDefaultValue("DEFAULT");

        when(contextFieldRepository.listByWorkflowId(WORKFLOW_ID))
                .thenReturn(List.of(codeField, nameField, typeField));
    }
}
