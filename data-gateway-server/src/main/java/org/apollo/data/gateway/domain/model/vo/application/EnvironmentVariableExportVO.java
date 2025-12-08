package org.apollo.data.gateway.domain.model.vo.application;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.*;
import lombok.experimental.Accessors;

import java.io.Serializable;

/**
 * <p>
 * 应用环境变量导出VO对象
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-07-02
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Accessors(chain = true)
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = false)
@ApiModel(value = "EnvironmentVariableExportVO", description = "应用环境变量导出VO对象")
public class EnvironmentVariableExportVO implements Serializable {

    private static final long serialVersionUID = 1581032239883013357L;
    @ApiModelProperty(value = "所属应用ID")
    private String appId;

    @ApiModelProperty(value = "所属应用类型")
    private String appType;

    @ApiModelProperty(value = "所属应用名称")
    private String appName;

    @ApiModelProperty(value = "变量键名")
    private String variableKey;

    @ApiModelProperty(value = "变量名称")
    private String variableName;

    @ApiModelProperty(value = "变量固定值（可选）")
    private String variableValue;

    @ApiModelProperty(value = "值类型：1-固定值，2-动态生成，3-用户传入")
    private Integer valueType;

    @ApiModelProperty("值类型名称")
    private String valueTypeName;

    @ApiModelProperty(value = "动态生成表达式")
    private String generatorExpr;

    @ApiModelProperty(value = "是否必填")
    private Boolean required;

    @ApiModelProperty(value = "是否必填名称")
    private String requiredName;

    @ApiModelProperty(value = "描述")
    private String description;

    @ApiModelProperty(value = "版本号")
    private String version;

    @ApiModelProperty(value = "状态：0-禁用，1-启用")
    private Boolean status;

}
