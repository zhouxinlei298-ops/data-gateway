package org.apollo.data.gateway.infrastructure.framework.mapping;

import java.math.RoundingMode;

/**
 * 映射规则小数舍入模式。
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

    public String label() {
        return label;
    }

    public RoundingMode roundingMode() {
        return roundingMode;
    }

    public static MappingRuleRoundingMode fromName(String name) {
        return name == null || name.isBlank() ? HALF_UP : valueOf(name);
    }
}
