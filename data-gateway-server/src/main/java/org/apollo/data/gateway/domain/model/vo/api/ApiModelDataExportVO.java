package org.apollo.data.gateway.domain.model.vo.api;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.*;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * <p>
 * API模型数据导出VO对象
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
@ApiModel(value = "ApiModelDataExportVO", description = "API模型数据导出VO对象")
public class ApiModelDataExportVO implements Serializable {

    private static final long serialVersionUID = 3766242236302659106L;
    @ApiModelProperty(value = "主键ID", example = "1")
    private Long id;

    @ApiModelProperty(value = "API模型ID")
    private Long modelId;

    @ApiModelProperty(value = "标签")
    private String tags;

    @ApiModelProperty(value = "数据类型：request-请求参数，response-响应参数")
    private String dataType;

    @ApiModelProperty(value = "数据类型名称")
    private String dataTypeName;

    @ApiModelProperty(value = "字段编码")
    private String fieldCode;

    @ApiModelProperty(value = "字段名称")
    private String fieldName;

    @ApiModelProperty("字段类型：STRING、NUMBER、BOOLEAN、ARRAY、OBJECT等")
    private String fieldType;

    @ApiModelProperty("字段类型名称")
    private String fieldTypeName;

    @ApiModelProperty(value = "字段路径（JSONPath格式）")
    private String fieldPath;

    @ApiModelProperty(value = "默认值")
    private String defaultValue;

    @ApiModelProperty("数据格式：date、date-time、email等")
    private String dataFormat;

    @ApiModelProperty("数据格式名称")
    private String dataFormatName;

    @ApiModelProperty(value = "是否必填")
    private Boolean required;

    @ApiModelProperty(value = "是否必填名称")
    private String requiredName;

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
    private String version;

    @ApiModelProperty(value = "状态：1-启用，2-停用，3-已删除")
    private Boolean status;

}
