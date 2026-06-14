package org.apollo.data.gateway.infrastructure.framework.mapping.plugin.condition;

import org.apollo.data.gateway.infrastructure.framework.mapping.MappingConditionRule;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 条件映射插件注册表。
 */
@Component
public class MappingConditionPluginRegistry {

    private final List<MappingConditionPlugin> plugins;

    public MappingConditionPluginRegistry() {
        this(List.of(new DefaultMappingConditionPlugin()));
    }

    @Autowired
    public MappingConditionPluginRegistry(List<MappingConditionPlugin> plugins) {
        this.plugins = plugins == null ? List.of() : List.copyOf(plugins);
    }

    public MappingConditionPlugin find(MappingConditionRule rule) {
        return plugins.stream()
                .filter(plugin -> plugin.supports(rule))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("未找到条件映射插件: " + rule.getOperator()));
    }
}
