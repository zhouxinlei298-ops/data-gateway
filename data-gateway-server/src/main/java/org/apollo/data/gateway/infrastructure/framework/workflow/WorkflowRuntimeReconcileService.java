package org.apollo.data.gateway.infrastructure.framework.workflow;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.apollo.data.gateway.infrastructure.entity.mongo.TransformTaskInstanceDocument;
import org.apollo.data.gateway.infrastructure.entity.mongo.WorkflowNodeInstanceDocument;
import org.apollo.gateway.common.enums.TaskStatusEnum;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

/**
 * 工作流运行态补偿对账服务。
 * <p>定时扫描长时间停在 {@code RUNNING} 的节点实例，根据关联的任务实例最终状态修正节点状态，
 * 兜底 MQ 消息丢失（生产端 fire-and-forget、消费端崩溃未进死信）导致的节点卡死、工作流无法推进的问题。</p>
 *
 * @author zhouxinlei
 * @since 2026-06-25
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class WorkflowRuntimeReconcileService {

    private static final int BATCH_SIZE = 200;
    private static final int TIMEOUT_MINUTES = 10;
    private static final Set<Integer> TASK_TERMINAL_STATUS = Set.of(
            TaskStatusEnum.SUCCESS.getCode(),
            TaskStatusEnum.FAILED.getCode());

    private final MongoTemplate mongoTemplate;
    private final WorkflowRuntimeProgressService progressService;
    private final WorkflowMetricsService metricsService;

    /**
     * 定时对账：每 5 分钟扫描一次超时的 RUNNING 节点。
     * <p>多实例部署时，靠 Mongo updateFirst 的条件匹配实现自然幂等——多个实例同时扫描，
     * 最终只有一个实例的状态修正能命中，不会重复推进。</p>
     */
    @Scheduled(fixedDelayString = "${workflow.reconcile.interval-ms:300000}",
            initialDelayString = "${workflow.reconcile.initial-delay-ms:60000}")
    public void reconcileStaleRunningNodes() {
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
        int reconciled = 0;
        for (WorkflowNodeInstanceDocument node : staleNodes) {
            try {
                if (reconcileNode(node)) {
                    reconciled++;
                }
            } catch (Exception e) {
                log.error("工作流补偿对账异常 workflowInstanceId={}, nodeKey={}, taskInstanceId={}",
                        node.getWorkflowInstanceId(), node.getNodeKey(), node.getCurrentTaskInstanceId(), e);
            }
        }
        log.info("工作流补偿对账完成：修正 {} / {} 个节点", reconciled, staleNodes.size());
        metricsService.recordReconcile(staleNodes.size(), reconciled);
    }

    /**
     * 对账单个节点：按 currentTaskInstanceId 查任务实例。
     * <p>任务实例已终态但节点仍 RUNNING→消息丢失，推进工作流；
     * 任务实例仍运行中→跳过；任务实例不存在→标记节点失败。</p>
     *
     * @param node 超时 RUNNING 节点实例
     * @return 是否执行了状态修正
     */
    private boolean reconcileNode(WorkflowNodeInstanceDocument node) {
        Long taskInstanceId = node.getCurrentTaskInstanceId();
        if (taskInstanceId == null) {
            markNodeFailed(node, null, "节点长时间处于 RUNNING 且无关联任务实例，补偿标记失败");
            return true;
        }

        TransformTaskInstanceDocument taskInstance = mongoTemplate.findOne(
                new Query(Criteria.where("_id").is(taskInstanceId)),
                TransformTaskInstanceDocument.class);
        if (taskInstance == null) {
            markNodeFailed(node, taskInstanceId, "节点长时间处于 RUNNING 且关联任务实例不存在，补偿标记失败");
            return true;
        }

        Integer taskStatus = taskInstance.getStatus();
        if (taskStatus != null && TASK_TERMINAL_STATUS.contains(taskStatus)) {
            log.info("工作流补偿对账：节点任务实例已终态但节点仍 RUNNING，触发推进 " +
                            "workflowInstanceId={}, nodeKey={}, taskInstanceId={}, taskStatus={}",
                    node.getWorkflowInstanceId(), node.getNodeKey(), taskInstanceId, taskStatus);
            progressService.progressByTaskInstances(List.of(taskInstance), List.of());
            return true;
        }

        log.debug("工作流补偿对账：节点任务实例仍在执行中，跳过 workflowInstanceId={}, nodeKey={}, taskInstanceId={}, taskStatus={}",
                node.getWorkflowInstanceId(), node.getNodeKey(), taskInstanceId, taskStatus);
        return false;
    }

    /**
     * 标记节点为 FAILED：MQ 消息完全丢失且任务实例不存在时，节点无法通过正常状态机推进，
     * 直接标记为 FAILED 让工作流状态机继续运转。
     */
    private void markNodeFailed(WorkflowNodeInstanceDocument node, Long taskInstanceId, String reason) {
        log.warn("工作流补偿对账：{} workflowInstanceId={}, nodeKey={}, taskInstanceId={}",
                reason, node.getWorkflowInstanceId(), node.getNodeKey(), taskInstanceId);
        mongoTemplate.updateFirst(
                new Query(Criteria.where("_id").is(node.getId())
                        .and("currentTaskInstanceId").is(taskInstanceId)),
                new Update()
                        .set("status", WorkflowRuntimeProgressService.NODE_STATUS_FAILED)
                        .set("errorCode", "RECONCILE_TIMEOUT")
                        .set("errorMessage", reason)
                        .set("finishedAt", LocalDateTime.now()),
                WorkflowNodeInstanceDocument.class);
        progressService.progressWorkflowInstance(node.getWorkflowInstanceId());
    }
}
