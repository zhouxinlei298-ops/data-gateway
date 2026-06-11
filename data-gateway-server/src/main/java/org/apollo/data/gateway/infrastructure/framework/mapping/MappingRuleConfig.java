package org.apollo.data.gateway.infrastructure.framework.mapping;

import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * 字段扩展映射规则配置。
 */
@Getter
@Setter
@Accessors(chain = true)
public class MappingRuleConfig {

    private MappingConditionRule conditionRule;
    private DefaultValueRule defaultValueRule;
    private ComposeRule composeRule;
    private TypeConversionRule typeConversionRule;
}
