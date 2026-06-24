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
 * 工作流节点业务记录 MongoDB 文档。
 *
 * @author zhouxinlei
 * @since 2026-06-24
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Accessors(chain = true)
@Document(collection = "workflow_node_record")
@Schema(description = "工作流节点业务记录")
public class WorkflowNodeRecordDocument extends Entity<Long> implements Serializable {

    private static final long serialVersionUID = 8387366764050145672L;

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
    @Indexed
    @Field("recordKeyValue")
    private String recordKeyValue;

    @Schema(description = "记录版本，APPEND_VERSION策略下使用")
    @Field("recordVersion")
    private Long recordVersion;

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

    @Schema(description = "转换任务实例ID列表，记录该业务记录历次执行")
    @Indexed
    @Field("transformTaskInstanceIds")
    private List<Long> transformTaskInstanceIds;

    @Schema(description = "状态：RUNNING/SUCCESS/FAILED/SKIPPED")
    @Indexed
    @Field("status")
    private String status;

    @Schema(description = "记录输入")
    @Field("input")
    private Map<String, Object> input;

    @Schema(description = "记录输出")
    @Field("output")
    private Map<String, Object> output;

    @Schema(description = "异常码")
    @Field("errorCode")
    private String errorCode;

    @Schema(description = "异常信息")
    @Field("errorMessage")
    private String errorMessage;

    @Schema(description = "开始时间")
    @Field("startedAt")
    private LocalDateTime startedAt;

    @Schema(description = "结束时间")
    @Field("finishedAt")
    private LocalDateTime finishedAt;
}
