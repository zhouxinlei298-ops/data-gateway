package org.apollo.data.gateway.infrastructure.framework.workflow;

import com.github.sparkzxl.core.context.RequestLocalContextHolder;
import org.apollo.data.gateway.infrastructure.entity.mongo.WorkflowInstanceDocument;
import org.apollo.data.gateway.infrastructure.entity.mongo.WorkflowNodeInstanceDocument;
import org.apollo.data.gateway.infrastructure.entity.mongo.WorkflowNodeRecordDocument;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowDefinition;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowTaskNode;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowTrigger;
import org.apollo.data.gateway.infrastructure.framework.constant.GatewayConstant;
import org.apollo.data.gateway.infrastructure.framework.entity.RequestBodyData;
import org.apollo.data.gateway.infrastructure.framework.entity.RequestDataParam;
import org.apollo.data.gateway.infrastructure.framework.enums.WorkflowNodeRepeatPolicyEnum;
import org.apollo.data.gateway.infrastructure.framework.enums.WorkflowNodeTriggerModeEnum;
import org.apollo.data.gateway.infrastructure.framework.web.ServerApiDataExchange;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@link WorkflowRuntimeResolveService} 单元测试。
 *
 * @author zhouxinlei
 * @since 2026-06-21
 */
class WorkflowRuntimeResolveServiceTest {

    private WorkflowRuntimeRouteService routeService;
    private WorkflowExpressionExtractor expressionExtractor;
    private WorkflowIdempotentService idempotentService;
    private MongoTemplate mongoTemplate;
    private WorkflowRuntimeResolveService service;

    @BeforeEach
    void setUp() {
        routeService = mock(WorkflowRuntimeRouteService.class);
        expressionExtractor = mock(WorkflowExpressionExtractor.class);
        idempotentService = mock(WorkflowIdempotentService.class);
        mongoTemplate = mock(MongoTemplate.class);
        service = new WorkflowRuntimeResolveService(
                routeService, expressionExtractor, idempotentService, mongoTemplate);
        RequestLocalContextHolder.setTenantId("tenant-1");
    }

    @AfterEach
    void tearDown() {
        RequestLocalContextHolder.remove();
    }

    @Test
    void resolveReturnsNullWhenModelRouteUnmatched() {
        ServerApiDataExchange exchange = exchangeWithModelCode("model-unknown");
        when(routeService.getModelRoute("model-unknown")).thenReturn(WorkflowRuntimeModelRoute.empty());

        WorkflowTriggerResult result = service.resolve(exchange);

        assertThat(result).isNull();
        verify(routeService, never()).getWorkflowRoute(any());
    }

    @Test
    void resolveReturnsNullWhenWorkflowRouteUnmatched() {
        ServerApiDataExchange exchange = exchangeWithModelCode("model-start");
        when(routeService.getModelRoute("model-start")).thenReturn(modelRoute("model-start", 10L, "start", "START"));
        when(routeService.getWorkflowRoute(10L)).thenReturn(WorkflowRuntimeRoute.empty());

        WorkflowTriggerResult result = service.resolve(exchange);

        assertThat(result).isNull();
    }

