package org.apollo.data.gateway.domain.model.dto.application;

import io.swagger.v3.oas.annotations.media.Schema;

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


import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.ToString;
import lombok.experimental.Accessors;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

/**
 * <p>
 * 应用环境变量保存对象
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
@Schema(description = "应用环境变量保存对象")
public class EnvironmentVariableSaveDTO implements Serializable {

    private static final long serialVersionUID = 271630216927039896L;
    @Schema(description = "主键ID", example = "1")
    private Long id;

    @Schema(description = "所属应用ID")
    @NotEmpty(message = "所属应用ID不能为空")
    private String appId;

    @Schema(description = "所属应用类型")
    private String appType;

    @Schema(description = "所属应用名称")
    private String appName;

    @Schema(description = "变量键名")
    @NotEmpty(message = "变量键名不能为空")
    private String variableKey;

    @Schema(description = "变量名称")
    @NotEmpty(message = "变量名称不能为空")
    private String variableName;

    @Schema(description = "变量固定值（可选）")
    private String variableValue;

    @Schema(description = "值类型：1-固定值，2-动态生成，3-用户传入")
    @NotNull(message = "值类型不能为空")
    private Integer valueType;

    @Schema(description = "动态生成表达式")
    private String generatorExpr;

    @Schema(description = "是否必填")
    @NotNull(message = "是否必填不能为空")
    private Boolean required;

    @Schema(description = "描述")
    private String description;

    @Schema(description = "版本号")
    private String version;

    @Schema(description = "状态：0-禁用，1-启用")
    @NotNull(message = "状态不能为空")
    private Boolean status;

}
