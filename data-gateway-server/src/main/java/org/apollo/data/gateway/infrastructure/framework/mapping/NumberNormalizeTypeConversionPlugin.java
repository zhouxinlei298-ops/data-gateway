package org.apollo.data.gateway.infrastructure.framework.mapping;

import org.apollo.data.gateway.infrastructure.framework.enums.FieldTypeEnum;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Locale;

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
        String numberType = resolveNumberType(step).toUpperCase(Locale.ROOT);
        String text = String.valueOf(value).trim();
        return switch (numberType) {
            case "INTEGER", "INT" -> Integer.valueOf(text);
            case "LONG" -> Long.valueOf(text);
            case "DOUBLE" -> Double.valueOf(text);
            case "BIG_DECIMAL", "DECIMAL" -> new BigDecimal(text);
            default -> throw new IllegalArgumentException("不支持的数字转换类型: " + numberType);
        };
    }

    private String resolveNumberType(MappingFieldStep step) {
        TypeConversionRule rule = step.getTypeConversionRule();
        if (rule.getNumberType() != null && !rule.getNumberType().isBlank()) {
            return rule.getNumberType();
        }
        if (FieldTypeEnum.BIG_DECIMAL.getCode().equals(step.getTargetTypeCode())
                || FieldTypeEnum.ARRAY_BIG_DECIMAL.getCode().equals(step.getTargetTypeCode())) {
            return "BIG_DECIMAL";
        }
        return "INTEGER";
    }
}
