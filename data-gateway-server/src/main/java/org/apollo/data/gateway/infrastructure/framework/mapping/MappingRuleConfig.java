package org.apollo.data.gateway.infrastructure.framework.mapping;

import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

import java.util.List;

/**
 * 字段扩展映射规则配置。
 */
@Getter
@Setter
@Accessors(chain = true)
public class MappingRuleConfig {

    private List<String> sourceFieldPaths;
    private MappingConditionRule conditionRule;
    private DefaultValueRule defaultValueRule;
    private ComposeRule composeRule;
    private TypeConversionRule typeConversionRule;
}
