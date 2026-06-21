package org.apollo.data.gateway.infrastructure.framework.mapping.plugin.condition;

import org.apollo.data.gateway.infrastructure.framework.mapping.MappingConditionRule;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * <p>
 * 条件映射插件注册表。
 * 根据 {@link MappingConditionRule} 的操作符选择可以执行该条件的插件实现。
 * </p>
 *
 * @author zhouxinlei
 * @version 1.0
 * @since 2026-06-14 11:08:15
 */
@Component
public class MappingConditionPluginRegistry {

    private final List<MappingConditionPlugin> plugins;

    /**
     * 创建包含内置条件插件的注册表，主要用于单元测试或非 Spring 场景。
     */
    public MappingConditionPluginRegistry() {
        this(List.of(new DefaultMappingConditionPlugin()));
    }

    /**
     * 创建条件插件注册表。
     *
     * @param plugins Spring 注入的条件插件列表；传入 null 时按空列表处理
     */
    @Autowired
    public MappingConditionPluginRegistry(List<MappingConditionPlugin> plugins) {
        this.plugins = plugins == null ? List.of() : List.copyOf(plugins);
    }

    /**
     * 查找支持指定条件规则的插件。
     *
     * @param rule 条件规则
     * @return 第一个声明支持该规则的插件
     * @throws IllegalArgumentException 当没有插件支持该规则时抛出
     */
    public MappingConditionPlugin find(MappingConditionRule rule) {
        return plugins.stream()
                .filter(plugin -> plugin.supports(rule))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("未找到条件映射插件: " + rule.getOperator()));
    }
}
