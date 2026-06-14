package org.apollo.data.gateway.infrastructure.framework.mapping.plugin.typeconversion;

import org.apollo.data.gateway.infrastructure.framework.enums.FieldTypeEnum;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingExecutionContext;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingFieldStep;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingRuleNumberType;
import org.apollo.data.gateway.infrastructure.framework.mapping.TypeConversionRule;
import org.apollo.data.gateway.infrastructure.framework.mapping.TypeConversionType;
import org.springframework.stereotype.Component;

/**
 * 数字标准化插件。
 */
@Component
public class NumberNormalizeTypeConversionPlugin extends AbstractTypeConversionPlugin {

    @Override
    public boolean supports(TypeConversionRule rule) {
        return rule != null && rule.getType() == TypeConversionType.NUMBER_NORMALIZE;
    }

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
        if (FieldTypeEnum.BIG_DECIMAL.getCode().equals(step.getTargetTypeCode())
                || FieldTypeEnum.ARRAY_BIG_DECIMAL.getCode().equals(step.getTargetTypeCode())) {
            return MappingRuleNumberType.BIG_DECIMAL;
        }
        return MappingRuleNumberType.INTEGER;
    }
}
