package org.apollo.data.gateway.domain.model.vo.task;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;
import lombok.experimental.Accessors;

import java.io.Serializable;

/**
 * <p>
 * 任务字段映射导出VO对象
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
@Schema(description = "任务字段映射导出VO对象")
public class TaskFieldMappingExportVO implements Serializable {

    private static final long serialVersionUID = -9154029729435188175L;

    @Schema(description = "源字段路径")
    private String sourceFieldPath;

    @Schema(description = "目标字段路径")
    private String targetFieldPath;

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

    @Schema(description = "转换表达式/扩展映射规则JSON")
    private String transformExpr;
}
