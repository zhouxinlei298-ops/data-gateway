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
 * 订单实例
 * </p>
 *
 * @author zhouxinlei
 * @since 2026-01-28 15:35:15
 */
@Getter
@Setter
@Accessors(chain = true)
@TableName("sys_order_instance")
@ApiModel(value = "OrderInstance对象", description = "订单实例")
public class OrderInstance implements Serializable {

    private static final long serialVersionUID = -5897018200567396767L;
    @ApiModelProperty("主键ID")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    @ApiModelProperty("租户ID")
    @TableField(value = "tenant_id", fill = FieldFill.INSERT)
    private String tenantId;

    @ApiModelProperty("订单号")
    @TableField("order_no")
    private String orderNo;

    @ApiModelProperty("订单名称")
    @TableField("order_name")
    private String orderName;

    @ApiModelProperty("工作流定义key")
    @TableField("workflow_definition_key")
    private String workflowDefinitionKey;

    @ApiModelProperty("工作流名称")
    @TableField("workflow_name")
    private String workflowName;

    @ApiModelProperty("订单状态：0-未完成，1-已完成")
    @TableField("order_status")
    private Boolean orderStatus;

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
