package org.apollo.data.gateway.infrastructure.framework.workflow;

import cn.hutool.core.util.IdUtil;
import com.github.sparkzxl.core.context.RequestLocalContextHolder;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.apollo.data.gateway.domain.repository.workflow.WorkflowEdgeRepository;
import org.apollo.data.gateway.domain.repository.workflow.WorkflowTaskNodeRepository;
import org.apollo.data.gateway.infrastructure.entity.mongo.WorkflowInstanceDocument;
import org.apollo.data.gateway.infrastructure.entity.mongo.WorkflowNodeInstanceDocument;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowEdge;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowTaskNode;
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

    private final WorkflowTaskNodeRepository workflowTaskNodeRepository;
    private final WorkflowEdgeRepository workflowEdgeRepository;
    private final MongoTemplate mongoTemplate;

    /**
     * 初始化工作流运行态：依次 upsert 工作流实例、触发节点实例与其余节点实例。
     * <p>缺少运行上下文或工作流定义时记录告警并忽略。</p>
     *
     * @param message: 工作流运行态初始化消息，包含运行上下文与触发节点实例
     */
    public void initializeRuntime(WorkflowRuntimeInitMessage message) {
        WorkflowRuntimeContext context = message.getRuntimeContext();
        if (context == null || context.getWorkflowDefinition() == null) {
            log.warn("工作流初始化消息缺少运行上下文，忽略处理");
            return;
        }
        if (!context.isNewInstance()) {
            updateExistingNodeInstance(context, message.getTriggerNodeInstance());
            return;
        }
        upsertWorkflowInstance(context, message.getTriggerNodeInstance());
        upsertNodeInstance(message.getTriggerNodeInstance());
        upsertRemainingNodeInstances(context, message.getTriggerNodeInstance());
    }

    /**
     * 已有工作流实例的节点重推只更新对应节点实例，不重新初始化工作流实例和其余节点。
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
        mongoTemplate.updateFirst(query, update, WorkflowNodeInstanceDocument.class);
    }

    private Query buildExistingNodeUpdateQuery(WorkflowRuntimeContext context,
                                               WorkflowNodeInstanceDocument nodeInstance) {
        Criteria workflowNodeCriteria = Criteria.where("workflowInstanceId").is(nodeInstance.getWorkflowInstanceId())
                .and("nodeKey").is(nodeInstance.getNodeKey());
        List<Long> taskInstanceIds = nodeInstance.getTransformTaskInstanceIds();
        if (CollectionUtils.isEmpty(taskInstanceIds)) {
            return new Query(workflowNodeCriteria);
        }
        Long latestTaskInstanceId = taskInstanceIds.getLast();
        int previousSize = context.getCurrentNodeInstance() == null
                ? 0
                : CollectionUtils.size(context.getCurrentNodeInstance().getTransformTaskInstanceIds());
        return new Query(new Criteria().andOperator(
                workflowNodeCriteria,
                Criteria.where("transformTaskInstanceIds").is(latestTaskInstanceId),
                Criteria.where("transformTaskInstanceIds").size(previousSize + taskInstanceIds.size())));
    }

    private boolean isTerminalNodeStatus(String status) {
        return WorkflowRuntimeProgressService.NODE_STATUS_SUCCESS.equals(status)
                || WorkflowRuntimeProgressService.NODE_STATUS_FAILED.equals(status)
                || WorkflowRuntimeProgressService.NODE_STATUS_SKIPPED.equals(status);
    }

    /**
     * 按（工作流键、版本、业务键）唯一约束 upsert 工作流实例，仅首次插入时写入创建字段。
     * <p>触发节点失败时实例整体状态置为 {@code FAILED}，否则置为 {@code RUNNING}。</p>
     *
     * @param context:             运行期上下文
     * @param triggerNodeInstance: 触发节点实例，用于推导实例状态
     */
    private void upsertWorkflowInstance(WorkflowRuntimeContext context, WorkflowNodeInstanceDocument triggerNodeInstance) {
        String workflowStatus = "FAILED".equals(getNodeStatus(triggerNodeInstance)) ? "FAILED" : "RUNNING";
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
                .setOnInsert("businessKeyCode", context.getBusinessKeyCode())
                .setOnInsert("businessKeyName", context.getBusinessKeyName())
                .setOnInsert("businessKeyValue", context.getBusinessKeyValue())
                .setOnInsert("businessObjectName", context.getBusinessObjectName())
                .setOnInsert("contextData", context.getContextData())
                .setOnInsert("status", workflowStatus)
                .setOnInsert("currentNodeKeys", List.of(context.getTriggerNode().getNodeKey()))
                .setOnInsert("startedAt", LocalDateTime.now())
                .set("updatedAt", LocalDateTime.now());
        mongoTemplate.upsert(query, update, WorkflowInstanceDocument.class);
    }

    /**
     * 初始化除触发节点外的其余节点实例：按编排边构建依赖关系并推导初始状态后逐个 upsert。
     * <p>未开启编排时所有非触发节点默认为 {@code WAITING}；开启编排后按依赖是否满足推导 {@code READY}/{@code WAITING}。</p>
     *
     * @param context:             运行期上下文
     * @param triggerNodeInstance: 触发节点实例，用于判断触发是否成功
     */
    private void upsertRemainingNodeInstances(WorkflowRuntimeContext context, WorkflowNodeInstanceDocument triggerNodeInstance) {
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
        String triggerNodeKey = context.getTriggerNode().getNodeKey();
        String tenantId = RequestLocalContextHolder.getTenantId();
        boolean triggerSuccess = "SUCCESS".equals(getNodeStatus(triggerNodeInstance));
        List<WorkflowNodeInstanceDocument> nodeInstances = new ArrayList<>();
        for (WorkflowTaskNode node : nodes) {
            if (triggerNodeKey.equals(node.getNodeKey())) {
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
            document.setSort(node.getSort());
            document.setStatus(resolveInitialNodeStatus(triggerNodeKey, triggerSuccess, dependsOnNodeKeys));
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
     * 安全读取节点状态，节点实例为空时返回 {@code null}。
     *
     * @param nodeInstance: 节点实例
     * @return 节点状态字符串；实例为空时返回 {@code null}
     */
    private String getNodeStatus(WorkflowNodeInstanceDocument nodeInstance) {
        return nodeInstance == null ? null : nodeInstance.getStatus();
    }

    /**
     * 推导非触发节点的初始状态：无依赖或仅依赖已成功的触发节点时为 {@code READY}，否则为 {@code WAITING}。
     *
     * @param triggerNodeKey:    触发节点键
     * @param triggerSuccess:    触发节点是否执行成功
     * @param dependsOnNodeKeys: 当前节点的上游依赖节点键
     * @return 初始节点状态（{@code READY} 或 {@code WAITING}）
     */
    private String resolveInitialNodeStatus(String triggerNodeKey, boolean triggerSuccess, List<String> dependsOnNodeKeys) {
        if (dependsOnNodeKeys.isEmpty()) {
            return "READY";
        }
        if (triggerSuccess && dependsOnNodeKeys.size() == 1 && triggerNodeKey.equals(dependsOnNodeKeys.getFirst())) {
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
