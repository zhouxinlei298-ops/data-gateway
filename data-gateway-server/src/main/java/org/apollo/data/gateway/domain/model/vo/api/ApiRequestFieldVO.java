package org.apollo.data.gateway.domain.model.vo.api;

import io.swagger.v3.oas.annotations.media.Schema;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalDateTimeDeserializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateTimeSerializer;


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
@Schema(description = "API请求字段定义VO对象")
public class ApiRequestFieldVO implements Serializable {

    private static final long serialVersionUID = 8671817625489130831L;
    @Schema(description = "主键ID", example = "1")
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

    @Schema(description = "是否必填名称")
    private String requiredName;

    @Schema(description = "默认值")
    private String defaultValue;

    @Schema(description = "最大长度", example = "1")
    private Integer maxLength;

    @Schema(description = "最小长度", example = "1")
    private Integer minLength;

    @Schema(description = "最大值", example = "1.00")
    private BigDecimal maximum;

    @Schema(description = "最小值", example = "1.00")
    private BigDecimal minimum;

    @Schema(description = "枚举值（JSON数组）")
    private String enumValues;

    @Schema(description = "参数描述")
    private String description;

    @Schema(description = "值映射规则ID")
    private Long valueMappingId;

    @Schema(description = "版本号")
    private String version;

    @Schema(description = "状态：0-禁用，1-启用")
    private Boolean status;

    @Schema(description = "状态 0禁用,1启用")
    private String statusName;

    @Schema(description = "创建人")
    private String createdBy;

    @Schema(description = "创建时间")
    @JsonDeserialize(using = LocalDateTimeDeserializer.class)
    @JsonSerialize(using = LocalDateTimeSerializer.class)
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime createdAt;

    @Schema(description = "更新人")
    private String updatedBy;

    @Schema(description = "更新时间")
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
