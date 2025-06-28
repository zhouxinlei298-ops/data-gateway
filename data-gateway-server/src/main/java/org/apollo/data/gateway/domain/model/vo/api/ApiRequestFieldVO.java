package org.apollo.data.gateway.domain.model.vo.api;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalDateTimeDeserializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateTimeSerializer;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.*;
import lombok.experimental.Accessors;
import org.springframework.format.annotation.DateTimeFormat;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * <p>
 * API请求字段定义VO对象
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
@ApiModel(value = "ApiRequestFieldVO", description = "API请求字段定义VO对象")
public class ApiRequestFieldVO implements Serializable {

    private static final long serialVersionUID = 9121945059551225885L;
    @ApiModelProperty(value = "主键ID", example = "1")
    private Long id;

    @ApiModelProperty(value = "租户ID")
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

    @ApiModelProperty(value = "参数位置：1-QUERY，2-PATH，3-BODY，4-FORM")
    private Integer location;

    @ApiModelProperty("参数位置名称")
    private String locationName;

    @ApiModelProperty("数据格式：date、date-time、email等")
    private String dataFormat;

    @ApiModelProperty("数据格式名称")
    private String dataFormatName;

    @ApiModelProperty(value = "是否必填")
    private Boolean required;

    @ApiModelProperty(value = "是否必填名称")
    private String requiredName;

    @ApiModelProperty(value = "默认值")
    private String defaultValue;

    @ApiModelProperty(value = "最大长度", example = "1")
    private Integer maxLength;

    @ApiModelProperty(value = "最小长度", example = "1")
    private Integer minLength;

    @ApiModelProperty(value = "最大值", example = "1.00")
    private BigDecimal maximum;

    @ApiModelProperty(value = "最小值", example = "1.00")
    private BigDecimal minimum;

    @ApiModelProperty(value = "枚举值（JSON数组）")
    private String enumValues;

    @ApiModelProperty(value = "参数描述")
    private String description;

    @ApiModelProperty(value = "版本号")
    private String version;

    @ApiModelProperty(value = "状态：0-禁用，1-启用")
    private Boolean status;

    @ApiModelProperty("状态 0禁用,1启用")
    private String statusName;

    @ApiModelProperty(value = "创建人")
    private String createdBy;

    @ApiModelProperty(value = "创建时间")
    @JsonDeserialize(using = LocalDateTimeDeserializer.class)
    @JsonSerialize(using = LocalDateTimeSerializer.class)
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime createdAt;

    @ApiModelProperty(value = "更新人")
    private String updatedBy;

    @ApiModelProperty(value = "更新时间")
    @JsonDeserialize(using = LocalDateTimeDeserializer.class)
    @JsonSerialize(using = LocalDateTimeSerializer.class)
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime updatedAt;

    public String getStatusName() {
        return status ? "启用" : "禁用";
    }

    public String getRequiredName() {
        return required ? "是" : "否";
    }


}
