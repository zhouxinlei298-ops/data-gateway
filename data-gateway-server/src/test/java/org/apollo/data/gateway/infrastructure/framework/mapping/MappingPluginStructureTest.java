package org.apollo.data.gateway.infrastructure.framework.mapping;

import org.apollo.data.gateway.infrastructure.framework.mapping.mode.*;
import org.apollo.data.gateway.infrastructure.framework.mapping.plugin.compose.TemplateValueComposerPlugin;
import org.apollo.data.gateway.infrastructure.framework.mapping.plugin.compose.ValueComposerPluginRegistry;
import org.apollo.data.gateway.infrastructure.framework.mapping.plugin.condition.DefaultMappingConditionPlugin;
import org.apollo.data.gateway.infrastructure.framework.mapping.plugin.condition.MappingConditionPluginRegistry;
import org.apollo.data.gateway.infrastructure.framework.mapping.plugin.defaultvalue.ConfigDefaultValuePlugin;
import org.apollo.data.gateway.infrastructure.framework.mapping.plugin.defaultvalue.DefaultValuePluginRegistry;
import org.apollo.data.gateway.infrastructure.framework.mapping.plugin.defaultvalue.SafeExpressionDefaultValuePlugin;
import org.apollo.data.gateway.infrastructure.framework.mapping.plugin.defaultvalue.StaticDefaultValuePlugin;
import org.apollo.data.gateway.infrastructure.framework.mapping.plugin.typeconversion.*;
import org.apollo.data.gateway.infrastructure.framework.mapping.skeleton.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

class MappingPluginStructureTest {

    private static void assertComponent(Class<?> type) {
        assertThat(type.getAnnotation(Component.class))
                .as(type.getSimpleName())
                .isNotNull();
    }

    private static void assertPackage(Class<?> type, String packageSuffix) {
        assertThat(type.getPackageName())
                .as(type.getSimpleName())
                .endsWith(packageSuffix);
    }

    private static void assertPluginSuffix(Class<?> type) {
        assertThat(type.getSimpleName())
                .as(type.getSimpleName())
                .endsWith("Plugin");
    }

    private static void assertAutowiredConstructor(Class<?> type) {
        assertThat(Arrays.stream(type.getDeclaredConstructors())
                .anyMatch(constructor -> constructor.getAnnotation(Autowired.class) != null))
                .as(type.getSimpleName())
                .isTrue();
    }

    private static void assertHasNestedFieldsClass(Class<?> type) {
        assertThat(Arrays.stream(type.getDeclaredClasses())
                .anyMatch(nestedClass -> nestedClass.getSimpleName().equals("Fields")))
                .as(type.getSimpleName())
                .isTrue();
    }

    private static String readSource(Class<?> type) throws Exception {
        Path sourcePath = Path.of("src/main/java")
                .resolve(type.getName().replace('.', '/') + ".java");
        return Files.readString(sourcePath);
    }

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
    void runtimeRulePluginsAreSpringManagedByCategory() {
        assertComponent(MappingConditionPluginRegistry.class);
        assertComponent(DefaultValuePluginRegistry.class);
        assertComponent(ValueComposerPluginRegistry.class);
        assertComponent(TypeConversionPluginRegistry.class);
        assertComponent(DefaultMappingConditionPlugin.class);
        assertComponent(StaticDefaultValuePlugin.class);
        assertComponent(ConfigDefaultValuePlugin.class);
        assertComponent(SafeExpressionDefaultValuePlugin.class);
        assertComponent(TemplateValueComposerPlugin.class);
        assertComponent(DateFormatTypeConversionPlugin.class);
        assertComponent(DecimalScaleTypeConversionPlugin.class);
        assertComponent(BooleanNormalizeTypeConversionPlugin.class);
        assertComponent(NumberNormalizeTypeConversionPlugin.class);
        assertComponent(StringLowerCaseTypeConversionPlugin.class);
    }

    @Test
    void runtimeRulePluginsStayInCategorizedPackages() {
        assertPackage(MappingConditionPluginRegistry.class, "mapping.plugin.condition");
        assertPackage(DefaultValuePluginRegistry.class, "mapping.plugin.defaultvalue");
        assertPackage(ValueComposerPluginRegistry.class, "mapping.plugin.compose");
        assertPackage(TypeConversionPluginRegistry.class, "mapping.plugin.typeconversion");
        assertPackage(DefaultMappingConditionPlugin.class, "mapping.plugin.condition");
        assertPackage(StaticDefaultValuePlugin.class, "mapping.plugin.defaultvalue");
        assertPackage(ConfigDefaultValuePlugin.class, "mapping.plugin.defaultvalue");
        assertPackage(SafeExpressionDefaultValuePlugin.class, "mapping.plugin.defaultvalue");
        assertPackage(TemplateValueComposerPlugin.class, "mapping.plugin.compose");
        assertPackage(DateFormatTypeConversionPlugin.class, "mapping.plugin.typeconversion");
        assertPackage(DecimalScaleTypeConversionPlugin.class, "mapping.plugin.typeconversion");
        assertPackage(BooleanNormalizeTypeConversionPlugin.class, "mapping.plugin.typeconversion");
        assertPackage(NumberNormalizeTypeConversionPlugin.class, "mapping.plugin.typeconversion");
        assertPackage(StringLowerCaseTypeConversionPlugin.class, "mapping.plugin.typeconversion");
    }

