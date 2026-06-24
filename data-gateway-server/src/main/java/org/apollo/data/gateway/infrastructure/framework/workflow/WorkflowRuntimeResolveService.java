package org.apollo.data.gateway.infrastructure.framework.workflow;

import cn.hutool.core.util.IdUtil;
import com.github.sparkzxl.core.context.RequestLocalContextHolder;
import com.github.sparkzxl.core.util.ArgumentAssert;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.apollo.data.gateway.infrastructure.entity.mongo.WorkflowInstanceDocument;
import org.apollo.data.gateway.infrastructure.entity.mongo.WorkflowNodeInstanceDocument;
import org.apollo.data.gateway.infrastructure.entity.mongo.WorkflowNodeRecordDocument;
import org.apollo.data.gateway.infrastructure.entity.workflow.*;
import org.apollo.data.gateway.infrastructure.framework.enums.WorkflowNodeRepeatPolicyEnum;
import org.apollo.data.gateway.infrastructure.framework.enums.WorkflowNodeTriggerModeEnum;
import org.apollo.data.gateway.infrastructure.framework.constant.GatewayConstant;
import org.apollo.data.gateway.infrastructure.framework.entity.RequestBodyData;
import org.apollo.data.gateway.infrastructure.framework.entity.RequestDataParam;
import org.apollo.data.gateway.infrastructure.framework.enums.WorkflowNodeTypeEnum;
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
@Slf4j
@RequiredArgsConstructor
public class WorkflowRuntimeResolveService {

    private final WorkflowRuntimeRouteService workflowRuntimeRouteService;
    private final WorkflowExpressionExtractor expressionExtractor;
    private final WorkflowIdempotentService idempotentService;
    private final MongoTemplate mongoTemplate;

    /**
     * 解析当前请求触发的工作流路由，并将运行上下文写入交换属性。
     * <p>按 API 模型编码定位所属工作流任务节点，区分开始节点与任务节点分别处理；
     * 未命中工作流路由时保持普通任务链路放行，不对请求做额外拦截。
     * 当返回非空 {@link WorkflowTriggerResult} 表示命中重复或已完成实例，调用方应直接短路返回。</p>
     *
     * @param exchange: 网关服务端数据交换上下文，包含请求参数与扩展属性
     * @return 命中重复/已完成实例时返回短路结果；返回 {@code null} 表示需要继续执行任务链路
     */
    public WorkflowTriggerResult resolve(ServerApiDataExchange exchange) {
        RequestDataParam requestDataParam = exchange.getRequestDataParam();
        String modelCode = requestDataParam == null ? null : requestDataParam.getCode();
        WorkflowRuntimeModelRoute modelRoute = workflowRuntimeRouteService.getModelRoute(modelCode);
        if (modelRoute == null || !modelRoute.isMatched() || modelRoute.getCandidates() == null || modelRoute.getCandidates().isEmpty()) {
            return null;
        }
        Map<String, Object> schemaBody = getSchemaBody(exchange);

        // 单候选：当前 modelCode 只属于一个工作流节点，直接解析候选，避免无意义的 Mongo 查询。
        ModelRouteCandidate single = modelRoute.singleCandidate();
        if (single != null) {
            return resolveCandidate(exchange, single, schemaBody);
        }

        // 多候选：同一个 modelCode 可出现在多个工作流中，先只读定位实例，再处理命中的候选。
        ModelRouteCandidate matchedCandidate = matchMultiCandidate(modelRoute.getCandidates(), schemaBody);
        if (matchedCandidate == null) {
            return null;
        }
        return resolveCandidate(exchange, matchedCandidate, schemaBody);
    }

