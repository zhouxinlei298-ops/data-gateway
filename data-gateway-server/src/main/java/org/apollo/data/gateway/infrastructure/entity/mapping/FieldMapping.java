package org.apollo.data.gateway.infrastructure.entity.mapping;

import com.baomidou.mybatisplus.annotation.*;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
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
@ApiModel(value = "FieldMapping对象", description = "字段映射关系表")
public class FieldMapping implements Serializable {

    private static final long serialVersionUID = 1585764754457535501L;
    @ApiModelProperty("主键ID")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    @ApiModelProperty("租户ID")
    @TableField(value = "tenant_id", fill = FieldFill.INSERT)
    private String tenantId;

    @ApiModelProperty("所属映射规则ID")
    @TableField("mapping_id")
    private Long mappingId;

    @ApiModelProperty("源API请求字段定义ID")
    @TableField("source_request_field_id")
    private Long sourceRequestFieldId;

    @ApiModelProperty("源API请求字段定义对象")
    @TableField(exist = false)
    private ApiRequestField sourceRequestField;

    @ApiModelProperty("目标API请求字段定义ID")
    @TableField("target_request_field_id")
    private Long targetRequestFieldId;

    @ApiModelProperty("目标API请求字段定义对象")
    @TableField(exist = false)
    private ApiRequestField targetRequestField;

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
