package org.apollo.data.gateway.infrastructure.framework.mapping.plugin.typeconversion;

import org.apollo.data.gateway.infrastructure.framework.mapping.MappingExecutionContext;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingFieldStep;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingRuleRoundingMode;
import org.apollo.data.gateway.infrastructure.framework.mapping.TypeConversionRule;
import org.apollo.data.gateway.infrastructure.framework.mapping.TypeConversionType;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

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
        return new BigDecimal(String.valueOf(value))
                .setScale(scale, MappingRuleRoundingMode.fromName(rule.getRoundingMode()).roundingMode());
    }
}
