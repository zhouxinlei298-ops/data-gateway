package org.apollo.data.gateway.infrastructure.framework.workflow;

import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import com.mongodb.client.result.UpdateResult;
import org.apollo.data.gateway.infrastructure.entity.mongo.TransformTaskInstanceDocument;
import org.apollo.data.gateway.infrastructure.entity.mongo.WorkflowNodeInstanceDocument;
import org.apollo.gateway.common.enums.TaskStatusEnum;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 工作流运行态补偿对账服务。
 * <p>定时扫描长时间停在 {@code RUNNING} 的节点实例，根据关联的任务实例最终状态修正节点状态，
 * 兜底 MQ 消息丢失（生产端 fire-and-forget、消费端崩溃未进死信）导致的节点卡死、工作流无法推进的问题。</p>
 * <p>分布式安全：每次执行通过 Redis {@code setIfAbsent} 抢占分布式锁，确保同一时刻只有一个实例执行对账，
 * 避免多实例重复扫描和并发推进。锁的 TTL 略大于扫描间隔，防止执行实例宕机后锁残留。</p>
 *
 * @author zhouxinlei
 * @since 2026-06-25
 */
@Slf4j
@Service
public class WorkflowRuntimeReconcileService {

    private static final String RECONCILE_LOCK_KEY = "data-gateway:workflow_reconcile_lock";
    private static final Duration RECONCILE_LOCK_TTL = Duration.ofMinutes(6);
    private static final int BATCH_SIZE = 200;
    private static final int TIMEOUT_MINUTES = 10;
    private static final Set<Integer> TASK_TERMINAL_STATUS = Set.of(
            TaskStatusEnum.SUCCESS.getCode(),
            TaskStatusEnum.FAILED.getCode());

    private final MongoTemplate mongoTemplate;
    private final WorkflowRuntimeProgressService progressService;
    private final WorkflowMetricsService metricsService;
    private final RedisTemplate<String, Object> redisTemplate;

    public WorkflowRuntimeReconcileService(MongoTemplate mongoTemplate,
                                           WorkflowRuntimeProgressService progressService,
                                           WorkflowMetricsService metricsService,
                                           @Autowired(required = false) RedisTemplate<String, Object> redisTemplate) {
        this.mongoTemplate = mongoTemplate;
        this.progressService = progressService;
        this.metricsService = metricsService;
        this.redisTemplate = redisTemplate;
    }

    /**
     * 定时对账：每 5 分钟扫描一次超时的 RUNNING 节点。
     * <p>分布式安全：通过 Redis {@code setIfAbsent} 抢占锁，同一时刻只有一个实例执行；
     * 未获取锁的实例直接跳过，避免重复扫描和并发推进。</p>
     */
    @Scheduled(fixedDelayString = "${workflow.reconcile.interval-ms:300000}",
            initialDelayString = "${workflow.reconcile.initial-delay-ms:60000}")
    public void reconcileStaleRunningNodes() {
        if (!tryAcquireLock()) {
            log.debug("工作流补偿对账：其他实例正在执行，跳过本轮");
            return;
        }
        try {
            doReconcile();
        } finally {
            releaseLock();
        }
    }

    /**
     * 尝试获取分布式锁：使用 {@code setIfAbsent} 写入占位值，TTL 内仅一个实例成功。
     *
     * @return 获取成功返回 {@code true}；Redis 不可用或其他实例持锁时返回 {@code false}
     */
    private boolean tryAcquireLock() {
        if (redisTemplate == null) {
            return true;
        }
        Boolean acquired = redisTemplate.opsForValue()
                .setIfAbsent(RECONCILE_LOCK_KEY, "locked", RECONCILE_LOCK_TTL);
        return Boolean.TRUE.equals(acquired);
    }

    private void releaseLock() {
        if (redisTemplate != null) {
            redisTemplate.delete(RECONCILE_LOCK_KEY);
        }
    }