    @Test
    void resolveStartNodeDuplicateMarksContextAndReturnsResult() {
        Map<String, Object> body = Map.of("projectCode", "P001", "projectName", "Project A");
        ServerApiDataExchange exchange = exchangeWithBody("model-start", body);
        WorkflowRuntimeRoute route = buildRoute(10L, "start", "model-start", "START");
        when(routeService.getModelRoute("model-start")).thenReturn(modelRoute("model-start", 10L, "start", "START"));
        when(routeService.getWorkflowRoute(10L)).thenReturn(route);
        when(expressionExtractor.extractAsString(body, "/projectCode")).thenReturn("P001");
        when(expressionExtractor.extractAsString(body, "/projectName")).thenReturn("Project A");
        WorkflowInstanceDocument existed = new WorkflowInstanceDocument()
                .setWorkflowInstanceId("wf-exist-1")
                .setBusinessObjectName("Project A");
        when(mongoTemplate.findOne(any(Query.class), eq(WorkflowInstanceDocument.class))).thenReturn(existed);

        WorkflowTriggerResult result = service.resolve(exchange);

        assertThat(result).isNotNull();
        assertThat(result.workflowInstanceId()).isEqualTo("wf-exist-1");
        assertThat(result.businessKeyCode()).isEqualTo("projectCode");
        assertThat(result.businessKeyValue()).isEqualTo("P001");
        assertThat(result.businessObjectName()).isEqualTo("Project A");
        assertThat(result.status()).isEqualTo("RUNNING");
        assertThat(result.duplicate()).isTrue();
        assertThat(result.sourceModelCode()).isEqualTo("model-start");
        assertThat(result.sourceModelName()).isEqualTo("model-start名称");
        assertThat(result.decision()).isEqualTo(WorkflowRouteDecision.WORKFLOW_INSTANCE_EXISTS);
        assertThat(result.duplicateReason()).contains("工作流实例已存在");
        WorkflowRuntimeContext context = exchange.getAttribute(GatewayConstant.GATEWAY_WORKFLOW_RUNTIME_CONTEXT);
        assertThat(context).isNotNull();
        assertThat(context.isDuplicate()).isTrue();
        assertThat(context.getRouteDecision()).isEqualTo(WorkflowRouteDecision.WORKFLOW_INSTANCE_EXISTS);
        assertThat(context.isLockHolder()).isFalse();
        assertThat(context.getWorkflowInstanceId()).isEqualTo("wf-exist-1");
        verify(idempotentService, never()).tryAcquire(any(), any(), any(), any(), any(), any(), any());
    }

    @Test
    void resolveStartNodeNewAcquiresIdempotentAndSetsContext() {
        Map<String, Object> body = new HashMap<>();
        body.put("projectCode", "P001");
        body.put("projectName", "Project A");
        ServerApiDataExchange exchange = exchangeWithBody("model-start", body);
        WorkflowRuntimeRoute route = buildRoute(10L, "start", "model-start", "START");
        when(routeService.getModelRoute("model-start")).thenReturn(modelRoute("model-start", 10L, "start", "START"));
        when(routeService.getWorkflowRoute(10L)).thenReturn(route);
        when(expressionExtractor.extractAsString(body, "/projectCode")).thenReturn("P001");
        when(expressionExtractor.extractAsString(body, "/projectName")).thenReturn("Project A");
        when(mongoTemplate.findOne(any(Query.class), eq(WorkflowInstanceDocument.class))).thenReturn(null);
        WorkflowIdempotentService.WorkflowIdempotentResult idem =
                new WorkflowIdempotentService.WorkflowIdempotentResult(true, "wf-new-1", "redis-key-1");
        when(idempotentService.tryAcquire(eq("tenant-1"), eq("wf-10"), eq(1), eq("projectCode"), eq("P001"), anyString(), eq("Project A")))
                .thenReturn(idem);

        WorkflowTriggerResult result = service.resolve(exchange);

        assertThat(result).isNull();
        WorkflowRuntimeContext context = exchange.getAttribute(GatewayConstant.GATEWAY_WORKFLOW_RUNTIME_CONTEXT);
        assertThat(context).isNotNull();
        assertThat(context.isNewInstance()).isTrue();
        assertThat(context.isLockHolder()).isTrue();
        assertThat(context.isStartNodeRequest()).isTrue();
        assertThat(context.getBusinessKeyValue()).isEqualTo("P001");
        assertThat(context.getIdempotentRedisKey()).isEqualTo("redis-key-1");
    }

