package org.apollo.data.gateway.infrastructure.framework.workflow;

import cn.hutool.core.util.IdUtil;
import com.github.sparkzxl.core.json.JsonUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.apollo.data.gateway.domain.repository.workflow.WorkflowEdgeRepository;
import org.apollo.data.gateway.domain.repository.workflow.WorkflowNodeRepository;
import org.apollo.data.gateway.infrastructure.entity.mongo.WorkflowInstanceDocument;
import org.apollo.data.gateway.infrastructure.entity.mongo.WorkflowNodeInstanceDocument;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowEdge;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowNode;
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

    private final WorkflowNodeRepository workflowNodeRepository;
    private final WorkflowEdgeRepository workflowEdgeRepository;
    private final MongoTemplate mongoTemplate;
    private final WorkflowNodeInputMappingService nodeInputMappingService;

    public void initializeRuntime(WorkflowRuntimeInitMessage message) {
        WorkflowRuntimeContext context = message.getRuntimeContext();
        if (context == null || context.getWorkflowDefinition() == null) {
            log.warn("工作流初始化消息缺少运行上下文，忽略处理");
            return;
        }
        upsertWorkflowInstance(context, message.getTriggerNodeInstance());
        upsertNodeInstance(message.getTriggerNodeInstance());
        upsertRemainingNodeInstances(context, message.getTriggerNodeInstance());
    }

    private void upsertWorkflowInstance(WorkflowRuntimeContext context, WorkflowNodeInstanceDocument triggerNodeInstance) {
        String workflowStatus = "FAILED".equals(getNodeStatus(triggerNodeInstance)) ? "FAILED" : "RUNNING";
        Query query = new Query(Criteria.where("tenantId").is(context.getWorkflowDefinition().getTenantId())
                .and("workflowKey").is(context.getWorkflowDefinition().getWorkflowKey())
                .and("workflowVersion").is(context.getWorkflowDefinition().getVersion())
                .and("businessKeyCode").is(context.getBusinessKeyCode())
                .and("businessKeyValue").is(context.getBusinessKeyValue()));
        Update update = new Update()
                .setOnInsert("id", IdUtil.getSnowflakeNextId())
                .setOnInsert("tenantId", context.getWorkflowDefinition().getTenantId())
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

    private void upsertRemainingNodeInstances(WorkflowRuntimeContext context, WorkflowNodeInstanceDocument triggerNodeInstance) {
        List<WorkflowNode> nodes = workflowNodeRepository.listByWorkflowId(context.getWorkflowDefinition().getId());
        if (CollectionUtils.isEmpty(nodes)) {
            return;
        }
        List<WorkflowEdge> edges = workflowEdgeRepository.listByWorkflowId(context.getWorkflowDefinition().getId());
        Map<String, List<String>> dependsMap = edges.stream()
                .collect(Collectors.groupingBy(
                        WorkflowEdge::getToNodeKey,
                        Collectors.mapping(WorkflowEdge::getFromNodeKey, Collectors.toList())));
        String triggerNodeKey = context.getTriggerNode().getNodeKey();
        boolean triggerSuccess = "SUCCESS".equals(getNodeStatus(triggerNodeInstance));
        List<WorkflowNodeInstanceDocument> nodeInstances = new ArrayList<>();
        for (WorkflowNode node : nodes) {
            if (triggerNodeKey.equals(node.getNodeKey())) {
                continue;
            }
            List<String> dependsOnNodeKeys = dependsMap.getOrDefault(node.getNodeKey(), List.of());
            WorkflowNodeInstanceDocument document = new WorkflowNodeInstanceDocument();
            document.setId(IdUtil.getSnowflakeNextId());
            document.setTenantId(context.getWorkflowDefinition().getTenantId());
            document.setWorkflowInstanceId(context.getWorkflowInstanceId());
            document.setNodeKey(node.getNodeKey());
            document.setNodeName(node.getNodeName());
            document.setNodeType(node.getNodeType());
            document.setTaskId(node.getTaskId());
            document.setFailStrategy(node.getFailStrategy());
            document.setRetryPolicy(node.getRetryPolicy());
            document.setInputMappings(node.getInputMappings());
            document.setStatus(resolveInitialNodeStatus(triggerNodeKey, triggerSuccess, dependsOnNodeKeys));
            document.setDependsOnNodeKeys(dependsOnNodeKeys);
            document.setInput(buildInitialNodeInput(document, context, triggerNodeInstance, dependsOnNodeKeys));
            document.setRetryCount(0);
            nodeInstances.add(document);
        }
        nodeInstances.forEach(this::upsertNodeInstance);
    }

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
                .setOnInsert("taskId", document.getTaskId())
                .setOnInsert("failStrategy", document.getFailStrategy())
                .setOnInsert("retryPolicy", document.getRetryPolicy())
                .setOnInsert("inputMappings", document.getInputMappings())
                .setOnInsert("transformTaskInstanceId", document.getTransformTaskInstanceId())
                .setOnInsert("status", document.getStatus())
                .setOnInsert("dependsOnNodeKeys", document.getDependsOnNodeKeys())
                .setOnInsert("input", document.getInput())
                .setOnInsert("output", document.getOutput())
                .setOnInsert("retryCount", document.getRetryCount())
                .setOnInsert("startedAt", document.getStartedAt())
                .set("updatedAt", LocalDateTime.now());
        mongoTemplate.upsert(query, update, WorkflowNodeInstanceDocument.class);
    }

    private String getNodeStatus(WorkflowNodeInstanceDocument nodeInstance) {
        return nodeInstance == null ? null : nodeInstance.getStatus();
    }

    private String resolveInitialNodeStatus(String triggerNodeKey, boolean triggerSuccess, List<String> dependsOnNodeKeys) {
        if (triggerSuccess && dependsOnNodeKeys.size() == 1 && triggerNodeKey.equals(dependsOnNodeKeys.getFirst())) {
            return "READY";
        }
        return "WAITING";
    }

    private Map<String, Object> buildInitialNodeInput(WorkflowNodeInstanceDocument nodeInstance,
                                                      WorkflowRuntimeContext context,
                                                      WorkflowNodeInstanceDocument triggerNodeInstance,
                                                      List<String> dependsOnNodeKeys) {
        Map<String, Object> input = new LinkedHashMap<>();
        if (context.getContextData() != null) {
            input.putAll(context.getContextData());
        }
        if (triggerNodeInstance == null || triggerNodeInstance.getOutput() == null
                || !dependsOnNodeKeys.contains(triggerNodeInstance.getNodeKey())) {
            return input;
        }
        input.put("upstreamOutputs", Map.of(triggerNodeInstance.getNodeKey(), triggerNodeInstance.getOutput()));
        if (dependsOnNodeKeys.size() == 1) {
            input.putAll(triggerNodeInstance.getOutput());
        }
        return nodeInputMappingService.apply(nodeInstance, input);
    }
}
