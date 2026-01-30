package org.apollo.data.gateway.infrastructure.entity.order;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * <p>
 * 订单实例任务数据
 * </p>
 *
 * @author zhouxinlei
 * @since 2026-01-29 10:25:06
 */
@Getter
@Setter
@Accessors(chain = true)
@TableName("sys_order_instance_task_data")
@ApiModel(value = "OrderInstanceTaskData对象", description = "订单实例任务数据")
public class OrderInstanceTaskData implements Serializable {

    private static final long serialVersionUID = 2887695200062260749L;
    @ApiModelProperty("主键ID")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    @ApiModelProperty("租户ID")
    @TableField(value = "tenant_id", fill = FieldFill.INSERT)
    private String tenantId;

    @ApiModelProperty("订单实例任务ID")
    @TableField("order_instance_task_id")
    private Long orderInstanceTaskId;

    @ApiModelProperty("年月")
    @TableField(value = "month")
    private LocalDate month;


    @ApiModelProperty("任务实例ID")
    @TableField("task_instance_id")
    private Long taskInstanceId;

    @ApiModelProperty("创建时间")
    @TableField(value = "created_at", fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

}
