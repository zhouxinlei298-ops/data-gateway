package org.apollo.gateway.common.entity;

import io.swagger.v3.oas.annotations.media.Schema;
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
@Schema(description = "请求字段数据")
public class RequestFieldData implements Serializable {

    private static final long serialVersionUID = 6324855144373975510L;
    @Schema(description = "主键ID")
    private Long id;

    @Schema(description = "租户ID")
    private String tenantId;

    @Schema(description = "关联API ID")
    private Long apiId;

    @Schema(description = "关联API模型数据ID")
    private Long modelDataId;

    @Schema(description = "字段编码")
    private String fieldCode;

    @Schema(description = "字段名称")
    private String fieldName;

    @Schema(description = "字段类型：STRING、NUMBER、BOOLEAN、ARRAY、OBJECT等")
    private String fieldType;

    @Schema(description = "字段类型名称")
    private String fieldTypeName;

    @Schema(description = "字段路径（JSONPath格式）")
    private String fieldPath;

    @Schema(description = "参数位置：1-QUERY，2-PATH，3-BODY，4-FORM")
    private Integer location;

    @Schema(description = "参数位置名称")
    private String locationName;

    @Schema(description = "数据格式：date、date-time、email等")
    private String dataFormat;

    @Schema(description = "数据格式名称")
    private String dataFormatName;

    @Schema(description = "是否必填")
    private Boolean required;

    @Schema(description = "默认值")
    private String defaultValue;

    @Schema(description = "最大长度")
    private Integer maxLength;

    @Schema(description = "最小长度")
    private Integer minLength;

    @Schema(description = "最大值")
    private BigDecimal maximum;

    @Schema(description = "最小值")
    private BigDecimal minimum;

    @Schema(description = "枚举值（JSON数组）")
    private String enumValues;

    @Schema(description = "参数描述")
    private String description;

    @Schema(description = "版本号")
    private String version;

    @Schema(description = "状态：0-禁用，1-启用")
    private Boolean status;

}
