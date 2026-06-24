package org.apollo.data.gateway.infrastructure.entity.workflow;

import com.baomidou.mybatisplus.annotation.*;
import com.github.sparkzxl.mybatis.echo.EchoField;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;
import org.apollo.gateway.common.constant.EchoConstant;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 工作流任务节点定义。
 *
 * @author zhouxinlei
 * @since 2026-06-19
 */
@Getter
@Setter
@Accessors(chain = true)
@TableName("sys_workflow_task_node")
@Schema(description = "工作流任务节点定义")
public class WorkflowTaskNode implements Serializable {

    private static final long serialVersionUID = 4919229071417397719L;

    @Schema(description = "主键ID")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    @Schema(description = "工作流ID")
    @TableField("workflow_id")
    private Long workflowId;

    @Schema(description = "节点编码")
    @TableField("node_key")
    private String nodeKey;

    @Schema(description = "节点名称")
    @TableField("node_name")
    private String nodeName;

    @Schema(description = "节点类型：START/TASK/GATEWAY/END")
    @TableField("node_type")
    @EchoField(ref = "nodeTypeName", api = EchoConstant.DICT_BEAN_NAME, dictType = "workflowNodeType")
    private String nodeType;

    @Schema(description = "节点类型名称")
    @TableField(exist = false)
    private String nodeTypeName;

    @Schema(description = "源API模型编码")
    @TableField("source_model_code")
    private String sourceModelCode;

    @Schema(description = "源API模型名称")
    @TableField("source_model_name")
    private String sourceModelName;

    @Schema(description = "运行模式：SYNC/ASYNC")
    @TableField("run_mode")
    @EchoField(ref = "runModeName", api = EchoConstant.DICT_BEAN_NAME, dictType = "workflowRunMode")
    private String runMode;

    @Schema(description = "运行模式名称")
    @TableField(exist = false)
    private String runModeName;

    @Schema(description = "重试策略JSON")
    @TableField("retry_policy")
    private String retryPolicy;

    @Schema(description = "超时时间，单位秒")
    @TableField("timeout_seconds")
    private Integer timeoutSeconds;

    @Schema(description = "失败策略：STOP/CONTINUE（默认 CONTINUE）")
    @TableField("fail_strategy")
    @EchoField(ref = "failStrategyName", api = EchoConstant.DICT_BEAN_NAME, dictType = "workflowFailStrategy")
    private String failStrategy;

    @Schema(description = "失败策略名称")
    @TableField(exist = false)
    private String failStrategyName;

    @Schema(description = "节点触发模式：ONCE/REPEATABLE")
    @TableField("trigger_mode")
    private String triggerMode;

    @Schema(description = "节点记录标识编码")
    @TableField("record_key_code")
    private String recordKeyCode;

    @Schema(description = "节点记录标识名称")
    @TableField("record_key_name")
    private String recordKeyName;

    @Schema(description = "节点记录标识取值表达式")
    @TableField("record_key_expr")
    private String recordKeyExpr;

    @Schema(description = "重复记录策略：UPSERT/REJECT_DUPLICATE/APPEND_VERSION")
    @TableField("repeat_policy")
    private String repeatPolicy;

    @Schema(description = "完成策略：FIRST_SUCCESS/ALL_SUCCESS/COUNT_REACHED/MANUAL")
    @TableField("completion_policy")
    private String completionPolicy;

    @Schema(description = "期望记录数量取值表达式")
    @TableField("expected_count_expr")
    private String expectedCountExpr;

    @Schema(description = "完成信号取值表达式")
    @TableField("completion_signal_expr")
    private String completionSignalExpr;

    @Schema(description = "排序")
    @TableField("sort")
    private Integer sort;

    @Schema(description = "状态：0-禁用，1-启用")
    @TableField("status")
    private Boolean status;

    @Schema(description = "创建时间")
    @TableField(value = "created_at", fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @Schema(description = "更新时间")
    @TableField(value = "updated_at", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
