package org.apollo.data.gateway.infrastructure.framework.mapping;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;

/**
 * <p>
 * 字段映射取值模式的能力矩阵。
 * </p>
 *
 * @author zhouxinlei
 * @version 1.0
 * @since 2026-06-14 11:08:15
 */
public record MappingModeCapability(boolean sourceValue,
                                    boolean staticValue,
                                    boolean valueMapping,
                                    boolean defaultRule,
                                    boolean conditionRule,
                                    boolean composeRule,
                                    boolean typeConversionRule) {

    /**
     * 判断当前映射模式是否支持指定规则类型。
     *
     * @param ruleType 规则类型
     * @return 当前模式支持该规则类型时返回 true
     */
    public boolean supports(MappingRuleType ruleType) {
        return switch (ruleType) {
            case DEFAULT -> defaultRule;
            case CONDITION -> conditionRule;
            case COMPOSE -> composeRule;
            case TYPE_CONVERSION -> typeConversionRule;
        };
    }

    /**
     * 获取当前映射模式支持的规则类型集合。
     *
     * @return 不可变规则类型集合
     */
    public Set<MappingRuleType> supportedRuleTypes() {
        EnumSet<MappingRuleType> ruleTypes = EnumSet.noneOf(MappingRuleType.class);
        for (MappingRuleType ruleType : MappingRuleType.values()) {
            if (supports(ruleType)) {
                ruleTypes.add(ruleType);
            }
        }
        return Collections.unmodifiableSet(ruleTypes);
    }
}