    private void doReconcile() {
        LocalDateTime threshold = LocalDateTime.now().minusMinutes(TIMEOUT_MINUTES);
        Query query = new Query(
                Criteria.where("status").is(WorkflowRuntimeProgressService.NODE_STATUS_RUNNING)
                        .and("startedAt").lt(threshold))
                .limit(BATCH_SIZE);
        List<WorkflowNodeInstanceDocument> staleNodes = mongoTemplate.find(query, WorkflowNodeInstanceDocument.class);
        if (CollectionUtils.isEmpty(staleNodes)) {
            return;
        }
        log.info("工作流补偿对账：发现 {} 个超时 RUNNING 节点，阈值={} 分钟", staleNodes.size(), TIMEOUT_MINUTES);

        // 无关联任务实例的节点直接标记失败
        List<WorkflowNodeInstanceDocument> nodesWithoutTaskId = new ArrayList<>();
        List<WorkflowNodeInstanceDocument> nodesWithTaskId = new ArrayList<>();
        for (WorkflowNodeInstanceDocument node : staleNodes) {
            if (node.getCurrentTaskInstanceId() == null) {
                nodesWithoutTaskId.add(node);
            } else {
                nodesWithTaskId.add(node);
            }
        }

        int reconciled = 0;
        for (WorkflowNodeInstanceDocument node : nodesWithoutTaskId) {
            try {
                if (markNodeFailed(node, null, "节点长时间处于 RUNNING 且无关联任务实例，补偿标记失败")) {
                    reconciled++;
                }
            } catch (Exception e) {
                log.error("工作流补偿对账异常（无任务实例ID）workflowInstanceId={}, nodeKey={}",
                        node.getWorkflowInstanceId(), node.getNodeKey(), e);
            }
        }

        // 批量查询所有关联任务实例，一次 Mongo 查询替代 N 次 findOne，并按租户隔离匹配。
        Map<String, TransformTaskInstanceDocument> taskInstanceMap = findTaskInstancesByTenant(nodesWithTaskId);

        // 分类：任务实例缺失→标记失败；任务实例终态→批量推进；任务实例运行中→跳过
        List<WorkflowNodeInstanceDocument> nodesTaskMissing = new ArrayList<>();
        // 按工作流实例分组收集需推进的任务实例，避免逐节点触发 progressByTaskInstances
        Map<String, List<TransformTaskInstanceDocument>> advanceByWorkflow = new LinkedHashMap<>();
        for (WorkflowNodeInstanceDocument node : nodesWithTaskId) {
            try {
                TransformTaskInstanceDocument taskInstance = taskInstanceMap.get(
                        taskInstanceKey(node.getTenantId(), node.getCurrentTaskInstanceId()));
                if (taskInstance == null) {
                    nodesTaskMissing.add(node);
                    continue;
                }
                Integer taskStatus = taskInstance.getStatus();
                if (taskStatus != null && TASK_TERMINAL_STATUS.contains(taskStatus)) {
                    log.info("工作流补偿对账：节点任务实例已终态但节点仍 RUNNING，待批量推进 " +
                                    "workflowInstanceId={}, nodeKey={}, taskInstanceId={}, taskStatus={}",
                            node.getWorkflowInstanceId(), node.getNodeKey(),
                            node.getCurrentTaskInstanceId(), taskStatus);
                    advanceByWorkflow.computeIfAbsent(node.getWorkflowInstanceId(), k -> new ArrayList<>())
                            .add(taskInstance);
                } else {
                    log.debug("工作流补偿对账：节点任务实例仍在执行中，跳过 workflowInstanceId={}, nodeKey={}, taskInstanceId={}, taskStatus={}",
                            node.getWorkflowInstanceId(), node.getNodeKey(),
                            node.getCurrentTaskInstanceId(), taskStatus);
                }
            } catch (Exception e) {
                log.error("工作流补偿对账异常 workflowInstanceId={}, nodeKey={}, taskInstanceId={}",
                        node.getWorkflowInstanceId(), node.getNodeKey(), node.getCurrentTaskInstanceId(), e);
            }
        }

        for (WorkflowNodeInstanceDocument node : nodesTaskMissing) {
            try {
                if (markNodeFailed(node, node.getCurrentTaskInstanceId(),
                        "节点长时间处于 RUNNING 且关联任务实例不存在，补偿标记失败")) {
                    reconciled++;
                }
            } catch (Exception e) {
                log.error("工作流补偿对账异常（任务实例不存在）workflowInstanceId={}, nodeKey={}, taskInstanceId={}",
                        node.getWorkflowInstanceId(), node.getNodeKey(), node.getCurrentTaskInstanceId(), e);
            }
        }

        // 按工作流实例批量推进：同一工作流实例下的多个终态任务实例合并为一次 progressByTaskInstances
        for (Map.Entry<String, List<TransformTaskInstanceDocument>> entry : advanceByWorkflow.entrySet()) {
            try {
                progressService.progressByTaskInstances(entry.getValue(), List.of());
                reconciled += entry.getValue().size();
            } catch (Exception e) {
                log.error("工作流补偿对账异常（批量推进）workflowInstanceId={}", entry.getKey(), e);
            }
        }

        log.info("工作流补偿对账完成：修正 {} / {} 个节点", reconciled, staleNodes.size());
        metricsService.recordReconcile(staleNodes.size(), reconciled);
    }

