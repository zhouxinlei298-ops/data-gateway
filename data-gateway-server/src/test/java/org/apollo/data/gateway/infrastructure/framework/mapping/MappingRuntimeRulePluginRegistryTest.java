package org.apollo.data.gateway.infrastructure.framework.mapping;

import org.apollo.data.gateway.infrastructure.framework.mapping.plugin.compose.TemplateValueComposerPlugin;
import org.apollo.data.gateway.infrastructure.framework.mapping.plugin.compose.ValueComposerPluginRegistry;
import org.apollo.data.gateway.infrastructure.framework.mapping.plugin.condition.DefaultMappingConditionPlugin;
import org.apollo.data.gateway.infrastructure.framework.mapping.plugin.condition.MappingConditionPluginRegistry;
import org.apollo.data.gateway.infrastructure.framework.mapping.plugin.defaultvalue.DefaultValuePluginRegistry;
import org.apollo.data.gateway.infrastructure.framework.mapping.plugin.defaultvalue.StaticDefaultValuePlugin;
import org.apollo.data.gateway.infrastructure.framework.mapping.plugin.typeconversion.BooleanNormalizeTypeConversionPlugin;
import org.apollo.data.gateway.infrastructure.framework.mapping.plugin.typeconversion.TypeConversionPluginRegistry;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MappingRuntimeRulePluginRegistryTest {

    @Test
    void conditionRegistryFindsSupportedPlugin() {
        MappingConditionPluginRegistry registry = new MappingConditionPluginRegistry(
                List.of(new DefaultMappingConditionPlugin()));

        assertThat(registry.find(MappingConditionRule.builder()
                .operator(MappingConditionOperator.EQ)
                .build()))
                .isInstanceOf(DefaultMappingConditionPlugin.class);
    }

    @Test
    void defaultValueRegistryFindsSupportedPlugin() {
        DefaultValuePluginRegistry registry = new DefaultValuePluginRegistry(
                List.of(new StaticDefaultValuePlugin()));

        assertThat(registry.find(DefaultValueRule.staticValue("UNKNOWN")))
                .isInstanceOf(StaticDefaultValuePlugin.class);
    }

    @Test
    void valueComposerRegistryFindsSupportedPlugin() {
        ValueComposerPluginRegistry registry = new ValueComposerPluginRegistry(
                List.of(new TemplateValueComposerPlugin()));

        assertThat(registry.find(ComposeRule.builder()
                .type(ComposeRuleType.TEMPLATE)
                .build()))
                .isInstanceOf(TemplateValueComposerPlugin.class);
    }

    @Test
    void typeConversionRegistryFindsSupportedPlugin() {
        TypeConversionPluginRegistry registry = new TypeConversionPluginRegistry(
                List.of(new BooleanNormalizeTypeConversionPlugin()));

        assertThat(registry.find(TypeConversionRule.builder()
                .type(TypeConversionType.BOOLEAN_NORMALIZE)
                .build()))
                .isInstanceOf(BooleanNormalizeTypeConversionPlugin.class);
    }

    @Test
    void registriesRejectUnsupportedRules() {
        assertThatThrownBy(() -> new MappingConditionPluginRegistry(List.of())
                .find(MappingConditionRule.builder().operator(MappingConditionOperator.EQ).build()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("未找到条件映射插件");

        assertThatThrownBy(() -> new DefaultValuePluginRegistry(List.of())
                .find(DefaultValueRule.staticValue("UNKNOWN")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("未找到默认值插件");

        assertThatThrownBy(() -> new ValueComposerPluginRegistry(List.of())
                .find(ComposeRule.builder().type(ComposeRuleType.TEMPLATE).build()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("未找到字段合成插件");

        assertThatThrownBy(() -> new TypeConversionPluginRegistry(List.of())
                .find(TypeConversionRule.builder().type(TypeConversionType.BOOLEAN_NORMALIZE).build()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("未找到类型转换插件");
    }
}
