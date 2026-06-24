package org.apollo.data.gateway.infrastructure.framework.workflow;

import cn.hutool.core.util.IdUtil;
import com.github.sparkzxl.core.util.ArgumentAssert;
import lombok.RequiredArgsConstructor;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.apollo.data.gateway.infrastructure.entity.mongo.TransformTaskInstanceDocument;
import org.apollo.data.gateway.infrastructure.entity.mongo.WorkflowInstanceDocument;
import org.apollo.data.gateway.infrastructure.entity.mongo.WorkflowNodeInstanceDocument;
import org.apollo.data.gateway.infrastructure.entity.mongo.WorkflowNodeRecordDocument;
import org.apollo.data.gateway.infrastructure.framework.enums.WorkflowNodeRepeatPolicyEnum;
import org.apollo.data.gateway.infrastructure.framework.enums.WorkflowNodeTriggerModeEnum;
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

    private static final String DEFAULT_RECORD_KEY_VALUE = "__default__";

    private final MongoTemplate mongoTemplate;
    private final WorkflowMetricsService metricsService;

    /**
     * 将当前工作流任务节点从 READY/FAILED/SUCCESS 抢占为 RUNNING，并绑定本次生成的转换任务实例。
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

        long modified = mongoTemplate.updateFirst(
                        new Query(Criteria.where("workflowInstanceId").is(context.getWorkflowInstanceId())
                                .and("nodeKey").is(context.getCurrentNode().getNodeKey())
                                .and("status").in(executableStatuses(context))),
                        new Update()
                                .set("status", WorkflowRuntimeProgressService.NODE_STATUS_RUNNING)
                                .push("transformTaskInstanceIds", taskInstance.getId())
                                .set("startedAt", LocalDateTime.now())
                                .set("updatedAt", LocalDateTime.now())
                                .unset("finishedAt")
                                .unset("errorCode")
                                .unset("errorMessage"),
                        WorkflowNodeInstanceDocument.class)
                .getModifiedCount();
        if (modified == 0) {
            metricsService.recordIdempotentConflict("mongo");
        }
        ArgumentAssert.isTrue(modified > 0, "工作流当前节点已被处理，请勿重复提交");
        bindCurrentNodeRecord(context, taskInstance);
        refreshWorkflowInstanceRunning(context);
    }

    /**
     * 主链路同步绑定节点业务记录，确保本次任务实例归属到具体记录。
     * <p>ONCE 节点统一落到 {@code __default__} 记录；REPEATABLE 节点落到解析阶段提取出的
     * {@code recordKeyValue}。异步运行态持久化随后只负责补写最终状态、输出和异常。</p>
     */
    private void bindCurrentNodeRecord(WorkflowRuntimeContext context,
                                       TransformTaskInstanceDocument taskInstance) {
        String recordKeyValue = resolveRecordKeyValue(context);
        Query query = new Query(buildNodeRecordCriteria(context, taskInstance, recordKeyValue));
        Update update = new Update()
                .setOnInsert("id", IdUtil.getSnowflakeNextId())
                .setOnInsert("tenantId", taskInstance.getTenantId())
                .setOnInsert("workflowInstanceId", context.getWorkflowInstanceId())
                .setOnInsert("nodeKey", currentNodeKey(context))
                .setOnInsert("nodeName", context.getCurrentNode().getNodeName())
                .setOnInsert("nodeType", context.getCurrentNode().getNodeType())
                .setOnInsert("triggerMode", triggerMode(context))
                .setOnInsert("recordKeyCode", recordKeyCode(context))
                .setOnInsert("recordKeyName", recordKeyName(context))
                .setOnInsert("recordKeyExpr", recordKeyExpr(context))
                .setOnInsert("recordKeyValue", recordKeyValue)
                .setOnInsert("repeatPolicy", repeatPolicy(context))
                .setOnInsert("completionPolicy", completionPolicy(context))
                .setOnInsert("expectedCountExpr", expectedCountExpr(context))
                .setOnInsert("completionSignalExpr", completionSignalExpr(context))
                .setOnInsert("startedAt", LocalDateTime.now())
                .set("status", WorkflowRuntimeProgressService.NODE_STATUS_RUNNING)
                .set("input", currentRecordInput(context))
                .set("updatedAt", LocalDateTime.now())
                .unset("finishedAt")
                .unset("errorCode")
                .unset("errorMessage")
                .addToSet("transformTaskInstanceIds", taskInstance.getId());
        setRecordVersionOnInsert(update, context, taskInstance);
        mongoTemplate.upsert(query, update, WorkflowNodeRecordDocument.class);
    }

    private Criteria buildNodeRecordCriteria(WorkflowRuntimeContext context,
                                             TransformTaskInstanceDocument taskInstance,
                                             String recordKeyValue) {
        Criteria criteria = Criteria.where("workflowInstanceId").is(context.getWorkflowInstanceId())
                .and("nodeKey").is(currentNodeKey(context))
                .and("recordKeyValue").is(recordKeyValue);
        if (WorkflowNodeRepeatPolicyEnum.APPEND_VERSION.getCode().equals(repeatPolicy(context))) {
            criteria.and("recordVersion").is(taskInstance.getId());
        }
        return criteria;
    }

    private void setRecordVersionOnInsert(Update update,
                                          WorkflowRuntimeContext context,
                                          TransformTaskInstanceDocument taskInstance) {
        if (taskInstance != null && taskInstance.getId() != null
                && WorkflowNodeRepeatPolicyEnum.APPEND_VERSION.getCode().equals(repeatPolicy(context))) {
            update.setOnInsert("recordVersion", taskInstance.getId());
        }
    }

    private String resolveRecordKeyValue(WorkflowRuntimeContext context) {
        if (!isRepeatableNode(context)) {
            return DEFAULT_RECORD_KEY_VALUE;
        }
        String recordKeyValue = context.getCurrentNodeInstance().getRecordKeyValue();
        ArgumentAssert.notEmpty(recordKeyValue, "可重复节点记录标识值不能为空");
        return recordKeyValue;
    }

    private Object currentRecordInput(WorkflowRuntimeContext context) {
        return context.getCurrentRequestData() == null ? context.getContextData() : context.getCurrentRequestData();
    }

    private String triggerMode(WorkflowRuntimeContext context) {
        String triggerMode = context.getCurrentNodeInstance().getTriggerMode();
        if (StringUtils.isBlank(triggerMode) && context.getCurrentNode() != null) {
            triggerMode = context.getCurrentNode().getTriggerMode();
        }
        return StringUtils.defaultIfBlank(triggerMode, WorkflowNodeTriggerModeEnum.defaultMode().getCode());
    }

    private String repeatPolicy(WorkflowRuntimeContext context) {
        String repeatPolicy = context.getCurrentNodeInstance().getRepeatPolicy();
        if (StringUtils.isBlank(repeatPolicy) && context.getCurrentNode() != null) {
            repeatPolicy = context.getCurrentNode().getRepeatPolicy();
        }
        return StringUtils.defaultIfBlank(repeatPolicy, WorkflowNodeRepeatPolicyEnum.defaultPolicy().getCode());
    }

    private String recordKeyCode(WorkflowRuntimeContext context) {
        String value = context.getCurrentNodeInstance().getRecordKeyCode();
        if (StringUtils.isBlank(value) && context.getCurrentNode() != null) {
            value = context.getCurrentNode().getRecordKeyCode();
        }
        return value;
    }

    private String recordKeyName(WorkflowRuntimeContext context) {
        String value = context.getCurrentNodeInstance().getRecordKeyName();
        if (StringUtils.isBlank(value) && context.getCurrentNode() != null) {
            value = context.getCurrentNode().getRecordKeyName();
        }
        return value;
    }

    private String recordKeyExpr(WorkflowRuntimeContext context) {
        String value = context.getCurrentNodeInstance().getRecordKeyExpr();
        if (StringUtils.isBlank(value) && context.getCurrentNode() != null) {
            value = context.getCurrentNode().getRecordKeyExpr();
        }
        return value;
    }

    private String completionPolicy(WorkflowRuntimeContext context) {
        String value = context.getCurrentNodeInstance().getCompletionPolicy();
        if (StringUtils.isBlank(value) && context.getCurrentNode() != null) {
            value = context.getCurrentNode().getCompletionPolicy();
        }
        return value;
    }

    private String expectedCountExpr(WorkflowRuntimeContext context) {
        String value = context.getCurrentNodeInstance().getExpectedCountExpr();
        if (StringUtils.isBlank(value) && context.getCurrentNode() != null) {
            value = context.getCurrentNode().getExpectedCountExpr();
        }
        return value;
    }

    private String completionSignalExpr(WorkflowRuntimeContext context) {
        String value = context.getCurrentNodeInstance().getCompletionSignalExpr();
        if (StringUtils.isBlank(value) && context.getCurrentNode() != null) {
            value = context.getCurrentNode().getCompletionSignalExpr();
        }
        return value;
    }

    private List<String> executableStatuses(WorkflowRuntimeContext context) {
        if (isRepeatableNode(context)) {
            return List.of(
                    WorkflowRuntimeProgressService.NODE_STATUS_READY,
                    WorkflowRuntimeProgressService.NODE_STATUS_RUNNING,
                    WorkflowRuntimeProgressService.NODE_STATUS_FAILED,
                    WorkflowRuntimeProgressService.NODE_STATUS_SUCCESS);
        }
        return List.of(
                WorkflowRuntimeProgressService.NODE_STATUS_READY,
                WorkflowRuntimeProgressService.NODE_STATUS_FAILED,
                WorkflowRuntimeProgressService.NODE_STATUS_SUCCESS);
    }

    private boolean isRepeatableNode(WorkflowRuntimeContext context) {
        String triggerMode = null;
        if (context.getCurrentNodeInstance() != null) {
            triggerMode = context.getCurrentNodeInstance().getTriggerMode();
        }
        if (StringUtils.isBlank(triggerMode) && context.getCurrentNode() != null) {
            triggerMode = context.getCurrentNode().getTriggerMode();
        }
        return WorkflowNodeTriggerModeEnum.REPEATABLE.getCode().equals(triggerMode);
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
