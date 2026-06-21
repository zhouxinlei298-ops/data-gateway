package org.apollo.data.gateway.infrastructure.framework.workflow;

import cn.hutool.core.util.IdUtil;
import com.github.sparkzxl.core.context.RequestLocalContextHolder;
import com.github.sparkzxl.core.util.ArgumentAssert;
import lombok.RequiredArgsConstructor;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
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
import org.apollo.data.gateway.infrastructure.framework.resolver.RequestBodyDataResolver;
import org.apollo.data.gateway.infrastructure.framework.web.ServerApiDataExchange;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 工作流运行期请求解析服务。
 *
 * @author zhouxinlei
 * @since 2026-06-21
 */
@Service
@RequiredArgsConstructor
public class WorkflowRuntimeResolveService {

    private static final String NODE_TYPE_START = "START";

    private final WorkflowRuntimeRouteService workflowRuntimeRouteService;
    private final WorkflowContextFieldRepository workflowContextFieldRepository;
    private final WorkflowExpressionExtractor expressionExtractor;
    private final WorkflowIdempotentService idempotentService;
    private final MongoTemplate mongoTemplate;

    public WorkflowTriggerResult resolve(ServerApiDataExchange exchange) {
        RequestDataParam requestDataParam = exchange.getRequestDataParam();
        String modelCode = requestDataParam == null ? null : requestDataParam.getCode();
        WorkflowRuntimeModelRoute modelRoute = workflowRuntimeRouteService.getModelRoute(modelCode);
        if (modelRoute == null || !modelRoute.isMatched()) {
            return null;
        }
        WorkflowRuntimeRoute route = workflowRuntimeRouteService.getWorkflowRoute(modelRoute.getWorkflowId());
        if (route == null || !route.isMatched()) {
            return null;
        }
        WorkflowNode currentNode = route.getNodesBySourceModelCode().get(modelCode);
        ArgumentAssert.notNull(currentNode, "工作流节点路由不存在");
        Map<String, Object> schemaBody = getSchemaBody(exchange);
        return NODE_TYPE_START.equals(currentNode.getNodeType())
                ? resolveStartNode(exchange, route, currentNode, schemaBody)
                : resolveTaskNode(exchange, route, currentNode, schemaBody);
    }

    private WorkflowTriggerResult resolveStartNode(ServerApiDataExchange exchange,
                                                   WorkflowRuntimeRoute route,
                                                   WorkflowNode currentNode,
                                                   Map<String, Object> schemaBody) {
        WorkflowDefinition definition = route.getWorkflowDefinition();
        WorkflowTrigger trigger = route.getWorkflowTrigger();
        ArgumentAssert.isTrue(currentNode.getNodeKey().equals(trigger.getTriggerNodeKey()), "工作流入口节点与触发规则不一致");
        ArgumentAssert.isTrue(currentNode.getSourceModelCode().equals(trigger.getStartModelCode()), "工作流入口模型与开始节点API模型不一致");
        String businessKeyValue = extractBusinessKey(trigger, schemaBody);
        WorkflowInstanceDocument existedInstance = findWorkflowInstance(definition, trigger, businessKeyValue);
        if (existedInstance != null) {
            WorkflowRuntimeContext context = buildBaseContext(route, currentNode, schemaBody, businessKeyValue)
                    .setWorkflowInstanceId(existedInstance.getWorkflowInstanceId())
                    .setNewInstance(false)
                    .setWorkflowInstance(existedInstance)
                    .setStartNodeRequest(true);
            exchange.getAttributes().put(GatewayConstant.GATEWAY_WORKFLOW_RUNTIME_CONTEXT, context);
            return new WorkflowTriggerResult(
                    existedInstance.getWorkflowInstanceId(),
                    trigger.getBusinessKeyCode(),
                    businessKeyValue,
                    existedInstance.getBusinessObjectName(),
                    "DUPLICATE",
                    true);
        }

        String workflowInstanceId = String.valueOf(IdUtil.getSnowflakeNextId());
        String businessObjectName = expressionExtractor.extractAsString(schemaBody, trigger.getBusinessNameExpr());
        WorkflowIdempotentService.WorkflowIdempotentResult idem = idempotentService.tryAcquire(
                RequestLocalContextHolder.getTenantId(),
                definition.getWorkflowKey(),
                definition.getVersion(),
                trigger.getBusinessKeyCode(),
                businessKeyValue,
                workflowInstanceId,
                businessObjectName);
        String effectiveWorkflowInstanceId = StringUtils.defaultIfBlank(idem.workflowInstanceId(), workflowInstanceId);
        WorkflowRuntimeContext context = buildBaseContext(route, currentNode, schemaBody, businessKeyValue)
                .setWorkflowInstanceId(effectiveWorkflowInstanceId)
                .setNewInstance(idem.acquired())
                .setIdempotentRedisKey(idem.redisKey())
                .setBusinessObjectName(businessObjectName)
                .setStartNodeRequest(true);
        exchange.getAttributes().put(GatewayConstant.GATEWAY_WORKFLOW_RUNTIME_CONTEXT, context);
        if (!context.isNewInstance()) {
            return new WorkflowTriggerResult(
                    context.getWorkflowInstanceId(),
                    context.getBusinessKeyCode(),
                    context.getBusinessKeyValue(),
                    context.getBusinessObjectName(),
                    "DUPLICATE",
                    true);
        }
        return null;
    }

