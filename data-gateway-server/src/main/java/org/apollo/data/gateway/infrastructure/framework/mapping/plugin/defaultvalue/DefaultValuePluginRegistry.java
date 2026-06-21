package org.apollo.data.gateway.infrastructure.framework.mapping.plugin.defaultvalue;

import org.apollo.data.gateway.infrastructure.framework.mapping.DefaultValueRule;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * <p>
 * 默认值插件注册表。
 * 根据 {@link DefaultValueRule} 的默认值来源选择对应插件实现。
 * </p>
 *
 * @author zhouxinlei
 * @version 1.0
 * @since 2026-06-14 11:08:15
 */
@Component
public class DefaultValuePluginRegistry {

    private final List<DefaultValuePlugin> plugins;

    /**
     * 创建包含静态默认值插件的注册表，主要用于单元测试或非 Spring 场景。
     */
    public DefaultValuePluginRegistry() {
        this(List.of(new StaticDefaultValuePlugin()));
    }

    /**
     * 创建默认值插件注册表。
     *
     * @param plugins Spring 注入的默认值插件列表；传入 null 时按空列表处理
     */
    @Autowired
    public DefaultValuePluginRegistry(List<DefaultValuePlugin> plugins) {
        this.plugins = plugins == null ? List.of() : List.copyOf(plugins);
    }

    /**
     * 查找支持指定默认值规则的插件。
     *
     * @param rule 默认值规则
     * @return 第一个声明支持该规则的插件
     * @throws IllegalArgumentException 当没有插件支持该规则时抛出
     */
    public DefaultValuePlugin find(DefaultValueRule rule) {
        return plugins.stream()
                .filter(plugin -> plugin.supports(rule))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("未找到默认值插件: " + rule.getType()));
    }
}
