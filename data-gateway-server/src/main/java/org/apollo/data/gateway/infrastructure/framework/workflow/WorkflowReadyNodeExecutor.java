package org.apollo.data.gateway.infrastructure.framework.workflow;

import com.github.sparkzxl.core.context.RequestLocalContextHolder;
import com.github.sparkzxl.core.json.JsonUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.apollo.data.gateway.infrastructure.entity.mongo.TransformTaskInstanceDocument;
import org.apollo.data.gateway.infrastructure.entity.mongo.WorkflowInstanceDocument;
import org.apollo.data.gateway.infrastructure.entity.mongo.WorkflowNodeInstanceDocument;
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
import java.util.Map;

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

    private final MongoTemplate mongoTemplate;
    private final WorkflowNodeTaskInstanceBuilder nodeTaskInstanceBuilder;
    private final TaskRpcExecutionService taskRpcExecutionService;
    private final TaskRuntimeDataProducer taskRuntimeDataProducer;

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

    private List<WorkflowNodeInstanceDocument> listReadyNodes(String workflowInstanceId) {
        return mongoTemplate.find(
                new Query(Criteria.where("workflowInstanceId").is(workflowInstanceId)
                        .and("status").is(WorkflowRuntimeProgressService.NODE_STATUS_READY))
                        .with(Sort.by(Sort.Direction.ASC, "createdAt")),
                WorkflowNodeInstanceDocument.class);
    }

    private boolean tryMarkRunning(WorkflowNodeInstanceDocument nodeInstance, Long transformTaskInstanceId) {
        Update update = new Update()
                .set("status", WorkflowRuntimeProgressService.NODE_STATUS_RUNNING)
                .set("transformTaskInstanceId", transformTaskInstanceId)
                .set("startedAt", LocalDateTime.now())
                .set("updatedAt", LocalDateTime.now());
        long modified = mongoTemplate.updateFirst(
                        new Query(Criteria.where("workflowInstanceId").is(nodeInstance.getWorkflowInstanceId())
                                .and("nodeKey").is(nodeInstance.getNodeKey())
                                .and("status").is(WorkflowRuntimeProgressService.NODE_STATUS_READY)
                                .and("transformTaskInstanceId").exists(false)),
                        update,
                        WorkflowNodeInstanceDocument.class)
                .getModifiedCount();
        if (modified <= 0) {
            log.info("工作流节点已被其他消费者处理，跳过执行，workflowInstanceId={}, nodeKey={}",
                    nodeInstance.getWorkflowInstanceId(), nodeInstance.getNodeKey());
            return false;
        }
        return true;
    }

    private void updateNodeExecutionResult(WorkflowNodeInstanceDocument nodeInstance,
                                           TaskExecutionResult result) {
        Update update = new Update()
                .set("output", normalizeOutput(result.getData()))
                .set("updatedAt", LocalDateTime.now());
        if (!result.isSuccess()) {
            update.set("errorCode", result.getErrorCode())
                    .set("errorMessage", result.getErrorMessage());
        }
        mongoTemplate.updateFirst(
                new Query(Criteria.where("workflowInstanceId").is(nodeInstance.getWorkflowInstanceId())
                        .and("nodeKey").is(nodeInstance.getNodeKey())),
                update,
                WorkflowNodeInstanceDocument.class);
    }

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

    @SuppressWarnings("unchecked")
    private Map<String, Object> normalizeOutput(Object data) {
        if (data instanceof Map<?, ?> map) {
            return (Map<String, Object>) map;
        }
        if (data == null) {
            return Map.of();
        }
        return Map.of("data", JsonUtils.getJson().toJson(data));
    }
}
