package org.apollo.data.gateway.infrastructure.entity.mapping;

import io.swagger.v3.oas.annotations.media.Schema;

import com.baomidou.mybatisplus.annotation.*;


import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;
import org.apollo.data.gateway.infrastructure.entity.api.ApiRequestField;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.Map;

/**
 * <p>
 * 字段映射关系表
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Getter
@Setter
@Accessors(chain = true)
@TableName(value = "sys_field_mapping")
@Schema(description = "字段映射关系表")
public class FieldMapping implements Serializable {

    private static final long serialVersionUID = 1585764754457535501L;
    @Schema(description = "主键ID")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    @Schema(description = "租户ID")
    @TableField(value = "tenant_id", fill = FieldFill.INSERT)
    private String tenantId;

    @Schema(description = "所属映射规则ID")
    @TableField("mapping_id")
    private Long mappingId;

    @Schema(description = "源API请求字段定义ID")
    @TableField("source_field_id")
    private Long sourceFieldId;

    @Schema(description = "源API请求字段定义对象")
    @TableField(exist = false)
    private ApiRequestField sourceField;

    @Schema(description = "目标API请求字段定义ID")
    @TableField("target_field_id")
    private Long targetFieldId;

    @Schema(description = "目标API请求字段定义对象")
    @TableField(exist = false)
    private ApiRequestField targetField;

    @Schema(description = "字段映射取值模式：SOURCE_VALUE、STATIC_VALUE、VALUE_MAPPING、ADVANCED")
    @TableField("mapping_mode")
    private String mappingMode;

    @Schema(description = "固定值映射取值")
    @TableField("static_value")
    private String staticValue;

    @Schema(description = "值映射规则ID")
    @TableField("value_mapping_id")
    private Long valueMappingId;

    @Schema(description = "值映射规则（sourceValue → targetValue）")
    @TableField(exist = false)
    private Map<String, String> valueMapping;

    @Schema(description = "默认值规则ID")
    @TableField("default_rule_id")
    private Long defaultRuleId;

    @Schema(description = "默认值规则对象")
    @TableField(exist = false)
    private MappingRule defaultRule;

    @Schema(description = "条件映射规则ID")
    @TableField("condition_rule_id")
    private Long conditionRuleId;

    @Schema(description = "条件映射规则对象")
    @TableField(exist = false)
    private MappingRule conditionRule;

    @Schema(description = "字段合成规则ID")
    @TableField("compose_rule_id")
    private Long composeRuleId;

    @Schema(description = "字段合成规则对象")
    @TableField(exist = false)
    private MappingRule composeRule;

    @Schema(description = "类型转换规则ID")
    @TableField("type_conversion_rule_id")
    private Long typeConversionRuleId;

    @Schema(description = "类型转换规则对象")
    @TableField(exist = false)
    private MappingRule typeConversionRule;

    @Schema(description = "转换表达式/扩展映射规则JSON")
    @TableField("transform_expr")
    private String transformExpr;

    @Schema(description = "创建人")
    @TableField(value = "created_by", fill = FieldFill.INSERT)
    private String createdBy;

    @Schema(description = "创建时间")
    @TableField(value = "created_at", fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @Schema(description = "更新人")
    @TableField(value = "updated_by", fill = FieldFill.INSERT_UPDATE)
    private String updatedBy;

    @Schema(description = "更新时间")
    @TableField(value = "updated_at", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