    private WorkflowTriggerResult resolveTaskNode(ServerApiDataExchange exchange,
                                                  WorkflowRuntimeRoute route,
                                                  WorkflowNode currentNode,
                                                  Map<String, Object> schemaBody) {
        WorkflowTrigger trigger = route.getWorkflowTrigger();
        String businessKeyValue = extractBusinessKey(trigger, schemaBody);
        WorkflowInstanceDocument workflowInstance = findWorkflowInstance(route.getWorkflowDefinition(), trigger, businessKeyValue);
        ArgumentAssert.notNull(workflowInstance, "工作流实例不存在，请先触发开始节点");
        WorkflowNodeInstanceDocument nodeInstance = findNodeInstance(workflowInstance.getWorkflowInstanceId(), currentNode.getNodeKey());
        ArgumentAssert.notNull(nodeInstance, "工作流节点实例不存在");
        if (WorkflowRuntimeProgressService.NODE_STATUS_SUCCESS.equals(nodeInstance.getStatus())) {
            WorkflowRuntimeContext context = buildBaseContext(route, currentNode, schemaBody, businessKeyValue)
                    .setWorkflowInstanceId(workflowInstance.getWorkflowInstanceId())
                    .setWorkflowInstance(workflowInstance)
                    .setCurrentNodeInstance(nodeInstance)
                    .setNewInstance(false)
                    .setStartNodeRequest(false);
            exchange.getAttributes().put(GatewayConstant.GATEWAY_WORKFLOW_RUNTIME_CONTEXT, context);
            return new WorkflowTriggerResult(
                    workflowInstance.getWorkflowInstanceId(),
                    trigger.getBusinessKeyCode(),
                    businessKeyValue,
                    workflowInstance.getBusinessObjectName(),
                    "SUCCESS",
                    true);
        }
        ArgumentAssert.isTrue(!WorkflowRuntimeProgressService.NODE_STATUS_WAITING.equals(nodeInstance.getStatus()),
                "当前工作流节点未就绪，前置节点未完成");
        ArgumentAssert.isTrue(!WorkflowRuntimeProgressService.NODE_STATUS_RUNNING.equals(nodeInstance.getStatus()),
                "当前工作流节点正在执行，请勿重复提交");
        ArgumentAssert.isTrue(!WorkflowRuntimeProgressService.NODE_STATUS_FAILED.equals(nodeInstance.getStatus()),
                "当前工作流节点已失败，请按重试策略处理");
        ArgumentAssert.isTrue(WorkflowRuntimeProgressService.NODE_STATUS_READY.equals(nodeInstance.getStatus()),
                "当前工作流节点状态不允许执行：" + nodeInstance.getStatus());

        WorkflowRuntimeContext context = buildBaseContext(route, currentNode, schemaBody, businessKeyValue)
                .setWorkflowInstanceId(workflowInstance.getWorkflowInstanceId())
                .setWorkflowInstance(workflowInstance)
                .setCurrentNodeInstance(nodeInstance)
                .setNewInstance(false)
                .setStartNodeRequest(false);
        exchange.getAttributes().put(GatewayConstant.GATEWAY_WORKFLOW_RUNTIME_CONTEXT, context);
        return null;
    }

