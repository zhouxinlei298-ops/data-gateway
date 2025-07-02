package org.apollo.data.gateway.infrastructure.entity.application;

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
 * @since 2025-07-02
 */
@Getter
@Setter
@Accessors(chain = true)
@TableName("sys_environment_variable")
@ApiModel(value = "EnvironmentVariable对象", description = "API请求头定义")
public class EnvironmentVariable implements Serializable {

    private static final long serialVersionUID = 6406953082717449422L;
    @ApiModelProperty("主键ID")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    @ApiModelProperty("租户ID")
    @TableField(value = "tenant_id", fill = FieldFill.INSERT)
    private String tenantId;

    @ApiModelProperty("所属应用ID")
    @TableField("app_id")
    private String appId;

    @ApiModelProperty("所属应用类型")
    @TableField("app_type")
    private String appType;

    @ApiModelProperty("所属应用名称")
    @TableField("app_name")
    private String appName;

    @ApiModelProperty("变量键名")
    @TableField("variable_key")
    private String variableKey;

    @ApiModelProperty("变量名称")
    @TableField("variable_name")
    private String variableName;

    @ApiModelProperty("变量固定值（可选）")
    @TableField("variable_value")
    private String variableValue;

    @ApiModelProperty("值类型：1-固定值，2-动态生成，3-用户传入")
    @TableField("variable_type")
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
    @TableField("updated_by")
    private String updatedBy;

    @ApiModelProperty("更新时间")
    @TableField("updated_at")
    private LocalDateTime updatedAt;

}
