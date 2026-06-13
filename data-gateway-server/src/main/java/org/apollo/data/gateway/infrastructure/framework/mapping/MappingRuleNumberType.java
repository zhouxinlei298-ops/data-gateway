package org.apollo.data.gateway.infrastructure.framework.mapping;

import java.math.BigDecimal;
import java.util.Locale;

/**
 * 映射规则数字标准化目标类型。
 */
public enum MappingRuleNumberType {
    INTEGER("整数"),
    LONG("长整数"),
    DOUBLE("双精度小数"),
    BIG_DECIMAL("高精度小数"),
    DECIMAL("小数");

    private final String label;

    MappingRuleNumberType(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    public Object convert(String text) {
        return switch (this) {
            case INTEGER -> Integer.valueOf(text);
            case LONG -> Long.valueOf(text);
            case DOUBLE -> Double.valueOf(text);
            case BIG_DECIMAL, DECIMAL -> new BigDecimal(text);
        };
    }

    public static MappingRuleNumberType fromName(String name) {
        if (name == null || name.isBlank()) {
            return INTEGER;
        }
        String normalized = name.toUpperCase(Locale.ROOT);
        if ("INT".equals(normalized)) {
            return INTEGER;
        }
        return valueOf(normalized);
    }
}