    @Test
    void resolveStartNodeLockContentionReturnsDuplicateResult() {
        Map<String, Object> body = new HashMap<>();
        body.put("projectCode", "P001");
        body.put("projectName", "Project A");
        ServerApiDataExchange exchange = exchangeWithBody("model-start", body);
        WorkflowRuntimeRoute route = buildRoute(10L, "start", "model-start", "START");
        when(routeService.getModelRoute("model-start")).thenReturn(modelRoute("model-start", 10L, "start", "START"));
        when(routeService.getWorkflowRoute(10L)).thenReturn(route);
        when(expressionExtractor.extractAsString(body, "/projectCode")).thenReturn("P001");
        when(expressionExtractor.extractAsString(body, "/projectName")).thenReturn("Project A");
        when(mongoTemplate.findOne(any(Query.class), eq(WorkflowInstanceDocument.class))).thenReturn(null);
        WorkflowIdempotentService.WorkflowIdempotentResult idem =
                new WorkflowIdempotentService.WorkflowIdempotentResult(false, "wf-creating-1", "redis-key-1");
        when(idempotentService.tryAcquire(eq("tenant-1"), eq("wf-10"), eq(1), eq("projectCode"), eq("P001"), anyString(), eq("Project A")))
                .thenReturn(idem);

        WorkflowTriggerResult result = service.resolve(exchange);

        assertThat(result).isNotNull();
        assertThat(result.workflowInstanceId()).isEqualTo("wf-creating-1");
        assertThat(result.businessKeyCode()).isEqualTo("projectCode");
        assertThat(result.businessKeyValue()).isEqualTo("P001");
        assertThat(result.duplicate()).isTrue();
        assertThat(result.sourceModelCode()).isEqualTo("model-start");
        assertThat(result.sourceModelName()).isEqualTo("model-start名称");
        assertThat(result.decision()).isEqualTo(WorkflowRouteDecision.SHORT_TERM_LOCK_CONFLICT);
        assertThat(result.duplicateReason()).contains("短期幂等锁已被其他请求抢占");
        WorkflowRuntimeContext context = exchange.getAttribute(GatewayConstant.GATEWAY_WORKFLOW_RUNTIME_CONTEXT);
        assertThat(context).isNotNull();
        assertThat(context.isNewInstance()).isFalse();
        assertThat(context.isLockHolder()).isFalse();
        assertThat(context.isDuplicate()).isTrue();
        assertThat(context.getRouteDecision()).isEqualTo(WorkflowRouteDecision.SHORT_TERM_LOCK_CONFLICT);
        assertThat(context.getIdempotentRedisKey()).isEqualTo("redis-key-1");
    }

    @Test
    void resolveStartNodeExistingFailedNodeAllowsRetryExecution() {
        Map<String, Object> body = Map.of("projectCode", "P001", "projectName", "Project A");
        ServerApiDataExchange exchange = exchangeWithBody("model-start", body);
        WorkflowRuntimeRoute route = buildRoute(10L, "start", "model-start", "START");
        when(routeService.getModelRoute("model-start")).thenReturn(modelRoute("model-start", 10L, "start", "START"));
        when(routeService.getWorkflowRoute(10L)).thenReturn(route);
        when(expressionExtractor.extractAsString(body, "/projectCode")).thenReturn("P001");
        when(expressionExtractor.extractAsString(body, "/projectName")).thenReturn("Project A");
        WorkflowInstanceDocument existed = new WorkflowInstanceDocument()
                .setWorkflowInstanceId("wf-exist-1")
                .setBusinessObjectName("Project A")
                .setContextData(Map.of("projectCode", "P001"));
        WorkflowNodeInstanceDocument failedStartNode = new WorkflowNodeInstanceDocument()
                .setStatus(WorkflowRuntimeProgressService.NODE_STATUS_FAILED);
        when(mongoTemplate.findOne(any(Query.class), eq(WorkflowInstanceDocument.class))).thenReturn(existed);
        when(mongoTemplate.findOne(any(Query.class), eq(WorkflowNodeInstanceDocument.class))).thenReturn(failedStartNode);

        WorkflowTriggerResult result = service.resolve(exchange);

        assertThat(result).isNull();
        WorkflowRuntimeContext context = exchange.getAttribute(GatewayConstant.GATEWAY_WORKFLOW_RUNTIME_CONTEXT);
        assertThat(context).isNotNull();
        assertThat(context.isNewInstance()).isFalse();
        assertThat(context.isStartNodeRequest()).isFalse();
        assertThat(context.isDuplicate()).isFalse();
        assertThat(context.getCurrentNodeInstance()).isSameAs(failedStartNode);
        assertThat(context.getWorkflowInstanceId()).isEqualTo("wf-exist-1");
    }

