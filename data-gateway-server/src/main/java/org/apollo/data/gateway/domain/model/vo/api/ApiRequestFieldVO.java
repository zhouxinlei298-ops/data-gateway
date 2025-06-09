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

    private static final long serialVersionUID = -1104177751371404443L;
    @ApiModelProperty(value = "主键ID", example = "1")
    private Long id;

    @ApiModelProperty(value = "租户ID")
    private String tenantId;

    @ApiModelProperty(value = "关联API ID", example = "1")
    private Long apiId;

    @ApiModelProperty(value = "关联响应结构ID", example = "1")
    private Long schemaId;

    @ApiModelProperty(value = "参数编码")
    private String paramCode;

    @ApiModelProperty(value = "参数名称")
    private String paramName;

    @ApiModelProperty(value = "参数路径（JSONPath格式）")
    private String paramPath;

    @ApiModelProperty(value = "参数位置：1-QUERY，2-PATH，3-BODY，4-FORM")
    private Integer location;

    @ApiModelProperty(value = "参数类型：STRING、NUMBER、BOOLEAN、ARRAY、OBJECT等")
    private String paramType;

    @ApiModelProperty(value = "数据格式：date、date-time、email等")
    private String dataFormat;

    @ApiModelProperty(value = "是否必填")
    private Boolean required;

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

    @ApiModelProperty(value = "示例值")
    private String example;

    @ApiModelProperty(value = "参数版本")
    private String version;

    @ApiModelProperty(value = "状态：0-禁用，1-启用")
    private Boolean status;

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


}
