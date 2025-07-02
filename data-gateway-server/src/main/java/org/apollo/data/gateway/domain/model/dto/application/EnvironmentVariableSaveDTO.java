package org.apollo.data.gateway.domain.model.dto.application;

import java.io.Serializable;
import java.time.LocalDateTime;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalDateDeserializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateSerializer;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalDateTimeDeserializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateTimeSerializer;
import com.fasterxml.jackson.annotation.JsonFormat;
import org.springframework.format.annotation.DateTimeFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.ToString;
import lombok.experimental.Accessors;

import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;

/**
 * <p>
 * API请求头定义保存对象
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
@ApiModel(value = "EnvironmentVariableSaveDTO", description = "API请求头定义保存对象")
public class EnvironmentVariableSaveDTO implements Serializable {

    private static final long serialVersionUID = 271630216927039896L;
    @ApiModelProperty(value = "主键ID", example = "1")
    private Long id;

    @ApiModelProperty(value = "所属应用ID")
    @NotEmpty(message = "所属应用ID不能为空")
    private String appId;

    @ApiModelProperty(value = "所属应用类型")
    private String appType;

    @ApiModelProperty(value = "所属应用名称")
    private String appName;

    @ApiModelProperty(value = "变量键名")
    @NotEmpty(message = "变量键名不能为空")
    private String variableKey;

    @ApiModelProperty(value = "变量名称")
    @NotEmpty(message = "变量名称不能为空")
    private String variableName;

    @ApiModelProperty(value = "变量固定值（可选）")
    private String variableValue;

    @ApiModelProperty(value = "值类型：1-固定值，2-动态生成，3-用户传入")
    @NotNull(message = "值类型不能为空")
    private Integer valueType;

    @ApiModelProperty(value = "动态生成表达式")
    private String generatorExpr;

    @ApiModelProperty(value = "是否必填")
    @NotNull(message = "是否必填不能为空")
    private Boolean required;

    @ApiModelProperty(value = "描述")
    private String description;

    @ApiModelProperty(value = "版本号")
    private String version;

    @ApiModelProperty(value = "状态：0-禁用，1-启用")
    @NotNull(message = "状态不能为空")
    private Boolean status;

}
