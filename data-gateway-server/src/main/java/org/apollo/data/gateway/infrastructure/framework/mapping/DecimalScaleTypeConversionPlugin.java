package org.apollo.data.gateway.infrastructure.framework.mapping;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * 小数精度转换插件。
 */
@Component
public class DecimalScaleTypeConversionPlugin extends AbstractTypeConversionPlugin {

    @Override
    public boolean supports(TypeConversionRule rule) {
        return rule != null && rule.getType() == TypeConversionType.DECIMAL_SCALE;
    }

    @Override
    protected Object convertSingle(Object value, MappingExecutionContext context, MappingFieldStep step) {
        if (value == null) {
            return null;
        }
        TypeConversionRule rule = step.getTypeConversionRule();
        int scale = rule.getScale() == null ? 2 : rule.getScale();
        RoundingMode roundingMode = rule.getRoundingMode() == null
                ? RoundingMode.HALF_UP
                : RoundingMode.valueOf(rule.getRoundingMode());
        return new BigDecimal(String.valueOf(value)).setScale(scale, roundingMode);
    }
}
