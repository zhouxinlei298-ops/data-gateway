package org.apollo.data.gateway.domain.model.vo.application;

import io.swagger.v3.oas.annotations.media.Schema;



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
@Schema(description = "应用环境变量导出VO对象")
public class EnvironmentVariableExportVO implements Serializable {

    private static final long serialVersionUID = 1581032239883013357L;
    @Schema(description = "所属应用ID")
    private String appId;

    @Schema(description = "所属应用类型")
    private String appType;

    @Schema(description = "所属应用名称")
    private String appName;

    @Schema(description = "变量键名")
    private String variableKey;

    @Schema(description = "变量名称")
    private String variableName;

    @Schema(description = "变量固定值（可选）")
    private String variableValue;

    @Schema(description = "值类型：1-固定值，2-动态生成，3-用户传入")
    private Integer valueType;

    @Schema(description = "值类型名称")
    private String valueTypeName;

    @Schema(description = "动态生成表达式")
    private String generatorExpr;

    @Schema(description = "是否必填")
    private Boolean required;

    @Schema(description = "是否必填名称")
    private String requiredName;

    @Schema(description = "描述")
    private String description;

    @Schema(description = "版本号")
    private String version;

    @Schema(description = "状态：0-禁用，1-启用")
    private Boolean status;

}
