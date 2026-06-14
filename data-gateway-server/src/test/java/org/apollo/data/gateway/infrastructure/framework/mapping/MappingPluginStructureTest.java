package org.apollo.data.gateway.infrastructure.framework.mapping;

import org.apollo.data.gateway.infrastructure.framework.mapping.mode.AdvancedMappingModePlugin;
import org.apollo.data.gateway.infrastructure.framework.mapping.mode.MappingModePluginRegistry;
import org.apollo.data.gateway.infrastructure.framework.mapping.mode.SourceValueMappingModePlugin;
import org.apollo.data.gateway.infrastructure.framework.mapping.mode.StaticValueMappingModePlugin;
import org.apollo.data.gateway.infrastructure.framework.mapping.mode.ValueMappingModePlugin;
import org.apollo.data.gateway.infrastructure.framework.mapping.skeleton.ConditionRuleSkeletonPlugin;
import org.apollo.data.gateway.infrastructure.framework.mapping.skeleton.ComposeRuleSkeletonPlugin;
import org.apollo.data.gateway.infrastructure.framework.mapping.skeleton.DefaultRuleSkeletonPlugin;
import org.apollo.data.gateway.infrastructure.framework.mapping.skeleton.MappingRuleSkeletonPluginRegistry;
import org.apollo.data.gateway.infrastructure.framework.mapping.skeleton.TypeConversionRuleSkeletonPlugin;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.Arrays;

import static org.assertj.core.api.Assertions.assertThat;

class MappingPluginStructureTest {

    @Test
    void mappingInfrastructureComponentsAreSpringManaged() {
        assertComponent(MappingRuleConfigParser.class);
        assertComponent(MappingRuleSkeletonProvider.class);
        assertComponent(MappingRuleSkeletonSpecValidator.class);
        assertComponent(MappingRuleTemplateParamResolver.class);
        assertComponent(MappingRuleTemplateValidator.class);
        assertComponent(MappingPluginPipeline.class);
        assertComponent(MappingPlanCompiler.class);
    }

    @Test
    void mappingInfrastructureUsesAutowiredConstructorsForSpringComposition() {
        assertAutowiredConstructor(MappingRuleConfigParser.class);
        assertAutowiredConstructor(MappingRuleSkeletonProvider.class);
        assertAutowiredConstructor(MappingRuleSkeletonSpecValidator.class);
        assertAutowiredConstructor(MappingRuleTemplateParamResolver.class);
        assertAutowiredConstructor(MappingRuleTemplateValidator.class);
        assertAutowiredConstructor(MappingPluginPipeline.class);
        assertAutowiredConstructor(MappingPlanCompiler.class);
    }

    @Test
    void mappingModePluginsAreSpringManaged() {
        assertComponent(MappingModePluginRegistry.class);
        assertComponent(SourceValueMappingModePlugin.class);
        assertComponent(StaticValueMappingModePlugin.class);
        assertComponent(ValueMappingModePlugin.class);
        assertComponent(AdvancedMappingModePlugin.class);
    }

    @Test
    void mappingRuleSkeletonPluginsAreSpringManaged() {
        assertComponent(MappingRuleSkeletonPluginRegistry.class);
        assertComponent(DefaultRuleSkeletonPlugin.class);
        assertComponent(ConditionRuleSkeletonPlugin.class);
        assertComponent(ComposeRuleSkeletonPlugin.class);
        assertComponent(TypeConversionRuleSkeletonPlugin.class);
    }

    private static void assertComponent(Class<?> type) {
        assertThat(type.getAnnotation(Component.class))
                .as(type.getSimpleName())
                .isNotNull();
    }

    private static void assertAutowiredConstructor(Class<?> type) {
        assertThat(Arrays.stream(type.getDeclaredConstructors())
                .anyMatch(constructor -> constructor.getAnnotation(Autowired.class) != null))
                .as(type.getSimpleName())
                .isTrue();
    }
}
