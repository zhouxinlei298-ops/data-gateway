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
 * 订单实例任务
 * </p>
 *
 * @author zhouxinlei
 * @since 2026-01-28 15:35:16
 */
@Getter
@Setter
@Accessors(chain = true)
@TableName("sys_order_instance_task")
@ApiModel(value = "OrderInstanceTask对象", description = "订单实例任务")
public class OrderInstanceTask implements Serializable {

    private static final long serialVersionUID = 8459988089038056405L;
    @ApiModelProperty("主键ID")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    @ApiModelProperty("租户ID")
    @TableField(value = "tenant_id", fill = FieldFill.INSERT)
    private String tenantId;

    @ApiModelProperty("订单实例ID")
    @TableField("order_instance_id")
    private Long orderInstanceId;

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

    @ApiModelProperty("任务评论")
    @TableField("task_comment")
    private String taskComment;

    @ApiModelProperty("完成时间")
    @TableField("finish_time")
    private LocalDateTime finishTime;

    @ApiModelProperty("任务状态：1-待处理，2-处理中，3-成功，4-失败")
    @TableField("task_status")
    private Integer taskStatus;

    @ApiModelProperty("创建时间")
    @TableField(value = "created_at", fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @ApiModelProperty("更新时间")
    @TableField(value = "updated_at", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
