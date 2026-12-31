package org.apollo.data.gateway.infrastructure.entity.api;

import com.baomidou.mybatisplus.annotation.*;
import com.github.sparkzxl.mybatis.enrich.EnrichField;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;
import org.apollo.gateway.common.constant.EchoConstant;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * <p>
 * API请求头定义
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Getter
@Setter
@Accessors(chain = true)
@TableName("sys_api_header")
@Schema(description = "API请求头定义")
public class ApiHeader implements Serializable {

    private static final long serialVersionUID = -290181580281149652L;
    @Schema(description = "主键ID")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    @Schema(description = "租户ID")
    @TableField(value = "tenant_id", fill = FieldFill.INSERT)
    private String tenantId;

    @Schema(description = "关联API ID")
    @TableField("api_id")
    private Long apiId;

    @Schema(description = "Header键名")
    @TableField("header_key")
    private String headerKey;

    @Schema(description = "Header名称")
    @TableField("header_name")
    private String headerName;

    @Schema(description = "Header固定值（可选）")
    @TableField("header_value")
    private String headerValue;

    @Schema(description = "值类型：1-固定值，2-动态生成，3-用户传入")
    @TableField("value_type")
    @EnrichField(ref = "valueTypeName", loader = EchoConstant.DICT_BEAN_NAME, dictType = "fieldValueType")
    private Integer valueType;

    @Schema(description = "值类型名称")
    @TableField(exist = false)
    private String valueTypeName;

    @Schema(description = "动态生成表达式")
    @TableField("generator_expr")
    private String generatorExpr;

    @Schema(description = "是否必填")
    @TableField("required")
    private Boolean required;

    @Schema(description = "描述")
    @TableField("description")
    private String description;

    @Schema(description = "版本号")
    @TableField("version")
    private String version;

    @Schema(description = "状态：0-禁用，1-启用")
    @TableField("status")
    private Boolean status;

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
