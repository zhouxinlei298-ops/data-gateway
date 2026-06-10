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

    /**
     * 显式开启后，插件管线结果才会作为最终映射 body；默认保持 resolver-backed 兼容路径。
     */
    private Boolean pluginMappingEnabled;
    private List<String> sourceFieldPaths;
    private MappingConditionRule conditionRule;
    private DefaultValueRule defaultValueRule;
    private ComposeRule composeRule;
    private TypeConversionRule typeConversionRule;
}
