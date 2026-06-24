package org.apollo.data.gateway.infrastructure.framework.workflow;

import com.github.sparkzxl.core.context.RequestLocalContextHolder;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.apollo.data.gateway.infrastructure.entity.mongo.TransformTaskInstanceDocument;
import org.apollo.data.gateway.infrastructure.entity.mongo.WorkflowInstanceDocument;
import org.apollo.data.gateway.infrastructure.entity.mongo.WorkflowNodeInstanceDocument;
import org.apollo.data.gateway.infrastructure.entity.mongo.WorkflowNodeRecordDocument;
import org.apollo.data.gateway.infrastructure.framework.entity.TaskExecutionResult;
import org.apollo.data.gateway.infrastructure.framework.message.TaskRuntimeDataProducer;
import org.apollo.data.gateway.infrastructure.framework.service.TaskRpcExecutionService;
import org.apollo.gateway.common.enums.TaskStatusEnum;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 工作流 READY 节点执行器。
 *
 * @author zhouxinlei
 * @since 2026-06-19
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class WorkflowReadyNodeExecutor {

    private static final String CLIENT_IP = "workflow-runtime";
    private static final String DEFAULT_RECORD_KEY_VALUE = "__default__";

    private final MongoTemplate mongoTemplate;
    private final WorkflowNodeTaskInstanceBuilder nodeTaskInstanceBuilder;
    private final TaskRpcExecutionService taskRpcExecutionService;
    private final TaskRuntimeDataProducer taskRuntimeDataProducer;

    /**
     * 排空指定工作流实例下全部 READY 节点：逐个构造任务实例并执行。
     *
     * @param workflowInstanceId: 工作流实例ID；为空时直接跳过
     */
    public void drainReadyNodes(String workflowInstanceId) {
        if (workflowInstanceId == null || workflowInstanceId.isBlank()) {
            return;
        }
        List<WorkflowNodeInstanceDocument> readyNodes = listReadyNodes(workflowInstanceId);
        if (CollectionUtils.isEmpty(readyNodes)) {
            return;
        }
        for (WorkflowNodeInstanceDocument nodeInstance : readyNodes) {
            executeReadyNode(workflowInstanceId, nodeInstance);
        }
    }

    /**
     * 执行单个 READY 节点：构造转换任务实例，乐观锁抢占为 RUNNING 后发起 RPC 执行并处理结果。
     * <p>RPC 结果通过 {@code block()} 同步等待；成功时刷新节点执行态并发送运行数据，
     * 异常时标记节点执行错误并将任务置为 FAILED 后发送。</p>
     *
     * @param workflowInstanceId: 工作流实例ID
     * @param nodeInstance:       待执行的节点实例
     */
    private void executeReadyNode(String workflowInstanceId, WorkflowNodeInstanceDocument nodeInstance) {
        WorkflowInstanceDocument workflowInstance = mongoTemplate.findOne(
                new Query(Criteria.where("workflowInstanceId").is(workflowInstanceId)),
                WorkflowInstanceDocument.class);
        if (workflowInstance == null) {
            log.warn("工作流实例不存在，跳过 READY 节点执行，workflowInstanceId={}, nodeKey={}",
                    workflowInstanceId, nodeInstance.getNodeKey());
            return;
        }
        TransformTaskInstanceDocument taskInstance = nodeTaskInstanceBuilder.build(workflowInstance, nodeInstance);
        if (!tryMarkRunning(nodeInstance, taskInstance.getId())) {
            return;
        }
        bindReadyNodeRecord(nodeInstance, taskInstance.getId());
        taskRpcExecutionService.execute(taskInstance, CLIENT_IP)
                .doOnNext(outcome -> {
                    TaskExecutionResult result = outcome.result();
                    updateNodeExecutionResult(nodeInstance, result);
                    taskRuntimeDataProducer.send(List.of(taskInstance), List.of(outcome.taskLog()),
                            RequestLocalContextHolder.getLocalMap());
                })
                .doOnError(error -> {
                    log.error("工作流 READY 节点执行异常，workflowInstanceId={}, nodeKey={}",
                            workflowInstanceId, nodeInstance.getNodeKey(), error);
                    markNodeExecuteError(nodeInstance, error);
                    taskInstance.setStatus(TaskStatusEnum.FAILED.getCode());
                    taskRuntimeDataProducer.send(List.of(taskInstance), List.of(),
                            RequestLocalContextHolder.getLocalMap());
                })
                .block();
    }

    /**
     * 查询指定工作流实例下全部 READY 节点，按创建时间升序排列。
     *
     * @param workflowInstanceId: 工作流实例ID
     * @return 待执行节点实例列表
     */
    private List<WorkflowNodeInstanceDocument> listReadyNodes(String workflowInstanceId) {
        return mongoTemplate.find(
                new Query(Criteria.where("workflowInstanceId").is(workflowInstanceId)
                        .and("status").is(WorkflowRuntimeProgressService.NODE_STATUS_READY))
                        .with(Sort.by(Sort.Direction.ASC, "createdAt")),
                WorkflowNodeInstanceDocument.class);
    }

    /**
     * 乐观锁抢占执行权：仅当节点仍为 {@code READY} 且未绑定任务实例时才置为 {@code RUNNING}。
     * <p>抢占失败（已被其他消费者处理）返回 {@code false} 并跳过执行。</p>
     *
     * @param nodeInstance:            节点实例
     * @param transformTaskInstanceId: 已构造的转换任务实例ID，追加绑定到节点实例
     * @return 抢占成功返回 {@code true}；已被处理返回 {@code false}
     */
    private boolean tryMarkRunning(WorkflowNodeInstanceDocument nodeInstance, Long transformTaskInstanceId) {
        Update update = new Update()
                .set("status", WorkflowRuntimeProgressService.NODE_STATUS_RUNNING)
                .set("currentTaskInstanceId", transformTaskInstanceId)
                .set("startedAt", LocalDateTime.now())
                .set("updatedAt", LocalDateTime.now())
                .unset("finishedAt")
                .unset("errorCode")
                .unset("errorMessage");
        long modified = mongoTemplate.updateFirst(
                        new Query(Criteria.where("workflowInstanceId").is(nodeInstance.getWorkflowInstanceId())
                                .and("nodeKey").is(nodeInstance.getNodeKey())
                                .and("status").is(WorkflowRuntimeProgressService.NODE_STATUS_READY)),
                        update,
                        WorkflowNodeInstanceDocument.class)
                .getModifiedCount();
        if (modified <= 0) {
            log.info("工作流任务节点已被其他消费者处理，跳过执行，workflowInstanceId={}, nodeKey={}",
                    nodeInstance.getWorkflowInstanceId(), nodeInstance.getNodeKey());
            return false;
        }
        return true;
    }

    private void bindReadyNodeRecord(WorkflowNodeInstanceDocument nodeInstance, Long transformTaskInstanceId) {
        String recordKeyValue = nodeInstance.getRecordKeyValue() == null ? DEFAULT_RECORD_KEY_VALUE : nodeInstance.getRecordKeyValue();
        Update update = new Update()
                .setOnInsert("id", cn.hutool.core.util.IdUtil.getSnowflakeNextId())
                .setOnInsert("tenantId", nodeInstance.getTenantId())
                .setOnInsert("workflowInstanceId", nodeInstance.getWorkflowInstanceId())
                .setOnInsert("nodeKey", nodeInstance.getNodeKey())
                .setOnInsert("nodeName", nodeInstance.getNodeName())
                .setOnInsert("nodeType", nodeInstance.getNodeType())
                .setOnInsert("triggerMode", nodeInstance.getTriggerMode())
                .setOnInsert("recordKeyCode", nodeInstance.getRecordKeyCode())
                .setOnInsert("recordKeyName", nodeInstance.getRecordKeyName())
                .setOnInsert("recordKeyExpr", nodeInstance.getRecordKeyExpr())
                .setOnInsert("recordKeyValue", recordKeyValue)
                .setOnInsert("repeatPolicy", nodeInstance.getRepeatPolicy())
                .setOnInsert("completionPolicy", nodeInstance.getCompletionPolicy())
                .setOnInsert("expectedCountExpr", nodeInstance.getExpectedCountExpr())
                .setOnInsert("completionSignalExpr", nodeInstance.getCompletionSignalExpr())
                .setOnInsert("startedAt", LocalDateTime.now())
                .set("status", WorkflowRuntimeProgressService.NODE_STATUS_RUNNING)
                .set("currentTaskInstanceId", transformTaskInstanceId)
                .set("updatedAt", LocalDateTime.now())
                .unset("finishedAt")
                .unset("errorCode")
                .unset("errorMessage")
                .addToSet("taskInstanceIds", transformTaskInstanceId);
        mongoTemplate.upsert(
                new Query(Criteria.where("workflowInstanceId").is(nodeInstance.getWorkflowInstanceId())
                        .and("nodeKey").is(nodeInstance.getNodeKey())
                        .and("recordKeyValue").is(recordKeyValue)),
                update,
                WorkflowNodeRecordDocument.class);
    }

    /**
     * 回写节点执行结果：失败额外补写错误码与错误信息。
     *
     * @param nodeInstance: 节点实例
     * @param result:       任务执行结果
     */
    private void updateNodeExecutionResult(WorkflowNodeInstanceDocument nodeInstance,
                                           TaskExecutionResult result) {
        Update update = new Update()
                .set("updatedAt", LocalDateTime.now());
        if (!result.success()) {
            update.set("errorCode", result.errorCode())
                    .set("errorMessage", result.errorMessage());
        }
        mongoTemplate.updateFirst(
                new Query(Criteria.where("workflowInstanceId").is(nodeInstance.getWorkflowInstanceId())
                        .and("nodeKey").is(nodeInstance.getNodeKey())),
                update,
                WorkflowNodeInstanceDocument.class);
    }

    /**
     * 标记节点执行异常：写固定错误码与异常信息。
     *
     * @param nodeInstance: 节点实例
     * @param error:        执行抛出的异常
     */
    private void markNodeExecuteError(WorkflowNodeInstanceDocument nodeInstance, Throwable error) {
        Update update = new Update()
                .set("errorCode", "WORKFLOW_NODE_EXECUTE_ERROR")
                .set("errorMessage", error.getMessage())
                .set("updatedAt", LocalDateTime.now());
        mongoTemplate.updateFirst(
                new Query(Criteria.where("workflowInstanceId").is(nodeInstance.getWorkflowInstanceId())
                        .and("nodeKey").is(nodeInstance.getNodeKey())),
                update,
                WorkflowNodeInstanceDocument.class);
    }

}
