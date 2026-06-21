package org.apollo.data.gateway.infrastructure.framework.mapping;

import java.math.BigDecimal;
import java.util.Locale;

/**
 * <p>
 * 映射规则数字标准化目标类型。
 * </p>
 *
 * @author zhouxinlei
 * @version 1.0
 * @since 2026-06-14 11:08:15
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

    /**
     * 按名称解析数字类型。
     *
     * @param name 数字类型名称，兼容 {@code INT}
     * @return 解析后的数字类型；空值默认返回 {@link #INTEGER}
     */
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

    /**
     * 获取前端展示标签。
     *
     * @return 数字类型中文标签
     */
    public String label() {
        return label;
    }

    /**
     * 将文本值转换为当前数字类型。
     *
     * @param text 待转换的数字文本
     * @return 转换后的数字对象
     * @throws NumberFormatException 当文本不是合法数字时抛出
     */
    public Object convert(String text) {
        return switch (this) {
            case INTEGER -> Integer.valueOf(text);
            case LONG -> Long.valueOf(text);
            case DOUBLE -> Double.valueOf(text);
            case BIG_DECIMAL, DECIMAL -> new BigDecimal(text);
        };
    }
}
