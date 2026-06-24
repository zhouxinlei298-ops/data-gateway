package org.apollo.data.gateway.infrastructure.framework.workflow;

import cn.hutool.core.util.IdUtil;
import com.github.sparkzxl.core.util.ArgumentAssert;
import com.mongodb.client.result.UpdateResult;
import lombok.RequiredArgsConstructor;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.apollo.data.gateway.infrastructure.entity.mongo.TransformTaskInstanceDocument;
import org.apollo.data.gateway.infrastructure.entity.mongo.WorkflowInstanceDocument;
import org.apollo.data.gateway.infrastructure.entity.mongo.WorkflowNodeInstanceDocument;
import org.apollo.data.gateway.infrastructure.entity.mongo.WorkflowNodeRecordDocument;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 工作流任务节点执行绑定服务。
 *
 * @author zhouxinlei
 * @since 2026-06-22
 */
@Service
@RequiredArgsConstructor
public class WorkflowTaskNodeExecutionService {

    private final MongoTemplate mongoTemplate;
    private final WorkflowMetricsService metricsService;

    /**
     * 将当前工作流任务节点标记为 RUNNING，并绑定本次生成的转换任务实例。
     *
     * @param context       工作流运行期上下文
     * @param taskInstances 本次请求生成的转换任务实例
     */
    public void bindCurrentNodeIfNecessary(WorkflowRuntimeContext context,
                                           List<TransformTaskInstanceDocument> taskInstances) {
        if (context == null || isNewStartNodeRequest(context) || context.getCurrentNodeInstance() == null) {
            return;
        }
        ArgumentAssert.isTrue(CollectionUtils.isNotEmpty(taskInstances), "工作流当前节点未生成可绑定的任务实例");
        TransformTaskInstanceDocument taskInstance = findCurrentNodeTaskInstance(context, taskInstances);
        ArgumentAssert.notNull(taskInstance, "工作流当前节点未生成可绑定的任务实例");

        UpdateResult result = mongoTemplate.updateFirst(
                new Query(Criteria.where("workflowInstanceId").is(context.getWorkflowInstanceId())
                        .and("nodeKey").is(currentNodeKey(context))),
                new Update()
                        .set("status", WorkflowRuntimeProgressService.NODE_STATUS_RUNNING)
                        .set("currentTaskInstanceId", taskInstance.getId())
                        .set("startedAt", LocalDateTime.now())
                        .set("updatedAt", LocalDateTime.now())
                        .unset("finishedAt")
                        .unset("errorCode")
                        .unset("errorMessage"),
                WorkflowNodeInstanceDocument.class);
        long matched = result == null ? 0 : result.getMatchedCount();
        if (matched == 0) {
            metricsService.recordIdempotentConflict("mongo");
        }
        ArgumentAssert.isTrue(matched > 0, "工作流当前节点实例不存在，无法绑定任务实例");
        bindCurrentNodeRecord(context, taskInstance);
        refreshWorkflowInstanceRunning(context);
    }

    /**
     * 主链路同步生成节点执行记录。每条记录只绑定一次 apifilter 主链路任务实例。
     */
    private void bindCurrentNodeRecord(WorkflowRuntimeContext context,
                                       TransformTaskInstanceDocument taskInstance) {
        Query query = new Query(Criteria.where("taskInstanceId").is(taskInstance.getId()));
        Update update = new Update()
                .setOnInsert("id", IdUtil.getSnowflakeNextId())
                .setOnInsert("tenantId", taskInstance.getTenantId())
                .setOnInsert("workflowInstanceId", context.getWorkflowInstanceId())
                .setOnInsert("nodeKey", currentNodeKey(context))
                .setOnInsert("nodeName", context.getCurrentNode().getNodeName())
                .setOnInsert("nodeType", context.getCurrentNode().getNodeType())
                .setOnInsert("workflowNodeInstanceId", context.getCurrentNodeInstance().getId())
                .setOnInsert("taskInstanceId", taskInstance.getId())
                .setOnInsert("startedAt", LocalDateTime.now())
                .set("status", WorkflowRuntimeProgressService.NODE_STATUS_RUNNING)
                .set("updatedAt", LocalDateTime.now())
                .unset("finishedAt")
                .unset("errorCode")
                .unset("errorMessage");
        mongoTemplate.upsert(query, update, WorkflowNodeRecordDocument.class);
    }

    private boolean isNewStartNodeRequest(WorkflowRuntimeContext context) {
        return context.isStartNodeRequest() && context.isNewInstance();
    }

    private TransformTaskInstanceDocument findCurrentNodeTaskInstance(WorkflowRuntimeContext context,
                                                                      List<TransformTaskInstanceDocument> taskInstances) {
        String nodeTaskId = context.getCurrentNodeInstance().getTaskId();
        if (StringUtils.isNotBlank(nodeTaskId)) {
            TransformTaskInstanceDocument taskInstance = taskInstances.stream()
                    .filter(instance -> nodeTaskId.equals(instance.getTaskId()))
                    .findFirst()
                    .orElse(null);
            if (taskInstance != null) {
                return taskInstance;
            }
        }
        String sourceModelCode = context.getCurrentNode() == null ? null : context.getCurrentNode().getSourceModelCode();
        if (StringUtils.isBlank(sourceModelCode)) {
            return null;
        }
        return taskInstances.stream()
                .filter(instance -> sourceModelCode.equals(instance.getSourceModelCode()))
                .findFirst()
                .orElse(null);
    }

    private void refreshWorkflowInstanceRunning(WorkflowRuntimeContext context) {
        mongoTemplate.updateFirst(
                new Query(Criteria.where("workflowInstanceId").is(context.getWorkflowInstanceId())),
                new Update()
                        .set("status", WorkflowRuntimeProgressService.INSTANCE_STATUS_RUNNING)
                        .set("currentNodeKey", currentNodeKey(context))
                        .set("updatedAt", LocalDateTime.now())
                        .unset("currentNodeKeys")
                        .unset("finishedAt"),
                WorkflowInstanceDocument.class);
    }

    private String currentNodeKey(WorkflowRuntimeContext context) {
        if (context.getCurrentNodeInstance() != null
                && StringUtils.isNotBlank(context.getCurrentNodeInstance().getNodeKey())) {
            return context.getCurrentNodeInstance().getNodeKey();
        }
        return context.getCurrentNode() == null ? null : context.getCurrentNode().getNodeKey();
    }

}
