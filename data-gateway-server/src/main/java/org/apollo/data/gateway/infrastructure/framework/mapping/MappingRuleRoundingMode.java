package org.apollo.data.gateway.infrastructure.framework.mapping;

import java.math.RoundingMode;

/**
 * <p>
 * 映射规则小数舍入模式。
 * </p>
 *
 * @author zhouxinlei
 * @version 1.0
 * @since 2026-06-14 11:08:15
 */
public enum MappingRuleRoundingMode {
    HALF_UP("四舍五入", RoundingMode.HALF_UP),
    DOWN("直接截断", RoundingMode.DOWN),
    UP("向上进位", RoundingMode.UP);

    private final String label;
    private final RoundingMode roundingMode;

    MappingRuleRoundingMode(String label, RoundingMode roundingMode) {
        this.label = label;
        this.roundingMode = roundingMode;
    }

    /**
     * 按名称解析舍入模式。
     *
     * @param name 舍入模式名称
     * @return 解析后的舍入模式；空值默认返回 {@link #HALF_UP}
     */
    public static MappingRuleRoundingMode fromName(String name) {
        return name == null || name.isBlank() ? HALF_UP : valueOf(name);
    }

    /**
     * 获取前端展示标签。
     *
     * @return 舍入模式中文标签
     */
    public String label() {
        return label;
    }

    /**
     * 获取 Java 标准库舍入模式。
     *
     * @return 对应的 {@link RoundingMode}
     */
    public RoundingMode roundingMode() {
        return roundingMode;
    }
}