    @Test
    void resolveTaskNodeReadyAllowsExecution() {
        Map<String, Object> body = Map.of("projectCode", "P001");
        ServerApiDataExchange exchange = exchangeWithBody("model-task", body);
        WorkflowRuntimeRoute route = buildRoute(10L, "start", "model-start", "START");
        route.getNodesBySourceModelCode().put("model-task", node("task", "TASK", "model-task"));
        route.getNodesByNodeKey().put("task", node("task", "TASK", "model-task"));
        when(routeService.getModelRoute("model-task")).thenReturn(modelRoute("model-task", 10L, "task", "TASK"));
        when(routeService.getWorkflowRoute(10L)).thenReturn(route);
        when(expressionExtractor.extractAsString(body, "/projectCode")).thenReturn("P001");
        WorkflowInstanceDocument instance = new WorkflowInstanceDocument()
                .setWorkflowInstanceId("wf-1")
                .setBusinessObjectName("Project A");
        when(mongoTemplate.findOne(any(Query.class), eq(WorkflowInstanceDocument.class))).thenReturn(instance);
        WorkflowNodeInstanceDocument nodeInstance = new WorkflowNodeInstanceDocument()
                .setStatus(WorkflowRuntimeProgressService.NODE_STATUS_READY);
        when(mongoTemplate.findOne(any(Query.class), eq(WorkflowNodeInstanceDocument.class))).thenReturn(nodeInstance);

        WorkflowTriggerResult result = service.resolve(exchange);

        assertThat(result).isNull();
        WorkflowRuntimeContext context = exchange.getAttribute(GatewayConstant.GATEWAY_WORKFLOW_RUNTIME_CONTEXT);
        assertThat(context).isNotNull();
        assertThat(context.isStartNodeRequest()).isFalse();
        assertThat(context.getCurrentNodeInstance()).isSameAs(nodeInstance);
    }

    @Test
    void resolveTaskNodeSuccessAllowsRepushExecution() {
        Map<String, Object> body = Map.of("projectCode", "P001");
        ServerApiDataExchange exchange = exchangeWithBody("model-task", body);
        WorkflowRuntimeRoute route = buildRoute(10L, "start", "model-start", "START");
        route.getNodesBySourceModelCode().put("model-task", node("task", "TASK", "model-task"));
        route.getNodesByNodeKey().put("task", node("task", "TASK", "model-task"));
        when(routeService.getModelRoute("model-task")).thenReturn(modelRoute("model-task", 10L, "task", "TASK"));
        when(routeService.getWorkflowRoute(10L)).thenReturn(route);
        when(expressionExtractor.extractAsString(body, "/projectCode")).thenReturn("P001");
        WorkflowInstanceDocument instance = new WorkflowInstanceDocument()
                .setWorkflowInstanceId("wf-1")
                .setBusinessObjectName("Project A");
        when(mongoTemplate.findOne(any(Query.class), eq(WorkflowInstanceDocument.class))).thenReturn(instance);
        WorkflowNodeInstanceDocument nodeInstance = new WorkflowNodeInstanceDocument()
                .setStatus(WorkflowRuntimeProgressService.NODE_STATUS_SUCCESS);
        when(mongoTemplate.findOne(any(Query.class), eq(WorkflowNodeInstanceDocument.class))).thenReturn(nodeInstance);

        WorkflowTriggerResult result = service.resolve(exchange);

        assertThat(result).isNull();
        WorkflowRuntimeContext context = exchange.getAttribute(GatewayConstant.GATEWAY_WORKFLOW_RUNTIME_CONTEXT);
        assertThat(context).isNotNull();
        assertThat(context.isDuplicate()).isFalse();
        assertThat(context.isStartNodeRequest()).isFalse();
        assertThat(context.getCurrentNodeInstance()).isSameAs(nodeInstance);
        assertThat(context.getWorkflowInstanceId()).isEqualTo("wf-1");
    }

