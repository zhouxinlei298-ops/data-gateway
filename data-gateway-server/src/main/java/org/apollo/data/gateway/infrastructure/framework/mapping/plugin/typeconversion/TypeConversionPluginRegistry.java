package org.apollo.data.gateway.infrastructure.framework.mapping.plugin.typeconversion;

import org.apollo.data.gateway.infrastructure.framework.mapping.TypeConversionRule;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 类型转换插件注册表。
 */
@Component
public class TypeConversionPluginRegistry {

    private final List<TypeConversionPlugin> plugins;

    public TypeConversionPluginRegistry() {
        this(List.of(
                new DateFormatTypeConversionPlugin(),
                new DecimalScaleTypeConversionPlugin(),
                new BooleanNormalizeTypeConversionPlugin(),
                new NumberNormalizeTypeConversionPlugin()));
    }

    @Autowired
    public TypeConversionPluginRegistry(List<TypeConversionPlugin> plugins) {
        this.plugins = plugins == null ? List.of() : List.copyOf(plugins);
    }

    public TypeConversionPlugin find(TypeConversionRule rule) {
        return plugins.stream()
                .filter(plugin -> plugin.supports(rule))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("未找到类型转换插件: " + rule.getType()));
    }
}
