package org.apollo.data.gateway.infrastructure.entity.mapping;

import com.baomidou.mybatisplus.annotation.*;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 值映射规则组
 *
 * @author zhouxinlei
 * @since 2026-05-03
 */
@Getter
@Setter
@Accessors(chain = true)
@TableName("sys_value_mapping")
@Schema(description = "值映射规则组")
public class ValueMapping implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "主键ID")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    @Schema(description = "租户ID")
    @TableField(value = "tenant_id", fill = FieldFill.INSERT)
    private String tenantId;

    @Schema(description = "映射名称")
    @TableField("mapping_name")
    private String mappingName;

    @Schema(description = "映射编码")
    @TableField("mapping_code")
    private String mappingCode;

    @Schema(description = "描述")
    @TableField("description")
    private String description;

    @Schema(description = "状态（0：禁用，1：启用）")
    @TableField("status")
    private Boolean status;

    @Schema(description = "值映射项列表")
    @TableField(exist = false)
    private List<ValueMappingItem> items;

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