    @Test
    void resolveTaskNodeWaitingThrows() {
        Map<String, Object> body = Map.of("projectCode", "P001");
        ServerApiDataExchange exchange = exchangeWithBody("model-task", body);
        WorkflowRuntimeRoute route = buildRoute(10L, "start", "model-start", "START");
        route.getNodesBySourceModelCode().put("model-task", node("task", "TASK", "model-task"));
        route.getNodesByNodeKey().put("task", node("task", "TASK", "model-task"));
        when(routeService.getModelRoute("model-task")).thenReturn(modelRoute("model-task", 10L, "task", "TASK"));
        when(routeService.getWorkflowRoute(10L)).thenReturn(route);
        when(expressionExtractor.extractAsString(body, "/projectCode")).thenReturn("P001");
        WorkflowInstanceDocument instance = new WorkflowInstanceDocument().setWorkflowInstanceId("wf-1");
        when(mongoTemplate.findOne(any(Query.class), eq(WorkflowInstanceDocument.class))).thenReturn(instance);
        WorkflowNodeInstanceDocument nodeInstance = new WorkflowNodeInstanceDocument()
                .setStatus(WorkflowRuntimeProgressService.NODE_STATUS_WAITING);
        when(mongoTemplate.findOne(any(Query.class), eq(WorkflowNodeInstanceDocument.class))).thenReturn(nodeInstance);

        assertThatThrownBy(() -> service.resolve(exchange))
                .hasMessageContaining("前置节点未完成");
    }

    @Test
    void resolveTaskNodeRunningThrows() {
        Map<String, Object> body = Map.of("projectCode", "P001");
        ServerApiDataExchange exchange = exchangeWithBody("model-task", body);
        WorkflowRuntimeRoute route = buildRoute(10L, "start", "model-start", "START");
        route.getNodesBySourceModelCode().put("model-task", node("task", "TASK", "model-task"));
        route.getNodesByNodeKey().put("task", node("task", "TASK", "model-task"));
        when(routeService.getModelRoute("model-task")).thenReturn(modelRoute("model-task", 10L, "task", "TASK"));
        when(routeService.getWorkflowRoute(10L)).thenReturn(route);
        when(expressionExtractor.extractAsString(body, "/projectCode")).thenReturn("P001");
        WorkflowInstanceDocument instance = new WorkflowInstanceDocument().setWorkflowInstanceId("wf-1");
        when(mongoTemplate.findOne(any(Query.class), eq(WorkflowInstanceDocument.class))).thenReturn(instance);
        WorkflowNodeInstanceDocument nodeInstance = new WorkflowNodeInstanceDocument()
                .setStatus(WorkflowRuntimeProgressService.NODE_STATUS_RUNNING);
        when(mongoTemplate.findOne(any(Query.class), eq(WorkflowNodeInstanceDocument.class))).thenReturn(nodeInstance);

        assertThatThrownBy(() -> service.resolve(exchange))
                .hasMessageContaining("正在执行");
    }

