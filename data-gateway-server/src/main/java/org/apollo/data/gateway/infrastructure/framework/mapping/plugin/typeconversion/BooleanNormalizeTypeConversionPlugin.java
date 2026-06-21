package org.apollo.data.gateway.infrastructure.framework.mapping.plugin.typeconversion;

import org.apollo.data.gateway.infrastructure.framework.mapping.MappingExecutionContext;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingFieldStep;
import org.apollo.data.gateway.infrastructure.framework.mapping.TypeConversionRule;
import org.apollo.data.gateway.infrastructure.framework.mapping.TypeConversionType;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Locale;

/**
 * <p>
 * 布尔值标准化插件。
 * </p>
 *
 * @author zhouxinlei
 * @version 1.0
 * @since 2026-06-14 11:08:15
 */
@Component
public class BooleanNormalizeTypeConversionPlugin extends AbstractTypeConversionPlugin {

    private static final List<String> DEFAULT_TRUE_VALUES = List.of("true", "1", "y", "yes", "是");
    private static final List<String> DEFAULT_FALSE_VALUES = List.of("false", "0", "n", "no", "否");

    /**
     * 判断该插件是否支持指定类型转换规则。
     *
     * @param rule 类型转换规则
     * @return 转换类型为 BOOLEAN_NORMALIZE 时返回 true
     */
    @Override
    public boolean supports(TypeConversionRule rule) {
        return rule != null && rule.getType() == TypeConversionType.BOOLEAN_NORMALIZE;
    }

    /**
     * 将单个源值标准化为 Boolean。
     *
     * @param value   单个源值
     * @param context 当前映射执行上下文
     * @param step    当前目标字段的编译后映射步骤
     * @return 标准化后的 Boolean 或 null
     * @throws IllegalArgumentException 当源值不在真值或假值集合中时抛出
     */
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
