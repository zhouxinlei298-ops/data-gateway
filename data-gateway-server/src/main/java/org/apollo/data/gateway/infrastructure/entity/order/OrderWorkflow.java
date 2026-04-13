package org.apollo.data.gateway.infrastructure.entity.order;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import java.io.Serializable;
import java.time.LocalDateTime;


import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * <p>
 * 订单工作流
 * </p>
 *
 * @author zhouxinlei
 * @since 2026-01-28 15:35:16
 */
@Getter
@Setter
@Accessors(chain = true)
@TableName("sys_order_workflow")
@Schema(description = "订单工作流")
public class OrderWorkflow implements Serializable {

    private static final long serialVersionUID = -583522132326971373L;
    @Schema(description = "主键ID")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    @Schema(description = "工作流定义key")
    @TableField("workflow_definition_key")
    private String workflowDefinitionKey;

    @Schema(description = "工作流名称")
    @TableField("workflow_name")
    private String workflowName;

    @Schema(description = "主模型编码")
    @TableField("subject_model_code")
    private String subjectModelCode;

    @Schema(description = "主模型名称")
    @TableField("subject_model_name")
    private String subjectModelName;

    @Schema(description = "订单字段")
    @TableField("order_field")
    private String orderField;

    @Schema(description = "订单字段名称")
    @TableField("order_field_name")
    private String orderFieldName;

    @Schema(description = "状态：1-启用，0-禁用")
    @TableField("status")
    private Boolean status;

    @Schema(description = "创建时间")
    @TableField(value = "created_at", fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @Schema(description = "更新时间")
    @TableField(value = "updated_at", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
