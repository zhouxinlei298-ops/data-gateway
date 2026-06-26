package org.apollo.data.gateway.infrastructure.framework.workflow;

import com.mongodb.client.result.UpdateResult;
import com.github.sparkzxl.core.context.RequestLocalContextHolder;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.apollo.data.gateway.infrastructure.entity.mongo.TransformTaskInstanceDocument;
import org.apollo.data.gateway.infrastructure.entity.mongo.TransformTaskLogDocument;
import org.apollo.data.gateway.infrastructure.entity.mongo.WorkflowInstanceDocument;
import org.apollo.data.gateway.infrastructure.entity.mongo.WorkflowNodeInstanceDocument;
import org.apollo.data.gateway.infrastructure.entity.mongo.WorkflowNodeRecordDocument;
import org.apollo.data.gateway.infrastructure.framework.enums.WorkflowStatusEnum;
import org.apollo.data.gateway.infrastructure.framework.enums.WorkflowNodeTypeEnum;
import org.apollo.gateway.common.enums.TaskStatusEnum;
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
     * <p>批量查询节点业务记录后同步记录与节点聚合实例状态，然后按工作流实例分组刷新状态。
     * 同一批次内同一工作流实例只推进一次，避免 N 个任务实例触发 N 次全量节点扫描。</p>
     * <p>如果同一节点或同一业务记录多次重推，只处理当前任务实例ID匹配的消息，避免旧结果再次推进。</p>
     *
     * @param taskInstances 转换任务实例列表
     * @param taskLogs      转换任务执行日志列表，保留入参以兼容调用方，当前不写入工作流节点
     */
    public void progressByTaskInstances(List<TransformTaskInstanceDocument> taskInstances,
                                        List<?> taskLogs) {
        if (CollectionUtils.isEmpty(taskInstances)) {
            return;
        }
        List<Long> taskInstanceIds = taskInstances.stream()
                .filter(Objects::nonNull)
                .map(TransformTaskInstanceDocument::getId)
                .filter(Objects::nonNull)
                .toList();
        if (taskInstanceIds.isEmpty()) {
            return;
        }
        Map<String, WorkflowNodeRecordDocument> nodeRecordMap = findCurrentNodeRecords(taskInstances);
        Map<String, String> workflowInstanceTenants = new LinkedHashMap<>();
        for (TransformTaskInstanceDocument taskInstance : taskInstances) {
            if (taskInstance == null || taskInstance.getId() == null) {
                continue;
            }
            WorkflowNodeRecordDocument nodeRecord = nodeRecordMap.get(taskRecordKey(taskInstance.getTenantId(), taskInstance.getId()));
            if (nodeRecord == null) {
                continue;
            }
            String nodeStatus = resolveNodeStatus(taskInstance);
            TransformTaskLogDocument taskLog = findTaskLog(taskInstance.getId(), taskLogs);
            syncNodeRecordResult(nodeRecord, taskInstance, nodeStatus, taskLog);
            syncNodeInstanceResult(nodeRecord, taskInstance, nodeStatus, taskLog);
            workflowInstanceTenants.putIfAbsent(nodeRecord.getWorkflowInstanceId(), tenantId(nodeRecord.getTenantId()));
        }
        workflowInstanceTenants.forEach(this::progressWorkflowInstance);
    }

    private Map<String, WorkflowNodeRecordDocument> findCurrentNodeRecords(List<TransformTaskInstanceDocument> taskInstances) {
        List<Criteria> recordCriteria = taskInstances.stream()
                .filter(Objects::nonNull)
                .filter(taskInstance -> taskInstance.getId() != null)
                .map(taskInstance -> Criteria.where("tenantId").is(tenantId(taskInstance.getTenantId()))
                        .and("taskInstanceId").is(taskInstance.getId()))
                .toList();
        if (recordCriteria.isEmpty()) {
            return Map.of();
        }
        List<WorkflowNodeRecordDocument> records = mongoTemplate.find(
                new Query(new Criteria().orOperator(recordCriteria)),
                WorkflowNodeRecordDocument.class);
        return records.stream()
                .collect(Collectors.toMap(
                        record -> taskRecordKey(record.getTenantId(), record.getTaskInstanceId()),
                        record -> record,
                        (a, b) -> a));
    }

    private void syncNodeRecordResult(WorkflowNodeRecordDocument nodeRecord,
                                      TransformTaskInstanceDocument taskInstance,
                                      String nodeStatus,
                                      TransformTaskLogDocument taskLog) {
        Update update = buildExecutionResultUpdate(nodeStatus, taskInstance, taskLog, false);
        UpdateResult result = mongoTemplate.updateFirst(
                new Query(Criteria.where("tenantId").is(tenantId(nodeRecord.getTenantId()))
                        .and("taskInstanceId").is(taskInstance.getId())),
                update,
                WorkflowNodeRecordDocument.class);
        log.info("工作流节点记录结果同步 workflowInstanceId={}, nodeKey={}, taskInstanceId={}, status={}, matched={}, modified={}",
                nodeRecord.getWorkflowInstanceId(), nodeRecord.getNodeKey(),
                taskInstance.getId(), nodeStatus,
                result == null ? 0 : result.getMatchedCount(), result == null ? 0 : result.getModifiedCount());
    }

    private void syncNodeInstanceResult(WorkflowNodeRecordDocument nodeRecord,
                                        TransformTaskInstanceDocument taskInstance,
                                        String nodeStatus,
                                        TransformTaskLogDocument taskLog) {
        Update update = buildExecutionResultUpdate(nodeStatus, taskInstance, taskLog, true);
        UpdateResult result = mongoTemplate.updateFirst(
                buildCurrentNodeInstanceQuery(nodeRecord, taskInstance.getId()),
                update,
                WorkflowNodeInstanceDocument.class);
        if (result == null || result.getModifiedCount() > 0) {
            metricsService.recordNodeStatusTransition(nodeRecord.getNodeType(), nodeStatus);
        }
        log.info("工作流节点实例结果同步 workflowInstanceId={}, nodeKey={}, taskInstanceId={}, status={}, matched={}, modified={}",
                nodeRecord.getWorkflowInstanceId(), nodeRecord.getNodeKey(),
                taskInstance.getId(), nodeStatus,
                result == null ? 0 : result.getMatchedCount(), result == null ? 0 : result.getModifiedCount());
    }

    private Query buildCurrentNodeInstanceQuery(WorkflowNodeRecordDocument nodeRecord, Long taskInstanceId) {
        Criteria currentTaskCriteria = Criteria.where("currentTaskInstanceId").is(taskInstanceId);
        Criteria tenantCriteria = Criteria.where("tenantId").is(tenantId(nodeRecord.getTenantId()));
        if (nodeRecord.getWorkflowNodeInstanceId() != null) {
            return new Query(new Criteria().andOperator(
                    tenantCriteria,
                    Criteria.where("id").is(nodeRecord.getWorkflowNodeInstanceId()),
                    currentTaskCriteria));
        }
        return new Query(new Criteria().andOperator(
                tenantCriteria,
                Criteria.where("workflowInstanceId").is(nodeRecord.getWorkflowInstanceId())
                        .and("nodeKey").is(nodeRecord.getNodeKey()),
                currentTaskCriteria));
    }

    private Update buildExecutionResultUpdate(String nodeStatus,
                                              TransformTaskInstanceDocument taskInstance,
                                              TransformTaskLogDocument taskLog,
                                              boolean includeCurrentTaskInstanceId) {
        Update update = new Update()
                .set("status", nodeStatus)
                .set("updatedAt", LocalDateTime.now());
        if (includeCurrentTaskInstanceId) {
            update.set("currentTaskInstanceId", taskInstance.getId());
        }
        if (TERMINAL_NODE_STATUS.contains(nodeStatus)) {
            update.set("finishedAt", LocalDateTime.now());
        } else {
            update.unset("finishedAt");
        }
        if (NODE_STATUS_FAILED.equals(nodeStatus)) {
            update.set("errorCode", taskLog == null ? null : taskLog.getErrorCode());
            update.set("errorMessage", taskLog == null ? null : taskLog.getErrorMessage());
        } else {
            update.unset("errorCode");
            update.unset("errorMessage");
        }
        return update;
    }

    private String resolveNodeStatus(TransformTaskInstanceDocument taskInstance) {
        if (TaskStatusEnum.SUCCESS.getCode().equals(taskInstance.getStatus())) {
            return NODE_STATUS_SUCCESS;
        }
        if (TaskStatusEnum.FAILED.getCode().equals(taskInstance.getStatus())) {
            return NODE_STATUS_FAILED;
        }
        return NODE_STATUS_RUNNING;
    }

    private TransformTaskLogDocument findTaskLog(Long taskInstanceId, List<?> taskLogs) {
        if (CollectionUtils.isEmpty(taskLogs)) {
            return null;
        }
        return taskLogs.stream()
                .filter(TransformTaskLogDocument.class::isInstance)
                .map(TransformTaskLogDocument.class::cast)
                .filter(log -> Objects.equals(log.getInstanceId(), taskInstanceId))
                .findFirst()
                .orElse(null);
    }

    /**
     * 推进指定工作流实例：释放依赖已满足的下游节点，并刷新实例状态。
     * <p>释放 READY 节点后会重新查询节点列表，确保实例状态基于最新节点状态计算。</p>
     *
     * @param workflowInstanceId 工作流实例ID
     */
    public void progressWorkflowInstance(String workflowInstanceId) {
        progressWorkflowInstance(workflowInstanceId, RequestLocalContextHolder.getTenantId());
    }

    public void progressWorkflowInstance(String workflowInstanceId, String tenantId) {
        List<WorkflowNodeInstanceDocument> nodeInstances = listNodeInstances(workflowInstanceId, tenantId);
        if (CollectionUtils.isEmpty(nodeInstances)) {
            return;
        }

        Map<String, WorkflowNodeInstanceDocument> nodeMap = nodeInstances.stream()
                .collect(Collectors.toMap(WorkflowNodeInstanceDocument::getNodeKey, node -> node, (left, right) -> left));
        List<String> newReadyNodeKeys = releaseReadyNodes(nodeInstances, nodeMap);

        if (CollectionUtils.isNotEmpty(newReadyNodeKeys)) {
            nodeInstances = listNodeInstances(workflowInstanceId, tenantId);
        }
        refreshWorkflowInstanceStatus(workflowInstanceId, tenantId, nodeInstances);
    }

    /**
     * 查询指定工作流实例下的全部节点实例，按创建时间升序排列。
     *
     * @param workflowInstanceId: 工作流实例ID
     * @return 节点实例列表
     */
    private List<WorkflowNodeInstanceDocument> listNodeInstances(String workflowInstanceId, String tenantId) {
        return mongoTemplate.find(
                new Query(Criteria.where("tenantId").is(tenantId(tenantId))
                        .and("workflowInstanceId").is(workflowInstanceId))
                        .with(Sort.by(Sort.Direction.ASC, "sort")),
                WorkflowNodeInstanceDocument.class);
    }

    /**
    * 释放依赖已满足的待执行节点：遍历 {@code WAITING} 节点，依赖全部成功或失败可继续时置为 {@code READY}。
    * <p>依赖满足的判断口径为：上游成功，或上游失败但失败策略允许继续；
     * 非 {@code WAITING} 节点不会在这里被重复改写。</p>
     *
     * @param nodeInstances:    全部节点实例
     * @param nodeMap:          以节点键为键的节点实例映射，用于校验依赖
     * @return 本次释放为 {@code READY} 的节点键列表
     */
    private List<String> releaseReadyNodes(List<WorkflowNodeInstanceDocument> nodeInstances,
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
            updateNodeStatus(nodeInstance, NODE_STATUS_WAITING, NODE_STATUS_READY, "依赖节点已全部成功，节点进入待执行状态");
            readyNodeKeys.add(nodeInstance.getNodeKey());
        }
        return readyNodeKeys;
    }

    /**
     * 刷新工作流实例最终态：存在 STOP 失败节点时置 {@code FAILED}，
     * 否则以 END 节点终态为准——END 节点完成（SUCCESS/FAILED/SKIPPED）时刷新工作流实例为对应终态，
     * END 节点未达终态时保持 {@code RUNNING}。
     * <p>优先级为：STOP 失败 > END 终态 > 运行中。
     * 工作流实例是否完成由 END 节点驱动，不再要求所有节点都达到终态。</p>
     *
     * @param workflowInstanceId: 工作流实例ID
     * @param nodeInstances:      最新节点实例列表
     */
    private void refreshWorkflowInstanceStatus(String workflowInstanceId,
                                               String tenantId,
                                               List<WorkflowNodeInstanceDocument> nodeInstances) {
        LocalDateTime now = LocalDateTime.now();
        List<String> failedNodeKeys = nodeInstances.stream()
                .filter(node -> NODE_STATUS_FAILED.equals(node.getStatus()))
                .filter(node -> !isContinueOnFailure(node))
                .map(WorkflowNodeInstanceDocument::getNodeKey)
                .toList();
        if (CollectionUtils.isNotEmpty(failedNodeKeys)) {
            updateWorkflowInstance(workflowInstanceId, tenantId, INSTANCE_STATUS_FAILED, now);
            return;
        }

        // 由 END 节点终态决定工作流实例最终态
        List<WorkflowNodeInstanceDocument> endNodes = nodeInstances.stream()
                .filter(node -> WorkflowNodeTypeEnum.END.getCode().equals(node.getNodeType()))
                .toList();
        if (!endNodes.isEmpty()) {
            for (WorkflowNodeInstanceDocument endNode : endNodes) {
                String endStatus = endNode.getStatus();
                if (NODE_STATUS_FAILED.equals(endStatus)) {
                    updateWorkflowInstance(workflowInstanceId, tenantId, INSTANCE_STATUS_FAILED, now);
                    return;
                }
                if (TERMINAL_NODE_STATUS.contains(endStatus)) {
                    updateWorkflowInstance(workflowInstanceId, tenantId, INSTANCE_STATUS_SUCCESS, now);
                    return;
                }
            }
            // END 节点尚未达到终态
            updateWorkflowInstance(workflowInstanceId, tenantId, INSTANCE_STATUS_RUNNING, null);
            return;
        }

        // 未定义 END 节点时，回退到全部节点终态判断
        boolean allTerminal = nodeInstances.stream()
                .allMatch(node -> TERMINAL_NODE_STATUS.contains(node.getStatus()));
        if (allTerminal) {
            updateWorkflowInstance(workflowInstanceId, tenantId, INSTANCE_STATUS_SUCCESS, now);
            return;
        }

        updateWorkflowInstance(workflowInstanceId, tenantId, INSTANCE_STATUS_RUNNING, null);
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
     * 更新节点状态：终态幂等跳过，写状态与更新时间，终态补写完成时间。
     *
     * @param nodeInstance:          节点实例
     * @param expectedCurrentStatus: 期望的当前状态；非空时在 query 中追加 status 条件防止并发覆盖
     * @param status:                目标状态
     * @param reason:                状态变更原因，用于日志记录
     */
    private void updateNodeStatus(WorkflowNodeInstanceDocument nodeInstance,
                                  String expectedCurrentStatus,
                                  String status,
                                  String reason) {
        if (isImmutableTerminalStatus(nodeInstance.getStatus())) {
            return;
        }
        if (TERMINAL_NODE_STATUS.contains(nodeInstance.getStatus())
                && TERMINAL_NODE_STATUS.contains(status)
                && nodeInstance.getStatus().equals(status)) {
            return;
        }
        Update update = new Update()
                .set("status", status)
                .set("updatedAt", LocalDateTime.now());
        if (TERMINAL_NODE_STATUS.contains(status)) {
            update.set("finishedAt", LocalDateTime.now());
        }
        metricsService.recordNodeStatusTransition(nodeInstance.getNodeType(), status);
        UpdateResult result = mongoTemplate.updateFirst(
                buildNodeStatusUpdateQuery(nodeInstance, expectedCurrentStatus),
                update,
                WorkflowNodeInstanceDocument.class);
        boolean updated = result == null || result.getModifiedCount() > 0;
        if (!updated) {
            log.info("工作流任务节点实例状态推进跳过，节点状态已变更，workflowInstanceId={}, nodeKey={}, expectedStatus={}",
                    nodeInstance.getWorkflowInstanceId(), nodeInstance.getNodeKey(), expectedCurrentStatus);
            return;
        }
        log.info("工作流任务节点实例状态推进，workflowInstanceId={}, nodeKey={}, status={}, reason={}",
                nodeInstance.getWorkflowInstanceId(), nodeInstance.getNodeKey(), status, reason);
    }

    private Query buildNodeStatusUpdateQuery(WorkflowNodeInstanceDocument nodeInstance,
                                            String expectedCurrentStatus) {
        List<Criteria> criteria = new ArrayList<>();
        criteria.add(Criteria.where("tenantId").is(tenantId(nodeInstance.getTenantId())));
        criteria.add(Criteria.where("workflowInstanceId").is(nodeInstance.getWorkflowInstanceId()));
        criteria.add(Criteria.where("nodeKey").is(nodeInstance.getNodeKey()));
        if (expectedCurrentStatus != null) {
            criteria.add(Criteria.where("status").is(expectedCurrentStatus));
        }
        return new Query(new Criteria().andOperator(criteria));
    }

    private boolean isImmutableTerminalStatus(String status) {
        return NODE_STATUS_SUCCESS.equals(status) || NODE_STATUS_SKIPPED.equals(status);
    }

    /**
     * 更新工作流实例状态，终态时补写完成时间。
     * <p>当前节点键由当前执行链路上下文写入，本状态机推进服务不根据 READY/RUNNING 节点反推。</p>
     *
     * @param workflowInstanceId: 工作流实例ID
     * @param status:             目标实例状态
     * @param finishedAt:         终态完成时间；非终态时传 {@code null}
     */
    private void updateWorkflowInstance(String workflowInstanceId,
                                        String tenantId,
                                        String status,
                                        LocalDateTime finishedAt) {
        Update update = new Update()
                .set("status", status)
                .set("updatedAt", LocalDateTime.now());
        if (finishedAt != null) {
            update.set("finishedAt", finishedAt);
        }
        mongoTemplate.updateFirst(
                new Query(Criteria.where("tenantId").is(tenantId(tenantId))
                        .and("workflowInstanceId").is(workflowInstanceId)),
                update,
                WorkflowInstanceDocument.class);
        log.info("工作流实例状态刷新，workflowInstanceId={}, status={}",
                workflowInstanceId, status);
    }

    private String tenantId(String tenantId) {
        return StringUtils.defaultIfBlank(tenantId, RequestLocalContextHolder.getTenantId());
    }

    private String taskRecordKey(String tenantId, Long taskInstanceId) {
        return tenantId(tenantId) + ":" + taskInstanceId;
    }

}