    /**
     * 多候选项匹配：遍历候选，按已有工作流实例优先匹配。
     * <p>START 节点：提取业务标识查实例，命中已有实例的候选优先；
     * 全部未命中时走第一个候选（首次触发）。
     * 非 START 节点：同样先通过触发规则的业务标识表达式找到已存在实例，从而精准落到所属工作流。
     * 第一个候选只作为“首次 START 触发尚无实例”的兜底，不代表非 START 节点可以随意落到第一个工作流。</p>
     *
     * @return 匹配到的候选；无有效候选时返回 null
     */
    private ModelRouteCandidate matchMultiCandidate(List<ModelRouteCandidate> candidates, Map<String, Object> schemaBody) {
        if (candidates.isEmpty()) {
            return null;
        }
        ModelRouteCandidate firstValid = candidates.getFirst();

        // 用候选携带的触发规则表达式提取业务标识；候选来自路由缓存，避免再查配置表。
        ModelRouteCandidate refCandidate = candidates.stream()
                .filter(c -> StringUtils.isNotBlank(c.businessKeyExpr()))
                .findFirst()
                .orElse(null);
        if (refCandidate == null) {
            return firstValid;
        }
        String businessKeyValue = expressionExtractor.extractAsString(schemaBody, refCandidate.businessKeyExpr());
        if (StringUtils.isBlank(businessKeyValue)) {
            return firstValid;
        }

        // 收集所有候选的 workflowKey 列表，一次 Mongo 查询定位已有实例，减少多工作流候选下的重复查询。
        List<String> workflowKeys = candidates.stream()
                .map(ModelRouteCandidate::workflowKey)
                .filter(StringUtils::isNotBlank)
                .distinct()
                .toList();
        if (workflowKeys.isEmpty()) {
            return firstValid;
        }
        WorkflowInstanceDocument existing = findWorkflowInstanceByKeys(
                workflowKeys, refCandidate.businessKeyCode(), businessKeyValue);
        if (existing != null) {
            // 命中实例，按 workflowKey 反查候选
            return candidates.stream()
                    .filter(c -> existing.getWorkflowKey().equals(c.workflowKey()))
                    .findFirst()
                    .orElse(firstValid);
        }
        // 全部未命中已有实例 → 走第一个有效候选
        return firstValid;
    }

    /**
     * 按 workflowKey 列表批量查工作流实例，一次 Mongo 查询替代多次逐个查询。
     */
    private WorkflowInstanceDocument findWorkflowInstanceByKeys(List<String> workflowKeys,
                                                                 String businessKeyCode,
                                                                 String businessKeyValue) {
        return mongoTemplate.findOne(
                new Query(Criteria.where("tenantId").is(RequestLocalContextHolder.getTenantId())
                        .and("workflowKey").in(workflowKeys)
                        .and("businessKeyCode").is(businessKeyCode)
                        .and("businessKeyValue").is(businessKeyValue)),
                WorkflowInstanceDocument.class);
    }

    /**
     * 解析单个候选项：加载工作流路由、定位节点、区分 START/TASK 处理。
     *
     * @return 命中重复/已完成时返回短路结果；需要初始化或执行时返回 null
     */
    private WorkflowTriggerResult resolveCandidate(ServerApiDataExchange exchange,
                                                    ModelRouteCandidate candidate,
                                                    Map<String, Object> schemaBody) {
        WorkflowRuntimeRoute route = workflowRuntimeRouteService.getWorkflowRoute(candidate.workflowId());
        if (route == null || !route.isMatched()) {
            return null;
        }
        WorkflowTaskNode currentNode = route.getNodesBySourceModelCode().get(candidate.sourceModelCode());
        if (currentNode == null) {
            return null;
        }
        return WorkflowNodeTypeEnum.START.getCode().equals(currentNode.getNodeType())
                ? resolveStartNode(exchange, route, currentNode, schemaBody)
                : resolveTaskNode(exchange, route, currentNode, schemaBody);
    }