    @Test
    void runtimeRulePluginNamesUsePluginSuffix() {
        assertPluginSuffix(DefaultMappingConditionPlugin.class);
        assertPluginSuffix(StaticDefaultValuePlugin.class);
        assertPluginSuffix(ConfigDefaultValuePlugin.class);
        assertPluginSuffix(SafeExpressionDefaultValuePlugin.class);
        assertPluginSuffix(TemplateValueComposerPlugin.class);
        assertPluginSuffix(DateFormatTypeConversionPlugin.class);
        assertPluginSuffix(DecimalScaleTypeConversionPlugin.class);
        assertPluginSuffix(BooleanNormalizeTypeConversionPlugin.class);
        assertPluginSuffix(NumberNormalizeTypeConversionPlugin.class);
        assertPluginSuffix(StringLowerCaseTypeConversionPlugin.class);
    }

    @Test
    void runtimeRulePluginRegistriesUseAutowiredConstructors() {
        assertAutowiredConstructor(MappingConditionPluginRegistry.class);
        assertAutowiredConstructor(DefaultValuePluginRegistry.class);
        assertAutowiredConstructor(ValueComposerPluginRegistry.class);
        assertAutowiredConstructor(TypeConversionPluginRegistry.class);
    }

    @Test
    void mappingRuleSkeletonPluginsAreSpringManaged() {
        assertComponent(MappingRuleSkeletonPluginRegistry.class);
        assertComponent(DefaultRuleSkeletonPlugin.class);
        assertComponent(ConditionRuleSkeletonPlugin.class);
        assertComponent(ComposeRuleSkeletonPlugin.class);
        assertComponent(TypeConversionRuleSkeletonPlugin.class);
    }

    @Test
    void mappingRuleSkeletonPluginsDoNotUseCentralFieldNameCompatibilityClass() throws Exception {
        Path skeletonDir = Path.of("src/main/java/org/apollo/data/gateway/infrastructure/framework/mapping/skeleton");

        try (Stream<Path> files = Files.walk(skeletonDir)) {
            assertThat(files
                    .filter(path -> path.toString().endsWith(".java"))
                    .filter(path -> !path.getFileName().toString().equals("RuleTemplateBindingParams.java"))
                    .map(path -> {
                        try {
                            return Files.readString(path);
                        } catch (Exception ex) {
                            throw new IllegalStateException(ex);
                        }
                    })
                    .noneMatch(content -> content.contains("MappingRuleSkeletonFieldNames")))
                    .isTrue();
        }
    }

    @Test
    void centralFieldNameCompatibilityClassesAreRemoved() {
        assertThat(Path.of("src/main/java/org/apollo/data/gateway/infrastructure/framework/mapping/MappingRuleSkeletonFieldName.java"))
                .doesNotExist();
        assertThat(Path.of("src/main/java/org/apollo/data/gateway/infrastructure/framework/mapping/MappingRuleSkeletonFieldNames.java"))
                .doesNotExist();
    }

    @Test
    void mappingRuleSkeletonProviderStaysRuleAgnosticFacade() throws Exception {
        String source = readSource(MappingRuleSkeletonProvider.class);

        assertThat(source)
                .doesNotContain(
                        "MappingRuleType.DEFAULT",
                        "MappingRuleType.CONDITION",
                        "MappingRuleType.COMPOSE",
                        "MappingRuleType.TYPE_CONVERSION",
                        "DefaultValueRule.Fields",
                        "MappingConditionRule.Fields",
                        "ComposeRule.Fields",
                        "TypeConversionRule.Fields",
                        "MappingRuleSkeletonFieldNames",
                        "new MappingRuleSkeletonVO");
    }

    @Test
    void stableRuleFieldNamesStayWithRuleModels() {
        assertHasNestedFieldsClass(DefaultValueRule.class);
        assertHasNestedFieldsClass(MappingConditionRule.class);
        assertHasNestedFieldsClass(ComposeRule.class);
        assertHasNestedFieldsClass(TypeConversionRule.class);
    }
}
