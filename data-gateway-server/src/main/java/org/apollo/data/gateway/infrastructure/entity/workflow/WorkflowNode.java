package org.apollo.data.gateway.infrastructure.entity.workflow;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 工作流节点定义。
 *
 * @author zhouxinlei
 * @since 2026-06-19
 */
@Getter
@Setter
@Accessors(chain = true)
@TableName("sys_workflow_node")
@Schema(description = "工作流节点定义")
public class WorkflowNode implements Serializable {

    private static final long serialVersionUID = 4919229071417397719L;

    @Schema(description = "主键ID")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    @Schema(description = "租户ID")
    @TableField(value = "tenant_id", fill = FieldFill.INSERT)
    private String tenantId;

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
    private String nodeType;

    @Schema(description = "转换任务ID")
    @TableField("task_id")
    private String taskId;

    @Schema(description = "运行模式：SYNC/ASYNC")
    @TableField("run_mode")
    private String runMode;

    @Schema(description = "重试策略JSON")
    @TableField("retry_policy")
    private String retryPolicy;

    @Schema(description = "输入映射JSON")
    @TableField("input_mappings")
    private String inputMappings;

    @Schema(description = "超时时间，单位秒")
    @TableField("timeout_seconds")
    private Integer timeoutSeconds;

    @Schema(description = "失败策略：STOP/CONTINUE/COMPENSATE")
    @TableField("fail_strategy")
    private String failStrategy;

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
