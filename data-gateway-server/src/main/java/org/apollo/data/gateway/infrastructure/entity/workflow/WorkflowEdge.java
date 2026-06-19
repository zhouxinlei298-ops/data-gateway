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
 * 工作流节点连线定义。
 *
 * @author zhouxinlei
 * @since 2026-06-19
 */
@Getter
@Setter
@Accessors(chain = true)
@TableName("sys_workflow_edge")
@Schema(description = "工作流节点连线定义")
public class WorkflowEdge implements Serializable {

    private static final long serialVersionUID = 3510601745536664427L;

    @Schema(description = "主键ID")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    @Schema(description = "租户ID")
    @TableField(value = "tenant_id", fill = FieldFill.INSERT)
    private String tenantId;

    @Schema(description = "工作流ID")
    @TableField("workflow_id")
    private Long workflowId;

    @Schema(description = "起始节点编码")
    @TableField("from_node_key")
    private String fromNodeKey;

    @Schema(description = "目标节点编码")
    @TableField("to_node_key")
    private String toNodeKey;

    @Schema(description = "条件表达式")
    @TableField("condition_expr")
    private String conditionExpr;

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
