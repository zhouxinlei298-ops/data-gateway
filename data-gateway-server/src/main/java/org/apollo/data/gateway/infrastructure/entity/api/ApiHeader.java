package org.apollo.data.gateway.infrastructure.entity.api;

import com.baomidou.mybatisplus.annotation.*;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;
import org.apollo.data.gateway.domain.constant.EchoConstant;
import org.phoenix.annotation.echo.EchoField;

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
@ApiModel(value = "ApiHeader对象", description = "API请求头定义")
public class ApiHeader implements Serializable {

    private static final long serialVersionUID = -290181580281149652L;
    @ApiModelProperty("主键ID")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    @ApiModelProperty("租户ID")
    @TableField(value = "tenant_id", fill = FieldFill.INSERT)
    private String tenantId;

    @ApiModelProperty("关联API ID")
    @TableField("api_id")
    private Long apiId;

    @ApiModelProperty("Header键名")
    @TableField("header_key")
    private String headerKey;

    @ApiModelProperty("Header名称")
    @TableField("header_name")
    private String headerName;

    @ApiModelProperty("Header固定值（可选）")
    @TableField("header_value")
    private String headerValue;

    @ApiModelProperty("值类型：1-固定值，2-动态生成，3-用户传入")
    @TableField("value_type")
    @EchoField(target = "valueTypeName", api = EchoConstant.DICT_BEAN_NAME, dictType = "fieldValueType")
    private Integer valueType;

    @ApiModelProperty("值类型名称")
    @TableField(exist = false)
    private String valueTypeName;

    @ApiModelProperty("动态生成表达式")
    @TableField("generator_expr")
    private String generatorExpr;

    @ApiModelProperty("是否必填")
    @TableField("required")
    private Boolean required;

    @ApiModelProperty("描述")
    @TableField("description")
    private String description;

    @ApiModelProperty("版本号")
    @TableField("version")
    private String version;

    @ApiModelProperty("状态：0-禁用，1-启用")
    @TableField("status")
    private Boolean status;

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
