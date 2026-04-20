package org.apollo.data.gateway.infrastructure.entity.order;

import io.swagger.v3.oas.annotations.media.Schema;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.time.LocalDateTime;


import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * <p>
 * 订单模型匹配
 * </p>
 *
 * @author zhouxinlei
 * @since 2026-01-30 15:54:53
 */
@Getter
@Setter
@Accessors(chain = true)
@TableName("sys_order_model_match")
@Schema(description = "订单模型匹配")
public class OrderModelMatch implements Serializable {

    private static final long serialVersionUID = -8748058990779456472L;
    @Schema(description = "主键ID")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    @Schema(description = "模型编码")
    @TableField("model_code")
    private String modelCode;

    @Schema(description = "模型名称")
    @TableField("model_name")
    private String modelName;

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
    @TableField("updated_at")
    private LocalDateTime updatedAt;
}