    /**
     * 处理开始节点请求：校验触发规则一致性，提取业务标识后做幂等与重复触发判断。
     * <p>命中已存在实例时，如果开始节点仍处于可执行状态，则允许按重推处理；
     * 否则返回 {@code DUPLICATE} 短路，避免重复初始化实例。
     * Redis 幂等锁只保护“首次创建实例”的短窗口竞争，最终幂等仍由 Mongo upsert 兜底。</p>
     *
     * @param exchange:      网关服务端数据交换上下文
     * @param route:         工作流运行期路由，包含定义与触发规则
     * @param currentNode:   命中的开始节点
     * @param schemaBody:    解析后的请求体数据
     * @return 命中重复实例返回短路结果；返回 {@code null} 表示需要继续执行任务链路
     */
    private WorkflowTriggerResult resolveStartNode(ServerApiDataExchange exchange,
                                                   WorkflowRuntimeRoute route,
                                                   WorkflowTaskNode currentNode,
                                                   Map<String, Object> schemaBody) {
        WorkflowDefinition definition = route.getWorkflowDefinition();
        WorkflowTrigger trigger = route.getWorkflowTrigger();
        ArgumentAssert.isTrue(currentNode.getNodeKey().equals(trigger.getTriggerNodeKey()), "工作流入口节点与触发规则不一致");
        ArgumentAssert.isTrue(currentNode.getSourceModelCode().equals(trigger.getStartModelCode()), "工作流入口模型与开始节点API模型不一致");
        String businessKeyValue = extractBusinessKey(trigger, schemaBody);
        WorkflowInstanceDocument existedInstance = findWorkflowInstance(definition, trigger, businessKeyValue);
        if (existedInstance != null) {
            WorkflowNodeInstanceDocument currentNodeInstance = findNodeInstance(
                    existedInstance.getWorkflowInstanceId(), currentNode.getNodeKey());
            // START 节点也允许重推：只要节点状态可执行，就绑定已有节点实例继续走任务链路。
            if (currentNodeInstance != null && isExecutableNodeStatus(currentNodeInstance.getStatus())) {
                WorkflowRuntimeContext context = buildBaseContext(route, currentNode, schemaBody, businessKeyValue, existedInstance.getContextData())
                        .setWorkflowInstanceId(existedInstance.getWorkflowInstanceId())
                        .setNewInstance(false)
                        .setWorkflowInstance(existedInstance)
                        .setCurrentNodeInstance(currentNodeInstance)
                        .setStartNodeRequest(false);
                context.setBusinessObjectName(defaultString(context.getBusinessObjectName(), existedInstance.getBusinessObjectName()));
                exchange.getAttributes().put(GatewayConstant.GATEWAY_WORKFLOW_RUNTIME_CONTEXT, context);
                return null;
            }
            WorkflowRuntimeContext context = buildBaseContext(route, currentNode, schemaBody, businessKeyValue, existedInstance.getContextData())
                    .setWorkflowInstanceId(existedInstance.getWorkflowInstanceId())
                    .setNewInstance(false)
                    .setWorkflowInstance(existedInstance)
                    .setStartNodeRequest(true)
                    .setDuplicate(true);
            context.setBusinessObjectName(defaultString(context.getBusinessObjectName(), existedInstance.getBusinessObjectName()));
            exchange.getAttributes().put(GatewayConstant.GATEWAY_WORKFLOW_RUNTIME_CONTEXT, context);
            return buildTriggerResult(
                    context,
                    defaultStatus(existedInstance.getStatus(), WorkflowRuntimeProgressService.INSTANCE_STATUS_RUNNING),
                    WorkflowRouteDecision.WORKFLOW_INSTANCE_EXISTS);
        }

        String workflowInstanceId = String.valueOf(IdUtil.getSnowflakeNextId());
        String businessObjectName = resolveBusinessObjectName(trigger, schemaBody, businessKeyValue);
        WorkflowIdempotentService.WorkflowIdempotentResult idem = idempotentService.tryAcquire(
                RequestLocalContextHolder.getTenantId(),
                definition.getWorkflowKey(),
                definition.getVersion(),
                trigger.getBusinessKeyCode(),
                businessKeyValue,
                workflowInstanceId,
                businessObjectName);
        String effectiveWorkflowInstanceId = StringUtils.defaultIfBlank(idem.workflowInstanceId(), workflowInstanceId);
        WorkflowRuntimeContext context = buildBaseContext(route, currentNode, schemaBody, businessKeyValue,
                        buildStartContextData(trigger, currentNode, businessKeyValue, businessObjectName))
                .setWorkflowInstanceId(effectiveWorkflowInstanceId)
                .setNewInstance(idem.acquired())
                .setIdempotentRedisKey(idem.redisKey())
                .setLockHolder(idem.acquired())
                .setBusinessObjectName(businessObjectName)
                .setStartNodeRequest(true);
        exchange.getAttributes().put(GatewayConstant.GATEWAY_WORKFLOW_RUNTIME_CONTEXT, context);
        if (!context.isNewInstance()) {
            context.setDuplicate(true);
            return buildTriggerResult(
                    context,
                    WorkflowRuntimeProgressService.INSTANCE_STATUS_RUNNING,
                    WorkflowRouteDecision.SHORT_TERM_LOCK_CONFLICT);
        }
        return null;
    }

