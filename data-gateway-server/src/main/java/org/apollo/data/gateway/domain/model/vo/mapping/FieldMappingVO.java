package org.apollo.data.gateway.domain.model.vo.mapping;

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
import java.time.LocalDateTime;

/**
 * <p>
 * 字段映射关系表VO对象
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
@Schema(description = "字段映射关系表VO对象")
public class FieldMappingVO implements Serializable {

    private static final long serialVersionUID = 4655350695543157701L;
    @Schema(description = "主键ID", example = "1")
    private Long id;

    @Schema(description = "租户ID")
    private String tenantId;

    @Schema(description = "所属映射规则ID", example = "1")
    private Long mappingId;

    @Schema(description = "源API请求字段定义ID")
    private Long sourceFieldId;

    @Schema(description = "目标API请求字段定义ID")
    private Long targetFieldId;

    @Schema(description = "字段映射取值模式：SOURCE_VALUE、STATIC_VALUE、VALUE_MAPPING、ADVANCED")
    private String mappingMode;

    @Schema(description = "固定值映射取值")
    private String staticValue;

    @Schema(description = "值映射规则ID")
    private Long valueMappingId;

    @Schema(description = "默认值规则ID")
    private Long defaultRuleId;

    @Schema(description = "条件映射规则ID")
    private Long conditionRuleId;

    @Schema(description = "字段合成规则ID")
    private Long composeRuleId;

    @Schema(description = "类型转换规则ID")
    private Long typeConversionRuleId;

    @Schema(description = "转换表达式（如：UPPER、TO_DATE等）")
    private String transformExpr;

    @Schema(description = "默认值")
    private String defaultValue;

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


}
