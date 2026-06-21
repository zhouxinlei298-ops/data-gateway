package org.apollo.data.gateway.infrastructure.framework.mapping.plugin.compose;

import org.apollo.data.gateway.infrastructure.framework.mapping.ComposeRule;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * <p>
 * 字段合成插件注册表。
 * 根据 {@link ComposeRule} 的合成方式选择对应插件实现。
 * </p>
 *
 * @author zhouxinlei
 * @version 1.0
 * @since 2026-06-14 11:08:15
 */
@Component
public class ValueComposerPluginRegistry {

    private final List<ValueComposerPlugin> plugins;

    /**
     * 创建包含模板合成插件的注册表，主要用于单元测试或非 Spring 场景。
     */
    public ValueComposerPluginRegistry() {
        this(List.of(new TemplateValueComposerPlugin()));
    }

    /**
     * 创建字段合成插件注册表。
     *
     * @param plugins Spring 注入的合成插件列表；传入 null 时按空列表处理
     */
    @Autowired
    public ValueComposerPluginRegistry(List<ValueComposerPlugin> plugins) {
        this.plugins = plugins == null ? List.of() : List.copyOf(plugins);
    }

    /**
     * 查找支持指定合成规则的插件。
     *
     * @param rule 合成规则
     * @return 第一个声明支持该规则的插件
     * @throws IllegalArgumentException 当没有插件支持该规则时抛出
     */
    public ValueComposerPlugin find(ComposeRule rule) {
        return plugins.stream()
                .filter(plugin -> plugin.supports(rule))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("未找到字段合成插件: " + rule.getType()));
    }
}