    /**
     * 处理任务节点请求：按节点实例状态机进行校验与推进。
     * <p>状态校验链：
     * {@code WAITING} 禁止执行（前置未完成）、{@code RUNNING} 禁止重复提交；
     * {@code READY}、{@code FAILED} 与 {@code SUCCESS} 放行，其中 {@code SUCCESS}
     * 表示允许外部请求重新推送该节点，用于下游数据被删除后的修复。</p>
     *
     * @param exchange:    网关服务端数据交换上下文
     * @param route:       工作流运行期路由
     * @param currentNode: 命中的任务节点
     * @param schemaBody:  解析后的请求体数据
     * @return 节点已完成或处于阻断态时返回短路结果；返回 {@code null} 表示允许执行
     */
    private WorkflowTriggerResult resolveTaskNode(ServerApiDataExchange exchange,
                                                  WorkflowRuntimeRoute route,
                                                  WorkflowTaskNode currentNode,
                                                  Map<String, Object> schemaBody) {
        WorkflowTrigger trigger = route.getWorkflowTrigger();
        String businessKeyValue = extractBusinessKey(trigger, schemaBody);
        WorkflowInstanceDocument workflowInstance = findWorkflowInstance(route.getWorkflowDefinition(), trigger, businessKeyValue);
        if (workflowInstance == null) {
            // 历史数据或未先触发 START 的场景：没有实例就不强行创建，按普通任务执行并保持旧数据兼容。
            log.info("工作流实例不存在，跳过工作流处理，按普通任务执行 workflowKey={}, businessKeyCode={}, businessKeyValue={}",
                    route.getWorkflowDefinition().getWorkflowKey(), trigger.getBusinessKeyCode(), businessKeyValue);
            return null;
        }
        WorkflowNodeInstanceDocument nodeInstance = findNodeInstance(workflowInstance.getWorkflowInstanceId(), currentNode.getNodeKey());
        ArgumentAssert.notNull(nodeInstance, "工作流任务节点实例不存在");
        validateTaskNodeExecutable(currentNode, nodeInstance, schemaBody);

        WorkflowRuntimeContext context = buildBaseContext(route, currentNode, schemaBody, businessKeyValue, workflowInstance.getContextData())
                .setWorkflowInstanceId(workflowInstance.getWorkflowInstanceId())
                .setWorkflowInstance(workflowInstance)
                .setCurrentNodeInstance(nodeInstance)
                .setNewInstance(false)
                .setStartNodeRequest(false);
        exchange.getAttributes().put(GatewayConstant.GATEWAY_WORKFLOW_RUNTIME_CONTEXT, context);
        return null;
    }

    private void validateTaskNodeExecutable(WorkflowTaskNode currentNode,
                                            WorkflowNodeInstanceDocument nodeInstance,
                                            Map<String, Object> schemaBody) {
        ArgumentAssert.isTrue(!WorkflowRuntimeProgressService.NODE_STATUS_WAITING.equals(nodeInstance.getStatus()),
                "当前工作流任务节点未就绪，前置节点未完成");
        if (isRepeatableNode(currentNode, nodeInstance)) {
            validateRepeatableTaskNode(currentNode, nodeInstance, schemaBody);
            return;
        }
        ArgumentAssert.isTrue(!WorkflowRuntimeProgressService.NODE_STATUS_RUNNING.equals(nodeInstance.getStatus()),
                "当前工作流任务节点正在执行，请勿重复提交");
        ArgumentAssert.isTrue(isExecutableNodeStatus(nodeInstance.getStatus()),
                "当前工作流任务节点状态不允许执行：" + nodeInstance.getStatus());
    }

