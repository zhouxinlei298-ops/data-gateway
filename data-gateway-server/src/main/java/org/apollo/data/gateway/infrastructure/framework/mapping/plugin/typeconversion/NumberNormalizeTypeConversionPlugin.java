package org.apollo.data.gateway.infrastructure.framework.mapping.plugin.typeconversion;

import org.apollo.data.gateway.infrastructure.framework.enums.FieldTypeEnum;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingExecutionContext;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingFieldStep;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingRuleNumberType;
import org.apollo.data.gateway.infrastructure.framework.mapping.TypeConversionRule;
import org.apollo.data.gateway.infrastructure.framework.mapping.TypeConversionType;
import org.springframework.stereotype.Component;

/**
 * <p>
 * 数字标准化插件。
 * </p>
 * @author zhouxinlei
 * @since 2026-06-14 11:08:15
 * @version 1.0
 */
@Component
public class NumberNormalizeTypeConversionPlugin extends AbstractTypeConversionPlugin {

    /**
     * 判断该插件是否支持指定类型转换规则。
     *
     * @param rule 类型转换规则
     * @return 转换类型为 NUMBER_NORMALIZE 时返回 true
     */
    @Override
    public boolean supports(TypeConversionRule rule) {
        return rule != null && rule.getType() == TypeConversionType.NUMBER_NORMALIZE;
    }

    /**
     * 将单个源值转换为规则指定或目标字段推导出的数字类型。
     *
     * @param value   单个源值
     * @param context 当前映射执行上下文
     * @param step    当前目标字段的编译后映射步骤
     * @return 转换后的数字值或 null
     */
    @Override
    protected Object convertSingle(Object value, MappingExecutionContext context, MappingFieldStep step) {
        if (value == null) {
            return null;
        }
        return resolveNumberType(step).convert(String.valueOf(value).trim());
    }

    private MappingRuleNumberType resolveNumberType(MappingFieldStep step) {
        TypeConversionRule rule = step.getTypeConversionRule();
        if (rule.getNumberType() != null && !rule.getNumberType().isBlank()) {
            return MappingRuleNumberType.fromName(rule.getNumberType());
        }
        if (FieldTypeEnum.BIG_DECIMAL.getCode().equals(step.getTargetFieldType())
                || FieldTypeEnum.ARRAY_BIG_DECIMAL.getCode().equals(step.getTargetFieldType())) {
            return MappingRuleNumberType.BIG_DECIMAL;
        }
        return MappingRuleNumberType.INTEGER;
    }
}
