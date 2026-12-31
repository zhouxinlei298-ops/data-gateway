package org.apollo.data.gateway.infrastructure.entity.application;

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
 * 应用环境变量
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-07-02
 */
@Getter
@Setter
@Accessors(chain = true)
@TableName("sys_environment_variable")
@Schema(description = "应用环境变量")
public class EnvironmentVariable implements Serializable {

    private static final long serialVersionUID = 6406953082717449422L;
    @Schema(description = "主键ID")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    @Schema(description = "租户ID")
    @TableField(value = "tenant_id", fill = FieldFill.INSERT)
    private String tenantId;

    @Schema(description = "所属应用ID")
    @TableField("app_id")
    private String appId;

    @Schema(description = "所属应用类型")
    @TableField("app_type")
    private String appType;

    @Schema(description = "所属应用名称")
    @TableField("app_name")
    private String appName;

    @Schema(description = "变量键名")
    @TableField("variable_key")
    private String variableKey;

    @Schema(description = "变量名称")
    @TableField("variable_name")
    private String variableName;

    @Schema(description = "变量固定值（可选）")
    @TableField("variable_value")
    private String variableValue;

    @Schema(description = "值类型：1-固定值，2-动态生成，3-用户传入")
    @TableField("variable_type")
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
    @TableField("updated_by")
    private String updatedBy;

    @Schema(description = "更新时间")
    @TableField("updated_at")
    private LocalDateTime updatedAt;

}