    private void validateRepeatableTaskNode(WorkflowTaskNode currentNode,
                                            WorkflowNodeInstanceDocument nodeInstance,
                                            Map<String, Object> schemaBody) {
        ArgumentAssert.isTrue(isRepeatableExecutableStatus(nodeInstance.getStatus()),
                "当前工作流任务节点状态不允许执行：" + nodeInstance.getStatus());
        String recordKeyExpr = defaultString(nodeInstance.getRecordKeyExpr(), currentNode.getRecordKeyExpr());
        ArgumentAssert.notEmpty(recordKeyExpr, "可重复节点记录标识表达式不能为空");
        String recordKeyValue = expressionExtractor.extractAsString(schemaBody, recordKeyExpr);
        ArgumentAssert.notEmpty(recordKeyValue, "可重复节点记录标识值不能为空");

        nodeInstance.setTriggerMode(WorkflowNodeTriggerModeEnum.REPEATABLE.getCode());
        nodeInstance.setRecordKeyCode(defaultString(nodeInstance.getRecordKeyCode(), currentNode.getRecordKeyCode()));
        nodeInstance.setRecordKeyName(defaultString(nodeInstance.getRecordKeyName(), currentNode.getRecordKeyName()));
        nodeInstance.setRecordKeyExpr(recordKeyExpr);
        nodeInstance.setRepeatPolicy(defaultString(nodeInstance.getRepeatPolicy(), currentNode.getRepeatPolicy()));
        nodeInstance.setCompletionPolicy(defaultString(nodeInstance.getCompletionPolicy(), currentNode.getCompletionPolicy()));
        nodeInstance.setExpectedCountExpr(defaultString(nodeInstance.getExpectedCountExpr(), currentNode.getExpectedCountExpr()));
        nodeInstance.setCompletionSignalExpr(defaultString(nodeInstance.getCompletionSignalExpr(), currentNode.getCompletionSignalExpr()));
        nodeInstance.setRecordKeyValue(recordKeyValue);

        WorkflowNodeRepeatPolicyEnum repeatPolicy = repeatPolicy(nodeInstance);
        if (WorkflowNodeRepeatPolicyEnum.APPEND_VERSION.equals(repeatPolicy)) {
            return;
        }
        WorkflowNodeRecordDocument existingRecord = findNodeRecord(
                nodeInstance.getWorkflowInstanceId(), nodeInstance.getNodeKey(), recordKeyValue);
        if (WorkflowNodeRepeatPolicyEnum.REJECT_DUPLICATE.equals(repeatPolicy)) {
            ArgumentAssert.isTrue(existingRecord == null, "可重复节点记录已存在，请勿重复推送：" + recordKeyValue);
            return;
        }
        ArgumentAssert.isTrue(existingRecord == null
                        || !WorkflowRuntimeProgressService.NODE_STATUS_RUNNING.equals(existingRecord.getStatus()),
                "当前工作流任务节点记录正在执行，请勿重复提交：" + recordKeyValue);
    }

    private boolean isRepeatableNode(WorkflowTaskNode currentNode, WorkflowNodeInstanceDocument nodeInstance) {
        String triggerMode = defaultString(nodeInstance.getTriggerMode(), currentNode.getTriggerMode());
        return WorkflowNodeTriggerModeEnum.REPEATABLE.getCode().equals(triggerMode);
    }

    private WorkflowNodeRepeatPolicyEnum repeatPolicy(WorkflowNodeInstanceDocument nodeInstance) {
        WorkflowNodeRepeatPolicyEnum repeatPolicy = WorkflowNodeRepeatPolicyEnum.fromCode(nodeInstance.getRepeatPolicy());
        return repeatPolicy == null ? WorkflowNodeRepeatPolicyEnum.defaultPolicy() : repeatPolicy;
    }

    private boolean isRepeatableExecutableStatus(String status) {
        return WorkflowRuntimeProgressService.NODE_STATUS_READY.equals(status)
                || WorkflowRuntimeProgressService.NODE_STATUS_RUNNING.equals(status)
                || WorkflowRuntimeProgressService.NODE_STATUS_FAILED.equals(status)
                || WorkflowRuntimeProgressService.NODE_STATUS_SUCCESS.equals(status);
    }

