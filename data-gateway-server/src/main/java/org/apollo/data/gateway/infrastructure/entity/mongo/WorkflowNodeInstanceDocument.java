package org.apollo.data.gateway.infrastructure.entity.mongo;

import com.github.sparkzxl.mongodb.entity.Entity;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 工作流任务节点实例 MongoDB 文档。
 *
 * @author zhouxinlei
 * @since 2026-06-19
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Accessors(chain = true)
@Document(collection = "workflow_node_instance")
@Schema(description = "工作流任务节点实例")
public class WorkflowNodeInstanceDocument extends Entity<Long> implements Serializable {

    private static final long serialVersionUID = 5994236992536161738L;

    @Schema(description = "租户ID")
    @Indexed
    @Field("tenantId")
    private String tenantId;

    @Schema(description = "工作流实例ID")
    @Indexed
    @Field("workflowInstanceId")
    private String workflowInstanceId;

    @Schema(description = "节点编码")
    @Indexed
    @Field("nodeKey")
    private String nodeKey;

    @Schema(description = "节点名称")
    @Field("nodeName")
    private String nodeName;

    @Schema(description = "节点类型")
    @Field("nodeType")
    private String nodeType;

    @Schema(description = "源API模型编码")
    @Field("sourceModelCode")
    private String sourceModelCode;

    @Schema(description = "源API模型名称")
    @Field("sourceModelName")
    private String sourceModelName;

    @Schema(description = "转换任务ID")
    @Field("taskId")
    private String taskId;

    @Schema(description = "转换任务实例ID列表，记录节点历次执行生成的任务实例")
    @Indexed
    @Field("transformTaskInstanceIds")
    private List<Long> transformTaskInstanceIds;

    @Schema(description = "状态：WAITING/READY/RUNNING/SUCCESS/FAILED/SKIPPED")
    @Indexed
    @Field("status")
    private String status;

    @Schema(description = "失败策略：STOP/CONTINUE（默认 CONTINUE）")
    @Field("failStrategy")
    private String failStrategy;

    @Schema(description = "重试策略JSON")
    @Field("retryPolicy")
    private String retryPolicy;

    @Schema(description = "节点触发模式：ONCE/REPEATABLE")
    @Field("triggerMode")
    private String triggerMode;

    @Schema(description = "节点记录标识编码")
    @Field("recordKeyCode")
    private String recordKeyCode;

    @Schema(description = "节点记录标识名称")
    @Field("recordKeyName")
    private String recordKeyName;

    @Schema(description = "节点记录标识取值表达式")
    @Field("recordKeyExpr")
    private String recordKeyExpr;

    @Schema(description = "节点记录标识值")
    @Field("recordKeyValue")
    private String recordKeyValue;

    @Schema(description = "重复记录策略：UPSERT/REJECT_DUPLICATE/APPEND_VERSION")
    @Field("repeatPolicy")
    private String repeatPolicy;

    @Schema(description = "完成策略：FIRST_SUCCESS/ALL_SUCCESS/COUNT_REACHED/MANUAL")
    @Field("completionPolicy")
    private String completionPolicy;

    @Schema(description = "期望记录数量取值表达式")
    @Field("expectedCountExpr")
    private String expectedCountExpr;

    @Schema(description = "完成信号取值表达式")
    @Field("completionSignalExpr")
    private String completionSignalExpr;

    @Schema(description = "排序，复制自sys_workflow_task_node")
    @Field("sort")
    private Integer sort;

    @Schema(description = "依赖节点编码")
    @Field("dependsOnNodeKeys")
    private List<String> dependsOnNodeKeys;

    @Schema(description = "节点输入")
    @Field("input")
    private Map<String, Object> input;

    @Schema(description = "节点输出")
    @Field("output")
    private Map<String, Object> output;

    @Schema(description = "异常码")
    @Field("errorCode")
    private String errorCode;

    @Schema(description = "异常信息")
    @Field("errorMessage")
    private String errorMessage;

    @Schema(description = "重试次数")
    @Field("retryCount")
    private Integer retryCount;

    @Schema(description = "开始时间")
    @Field("startedAt")
    private LocalDateTime startedAt;

    @Schema(description = "结束时间")
    @Field("finishedAt")
    private LocalDateTime finishedAt;
}