    private Map<String, TransformTaskInstanceDocument> findTaskInstancesByTenant(List<WorkflowNodeInstanceDocument> nodesWithTaskId) {
        List<Criteria> taskCriteria = nodesWithTaskId.stream()
                .filter(node -> node.getCurrentTaskInstanceId() != null)
                .map(node -> Criteria.where("tenantId").is(node.getTenantId())
                        .and("_id").is(node.getCurrentTaskInstanceId()))
                .toList();
        if (taskCriteria.isEmpty()) {
            return Map.of();
        }
        return mongoTemplate.find(
                        new Query(new Criteria().orOperator(taskCriteria)),
                        TransformTaskInstanceDocument.class)
                .stream()
                .collect(Collectors.toMap(
                        taskInstance -> taskInstanceKey(taskInstance.getTenantId(), taskInstance.getId()),
                        taskInstance -> taskInstance,
                        (a, b) -> a));
    }

    /**
     * 标记节点为 FAILED：MQ 消息完全丢失且任务实例不存在时，节点无法通过正常状态机推进，
     * 直接标记为 FAILED 让工作流状态机继续运转。
     */
    private boolean markNodeFailed(WorkflowNodeInstanceDocument node, Long taskInstanceId, String reason) {
        log.warn("工作流补偿对账：{} workflowInstanceId={}, nodeKey={}, taskInstanceId={}",
                reason, node.getWorkflowInstanceId(), node.getNodeKey(), taskInstanceId);
        UpdateResult result = mongoTemplate.updateFirst(
                new Query(Criteria.where("_id").is(node.getId())
                        .and("tenantId").is(node.getTenantId())
                        .and("currentTaskInstanceId").is(taskInstanceId)),
                new Update()
                        .set("status", WorkflowRuntimeProgressService.NODE_STATUS_FAILED)
                        .set("errorCode", "RECONCILE_TIMEOUT")
                        .set("errorMessage", reason)
                        .set("finishedAt", LocalDateTime.now()),
                WorkflowNodeInstanceDocument.class);
        log.info("工作流补偿对账：节点标记失败结果 workflowInstanceId={}, nodeKey={}, matched={}, modified={}",
                node.getWorkflowInstanceId(), node.getNodeKey(),
                result == null ? 0 : result.getMatchedCount(),
                result == null ? 0 : result.getModifiedCount());
        if (result == null || result.getMatchedCount() == 0) {
            return false;
        }
        progressService.progressWorkflowInstance(node.getWorkflowInstanceId(), node.getTenantId());
        return true;
    }

    private String taskInstanceKey(String tenantId, Long taskInstanceId) {
        return tenantId + ":" + taskInstanceId;
    }
}
