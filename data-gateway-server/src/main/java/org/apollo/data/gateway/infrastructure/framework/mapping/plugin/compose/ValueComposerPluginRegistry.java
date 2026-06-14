package org.apollo.data.gateway.infrastructure.framework.mapping.plugin.compose;

import org.apollo.data.gateway.infrastructure.framework.mapping.ComposeRule;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 字段合成插件注册表。
 */
@Component
public class ValueComposerPluginRegistry {

    private final List<ValueComposerPlugin> plugins;

    public ValueComposerPluginRegistry() {
        this(List.of(new TemplateValueComposerPlugin()));
    }

    @Autowired
    public ValueComposerPluginRegistry(List<ValueComposerPlugin> plugins) {
        this.plugins = plugins == null ? List.of() : List.copyOf(plugins);
    }

    public ValueComposerPlugin find(ComposeRule rule) {
        return plugins.stream()
                .filter(plugin -> plugin.supports(rule))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("未找到字段合成插件: " + rule.getType()));
    }
}
