package org.apollo.data.gateway.infrastructure.entity.mapping;

import io.swagger.v3.oas.annotations.media.Schema;

import com.baomidou.mybatisplus.annotation.*;


import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;
import org.apollo.data.gateway.infrastructure.entity.api.ApiRequestField;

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
@TableName(value = "sys_field_mapping")
@Schema(description = "字段映射关系表")
public class FieldMapping implements Serializable {

    private static final long serialVersionUID = 1585764754457535501L;
    @Schema(description = "主键ID")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    @Schema(description = "租户ID")
    @TableField(value = "tenant_id", fill = FieldFill.INSERT)
    private String tenantId;

    @Schema(description = "所属映射规则ID")
    @TableField("mapping_id")
    private Long mappingId;

    @Schema(description = "源API请求字段定义ID")
    @TableField("source_field_id")
    private Long sourceFieldId;

    @Schema(description = "源API请求字段定义对象")
    @TableField(exist = false)
    private ApiRequestField sourceField;

    @Schema(description = "目标API请求字段定义ID")
    @TableField("target_field_id")
    private Long targetFieldId;

    @Schema(description = "目标API请求字段定义对象")
    @TableField(exist = false)
    private ApiRequestField targetField;

    @Schema(description = "映射类型（1-普通字段，2-集合字段）")
    @TableField(exist = false)
    private String mappingType;

    @Schema(description = "转换表达式/扩展映射规则JSON")
    @TableField(exist = false)
    private String transformExpr;

    @Schema(description = "创建人")
    @TableField(value = "created_by", fill = FieldFill.INSERT)
    private String createdBy;

    @Schema(description = "创建时间")
    @TableField(value = "created_at", fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @Schema(description = "更新人")
    @TableField(value = "updated_by", fill = FieldFill.INSERT_UPDATE)
    private String updatedBy;

    @Schema(description = "更新时间")
    @TableField(value = "updated_at", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
