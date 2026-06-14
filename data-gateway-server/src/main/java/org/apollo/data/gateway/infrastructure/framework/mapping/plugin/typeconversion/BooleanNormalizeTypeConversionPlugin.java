package org.apollo.data.gateway.infrastructure.framework.mapping.plugin.typeconversion;

import org.apollo.data.gateway.infrastructure.framework.mapping.MappingExecutionContext;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingFieldStep;
import org.apollo.data.gateway.infrastructure.framework.mapping.TypeConversionRule;
import org.apollo.data.gateway.infrastructure.framework.mapping.TypeConversionType;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Locale;

/**
 * 布尔值标准化插件。
 */
@Component
public class BooleanNormalizeTypeConversionPlugin extends AbstractTypeConversionPlugin {

    private static final List<String> DEFAULT_TRUE_VALUES = List.of("true", "1", "y", "yes", "是");
    private static final List<String> DEFAULT_FALSE_VALUES = List.of("false", "0", "n", "no", "否");

    @Override
    public boolean supports(TypeConversionRule rule) {
        return rule != null && rule.getType() == TypeConversionType.BOOLEAN_NORMALIZE;
    }

    @Override
    protected Object convertSingle(Object value, MappingExecutionContext context, MappingFieldStep step) {
        if (value == null) {
            return null;
        }
        if (value instanceof Boolean bool) {
            return bool;
        }
        TypeConversionRule rule = step.getTypeConversionRule();
        String normalized = String.valueOf(value).trim().toLowerCase(Locale.ROOT);
        if (matches(normalized, rule.getTrueValues(), DEFAULT_TRUE_VALUES)) {
            return Boolean.TRUE;
        }
        if (matches(normalized, rule.getFalseValues(), DEFAULT_FALSE_VALUES)) {
            return Boolean.FALSE;
        }
        throw new IllegalArgumentException("无法转换布尔值: " + value);
    }

    private boolean matches(String value, List<String> configuredValues, List<String> defaultValues) {
        List<String> candidates = configuredValues == null || configuredValues.isEmpty()
                ? defaultValues
                : configuredValues;
        return candidates.stream()
                .map(candidate -> candidate.trim().toLowerCase(Locale.ROOT))
                .anyMatch(value::equals);
    }
}
