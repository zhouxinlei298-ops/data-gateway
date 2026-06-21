package org.apollo.data.gateway.infrastructure.framework.mapping;

import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * <p>
 * 字段扩展映射规则配置。
 * </p>
 *
 * @author zhouxinlei
 * @version 1.0
 * @since 2026-06-14 11:08:15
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
