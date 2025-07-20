package org.apollo.gateway.common.entity;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * <p>
 * 请求字段数据
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Getter
@Setter
@Accessors(chain = true)
@ApiModel(value = "RequestFieldData对象", description = "请求字段数据")
public class RequestFieldData implements Serializable {

    private static final long serialVersionUID = 6324855144373975510L;
    @ApiModelProperty("主键ID")
    private Long id;

    @ApiModelProperty("租户ID")
    private String tenantId;

    @ApiModelProperty("关联API ID")
    private Long apiId;

    @ApiModelProperty("关联API模型数据ID")
    private Long modelDataId;

    @ApiModelProperty("字段编码")
    private String fieldCode;

    @ApiModelProperty("字段名称")
    private String fieldName;

    @ApiModelProperty("字段类型：STRING、NUMBER、BOOLEAN、ARRAY、OBJECT等")
    private String fieldType;

    @ApiModelProperty("字段类型名称")
    private String fieldTypeName;

    @ApiModelProperty("字段路径（JSONPath格式）")
    private String fieldPath;

    @ApiModelProperty("参数位置：1-QUERY，2-PATH，3-BODY，4-FORM")
    private Integer location;

    @ApiModelProperty("参数位置名称")
    private String locationName;

    @ApiModelProperty("数据格式：date、date-time、email等")
    private String dataFormat;

    @ApiModelProperty("数据格式名称")
    private String dataFormatName;

    @ApiModelProperty("是否必填")
    private Boolean required;

    @ApiModelProperty("默认值")
    private String defaultValue;

    @ApiModelProperty("最大长度")
    private Integer maxLength;

    @ApiModelProperty("最小长度")
    private Integer minLength;

    @ApiModelProperty("最大值")
    private BigDecimal maximum;

    @ApiModelProperty("最小值")
    private BigDecimal minimum;

    @ApiModelProperty("枚举值（JSON数组）")
    private String enumValues;

    @ApiModelProperty("参数描述")
    private String description;

    @ApiModelProperty("版本号")
    private String version;

    @ApiModelProperty("状态：0-禁用，1-启用")
    private Boolean status;

}
