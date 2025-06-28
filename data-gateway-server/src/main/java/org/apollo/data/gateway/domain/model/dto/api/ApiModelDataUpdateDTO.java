package org.apollo.data.gateway.domain.model.dto.api;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.*;
import lombok.experimental.Accessors;

import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * <p>
 * API模型数据更新对象
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Accessors(chain = true)
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = false)
@ApiModel(value = "ApiModelDataUpdateDTO", description = "API模型数据更新对象")
public class ApiModelDataUpdateDTO implements Serializable {

    private static final long serialVersionUID = 3440285540666304018L;
    @ApiModelProperty(value = "主键ID", example = "1")
    @NotNull(message = "主键ID不能为空")
    private Long id;

    @ApiModelProperty(value = "API模型ID")
    @NotNull(message = "API模型不能为空")
    private Long modelId;

    @ApiModelProperty(value = "标签")
    private String tags;

    @ApiModelProperty(value = "数据类型：request-请求参数，response-响应参数")
    @NotEmpty(message = "数据类型不能为空")
    private String dataType;

    @ApiModelProperty(value = "字段编码")
    @NotEmpty(message = "字段编码不能为空")
    private String fieldCode;

    @ApiModelProperty(value = "字段名称")
    @NotEmpty(message = "字段名称不能为空")
    private String fieldName;

    @ApiModelProperty(value = "字段类型：STRING、NUMBER、BOOLEAN、ARRAY、OBJECT等")
    @NotEmpty(message = "字段类型不能为空")
    private String fieldType;

    @ApiModelProperty(value = "字段路径（JSONPath格式）")
    @NotEmpty(message = "字段路径不能为空")
    private String fieldPath;

    @ApiModelProperty(value = "默认值")
    private String defaultValue;

    @ApiModelProperty(value = "数据格式：date、date-time、email等")
    private String dataFormat;

    @ApiModelProperty(value = "是否必填")
    @NotNull(message = "是否必填不能为空")
    private Boolean required;

    @ApiModelProperty(value = "最小值", example = "1.00")
    private BigDecimal minimum;

    @ApiModelProperty(value = "最小长度", example = "1")
    private Integer minLength;

    @ApiModelProperty(value = "最大值", example = "1.00")
    private BigDecimal maximum;

    @ApiModelProperty(value = "最大长度", example = "1")
    private Integer maxLength;

    @ApiModelProperty(value = "枚举值（JSON数组）")
    private String enumValues;

    @ApiModelProperty(value = "版本号")
    @NotEmpty(message = "版本号不能为空")
    private String version;

    @ApiModelProperty(value = "状态：1-启用，2-停用，3-已删除")
    @NotNull(message = "状态不能为空")
    private Boolean status;
}
