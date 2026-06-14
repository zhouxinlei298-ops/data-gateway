package org.apollo.data.gateway.infrastructure.framework.mapping;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;

/**
 * 字段映射取值模式的能力矩阵。
 */
public record MappingModeCapability(boolean sourceValue,
                                    boolean staticValue,
                                    boolean valueMapping,
                                    boolean defaultRule,
                                    boolean conditionRule,
                                    boolean composeRule,
                                    boolean typeConversionRule) {

    public boolean supports(MappingRuleType ruleType) {
        return switch (ruleType) {
            case DEFAULT -> defaultRule;
            case CONDITION -> conditionRule;
            case COMPOSE -> composeRule;
            case TYPE_CONVERSION -> typeConversionRule;
        };
    }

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