    private boolean isExecutableNodeStatus(String status) {
        return WorkflowRuntimeProgressService.NODE_STATUS_READY.equals(status)
                || WorkflowRuntimeProgressService.NODE_STATUS_FAILED.equals(status)
                || WorkflowRuntimeProgressService.NODE_STATUS_SUCCESS.equals(status);
    }

    private WorkflowTriggerResult buildTriggerResult(WorkflowRuntimeContext context,
                                                     String status,
                                                     WorkflowRouteDecision decision) {
        context.setRouteDecision(decision);
        return WorkflowTriggerResult.duplicate(context, status, decision);
    }

    private String defaultStatus(String status, String defaultStatus) {
        return StringUtils.isBlank(status) ? defaultStatus : status;
    }

    private String defaultString(String value, String defaultValue) {
        return StringUtils.isBlank(value) ? defaultValue : value;
    }

    /**
     * 业务对象名称仅用于实例展示，未配置或提取为空时回落到业务标识值。
     */
    private String resolveBusinessObjectName(WorkflowTrigger trigger, Map<String, Object> schemaBody, String businessKeyValue) {
        String businessObjectName = expressionExtractor.extractAsString(schemaBody, trigger.getBusinessObjectNameExpr());
        return StringUtils.defaultIfBlank(businessObjectName, businessKeyValue);
    }

    /**
     * 构建运行期基础上下文，装配工作流定义、触发节点、当前节点及业务标识等公共信息。
     * <p>{@code triggerNode} 始终表示工作流入口 START 节点，{@code currentNode}
     * 表示本次请求实际命中的节点；START 重推时两者相同，后续任务节点推进时两者不同。</p>
     *
     * @param route:            工作流运行期路由
     * @param currentNode:      当前命中的节点
     * @param schemaBody:       解析后的请求体数据
     * @param businessKeyValue: 提取到的业务标识值
     * @param contextData:      已存在的上下文数据，新建实例时来自请求解析
     * @return 装配完成的运行期上下文
     */
    private WorkflowRuntimeContext buildBaseContext(WorkflowRuntimeRoute route,
                                                    WorkflowTaskNode currentNode,
                                                    Map<String, Object> schemaBody,
                                                    String businessKeyValue,
                                                    Map<String, Object> contextData) {
        WorkflowTrigger trigger = route.getWorkflowTrigger();
        WorkflowTaskNode triggerNode = route.getNodesByNodeKey().get(trigger.getTriggerNodeKey());
        String businessObjectName = resolveBusinessObjectName(trigger, schemaBody, businessKeyValue);
        return new WorkflowRuntimeContext()
                .setWorkflowDefinition(route.getWorkflowDefinition())
                .setWorkflowTrigger(trigger)
                .setTriggerNode(triggerNode)
                .setCurrentNode(currentNode)
                .setBusinessKeyCode(trigger.getBusinessKeyCode())
                .setBusinessKeyName(trigger.getBusinessKeyName())
                .setBusinessKeyValue(businessKeyValue)
                .setBusinessObjectName(businessObjectName)
                .setContextData(contextData)
                .setCurrentRequestData(schemaBody);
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

    private WorkflowNodeRecordDocument findNodeRecord(String workflowInstanceId, String nodeKey, String recordKeyValue) {
        return mongoTemplate.findOne(
                new Query(Criteria.where("workflowInstanceId").is(workflowInstanceId)
                        .and("nodeKey").is(nodeKey)
                        .and("recordKeyValue").is(recordKeyValue)),
                WorkflowNodeRecordDocument.class);
    }

    /**
     * 首次 START 触发时冻结最小业务上下文，额外业务数据由节点输入/节点记录保存。
     */
    private Map<String, Object> buildStartContextData(WorkflowTrigger trigger,
                                                      WorkflowTaskNode startNode,
                                                      String businessKeyValue,
                                                      String businessObjectName) {
        Map<String, Object> contextData = new LinkedHashMap<>();
        contextData.put("businessKeyCode", trigger.getBusinessKeyCode());
        contextData.put("businessKeyName", trigger.getBusinessKeyName());
        contextData.put("businessKeyValue", businessKeyValue);
        contextData.put("businessObjectName", businessObjectName);
        contextData.put("startNodeKey", trigger.getTriggerNodeKey());
        contextData.put("startModelCode", startNode.getSourceModelCode());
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
