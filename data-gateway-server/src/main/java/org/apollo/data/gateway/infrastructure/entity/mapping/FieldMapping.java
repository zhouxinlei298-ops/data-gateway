package org.apollo.data.gateway.infrastructure.entity.mapping;

import com.baomidou.mybatisplus.annotation.*;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * <p>
 * 字段映射关系表
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Getter
@Setter
@Accessors(chain = true)
@TableName("sys_field_mapping")
@ApiModel(value = "FieldMapping对象", description = "字段映射关系表")
public class FieldMapping implements Serializable {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty("主键ID")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    @ApiModelProperty("租户ID")
    @TableField(value = "tenant_id", fill = FieldFill.INSERT)
    private String tenantId;

    @ApiModelProperty("所属映射规则ID")
    @TableField("mapping_id")
    private Long mappingId;

    @ApiModelProperty("源字段路径")
    @TableField("source_field")
    private String sourceField;

    @ApiModelProperty("目标字段路径")
    @TableField("target_field")
    private String targetField;

    @ApiModelProperty("映射类型（1-普通字段，2-集合字段）")
    @TableField("mapping_type")
    private String mappingType;

    @ApiModelProperty("转换表达式（如：UPPER、TO_DATE等）")
    @TableField("transform_expr")
    private String transformExpr;

    @ApiModelProperty("默认值")
    @TableField("default_value")
    private String defaultValue;

    @ApiModelProperty("创建人")
    @TableField(value = "created_by", fill = FieldFill.INSERT)
    private String createdBy;

    @ApiModelProperty("创建时间")
    @TableField(value = "created_at", fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @ApiModelProperty("更新人")
    @TableField(value = "updated_by", fill = FieldFill.INSERT_UPDATE)
    private String updatedBy;

    @ApiModelProperty("更新时间")
    @TableField(value = "updated_at", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
