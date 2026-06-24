package org.apollo.data.gateway.infrastructure.framework.workflow;

import cn.hutool.core.util.IdUtil;
import com.github.sparkzxl.core.context.RequestLocalContextHolder;
import com.github.sparkzxl.core.util.ArgumentAssert;
import com.mongodb.client.result.UpdateResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.apollo.data.gateway.domain.repository.workflow.WorkflowEdgeRepository;
import org.apollo.data.gateway.domain.repository.workflow.WorkflowTaskNodeRepository;
import org.apollo.data.gateway.infrastructure.entity.mongo.WorkflowInstanceDocument;
import org.apollo.data.gateway.infrastructure.entity.mongo.WorkflowNodeInstanceDocument;
import org.apollo.data.gateway.infrastructure.entity.mongo.WorkflowNodeRecordDocument;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowEdge;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowTaskNode;
import org.apollo.data.gateway.infrastructure.framework.enums.WorkflowNodeRepeatPolicyEnum;
import org.apollo.data.gateway.infrastructure.framework.enums.WorkflowNodeTriggerModeEnum;
import org.apollo.data.gateway.infrastructure.framework.message.WorkflowRuntimeInitMessage;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 工作流运行态持久化服务。
 *
 * @author zhouxinlei
 * @since 2026-06-19
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class WorkflowRuntimeStoreService {
    private static final String DEFAULT_RECORD_KEY_VALUE = "__default__";

    private final WorkflowTaskNodeRepository workflowTaskNodeRepository;
    private final WorkflowEdgeRepository workflowEdgeRepository;
    private final MongoTemplate mongoTemplate;
    private final WorkflowExpressionExtractor expressionExtractor = new WorkflowExpressionExtractor();

    /**
     * 持久化工作流运行态。
     * <p>Mongo 已存在工作流实例时，只更新本次请求命中的当前节点结果并补充任务实例历史；
     * 不存在时初始化工作流实例、当前节点实例以及其余节点实例。缺少运行上下文或工作流定义时记录告警并忽略。</p>
     * <p>这里以 Mongo 当前事实判断“创建还是更新”，不完全依赖消息里的 {@code newInstance} 标记，
     * 用于兼容异步消息重复消费、Redis 锁释放后的并发补偿以及 START/任务节点重推。</p>
     *
     * @param message: 工作流运行态持久化消息，包含运行上下文与当前节点实例
     */
    public void persistRuntime(WorkflowRuntimeInitMessage message) {
        WorkflowRuntimeContext context = message.getRuntimeContext();
        if (context == null || context.getWorkflowDefinition() == null) {
            log.warn("工作流持久化消息缺少运行上下文，忽略处理");
            return;
        }
        if (workflowInstanceExists(context)) {
            updateExistingNodeInstance(context, message.getCurrentNodeInstance());
            return;
        }
        upsertWorkflowInstance(context, message.getCurrentNodeInstance());
        upsertNodeInstance(message.getCurrentNodeInstance());
        upsertNodeRecord(message.getCurrentNodeInstance());
        upsertRemainingNodeInstances(context, message.getCurrentNodeInstance());
    }

    private boolean workflowInstanceExists(WorkflowRuntimeContext context) {
        Query query;
        if (StringUtils.isNotBlank(context.getWorkflowInstanceId())) {
            // 已有实例重推时上下文会带 workflowInstanceId，优先用精确实例ID判断。
            query = new Query(Criteria.where("workflowInstanceId").is(context.getWorkflowInstanceId()));
        } else {
            // 首次创建阶段还没有稳定实例ID时，用工作流版本 + 业务标识唯一元组判断。
            query = new Query(Criteria.where("tenantId").is(RequestLocalContextHolder.getTenantId())
                    .and("workflowKey").is(context.getWorkflowDefinition().getWorkflowKey())
                    .and("workflowVersion").is(context.getWorkflowDefinition().getVersion())
                    .and("businessKeyCode").is(context.getBusinessKeyCode())
                    .and("businessKeyValue").is(context.getBusinessKeyValue()));
        }
        return mongoTemplate.findOne(query, WorkflowInstanceDocument.class) != null;
    }

    /**
     * 已有工作流实例的节点重推只更新对应节点实例，不重新初始化工作流实例和其余节点。
     * <p>本消费者负责写入节点执行结果、输出、异常和任务实例历史；
     * 依赖释放与工作流实例状态刷新由 {@link WorkflowRuntimeProgressService} 负责，避免两个消费者互相覆盖职责。</p>
     *
     * @param context      运行期上下文，提供当前节点与旧节点实例
     * @param nodeInstance 本次执行结果节点实例
     */
    private void updateExistingNodeInstance(WorkflowRuntimeContext context,
                                            WorkflowNodeInstanceDocument nodeInstance) {
        if (nodeInstance == null) {
            log.warn("工作流节点重推消息缺少节点实例，忽略处理 workflowInstanceId={}", context.getWorkflowInstanceId());
            return;
        }
        Query query = buildExistingNodeUpdateQuery(context, nodeInstance);
        Update update = new Update()
                .set("status", nodeInstance.getStatus())
                .set("output", nodeInstance.getOutput())
                .set("updatedAt", LocalDateTime.now());
        addTaskInstanceHistory(update, nodeInstance);
        if (nodeInstance.getTaskId() != null) {
            update.set("taskId", nodeInstance.getTaskId());
        }
        if (isTerminalNodeStatus(nodeInstance.getStatus())) {
            update.set("finishedAt", LocalDateTime.now());
        }
        if (WorkflowRuntimeProgressService.NODE_STATUS_FAILED.equals(nodeInstance.getStatus())) {
            update.set("errorCode", nodeInstance.getErrorCode());
            update.set("errorMessage", nodeInstance.getErrorMessage());
        } else {
            update.unset("errorCode");
            update.unset("errorMessage");
        }
        UpdateResult result = mongoTemplate.updateFirst(query, update, WorkflowNodeInstanceDocument.class);
        if (result == null || result.getMatchedCount() > 0) {
            // 只有当前节点结果真正匹配写入时，才刷新实例的 currentNodeKey。
            updateWorkflowInstanceCurrentNode(nodeInstance);
            upsertNodeRecord(nodeInstance);
        }
    }

    /**
     * 将工作流实例的当前节点更新为本次执行链路的当前节点。
     * <p>{@code currentNodeKey} 来源于 {@link WorkflowRuntimeContext#getCurrentNode()} /
     * {@link WorkflowRuntimeContext#getCurrentNodeInstance()}，不由状态机扫描 READY/RUNNING 节点推导。</p>
     */
    private void updateWorkflowInstanceCurrentNode(WorkflowNodeInstanceDocument nodeInstance) {
        if (nodeInstance == null
                || StringUtils.isBlank(nodeInstance.getWorkflowInstanceId())
                || StringUtils.isBlank(nodeInstance.getNodeKey())) {
            return;
        }
        Update update = new Update()
                .set("currentNodeKey", nodeInstance.getNodeKey())
                .unset("currentNodeKeys")
                .set("updatedAt", LocalDateTime.now());
        mongoTemplate.updateFirst(
                new Query(Criteria.where("workflowInstanceId").is(nodeInstance.getWorkflowInstanceId())),
                update,
                WorkflowInstanceDocument.class);
    }

    private void addTaskInstanceHistory(Update update, WorkflowNodeInstanceDocument nodeInstance) {
        List<Long> taskInstanceIds = nodeInstance.getTransformTaskInstanceIds();
        if (CollectionUtils.isEmpty(taskInstanceIds)) {
            return;
        }
        update.addToSet("transformTaskInstanceIds").each(taskInstanceIds.toArray());
    }

    private Query buildExistingNodeUpdateQuery(WorkflowRuntimeContext context,
                                               WorkflowNodeInstanceDocument nodeInstance) {
        Criteria workflowNodeCriteria = Criteria.where("workflowInstanceId")
                .is(nodeInstance.getWorkflowInstanceId())
                .and("nodeKey").is(nodeInstance.getNodeKey());
        if (!canGuardCurrentExecutionResult(context, nodeInstance)) {
            // 旧数据或无前置节点历史时无法做重推顺序保护，只按实例 + 节点键更新。
            return new Query(workflowNodeCriteria);
        }

        return new Query(new Criteria().andOperator(
                workflowNodeCriteria,
                buildCurrentExecutionTaskHistoryGuard(context, nodeInstance)));
    }

    private boolean canGuardCurrentExecutionResult(WorkflowRuntimeContext context,
                                                   WorkflowNodeInstanceDocument nodeInstance) {
        return context.getCurrentNodeInstance() != null
                && CollectionUtils.isNotEmpty(nodeInstance.getTransformTaskInstanceIds());
    }

    /**
     * 构建当前执行结果写回保护条件。
     * <p>节点重推会先在主链路将本次任务实例ID追加到 {@code transformTaskInstanceIds}，
     * 异步持久化结果随后到达。若同一节点又被再次重推，历史列表会追加更新的任务实例ID。
     * 因此这里同时校验“包含本次最新任务实例ID”和“历史数量等于追加本次任务后的数量”，
     * 防止旧 MQ 结果覆盖后续重推的当前节点状态。</p>
     *
     * @param context      运行期上下文，提供本次执行前的节点实例历史
     * @param nodeInstance 本次执行结果节点实例，提供本次新增的任务实例ID
     * @return 当前执行结果写回保护条件
     */
    private Criteria buildCurrentExecutionTaskHistoryGuard(WorkflowRuntimeContext context,
                                                           WorkflowNodeInstanceDocument nodeInstance) {
        List<Long> currentExecutionTaskInstanceIds = nodeInstance.getTransformTaskInstanceIds();
        Long currentExecutionLatestTaskInstanceId = currentExecutionTaskInstanceIds.getLast();
        int historySizeBeforeCurrentExecution = CollectionUtils.size(
                context.getCurrentNodeInstance().getTransformTaskInstanceIds());
        int expectedHistorySizeAfterCurrentExecution = historySizeBeforeCurrentExecution
                + currentExecutionTaskInstanceIds.size();
        return new Criteria().andOperator(
                Criteria.where("transformTaskInstanceIds").is(currentExecutionLatestTaskInstanceId),
                Criteria.where("transformTaskInstanceIds").size(expectedHistorySizeAfterCurrentExecution));
    }

    private boolean isTerminalNodeStatus(String status) {
        return WorkflowRuntimeProgressService.NODE_STATUS_SUCCESS.equals(status)
                || WorkflowRuntimeProgressService.NODE_STATUS_FAILED.equals(status)
                || WorkflowRuntimeProgressService.NODE_STATUS_SKIPPED.equals(status);
    }

    /**
     * 按（工作流键、版本、业务键）唯一约束 upsert 工作流实例，仅首次插入时写入创建字段。
     * <p>当前节点执行失败时实例整体状态置为 {@code FAILED}，否则置为 {@code RUNNING}。</p>
     * <p>{@code setOnInsert} 是异步重复消息的最终幂等保护：重复消费只刷新更新时间，
     * 不覆盖首次创建时冻结的业务标识、上下文和实例ID。</p>
     *
     * @param context:             运行期上下文
     * @param currentNodeInstance: 当前节点实例，用于推导实例状态
     */
    private void upsertWorkflowInstance(WorkflowRuntimeContext context, WorkflowNodeInstanceDocument currentNodeInstance) {
        String workflowStatus = "FAILED".equals(getNodeStatus(currentNodeInstance)) ? "FAILED" : "RUNNING";
        String tenantId = RequestLocalContextHolder.getTenantId();
        Query query = new Query(Criteria.where("tenantId").is(tenantId)
                .and("workflowKey").is(context.getWorkflowDefinition().getWorkflowKey())
                .and("workflowVersion").is(context.getWorkflowDefinition().getVersion())
                .and("businessKeyCode").is(context.getBusinessKeyCode())
                .and("businessKeyValue").is(context.getBusinessKeyValue()));
        Update update = new Update()
                .setOnInsert("id", IdUtil.getSnowflakeNextId())
                .setOnInsert("tenantId", tenantId)
                .setOnInsert("workflowInstanceId", context.getWorkflowInstanceId())
                .setOnInsert("workflowKey", context.getWorkflowDefinition().getWorkflowKey())
                .setOnInsert("workflowVersion", context.getWorkflowDefinition().getVersion())
                .setOnInsert("bizType", context.getWorkflowDefinition().getBizType())
                .setOnInsert("bizTypeName", context.getWorkflowDefinition().getBizTypeName())
                .setOnInsert("businessKeyCode", context.getBusinessKeyCode())
                .setOnInsert("businessKeyName", context.getBusinessKeyName())
                .setOnInsert("businessKeyValue", context.getBusinessKeyValue())
                .setOnInsert("businessObjectName", context.getBusinessObjectName())
                .setOnInsert("contextData", context.getContextData())
                .setOnInsert("status", workflowStatus)
                .setOnInsert("currentNodeKey", initialCurrentNodeKey(context, currentNodeInstance))
                .setOnInsert("startedAt", LocalDateTime.now())
                .unset("currentNodeKeys")
                .set("updatedAt", LocalDateTime.now());
        mongoTemplate.upsert(query, update, WorkflowInstanceDocument.class);
    }

    private String initialCurrentNodeKey(WorkflowRuntimeContext context, WorkflowNodeInstanceDocument currentNodeInstance) {
        if (currentNodeInstance != null && StringUtils.isNotBlank(currentNodeInstance.getNodeKey())) {
            return currentNodeInstance.getNodeKey();
        }
        return context.getTriggerNode() == null ? null : context.getTriggerNode().getNodeKey();
    }

    /**
     * 初始化除入口 START 节点外的其余节点实例：按编排边构建依赖关系并推导初始状态后逐个 upsert。
     * <p>未开启编排时所有非入口节点默认为 {@code READY}；开启编排后按依赖是否满足推导 {@code READY}/{@code WAITING}。</p>
     * <p>这里会把后续节点提前生成出来，前端才能在实例详情里看到完整待执行列表；
     * 节点真正可执行与否仍由状态机和节点状态共同控制。</p>
     *
     * @param context:             运行期上下文
     * @param currentNodeInstance: 当前节点实例，用于判断入口节点是否成功
     */
    private void upsertRemainingNodeInstances(WorkflowRuntimeContext context, WorkflowNodeInstanceDocument currentNodeInstance) {
        List<WorkflowTaskNode> nodes = workflowTaskNodeRepository.listByWorkflowId(context.getWorkflowDefinition().getId());
        if (CollectionUtils.isEmpty(nodes)) {
            return;
        }
        List<WorkflowEdge> edges = Boolean.TRUE.equals(context.getWorkflowDefinition().getOrchestrationEnabled())
                ? workflowEdgeRepository.listByWorkflowId(context.getWorkflowDefinition().getId())
                : List.of();
        Map<String, List<String>> dependsMap = edges.stream()
                .collect(Collectors.groupingBy(
                        WorkflowEdge::getToNodeKey,
                        Collectors.mapping(WorkflowEdge::getFromNodeKey, Collectors.toList())));
        String entryNodeKey = context.getTriggerNode().getNodeKey();
        String tenantId = RequestLocalContextHolder.getTenantId();
        boolean entryNodeSuccess = "SUCCESS".equals(getNodeStatus(currentNodeInstance));
        List<WorkflowNodeInstanceDocument> nodeInstances = new ArrayList<>();
        for (WorkflowTaskNode node : nodes) {
            if (entryNodeKey.equals(node.getNodeKey())) {
                continue;
            }
            List<String> dependsOnNodeKeys = dependsMap.getOrDefault(node.getNodeKey(), List.of());
            WorkflowNodeInstanceDocument document = new WorkflowNodeInstanceDocument();
            document.setId(IdUtil.getSnowflakeNextId());
            document.setTenantId(tenantId);
            document.setWorkflowInstanceId(context.getWorkflowInstanceId());
            document.setNodeKey(node.getNodeKey());
            document.setNodeName(node.getNodeName());
            document.setNodeType(node.getNodeType());
            document.setSourceModelCode(node.getSourceModelCode());
            document.setSourceModelName(node.getSourceModelName());
            document.setFailStrategy(node.getFailStrategy());
            document.setRetryPolicy(node.getRetryPolicy());
            document.setTriggerMode(node.getTriggerMode());
            document.setRecordKeyCode(node.getRecordKeyCode());
            document.setRecordKeyName(node.getRecordKeyName());
            document.setRecordKeyExpr(node.getRecordKeyExpr());
            document.setRepeatPolicy(node.getRepeatPolicy());
            document.setCompletionPolicy(node.getCompletionPolicy());
            document.setExpectedCountExpr(node.getExpectedCountExpr());
            document.setCompletionSignalExpr(node.getCompletionSignalExpr());
            document.setSort(node.getSort());
            document.setStatus(resolveInitialNodeStatus(entryNodeKey, entryNodeSuccess, dependsOnNodeKeys));
            document.setDependsOnNodeKeys(dependsOnNodeKeys);
            document.setInput(buildInitialNodeInput(context));
            document.setRetryCount(0);
            nodeInstances.add(document);
        }
        nodeInstances.forEach(this::upsertNodeInstance);
    }

    /**
     * 按（工作流实例ID、节点键）唯一约束 upsert 节点实例，仅首次插入时写入创建字段。
     *
     * @param document: 节点实例文档；为 {@code null} 时直接跳过
     */
    private void upsertNodeInstance(WorkflowNodeInstanceDocument document) {
        if (document == null) {
            return;
        }
        Query query = new Query(Criteria.where("workflowInstanceId").is(document.getWorkflowInstanceId())
                .and("nodeKey").is(document.getNodeKey()));
        Update update = new Update()
                .setOnInsert("id", document.getId() == null ? IdUtil.getSnowflakeNextId() : document.getId())
                .setOnInsert("tenantId", document.getTenantId())
                .setOnInsert("workflowInstanceId", document.getWorkflowInstanceId())
                .setOnInsert("nodeKey", document.getNodeKey())
                .setOnInsert("nodeName", document.getNodeName())
                .setOnInsert("nodeType", document.getNodeType())
                .setOnInsert("sourceModelCode", document.getSourceModelCode())
                .setOnInsert("sourceModelName", document.getSourceModelName())
                .setOnInsert("taskId", document.getTaskId())
                .setOnInsert("failStrategy", document.getFailStrategy())
                .setOnInsert("retryPolicy", document.getRetryPolicy())
                .setOnInsert("triggerMode", document.getTriggerMode())
                .setOnInsert("recordKeyCode", document.getRecordKeyCode())
                .setOnInsert("recordKeyName", document.getRecordKeyName())
                .setOnInsert("recordKeyExpr", document.getRecordKeyExpr())
                .setOnInsert("recordKeyValue", document.getRecordKeyValue())
                .setOnInsert("repeatPolicy", document.getRepeatPolicy())
                .setOnInsert("completionPolicy", document.getCompletionPolicy())
                .setOnInsert("expectedCountExpr", document.getExpectedCountExpr())
                .setOnInsert("completionSignalExpr", document.getCompletionSignalExpr())
                .setOnInsert("sort", document.getSort())
                .setOnInsert("transformTaskInstanceIds", document.getTransformTaskInstanceIds())
                .setOnInsert("status", document.getStatus())
                .setOnInsert("dependsOnNodeKeys", document.getDependsOnNodeKeys())
                .setOnInsert("input", document.getInput())
                .setOnInsert("output", document.getOutput())
                .setOnInsert("retryCount", document.getRetryCount())
                .setOnInsert("startedAt", document.getStartedAt())
                .set("updatedAt", LocalDateTime.now());
        mongoTemplate.upsert(query, update, WorkflowNodeInstanceDocument.class);
    }

    /**
     * 按节点记录标识写入业务记录。
     * <p>ONCE 节点写入默认记录 {@code __default__}，REPEATABLE 节点按 recordKeyValue 区分多条业务记录。
     * 节点实例保存聚合态，节点记录保存每条业务对象的执行态与任务实例历史。</p>
     *
     * @param nodeInstance: 本次执行结果节点实例
     */
    private void upsertNodeRecord(WorkflowNodeInstanceDocument nodeInstance) {
        if (nodeInstance == null || StringUtils.isBlank(nodeInstance.getWorkflowInstanceId())
                || StringUtils.isBlank(nodeInstance.getNodeKey())) {
            return;
        }
        String recordKeyValue = resolveRecordKeyValue(nodeInstance);
        Criteria criteria = Criteria.where("workflowInstanceId").is(nodeInstance.getWorkflowInstanceId())
                .and("nodeKey").is(nodeInstance.getNodeKey())
                .and("recordKeyValue").is(recordKeyValue);
        Long recordVersion = resolveRecordVersion(nodeInstance);
        if (WorkflowNodeRepeatPolicyEnum.APPEND_VERSION.getCode().equals(nodeInstance.getRepeatPolicy())) {
            recordVersion = resolveAppendRecordVersion(recordVersion);
            criteria.and("recordVersion").is(recordVersion);
        }
        Query query = new Query(criteria);
        if (WorkflowNodeRepeatPolicyEnum.REJECT_DUPLICATE.getCode().equals(nodeInstance.getRepeatPolicy())) {
            boolean exists = mongoTemplate.exists(query, WorkflowNodeRecordDocument.class);
            ArgumentAssert.isTrue(!exists, "可重复节点记录已存在，请勿重复推送：" + recordKeyValue);
        }
        Update update = new Update()
                .setOnInsert("id", IdUtil.getSnowflakeNextId())
                .setOnInsert("tenantId", nodeInstance.getTenantId())
                .setOnInsert("workflowInstanceId", nodeInstance.getWorkflowInstanceId())
                .setOnInsert("nodeKey", nodeInstance.getNodeKey())
                .setOnInsert("nodeName", nodeInstance.getNodeName())
                .setOnInsert("nodeType", nodeInstance.getNodeType())
                .setOnInsert("triggerMode", StringUtils.defaultIfBlank(nodeInstance.getTriggerMode(), WorkflowNodeTriggerModeEnum.defaultMode().getCode()))
                .setOnInsert("recordKeyCode", nodeInstance.getRecordKeyCode())
                .setOnInsert("recordKeyName", nodeInstance.getRecordKeyName())
                .setOnInsert("recordKeyExpr", nodeInstance.getRecordKeyExpr())
                .setOnInsert("recordKeyValue", recordKeyValue)
                .setOnInsert("repeatPolicy", nodeInstance.getRepeatPolicy())
                .setOnInsert("completionPolicy", nodeInstance.getCompletionPolicy())
                .setOnInsert("expectedCountExpr", nodeInstance.getExpectedCountExpr())
                .setOnInsert("completionSignalExpr", nodeInstance.getCompletionSignalExpr())
                .setOnInsert("startedAt", nodeInstance.getStartedAt())
                .set("status", nodeInstance.getStatus())
                .set("input", nodeInstance.getInput())
                .set("output", nodeInstance.getOutput())
                .set("errorCode", nodeInstance.getErrorCode())
                .set("errorMessage", nodeInstance.getErrorMessage())
                .set("finishedAt", nodeInstance.getFinishedAt())
                .set("updatedAt", LocalDateTime.now());
        setRecordVersionOnInsert(update, recordVersion);
        addRecordTaskInstanceHistory(update, nodeInstance);
        mongoTemplate.upsert(query, update, WorkflowNodeRecordDocument.class);
    }

    private String resolveRecordKeyValue(WorkflowNodeInstanceDocument nodeInstance) {
        if (StringUtils.isNotBlank(nodeInstance.getRecordKeyValue())) {
            return nodeInstance.getRecordKeyValue();
        }
        if (!WorkflowNodeTriggerModeEnum.REPEATABLE.getCode().equals(nodeInstance.getTriggerMode())) {
            return DEFAULT_RECORD_KEY_VALUE;
        }
        String recordKeyValue = expressionExtractor.extractAsString(nodeInstance.getInput(), nodeInstance.getRecordKeyExpr());
        ArgumentAssert.notEmpty(recordKeyValue, "可重复节点记录标识值不能为空");
        nodeInstance.setRecordKeyValue(recordKeyValue);
        return recordKeyValue;
    }

    private Long resolveRecordVersion(WorkflowNodeInstanceDocument nodeInstance) {
        if (CollectionUtils.isEmpty(nodeInstance.getTransformTaskInstanceIds())) {
            return null;
        }
        return nodeInstance.getTransformTaskInstanceIds().getLast();
    }

    private Long resolveAppendRecordVersion(Long recordVersion) {
        if (recordVersion != null) {
            return recordVersion;
        }
        return IdUtil.getSnowflakeNextId();
    }

    private void setRecordVersionOnInsert(Update update, Long recordVersion) {
        if (recordVersion != null) {
            update.setOnInsert("recordVersion", recordVersion);
        }
    }

    private void addRecordTaskInstanceHistory(Update update, WorkflowNodeInstanceDocument nodeInstance) {
        List<Long> taskInstanceIds = nodeInstance.getTransformTaskInstanceIds();
        if (CollectionUtils.isEmpty(taskInstanceIds)) {
            return;
        }
        update.addToSet("transformTaskInstanceIds").each(taskInstanceIds.toArray());
    }

    /**
     * 安全读取节点状态，节点实例为空时返回 {@code null}。
     *
     * @param nodeInstance: 节点实例
     * @return 节点状态字符串；实例为空时返回 {@code null}
     */
    private String getNodeStatus(WorkflowNodeInstanceDocument nodeInstance) {
        return nodeInstance == null ? null : nodeInstance.getStatus();
    }

    /**
     * 推导非入口节点的初始状态：无依赖或仅依赖已成功的入口节点时为 {@code READY}，否则为 {@code WAITING}。
     *
     * @param entryNodeKey:      入口节点键
     * @param entryNodeSuccess:  入口节点是否执行成功
     * @param dependsOnNodeKeys: 当前节点的上游依赖节点键
     * @return 初始节点状态（{@code READY} 或 {@code WAITING}）
     */
    private String resolveInitialNodeStatus(String entryNodeKey, boolean entryNodeSuccess, List<String> dependsOnNodeKeys) {
        if (dependsOnNodeKeys.isEmpty()) {
            return "READY";
        }
        if (entryNodeSuccess && dependsOnNodeKeys.size() == 1 && entryNodeKey.equals(dependsOnNodeKeys.getFirst())) {
            return "READY";
        }
        return "WAITING";
    }

    /**
     * 构建节点初始输入，默认拷贝工作流实例的上下文数据。
     *
     * @param context: 运行期上下文
     * @return 节点初始输入数据
     */
    private Map<String, Object> buildInitialNodeInput(WorkflowRuntimeContext context) {
        Map<String, Object> input = new LinkedHashMap<>();
        if (context.getContextData() != null) {
            input.putAll(context.getContextData());
        }
        return input;
    }
}