    @Test
    void resolveTaskNodeFailedAllowsRetryExecution() {
        Map<String, Object> body = Map.of("projectCode", "P001");
        ServerApiDataExchange exchange = exchangeWithBody("model-task", body);
        WorkflowRuntimeRoute route = buildRoute(10L, "start", "model-start", "START");
        route.getNodesBySourceModelCode().put("model-task", node("task", "TASK", "model-task"));
        route.getNodesByNodeKey().put("task", node("task", "TASK", "model-task"));
        when(routeService.getModelRoute("model-task")).thenReturn(modelRoute("model-task", 10L, "task", "TASK"));
        when(routeService.getWorkflowRoute(10L)).thenReturn(route);
        when(expressionExtractor.extractAsString(body, "/projectCode")).thenReturn("P001");
        WorkflowInstanceDocument instance = new WorkflowInstanceDocument().setWorkflowInstanceId("wf-1");
        when(mongoTemplate.findOne(any(Query.class), eq(WorkflowInstanceDocument.class))).thenReturn(instance);
        WorkflowNodeInstanceDocument nodeInstance = new WorkflowNodeInstanceDocument()
                .setStatus(WorkflowRuntimeProgressService.NODE_STATUS_FAILED);
        when(mongoTemplate.findOne(any(Query.class), eq(WorkflowNodeInstanceDocument.class))).thenReturn(nodeInstance);

        WorkflowTriggerResult result = service.resolve(exchange);

        assertThat(result).isNull();
        WorkflowRuntimeContext context = exchange.getAttribute(GatewayConstant.GATEWAY_WORKFLOW_RUNTIME_CONTEXT);
        assertThat(context).isNotNull();
        assertThat(context.isStartNodeRequest()).isFalse();
        assertThat(context.getCurrentNodeInstance()).isSameAs(nodeInstance);
    }

    @Test
    void resolveRepeatableTaskNodeRunningAllowsNewRecordExecution() {
        Map<String, Object> body = Map.of("projectCode", "P001", "tradeNo", "T001");
        ServerApiDataExchange exchange = exchangeWithBody("model-trade", body);
        WorkflowRuntimeRoute route = buildRoute(10L, "start", "model-start", "START");
        WorkflowTaskNode tradeNode = node("trade", "TASK", "model-trade")
                .setTriggerMode(WorkflowNodeTriggerModeEnum.REPEATABLE.getCode())
                .setRecordKeyCode("tradeNo")
                .setRecordKeyName("交易编号")
                .setRecordKeyExpr("/tradeNo")
                .setRepeatPolicy(WorkflowNodeRepeatPolicyEnum.UPSERT.getCode());
        route.getNodesBySourceModelCode().put("model-trade", tradeNode);
        route.getNodesByNodeKey().put("trade", tradeNode);
        when(routeService.getModelRoute("model-trade")).thenReturn(modelRoute("model-trade", 10L, "trade", "TASK"));
        when(routeService.getWorkflowRoute(10L)).thenReturn(route);
        when(expressionExtractor.extractAsString(body, "/projectCode")).thenReturn("P001");
        when(expressionExtractor.extractAsString(body, "/tradeNo")).thenReturn("T001");
        WorkflowInstanceDocument instance = new WorkflowInstanceDocument().setWorkflowInstanceId("wf-1");
        when(mongoTemplate.findOne(any(Query.class), eq(WorkflowInstanceDocument.class))).thenReturn(instance);
        WorkflowNodeInstanceDocument runningNode = new WorkflowNodeInstanceDocument()
                .setWorkflowInstanceId("wf-1")
                .setNodeKey("trade")
                .setStatus(WorkflowRuntimeProgressService.NODE_STATUS_RUNNING)
                .setTriggerMode(WorkflowNodeTriggerModeEnum.REPEATABLE.getCode())
                .setRepeatPolicy(WorkflowNodeRepeatPolicyEnum.UPSERT.getCode());
        when(mongoTemplate.findOne(any(Query.class), eq(WorkflowNodeInstanceDocument.class))).thenReturn(runningNode);
        when(mongoTemplate.findOne(any(Query.class), eq(WorkflowNodeRecordDocument.class))).thenReturn(null);

        WorkflowTriggerResult result = service.resolve(exchange);

        assertThat(result).isNull();
        WorkflowRuntimeContext context = exchange.getAttribute(GatewayConstant.GATEWAY_WORKFLOW_RUNTIME_CONTEXT);
        assertThat(context).isNotNull();
        assertThat(context.getCurrentNodeInstance()).isSameAs(runningNode);
        assertThat(context.getCurrentNodeInstance().getRecordKeyValue()).isEqualTo("T001");
        assertThat(context.getCurrentNodeInstance().getRecordKeyCode()).isEqualTo("tradeNo");
        assertThat(context.getCurrentNodeInstance().getRecordKeyExpr()).isEqualTo("/tradeNo");
    }

