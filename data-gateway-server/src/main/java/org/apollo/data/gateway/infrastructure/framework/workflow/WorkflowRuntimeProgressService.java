package org.apollo.data.gateway.infrastructure.framework.workflow;

import com.mongodb.client.result.UpdateResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.apollo.data.gateway.infrastructure.entity.mongo.TransformTaskInstanceDocument;
import org.apollo.data.gateway.infrastructure.entity.mongo.WorkflowInstanceDocument;
import org.apollo.data.gateway.infrastructure.entity.mongo.WorkflowNodeInstanceDocument;
import org.apollo.data.gateway.infrastructure.framework.enums.WorkflowStatusEnum;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 工作流运行态推进服务。
 *
 * @author zhouxinlei
 * @since 2026-06-19
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class WorkflowRuntimeProgressService {

    public static final String NODE_STATUS_WAITING = WorkflowStatusEnum.WAITING.getCode();
    public static final String NODE_STATUS_READY = WorkflowStatusEnum.READY.getCode();
    public static final String NODE_STATUS_RUNNING = WorkflowStatusEnum.RUNNING.getCode();
    public static final String NODE_STATUS_SUCCESS = WorkflowStatusEnum.SUCCESS.getCode();
    public static final String NODE_STATUS_FAILED = WorkflowStatusEnum.FAILED.getCode();
    public static final String NODE_STATUS_SKIPPED = WorkflowStatusEnum.SKIPPED.getCode();

    public static final String INSTANCE_STATUS_RUNNING = WorkflowStatusEnum.RUNNING.getCode();
    public static final String INSTANCE_STATUS_SUCCESS = WorkflowStatusEnum.SUCCESS.getCode();
    public static final String INSTANCE_STATUS_FAILED = WorkflowStatusEnum.FAILED.getCode();

    public static final String FAIL_STRATEGY_STOP = "STOP";
    public static final String FAIL_STRATEGY_CONTINUE = "CONTINUE";

    private static final Set<String> TERMINAL_NODE_STATUS = Set.of(
            NODE_STATUS_SUCCESS,
            NODE_STATUS_FAILED,
            NODE_STATUS_SKIPPED
    );

    private final MongoTemplate mongoTemplate;
    private final WorkflowMetricsService metricsService;

    /**
     * 根据已持久化的转换任务实例推进绑定工作流实例的状态机。
     * <p>节点执行结果、输出和异常信息由工作流运行态持久化消费者写入；
     * 本方法只根据最新任务实例定位工作流实例，并释放满足依赖的下游节点。</p>
     *
     * @param taskInstances 转换任务实例列表
     * @param taskLogs      转换任务执行日志列表，保留入参以兼容调用方，当前不写入工作流节点
     */
    public void progressByTaskInstances(List<TransformTaskInstanceDocument> taskInstances,
                                        List<?> taskLogs) {
        if (CollectionUtils.isEmpty(taskInstances)) {
            return;
        }
        Set<String> workflowInstanceIds = new HashSet<>();
        for (TransformTaskInstanceDocument taskInstance : taskInstances) {
            if (taskInstance == null || taskInstance.getId() == null) {
                continue;
            }
            WorkflowNodeInstanceDocument nodeInstance = findNodeInstance(taskInstance.getId());
            if (nodeInstance == null) {
                continue;
            }
            workflowInstanceIds.add(nodeInstance.getWorkflowInstanceId());
        }
        workflowInstanceIds.forEach(this::progressWorkflowInstance);
    }

    private WorkflowNodeInstanceDocument findNodeInstance(Long taskInstanceId) {
        WorkflowNodeInstanceDocument nodeInstance = mongoTemplate.findOne(
                new Query(Criteria.where("transformTaskInstanceIds").is(taskInstanceId)),
                WorkflowNodeInstanceDocument.class);
        if (nodeInstance == null || !isCurrentTaskInstance(nodeInstance, taskInstanceId)) {
            return null;
        }
        return nodeInstance;
    }

    private boolean isCurrentTaskInstance(WorkflowNodeInstanceDocument nodeInstance, Long taskInstanceId) {
        List<Long> taskInstanceIds = nodeInstance.getTransformTaskInstanceIds();
        return CollectionUtils.isNotEmpty(taskInstanceIds)
                && Objects.equals(taskInstanceIds.getLast(), taskInstanceId);
    }

    /**
     * 推进指定工作流实例：释放依赖已满足的下游节点，并刷新实例状态。
     *
     * @param workflowInstanceId 工作流实例ID
     */
    public void progressWorkflowInstance(String workflowInstanceId) {
        List<WorkflowNodeInstanceDocument> nodeInstances = listNodeInstances(workflowInstanceId);
        if (CollectionUtils.isEmpty(nodeInstances)) {
            return;
        }

        WorkflowInstanceDocument workflowInstance = findWorkflowInstance(workflowInstanceId);
        Map<String, WorkflowNodeInstanceDocument> nodeMap = nodeInstances.stream()
                .collect(Collectors.toMap(WorkflowNodeInstanceDocument::getNodeKey, node -> node, (left, right) -> left));
        List<String> newReadyNodeKeys = releaseReadyNodes(workflowInstance, nodeInstances, nodeMap);

        if (CollectionUtils.isNotEmpty(newReadyNodeKeys)) {
            nodeInstances = listNodeInstances(workflowInstanceId);
        }
        refreshWorkflowInstanceStatus(workflowInstanceId, nodeInstances);
    }

    /**
     * 查询指定工作流实例下的全部节点实例，按创建时间升序排列。
     *
     * @param workflowInstanceId: 工作流实例ID
     * @return 节点实例列表
     */
    private List<WorkflowNodeInstanceDocument> listNodeInstances(String workflowInstanceId) {
        return mongoTemplate.find(
                new Query(Criteria.where("workflowInstanceId").is(workflowInstanceId))
                        .with(Sort.by(Sort.Direction.ASC, "createdAt")),
                WorkflowNodeInstanceDocument.class);
    }

    /**
     * 按工作流实例ID查询工作流实例。
     *
     * @param workflowInstanceId: 工作流实例ID
     * @return 工作流实例；不存在时返回 {@code null}
     */
    private WorkflowInstanceDocument findWorkflowInstance(String workflowInstanceId) {
        return mongoTemplate.findOne(
                new Query(Criteria.where("workflowInstanceId").is(workflowInstanceId)),
                WorkflowInstanceDocument.class);
    }

    /**
     * 释放依赖已满足的待执行节点：遍历 {@code WAITING} 节点，依赖全部成功或失败可继续时置为 {@code READY}。
     * <p>释放节点的同时回填工作流上下文作为输入。</p>
     *
     * @param workflowInstance: 工作流实例，提供上下文数据
     * @param nodeInstances:    全部节点实例
     * @param nodeMap:          以节点键为键的节点实例映射，用于校验依赖
     * @return 本次释放为 {@code READY} 的节点键列表
     */
    private List<String> releaseReadyNodes(WorkflowInstanceDocument workflowInstance,
                                           List<WorkflowNodeInstanceDocument> nodeInstances,
                                           Map<String, WorkflowNodeInstanceDocument> nodeMap) {
        List<String> readyNodeKeys = new ArrayList<>();
        for (WorkflowNodeInstanceDocument nodeInstance : nodeInstances) {
            if (!NODE_STATUS_WAITING.equals(nodeInstance.getStatus())) {
                continue;
            }
            List<String> dependsOnNodeKeys = nodeInstance.getDependsOnNodeKeys();
            if (CollectionUtils.isEmpty(dependsOnNodeKeys)) {
                continue;
            }
            boolean dependencyAllSuccess = dependsOnNodeKeys.stream()
                    .map(nodeMap::get)
                    .filter(Objects::nonNull)
                    .allMatch(this::isDependencySatisfied);
            if (!dependencyAllSuccess) {
                continue;
            }
            Map<String, Object> input = buildReadyNodeInput(workflowInstance);
            updateNodeStatus(nodeInstance, NODE_STATUS_READY, "依赖节点已全部成功，节点进入待执行状态", input);
            readyNodeKeys.add(nodeInstance.getNodeKey());
        }
        return readyNodeKeys;
    }

    /**
     * 构建 READY 节点的输入，默认以工作流实例上下文数据填充。
     *
     * @param workflowInstance: 工作流实例；为 {@code null} 时返回空集合
     * @return 不可变的输入数据集合
     */
    private Map<String, Object> buildReadyNodeInput(WorkflowInstanceDocument workflowInstance) {
        Map<String, Object> contextData = workflowInstance == null ? null : workflowInstance.getContextData();
        return contextData == null ? Map.of() : Map.copyOf(contextData);
    }

    /**
     * 刷新工作流实例状态：存在失败且不继续的节点时置 {@code FAILED}，
     * 全部节点终态时置 {@code SUCCESS}，否则置 {@code RUNNING} 并更新当前节点键。
     *
     * @param workflowInstanceId: 工作流实例ID
     * @param nodeInstances:      最新节点实例列表
     */
    private void refreshWorkflowInstanceStatus(String workflowInstanceId,
                                               List<WorkflowNodeInstanceDocument> nodeInstances) {
        LocalDateTime now = LocalDateTime.now();
        List<String> failedNodeKeys = nodeInstances.stream()
                .filter(node -> NODE_STATUS_FAILED.equals(node.getStatus()))
                .filter(node -> !isContinueOnFailure(node))
                .map(WorkflowNodeInstanceDocument::getNodeKey)
                .toList();
        if (CollectionUtils.isNotEmpty(failedNodeKeys)) {
            updateWorkflowInstance(workflowInstanceId, INSTANCE_STATUS_FAILED, failedNodeKeys.getFirst(), now);
            return;
        }

        boolean allTerminal = nodeInstances.stream()
                .allMatch(node -> TERMINAL_NODE_STATUS.contains(node.getStatus()));
        if (allTerminal) {
            updateWorkflowInstance(workflowInstanceId, INSTANCE_STATUS_SUCCESS, null, now);
            return;
        }

        updateWorkflowInstance(workflowInstanceId, INSTANCE_STATUS_RUNNING, resolveCurrentNodeKey(nodeInstances), null);
    }

    private String resolveCurrentNodeKey(List<WorkflowNodeInstanceDocument> nodeInstances) {
        return nodeInstances.stream()
                .filter(node -> NODE_STATUS_RUNNING.equals(node.getStatus()))
                .map(WorkflowNodeInstanceDocument::getNodeKey)
                .findFirst()
                .orElseGet(() -> nodeInstances.stream()
                        .filter(node -> NODE_STATUS_READY.equals(node.getStatus()))
                        .map(WorkflowNodeInstanceDocument::getNodeKey)
                        .findFirst()
                        .orElse(null));
    }

    /**
     * 判断上游依赖是否满足：上游成功或上游失败但当前节点允许失败继续。
     *
     * @param nodeInstance: 上游依赖节点实例
     * @return 依赖满足返回 {@code true}
     */
    private boolean isDependencySatisfied(WorkflowNodeInstanceDocument nodeInstance) {
        if (NODE_STATUS_SUCCESS.equals(nodeInstance.getStatus())) {
            return true;
        }
        return NODE_STATUS_FAILED.equals(nodeInstance.getStatus()) && isContinueOnFailure(nodeInstance);
    }

    /**
     * 判断节点失败后是否继续推进：仅当失败策略显式为 {@code STOP} 时阻断，其余（含空）均继续。
     *
     * @param nodeInstance: 节点实例
     * @return 允许失败继续返回 {@code true}
     */
    private boolean isContinueOnFailure(WorkflowNodeInstanceDocument nodeInstance) {
        // 默认 CONTINUE：只有显式 STOP 才阻断，其余（null/空/CONTINUE）均继续
        return !FAIL_STRATEGY_STOP.equalsIgnoreCase(nodeInstance.getFailStrategy());
    }

    /**
     * 更新节点状态并记录原因，无输入回填的重载入口。
     *
     * @param nodeInstance: 节点实例
     * @param status:       目标状态
     * @param reason:       状态变更原因，用于日志记录
     */
    private boolean updateNodeStatus(WorkflowNodeInstanceDocument nodeInstance, String status, String reason) {
        return updateNodeStatus(nodeInstance, status, reason, null);
    }

    /**
     * 更新节点状态：终态幂等跳过，写状态与更新时间，终态补写完成时间，可选回填输入。
     *
     * @param nodeInstance: 节点实例
     * @param status:       目标状态
     * @param reason:       状态变更原因，用于日志记录
     * @param input:        需回填的节点输入；为 {@code null} 时不更新输入
     */
    private boolean updateNodeStatus(WorkflowNodeInstanceDocument nodeInstance,
                                     String status,
                                     String reason,
                                     Map<String, Object> input) {
        return updateNodeStatus(nodeInstance, status, reason, input, null);
    }

    /**
     * 更新节点状态：终态幂等跳过，写状态与更新时间，终态补写完成时间，可选回填输入。
     *
     * @param nodeInstance: 节点实例
     * @param status:       目标状态
     * @param reason:       状态变更原因，用于日志记录
     * @param input:        需回填的节点输入；为 {@code null} 时不更新输入
     * @param currentTaskInstanceId 当前执行的任务实例ID；非空时会校验该实例仍是节点最新执行
     */
    private boolean updateNodeStatus(WorkflowNodeInstanceDocument nodeInstance,
                                     String status,
                                     String reason,
                                     Map<String, Object> input,
                                     Long currentTaskInstanceId) {
        if (isImmutableTerminalStatus(nodeInstance.getStatus())) {
            return false;
        }
        if (TERMINAL_NODE_STATUS.contains(nodeInstance.getStatus())
                && TERMINAL_NODE_STATUS.contains(status)
                && nodeInstance.getStatus().equals(status)) {
            return false;
        }
        Update update = new Update()
                .set("status", status)
                .set("updatedAt", LocalDateTime.now());
        if (TERMINAL_NODE_STATUS.contains(status)) {
            update.set("finishedAt", LocalDateTime.now());
        }
        if (input != null) {
            update.set("input", input);
        }
        metricsService.recordNodeStatusTransition(nodeInstance.getNodeType(), status);
        UpdateResult result = mongoTemplate.updateFirst(
                buildNodeStatusUpdateQuery(nodeInstance, currentTaskInstanceId),
                update,
                WorkflowNodeInstanceDocument.class);
        boolean updated = result == null || result.getModifiedCount() > 0;
        if (!updated) {
            log.info("工作流任务节点实例状态推进跳过，任务实例已不是当前执行，workflowInstanceId={}, nodeKey={}, taskInstanceId={}",
                    nodeInstance.getWorkflowInstanceId(), nodeInstance.getNodeKey(), currentTaskInstanceId);
            return false;
        }
        log.info("工作流任务节点实例状态推进，workflowInstanceId={}, nodeKey={}, status={}, reason={}",
                nodeInstance.getWorkflowInstanceId(), nodeInstance.getNodeKey(), status, reason);
        return true;
    }

    private Query buildNodeStatusUpdateQuery(WorkflowNodeInstanceDocument nodeInstance, Long currentTaskInstanceId) {
        Criteria workflowNodeCriteria = Criteria.where("workflowInstanceId").is(nodeInstance.getWorkflowInstanceId())
                .and("nodeKey").is(nodeInstance.getNodeKey());
        if (currentTaskInstanceId == null) {
            return new Query(workflowNodeCriteria);
        }
        int historySize = CollectionUtils.size(nodeInstance.getTransformTaskInstanceIds());
        return new Query(new Criteria().andOperator(
                workflowNodeCriteria,
                Criteria.where("transformTaskInstanceIds").is(currentTaskInstanceId),
                Criteria.where("transformTaskInstanceIds").size(historySize)));
    }

    private boolean isImmutableTerminalStatus(String status) {
        return NODE_STATUS_SUCCESS.equals(status) || NODE_STATUS_SKIPPED.equals(status);
    }

    /**
     * 更新工作流实例状态、当前节点键，终态时补写完成时间。
     *
     * @param workflowInstanceId: 工作流实例ID
     * @param status:             目标实例状态
     * @param currentNodeKey:     当前节点键；终态完成时为空
     * @param finishedAt:         终态完成时间；非终态时传 {@code null}
     */
    private void updateWorkflowInstance(String workflowInstanceId,
                                        String status,
                                        String currentNodeKey,
                                        LocalDateTime finishedAt) {
        Update update = new Update()
                .set("status", status)
                .set("currentNodeKey", currentNodeKey)
                .unset("currentNodeKeys")
                .set("updatedAt", LocalDateTime.now());
        if (finishedAt != null) {
            update.set("finishedAt", finishedAt);
        }
        mongoTemplate.updateFirst(
                new Query(Criteria.where("workflowInstanceId").is(workflowInstanceId)),
                update,
                WorkflowInstanceDocument.class);
        log.info("工作流实例状态刷新，workflowInstanceId={}, status={}, currentNodeKey={}",
                workflowInstanceId, status, currentNodeKey);
    }

}