    private WorkflowRuntimeContext buildBaseContext(WorkflowRuntimeRoute route,
                                                    WorkflowNode currentNode,
                                                    Map<String, Object> schemaBody,
                                                    String businessKeyValue) {
        WorkflowTrigger trigger = route.getWorkflowTrigger();
        WorkflowNode triggerNode = route.getNodesByNodeKey().get(trigger.getTriggerNodeKey());
        String businessObjectName = expressionExtractor.extractAsString(schemaBody, trigger.getBusinessNameExpr());
        return new WorkflowRuntimeContext()
                .setWorkflowDefinition(route.getWorkflowDefinition())
                .setWorkflowTrigger(trigger)
                .setTriggerNode(triggerNode)
                .setCurrentNode(currentNode)
                .setBusinessKeyCode(trigger.getBusinessKeyCode())
                .setBusinessKeyName(trigger.getBusinessKeyName())
                .setBusinessKeyValue(businessKeyValue)
                .setBusinessObjectName(businessObjectName)
                .setContextData(extractContextData(route.getWorkflowDefinition().getId(), schemaBody));
    }

    private String extractBusinessKey(WorkflowTrigger trigger, Map<String, Object> schemaBody) {
        String businessKeyValue = expressionExtractor.extractAsString(schemaBody, trigger.getBusinessKeyExpr());
        ArgumentAssert.notEmpty(businessKeyValue, "工作流业务标识不能为空");
        return businessKeyValue;
    }

    private WorkflowInstanceDocument findWorkflowInstance(WorkflowDefinition definition,
                                                          WorkflowTrigger trigger,
                                                          String businessKeyValue) {
        return mongoTemplate.findOne(
                new Query(Criteria.where("tenantId").is(RequestLocalContextHolder.getTenantId())
                        .and("workflowKey").is(definition.getWorkflowKey())
                        .and("workflowVersion").is(definition.getVersion())
                        .and("businessKeyCode").is(trigger.getBusinessKeyCode())
                        .and("businessKeyValue").is(businessKeyValue)),
                WorkflowInstanceDocument.class);
    }

    private WorkflowNodeInstanceDocument findNodeInstance(String workflowInstanceId, String nodeKey) {
        return mongoTemplate.findOne(
                new Query(Criteria.where("workflowInstanceId").is(workflowInstanceId)
                        .and("nodeKey").is(nodeKey)),
                WorkflowNodeInstanceDocument.class);
    }

    private Map<String, Object> extractContextData(Long workflowId, Map<String, Object> schemaBody) {
        Map<String, Object> contextData = new LinkedHashMap<>();
        List<WorkflowContextField> fields = workflowContextFieldRepository.listByWorkflowId(workflowId);
        if (CollectionUtils.isEmpty(fields)) {
            return contextData;
        }
        for (WorkflowContextField field : fields) {
            Object value = expressionExtractor.extract(schemaBody, field.getSourceExpr());
            if (value == null && StringUtils.isNotBlank(field.getDefaultValue())) {
                value = field.getDefaultValue();
            }
            if (value != null) {
                contextData.put(field.getFieldKey(), value);
            }
        }
        return contextData;
    }

    private Map<String, Object> getSchemaBody(ServerApiDataExchange exchange) {
        RequestBodyData bodyData = exchange.getAttribute(GatewayConstant.GATEWAY_SOURCE_REQUEST_SCHEMA_DATA_BODY);
        return RequestBodyDataResolver.convertBodyToMap(bodyData);
    }
}
