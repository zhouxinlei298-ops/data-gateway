package org.apollo.data.gateway.infrastructure.framework.mapping.plugin.defaultvalue;

import org.apollo.data.gateway.infrastructure.framework.mapping.DefaultValueRule;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 默认值插件注册表。
 */
@Component
public class DefaultValuePluginRegistry {

    private final List<DefaultValuePlugin> plugins;

    public DefaultValuePluginRegistry() {
        this(List.of(new StaticDefaultValuePlugin()));
    }

    @Autowired
    public DefaultValuePluginRegistry(List<DefaultValuePlugin> plugins) {
        this.plugins = plugins == null ? List.of() : List.copyOf(plugins);
    }

    public DefaultValuePlugin find(DefaultValueRule rule) {
        return plugins.stream()
                .filter(plugin -> plugin.supports(rule))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("未找到默认值插件: " + rule.getType()));
    }
}
