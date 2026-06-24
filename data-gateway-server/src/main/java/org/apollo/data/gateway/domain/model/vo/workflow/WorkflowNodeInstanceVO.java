package org.apollo.data.gateway.domain.model.vo.workflow;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.experimental.Accessors;
import org.apollo.data.gateway.infrastructure.framework.enums.WorkflowNodeTypeEnum;
import org.apollo.data.gateway.infrastructure.framework.enums.WorkflowStatusEnum;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 工作流任务节点实例VO。
 *
 * @author zhouxinlei
 * @since 2026-06-19
 */
@Data
@Accessors(chain = true)
@Schema(description = "工作流任务节点实例VO")
public class WorkflowNodeInstanceVO implements Serializable {

    private static final long serialVersionUID = -8696129929600477554L;

    @Schema(description = "主键ID", example = "1")
    private Long id;

    @Schema(description = "租户ID")
    private String tenantId;

    @Schema(description = "工作流实例ID")
    private String workflowInstanceId;

    @Schema(description = "节点编码")
    private String nodeKey;

    @Schema(description = "节点名称")
    private String nodeName;

    @Schema(description = "节点类型：START/TASK/END")
    private String nodeType;

    @Schema(description = "源API模型编码")
    private String sourceModelCode;

    @Schema(description = "源API模型名称")
    private String sourceModelName;

    @Schema(description = "转换任务ID")
    private String taskId;

    @Schema(description = "转换任务实例ID列表，记录节点历次执行生成的任务实例")
    private List<Long> transformTaskInstanceIds;

    @Schema(description = "节点状态：WAITING/READY/RUNNING/SUCCESS/FAILED/SKIPPED")
    private String status;

    @Schema(description = "失败策略：STOP/CONTINUE，默认 CONTINUE")
    private String failStrategy;

    @Schema(description = "重试策略JSON")
    private String retryPolicy;

    @Schema(description = "节点触发模式：ONCE/REPEATABLE")
    private String triggerMode;

    @Schema(description = "节点记录标识编码")
    private String recordKeyCode;

    @Schema(description = "节点记录标识名称")
    private String recordKeyName;

    @Schema(description = "节点记录标识取值表达式")
    private String recordKeyExpr;

    @Schema(description = "节点记录标识值")
    private String recordKeyValue;

    @Schema(description = "重复记录策略：UPSERT/REJECT_DUPLICATE/APPEND_VERSION")
    private String repeatPolicy;

    @Schema(description = "完成策略：FIRST_SUCCESS/ALL_SUCCESS/COUNT_REACHED/MANUAL")
    private String completionPolicy;

    @Schema(description = "期望记录数量取值表达式")
    private String expectedCountExpr;

    @Schema(description = "完成信号取值表达式")
    private String completionSignalExpr;

    @Schema(description = "依赖节点编码列表")
    private List<String> dependsOnNodeKeys;

    @Schema(description = "节点输入数据")
    private Map<String, Object> input;

    @Schema(description = "节点输出数据")
    private Map<String, Object> output;

    @Schema(description = "异常码")
    private String errorCode;

    @Schema(description = "异常信息")
    private String errorMessage;

    @Schema(description = "重试次数")
    private Integer retryCount;

    @Schema(description = "开始时间")
    private LocalDateTime startedAt;

    @Schema(description = "结束时间")
    private LocalDateTime finishedAt;

    @Schema(description = "创建时间")
    private LocalDateTime createdAt;

    @Schema(description = "更新时间")
    private LocalDateTime updatedAt;

    @Schema(description = "状态名称")
    public String getStatusName() {
        return WorkflowStatusEnum.getDesc(status);
    }

    @Schema(description = "节点类型名称")
    public String getNodeTypeName() {
        return WorkflowNodeTypeEnum.getDesc(nodeType);
    }
}
