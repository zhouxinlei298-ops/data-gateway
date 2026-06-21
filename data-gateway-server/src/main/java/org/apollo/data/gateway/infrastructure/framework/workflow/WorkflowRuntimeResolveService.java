package org.apollo.data.gateway.infrastructure.framework.workflow;

import cn.hutool.core.util.IdUtil;
import com.github.sparkzxl.core.context.RequestLocalContextHolder;
import com.github.sparkzxl.core.util.ArgumentAssert;
import lombok.RequiredArgsConstructor;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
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
    private final WorkflowExpressionExtractor expressionExtractor;
    private final WorkflowIdempotentService idempotentService;
    private final MongoTemplate mongoTemplate;

    /**
     * 解析当前请求触发的工作流路由，并将运行上下文写入交换属性。
     * <p>按 API 模型编码定位所属工作流节点，区分开始节点与任务节点分别处理；
     * 当返回非空 {@link WorkflowTriggerResult} 表示命中重复或已完成实例，调用方应直接短路返回。</p>
     *
     * @param exchange: 网关服务端数据交换上下文，包含请求参数与扩展属性
     * @return 命中重复/已完成实例时返回短路结果；返回 {@code null} 表示需要继续初始化或执行
     */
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

    /**
     * 处理开始节点请求：校验触发规则一致性，提取业务标识后做幂等与重复触发判断。
     * <p>命中已存在实例时短路返回 {@code DUPLICATE}；幂等竞争失败同样短路，
     * 仅在首次创建时返回 {@code null} 由调用方继续初始化运行态。</p>
     *
     * @param exchange:      网关服务端数据交换上下文
     * @param route:         工作流运行期路由，包含定义与触发规则
     * @param currentNode:   命中的开始节点
     * @param schemaBody:    解析后的请求体数据
     * @return 命中重复实例返回短路结果；返回 {@code null} 表示需要继续初始化
     */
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
            WorkflowRuntimeContext context = buildBaseContext(route, currentNode, schemaBody, businessKeyValue, existedInstance.getContextData())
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
        WorkflowRuntimeContext context = buildBaseContext(route, currentNode, schemaBody, businessKeyValue, extractContextData(route.getContextFields(), schemaBody))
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

    /**
     * 处理任务节点请求：按节点实例状态机进行校验与推进。
     * <p>状态校验链：
     * {@code SUCCESS} 直接短路返回、{@code WAITING} 禁止执行（前置未完成）、
     * {@code RUNNING} 禁止重复提交、{@code FAILED} 需按重试策略处理，
     * 仅 {@code READY} 放行；放行后返回 {@code null} 由调用方继续执行。</p>
     *
     * @param exchange:    网关服务端数据交换上下文
     * @param route:       工作流运行期路由
     * @param currentNode: 命中的任务节点
     * @param schemaBody:  解析后的请求体数据
     * @return 节点已完成或处于阻断态时返回短路结果；返回 {@code null} 表示允许执行
     */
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
            WorkflowRuntimeContext context = buildBaseContext(route, currentNode, schemaBody, businessKeyValue, workflowInstance.getContextData())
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

        WorkflowRuntimeContext context = buildBaseContext(route, currentNode, schemaBody, businessKeyValue, workflowInstance.getContextData())
                .setWorkflowInstanceId(workflowInstance.getWorkflowInstanceId())
                .setWorkflowInstance(workflowInstance)
                .setCurrentNodeInstance(nodeInstance)
                .setNewInstance(false)
                .setStartNodeRequest(false);
        exchange.getAttributes().put(GatewayConstant.GATEWAY_WORKFLOW_RUNTIME_CONTEXT, context);
        return null;
    }

    /**
     * 构建运行期基础上下文，装配工作流定义、触发节点、当前节点及业务标识等公共信息。
     *
     * @param route:            工作流运行期路由
     * @param currentNode:      当前命中的节点
     * @param schemaBody:       解析后的请求体数据
     * @param businessKeyValue: 提取到的业务标识值
     * @param contextData:      已存在的上下文数据，新建实例时来自请求解析
     * @return 装配完成的运行期上下文
     */
    private WorkflowRuntimeContext buildBaseContext(WorkflowRuntimeRoute route,
                                                    WorkflowNode currentNode,
                                                    Map<String, Object> schemaBody,
                                                    String businessKeyValue,
                                                    Map<String, Object> contextData) {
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
                .setContextData(contextData);
    }

    /**
     * 按业务键表达式从请求体中提取业务标识值，为空则断言失败。
     *
     * @param trigger:   工作流触发规则，提供业务键表达式
     * @param schemaBody: 解析后的请求体数据
     * @return 提取到的业务标识值
     */
    private String extractBusinessKey(WorkflowTrigger trigger, Map<String, Object> schemaBody) {
        String businessKeyValue = expressionExtractor.extractAsString(schemaBody, trigger.getBusinessKeyExpr());
        ArgumentAssert.notEmpty(businessKeyValue, "工作流业务标识不能为空");
        return businessKeyValue;
    }

    /**
     * 按工作流定义与业务标识查询已存在的工作流实例。
     *
     * @param definition:      工作流定义，提供工作流键与版本
     * @param trigger:         工作流触发规则，提供业务键编码
     * @param businessKeyValue: 业务标识值
     * @return 命中的工作流实例；不存在时返回 {@code null}
     */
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

    /**
     * 按工作流实例ID与节点键查询节点实例。
     *
     * @param workflowInstanceId: 工作流实例ID
     * @param nodeKey:            节点键
     * @return 命中的节点实例；不存在时返回 {@code null}
     */
    private WorkflowNodeInstanceDocument findNodeInstance(String workflowInstanceId, String nodeKey) {
        return mongoTemplate.findOne(
                new Query(Criteria.where("workflowInstanceId").is(workflowInstanceId)
                        .and("nodeKey").is(nodeKey)),
                WorkflowNodeInstanceDocument.class);
    }

    /**
     * 按上下文字段配置从请求体提取运行上下文数据，支持表达式取值与默认值兜底。
     *
     * @param fields:    工作流上下文字段配置列表
     * @param schemaBody: 解析后的请求体数据
     * @return 以字段键为键、提取值为值的上下文数据集合
     */
    private Map<String, Object> extractContextData(List<WorkflowContextField> fields, Map<String, Object> schemaBody) {
        Map<String, Object> contextData = new LinkedHashMap<>();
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

    /**
     * 从交换上下文中获取已解析的请求体数据，并转换为 Map 结构。
     *
     * @param exchange: 网关服务端数据交换上下文
     * @return 请求体对应的 Map 数据
     */
    private Map<String, Object> getSchemaBody(ServerApiDataExchange exchange) {
        RequestBodyData bodyData = exchange.getAttribute(GatewayConstant.GATEWAY_SOURCE_REQUEST_SCHEMA_DATA_BODY);
        return RequestBodyDataResolver.convertBodyToMap(bodyData);
    }
}
