package org.apollo.data.gateway.domain.model.dto.mapping;

import io.swagger.v3.oas.annotations.media.Schema;



import lombok.*;
import lombok.experimental.Accessors;

import java.io.Serializable;

/**
 * <p>
 * 字段映射关系表更新对象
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
@Schema(description = "字段映射关系表更新对象")
public class FieldMappingUpdateDTO implements Serializable {

    private static final long serialVersionUID = 1437228982127826824L;
    @Schema(description = "主键ID", example = "1")
    private Long id;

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


}