    @Test
    void resolveRepeatableTaskNodeRejectDuplicatePolicyBlocksExistingRecord() {
        Map<String, Object> body = Map.of("projectCode", "P001", "tradeNo", "T001");
        ServerApiDataExchange exchange = exchangeWithBody("model-trade", body);
        WorkflowRuntimeRoute route = buildRoute(10L, "start", "model-start", "START");
        WorkflowTaskNode tradeNode = node("trade", "TASK", "model-trade")
                .setTriggerMode(WorkflowNodeTriggerModeEnum.REPEATABLE.getCode())
                .setRecordKeyCode("tradeNo")
                .setRecordKeyName("交易编号")
                .setRecordKeyExpr("/tradeNo")
                .setRepeatPolicy(WorkflowNodeRepeatPolicyEnum.REJECT_DUPLICATE.getCode());
        route.getNodesBySourceModelCode().put("model-trade", tradeNode);
        route.getNodesByNodeKey().put("trade", tradeNode);
        when(routeService.getModelRoute("model-trade")).thenReturn(modelRoute("model-trade", 10L, "trade", "TASK"));
        when(routeService.getWorkflowRoute(10L)).thenReturn(route);
        when(expressionExtractor.extractAsString(body, "/projectCode")).thenReturn("P001");
        when(expressionExtractor.extractAsString(body, "/tradeNo")).thenReturn("T001");
        WorkflowInstanceDocument instance = new WorkflowInstanceDocument().setWorkflowInstanceId("wf-1");
        when(mongoTemplate.findOne(any(Query.class), eq(WorkflowInstanceDocument.class))).thenReturn(instance);
        WorkflowNodeInstanceDocument readyNode = new WorkflowNodeInstanceDocument()
                .setWorkflowInstanceId("wf-1")
                .setNodeKey("trade")
                .setStatus(WorkflowRuntimeProgressService.NODE_STATUS_READY)
                .setTriggerMode(WorkflowNodeTriggerModeEnum.REPEATABLE.getCode())
                .setRepeatPolicy(WorkflowNodeRepeatPolicyEnum.REJECT_DUPLICATE.getCode());
        when(mongoTemplate.findOne(any(Query.class), eq(WorkflowNodeInstanceDocument.class))).thenReturn(readyNode);
        when(mongoTemplate.findOne(any(Query.class), eq(WorkflowNodeRecordDocument.class)))
                .thenReturn(new WorkflowNodeRecordDocument().setRecordKeyValue("T001"));

        assertThatThrownBy(() -> service.resolve(exchange))
                .hasMessageContaining("可重复节点记录已存在");
    }

    @Test
    void resolveTaskNodeSkipsWhenInstanceMissing() {
        Map<String, Object> body = Map.of("projectCode", "P001");
        ServerApiDataExchange exchange = exchangeWithBody("model-task", body);
        WorkflowRuntimeRoute route = buildRoute(10L, "start", "model-start", "START");
        route.getNodesBySourceModelCode().put("model-task", node("task", "TASK", "model-task"));
        route.getNodesByNodeKey().put("task", node("task", "TASK", "model-task"));
        when(routeService.getModelRoute("model-task")).thenReturn(modelRoute("model-task", 10L, "task", "TASK"));
        when(routeService.getWorkflowRoute(10L)).thenReturn(route);
        when(expressionExtractor.extractAsString(body, "/projectCode")).thenReturn("P001");
        when(mongoTemplate.findOne(any(Query.class), eq(WorkflowInstanceDocument.class))).thenReturn(null);

        // 历史数据/未先触发开始节点：实例不存在时跳过工作流，按普通任务执行
        WorkflowTriggerResult result = service.resolve(exchange);

        assertThat(result).isNull();
        // 不应设置工作流上下文，确保后续过滤器走普通任务链路
        assertThat(exchange.<Object>getAttribute(GatewayConstant.GATEWAY_WORKFLOW_RUNTIME_CONTEXT)).isNull();
    }

