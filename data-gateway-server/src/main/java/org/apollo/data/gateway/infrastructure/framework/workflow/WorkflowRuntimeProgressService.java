package org.apollo.data.gateway.infrastructure.framework.workflow;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.apollo.data.gateway.infrastructure.entity.mongo.TransformTaskInstanceDocument;
import org.apollo.data.gateway.infrastructure.entity.mongo.WorkflowInstanceDocument;
import org.apollo.data.gateway.infrastructure.entity.mongo.WorkflowNodeInstanceDocument;
import org.apollo.gateway.common.enums.TaskStatusEnum;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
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

    public static final String NODE_STATUS_WAITING = "WAITING";
    public static final String NODE_STATUS_READY = "READY";
    public static final String NODE_STATUS_RUNNING = "RUNNING";
    public static final String NODE_STATUS_SUCCESS = "SUCCESS";
    public static final String NODE_STATUS_FAILED = "FAILED";
    public static final String NODE_STATUS_SKIPPED = "SKIPPED";

    public static final String INSTANCE_STATUS_RUNNING = "RUNNING";
    public static final String INSTANCE_STATUS_SUCCESS = "SUCCESS";
    public static final String INSTANCE_STATUS_FAILED = "FAILED";

    public static final String FAIL_STRATEGY_STOP = "STOP";
    public static final String FAIL_STRATEGY_CONTINUE = "CONTINUE";
    public static final String FAIL_STRATEGY_COMPENSATE = "COMPENSATE";

    private static final Set<String> TERMINAL_NODE_STATUS = Set.of(
            NODE_STATUS_SUCCESS,
            NODE_STATUS_FAILED,
            NODE_STATUS_SKIPPED
    );

    private final MongoTemplate mongoTemplate;
    private final WorkflowNodeInputMappingService nodeInputMappingService;

    /**
     * 根据已持久化的转换任务实例推进绑定的工作流节点实例。
     *
     * @param taskInstances 转换任务实例列表
     */
    public void progressByTaskInstances(List<TransformTaskInstanceDocument> taskInstances) {
        if (CollectionUtils.isEmpty(taskInstances)) {
            return;
        }
        Set<String> workflowInstanceIds = new HashSet<>();
        for (TransformTaskInstanceDocument taskInstance : taskInstances) {
            String nodeStatus = resolveNodeStatus(taskInstance.getStatus());
            if (nodeStatus == null) {
                continue;
            }
            WorkflowNodeInstanceDocument nodeInstance = mongoTemplate.findOne(
                    new Query(Criteria.where("transformTaskInstanceId").is(taskInstance.getId())),
                    WorkflowNodeInstanceDocument.class);
            if (nodeInstance == null) {
                continue;
            }
            updateNodeStatus(nodeInstance, nodeStatus, nodeStatus);
            workflowInstanceIds.add(nodeInstance.getWorkflowInstanceId());
        }
        workflowInstanceIds.forEach(this::progressWorkflowInstance);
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

    private List<WorkflowNodeInstanceDocument> listNodeInstances(String workflowInstanceId) {
        return mongoTemplate.find(
                new Query(Criteria.where("workflowInstanceId").is(workflowInstanceId))
                        .with(Sort.by(Sort.Direction.ASC, "createdAt")),
                WorkflowNodeInstanceDocument.class);
    }

    private WorkflowInstanceDocument findWorkflowInstance(String workflowInstanceId) {
        return mongoTemplate.findOne(
                new Query(Criteria.where("workflowInstanceId").is(workflowInstanceId)),
                WorkflowInstanceDocument.class);
    }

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
            Map<String, Object> input = buildReadyNodeInput(nodeInstance, workflowInstance, dependsOnNodeKeys, nodeMap);
            updateNodeStatus(nodeInstance, NODE_STATUS_READY, "依赖节点已全部成功，节点进入待执行状态", input);
            readyNodeKeys.add(nodeInstance.getNodeKey());
        }
        return readyNodeKeys;
    }

    private Map<String, Object> buildReadyNodeInput(WorkflowNodeInstanceDocument nodeInstance,
                                                    WorkflowInstanceDocument workflowInstance,
                                                    List<String> dependsOnNodeKeys,
                                                    Map<String, WorkflowNodeInstanceDocument> nodeMap) {
        Map<String, Object> input = new LinkedHashMap<>();
        Map<String, Object> contextData = workflowInstance == null ? null : workflowInstance.getContextData();
        if (contextData != null) {
            input.putAll(contextData);
        }

        Map<String, Object> upstreamOutputs = new LinkedHashMap<>();
        for (String dependsOnNodeKey : dependsOnNodeKeys) {
            WorkflowNodeInstanceDocument dependency = nodeMap.get(dependsOnNodeKey);
            Map<String, Object> output = dependency == null ? null : dependency.getOutput();
            if (output != null) {
                upstreamOutputs.put(dependsOnNodeKey, output);
            }
        }
        if (!upstreamOutputs.isEmpty()) {
            input.put("upstreamOutputs", upstreamOutputs);
        }
        if (dependsOnNodeKeys.size() == 1) {
            WorkflowNodeInstanceDocument dependency = nodeMap.get(dependsOnNodeKeys.getFirst());
            if (dependency != null && dependency.getOutput() != null) {
                input.putAll(dependency.getOutput());
            }
        }
        return nodeInputMappingService.apply(nodeInstance, input);
    }

    private void refreshWorkflowInstanceStatus(String workflowInstanceId,
                                               List<WorkflowNodeInstanceDocument> nodeInstances) {
        LocalDateTime now = LocalDateTime.now();
        List<String> failedNodeKeys = nodeInstances.stream()
                .filter(node -> NODE_STATUS_FAILED.equals(node.getStatus()))
                .filter(node -> !isContinueOnFailure(node))
                .map(WorkflowNodeInstanceDocument::getNodeKey)
                .toList();
        if (CollectionUtils.isNotEmpty(failedNodeKeys)) {
            updateWorkflowInstance(workflowInstanceId, INSTANCE_STATUS_FAILED, failedNodeKeys, now);
            return;
        }

        boolean allTerminal = nodeInstances.stream()
                .allMatch(node -> TERMINAL_NODE_STATUS.contains(node.getStatus()));
        if (allTerminal) {
            updateWorkflowInstance(workflowInstanceId, INSTANCE_STATUS_SUCCESS, List.of(), now);
            return;
        }

        List<String> currentNodeKeys = nodeInstances.stream()
                .filter(node -> NODE_STATUS_READY.equals(node.getStatus()) || NODE_STATUS_RUNNING.equals(node.getStatus()))
                .map(WorkflowNodeInstanceDocument::getNodeKey)
                .toList();
        updateWorkflowInstance(workflowInstanceId, INSTANCE_STATUS_RUNNING, currentNodeKeys, null);
    }

    private boolean isDependencySatisfied(WorkflowNodeInstanceDocument nodeInstance) {
        if (NODE_STATUS_SUCCESS.equals(nodeInstance.getStatus())) {
            return true;
        }
        return NODE_STATUS_FAILED.equals(nodeInstance.getStatus()) && isContinueOnFailure(nodeInstance);
    }

    private boolean isContinueOnFailure(WorkflowNodeInstanceDocument nodeInstance) {
        return FAIL_STRATEGY_CONTINUE.equalsIgnoreCase(nodeInstance.getFailStrategy());
    }

    private void updateNodeStatus(WorkflowNodeInstanceDocument nodeInstance, String status, String reason) {
        updateNodeStatus(nodeInstance, status, reason, null);
    }

    private void updateNodeStatus(WorkflowNodeInstanceDocument nodeInstance,
                                  String status,
                                  String reason,
                                  Map<String, Object> input) {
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
        if (input != null) {
            update.set("input", input);
        }
        mongoTemplate.updateFirst(
                new Query(Criteria.where("workflowInstanceId").is(nodeInstance.getWorkflowInstanceId())
                        .and("nodeKey").is(nodeInstance.getNodeKey())),
                update,
                WorkflowNodeInstanceDocument.class);
        log.info("工作流节点实例状态推进，workflowInstanceId={}, nodeKey={}, status={}, reason={}",
                nodeInstance.getWorkflowInstanceId(), nodeInstance.getNodeKey(), status, reason);
    }

    private void updateWorkflowInstance(String workflowInstanceId,
                                        String status,
                                        List<String> currentNodeKeys,
                                        LocalDateTime finishedAt) {
        Update update = new Update()
                .set("status", status)
                .set("currentNodeKeys", currentNodeKeys == null ? List.of() : currentNodeKeys)
                .set("updatedAt", LocalDateTime.now());
        if (finishedAt != null) {
            update.set("finishedAt", finishedAt);
        }
        mongoTemplate.updateFirst(
                new Query(Criteria.where("workflowInstanceId").is(workflowInstanceId)),
                update,
                WorkflowInstanceDocument.class);
        log.info("工作流实例状态刷新，workflowInstanceId={}, status={}, currentNodeKeys={}",
                workflowInstanceId, status, currentNodeKeys);
    }

    private String resolveNodeStatus(Integer taskStatus) {
        if (TaskStatusEnum.SUCCESS.getCode().equals(taskStatus)) {
            return NODE_STATUS_SUCCESS;
        }
        if (TaskStatusEnum.FAILED.getCode().equals(taskStatus)) {
            return NODE_STATUS_FAILED;
        }
        if (TaskStatusEnum.HANDING.getCode().equals(taskStatus)) {
            return NODE_STATUS_RUNNING;
        }
        return null;
    }
}
