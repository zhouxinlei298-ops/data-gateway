package org.apollo.data.gateway.infrastructure.entity.order;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.time.LocalDateTime;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * <p>
 * 订单工作流任务
 * </p>
 *
 * @author zhouxinlei
 * @since 2026-01-28 15:35:16
 */
@Getter
@Setter
@Accessors(chain = true)
@TableName("sys_order_workflow_task")
@ApiModel(value = "OrderWorkflowTask对象", description = "订单工作流任务")
public class OrderWorkflowTask implements Serializable {

    private static final long serialVersionUID = 7039539325964141961L;
    @ApiModelProperty("主键ID")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    @ApiModelProperty("订单工作流id")
    @TableField("order_workflow_id")
    private Long orderWorkflowId;

    @ApiModelProperty("任务类型：1-开始任务，2-普通任务，3-结束任务")
    @TableField("task_type")
    private Integer taskType;

    @ApiModelProperty("任务编码")
    @TableField("task_code")
    private String taskCode;

    @ApiModelProperty("任务名称")
    @TableField("task_name")
    private String taskName;

    @ApiModelProperty("排序")
    @TableField("sort")
    private Integer sort;

    @ApiModelProperty("状态：1-启用，0-禁用")
    @TableField("status")
    private Boolean status;

    @ApiModelProperty("创建时间")
    @TableField(value = "created_at", fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @ApiModelProperty("更新时间")
    @TableField(value = "updated_at", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