    @Test
    void resolveStartNodeThrowsWhenBusinessKeyEmpty() {
        Map<String, Object> body = new HashMap<>();
        ServerApiDataExchange exchange = exchangeWithBody("model-start", body);
        WorkflowRuntimeRoute route = buildRoute(10L, "start", "model-start", "START");
        when(routeService.getModelRoute("model-start")).thenReturn(modelRoute("model-start", 10L, "start", "START"));
        when(routeService.getWorkflowRoute(10L)).thenReturn(route);
        when(expressionExtractor.extractAsString(anyMap(), anyString())).thenReturn("");

        assertThatThrownBy(() -> service.resolve(exchange))
                .hasMessageContaining("业务标识不能为空");
    }

    private ServerApiDataExchange exchangeWithModelCode(String modelCode) {
        return exchangeWithBody(modelCode, Map.of());
    }

    private ServerApiDataExchange exchangeWithBody(String modelCode, Map<String, Object> body) {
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
        when(exchange.getAttribute(eq(GatewayConstant.GATEWAY_WORKFLOW_RUNTIME_CONTEXT))).thenAnswer(inv -> attributes.get(GatewayConstant.GATEWAY_WORKFLOW_RUNTIME_CONTEXT));
        return exchange;
    }

    private WorkflowRuntimeModelRoute modelRoute(String modelCode, Long workflowId, String nodeKey, String nodeType) {
        return new WorkflowRuntimeModelRoute()
                .setMatched(true)
                .setCandidates(List.of(new ModelRouteCandidate(workflowId, "wf-key", 1, nodeKey, nodeType, modelCode, "projectCode", "projectCode")));
    }

    private WorkflowRuntimeRoute buildRoute(Long workflowId, String startNodeKey, String startModelCode, String startNodeType) {
        WorkflowDefinition definition = new WorkflowDefinition()
                .setId(workflowId)
                .setWorkflowKey("wf-" + workflowId)
                .setVersion(1)
                .setBizType("PROJECT")
                .setStatus(Boolean.TRUE);
        WorkflowTrigger trigger = new WorkflowTrigger()
                .setWorkflowId(workflowId)
                .setTriggerNodeKey(startNodeKey)
                .setStartModelCode(startModelCode)
                .setBusinessKeyCode("projectCode")
                .setBusinessKeyExpr("/projectCode")
                .setBusinessObjectNameCode("projectName")
                .setBusinessObjectName("项目名称")
                .setBusinessObjectNameExpr("/projectName")
                .setStatus(Boolean.TRUE);
        WorkflowTaskNode startNode = node(startNodeKey, startNodeType, startModelCode);
        Map<String, WorkflowTaskNode> byModel = new HashMap<>();
        byModel.put(startModelCode, startNode);
        Map<String, WorkflowTaskNode> byKey = new HashMap<>();
        byKey.put(startNodeKey, startNode);
        return new WorkflowRuntimeRoute()
                .setMatched(true)
                .setWorkflowDefinition(definition)
                .setWorkflowTrigger(trigger)
                .setNodesBySourceModelCode(byModel)
                .setNodesByNodeKey(byKey);
    }

    private WorkflowTaskNode node(String nodeKey, String nodeType, String modelCode) {
        return new WorkflowTaskNode()
                .setNodeKey(nodeKey)
                .setNodeType(nodeType)
                .setSourceModelCode(modelCode)
                .setSourceModelName(modelCode + "名称");
    }
}
