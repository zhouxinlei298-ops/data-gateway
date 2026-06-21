package org.apollo.data.gateway.infrastructure.framework.mapping.plugin.typeconversion;

import org.apollo.data.gateway.infrastructure.framework.mapping.TypeConversionRule;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * <p>
 * 类型转换插件注册表。
 * 根据 {@link TypeConversionRule} 的转换类型选择对应插件实现。
 * </p>
 *
 * @author zhouxinlei
 * @version 1.0
 * @since 2026-06-14 11:08:15
 */
@Component
public class TypeConversionPluginRegistry {

    private final List<TypeConversionPlugin> plugins;

    /**
     * 创建包含内置类型转换插件的注册表，主要用于单元测试或非 Spring 场景。
     */
    public TypeConversionPluginRegistry() {
        this(List.of(
                new DateFormatTypeConversionPlugin(),
                new DecimalScaleTypeConversionPlugin(),
                new BooleanNormalizeTypeConversionPlugin(),
                new NumberNormalizeTypeConversionPlugin(),
                new StringLowerCaseTypeConversionPlugin()));
    }

    /**
     * 创建类型转换插件注册表。
     *
     * @param plugins Spring 注入的类型转换插件列表；传入 null 时按空列表处理
     */
    @Autowired
    public TypeConversionPluginRegistry(List<TypeConversionPlugin> plugins) {
        this.plugins = plugins == null ? List.of() : List.copyOf(plugins);
    }

    /**
     * 查找支持指定类型转换规则的插件。
     *
     * @param rule 类型转换规则
     * @return 第一个声明支持该规则的插件
     * @throws IllegalArgumentException 当没有插件支持该规则时抛出
     */
    public TypeConversionPlugin find(TypeConversionRule rule) {
        return plugins.stream()
                .filter(plugin -> plugin.supports(rule))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("未找到类型转换插件: " + rule.getType()));
    }
}
