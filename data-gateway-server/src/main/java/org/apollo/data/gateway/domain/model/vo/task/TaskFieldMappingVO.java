package org.apollo.data.gateway.domain.model.vo.task;

import io.swagger.v3.oas.annotations.media.Schema;



import lombok.*;
import lombok.experimental.Accessors;

import java.io.Serial;
import java.io.Serializable;

/**
 * description: 数据转换任务字段映射VO对象
 *
 * @author zhouxinlei
 * @since 2025-07-05 17:42:08
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Accessors(chain = true)
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = false)
@Schema(description = "数据转换任务字段映射VO对象")
public class TaskFieldMappingVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 3329703881264966817L;
    @Schema(description = "源API请求字段定义ID")
    private Long sourceFieldId;

    @Schema(description = "源API请求字段编码")
    private String sourceFieldCode;

    @Schema(description = "源API请求字段名称")
    private String sourceFieldName;

    @Schema(description = "目标API请求字段定义ID")
    private Long targetFieldId;

    @Schema(description = "目标API请求字段编码")
    private String targetFieldCode;

    @Schema(description = "目标API请求字段编码")
    private String targetFieldName;

    @Schema(description = "字段映射取值模式：SOURCE_VALUE、STATIC_VALUE、VALUE_MAPPING、ADVANCED")
    private String mappingMode;

    @Schema(description = "固定值映射取值")
    private String staticValue;

    @Schema(description = "值映射规则ID")
    private Long valueMappingId;

    @Schema(description = "转换表达式/扩展映射规则JSON")
    private String transformExpr;

    @Schema(description = "默认值规则ID")
    private Long defaultRuleId;

    @Schema(description = "条件映射规则ID")
    private Long conditionRuleId;

    @Schema(description = "字段合成规则ID")
    private Long composeRuleId;

    @Schema(description = "类型转换规则ID")
    private Long typeConversionRuleId;
}
