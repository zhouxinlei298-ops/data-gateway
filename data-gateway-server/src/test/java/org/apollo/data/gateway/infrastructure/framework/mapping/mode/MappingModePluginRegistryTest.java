package org.apollo.data.gateway.infrastructure.framework.mapping.mode;

import com.github.sparkzxl.core.support.ArgumentException;
import org.apollo.data.gateway.domain.model.dto.task.TaskFieldMappingDTO;
import org.apollo.data.gateway.infrastructure.entity.mapping.FieldMapping;
import org.apollo.data.gateway.infrastructure.framework.mapping.ComposeRule;
import org.apollo.data.gateway.infrastructure.framework.mapping.ComposeRuleType;
import org.apollo.data.gateway.infrastructure.framework.mapping.CompiledMappingPlan;
import org.apollo.data.gateway.infrastructure.framework.mapping.DefaultValueRule;
import org.apollo.data.gateway.infrastructure.framework.mapping.DefaultValueType;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingExecutionContext;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingFieldStep;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingModeEnum;
import org.apollo.data.gateway.infrastructure.framework.enums.SchemaFieldTypeEnum;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MappingModePluginRegistryTest {

    private final MappingModePluginRegistry registry = new MappingModePluginRegistry();

    @Test
    void sourceValueModeKeepsDefaultAndTypeConversionRulesOnly() {
        FieldMapping result = registry.sanitize(base()
                        .setMappingMode(MappingModeEnum.SOURCE_VALUE.getCode())
                        .setStaticValue("ERP")
                        .setValueMappingId(99L)
                        .setDefaultRuleId(101L)
                        .setConditionRuleId(102L)
                        .setComposeRuleId(103L)
                        .setTypeConversionRuleId(104L),
                new FieldMapping(), MappingModeEnum.SOURCE_VALUE);

        assertThat(result.getMappingMode()).isEqualTo(MappingModeEnum.SOURCE_VALUE.getCode());
        assertThat(result.getStaticValue()).isNull();
        assertThat(result.getValueMappingId()).isNull();
        assertThat(result.getDefaultRuleId()).isEqualTo(101L);
        assertThat(result.getConditionRuleId()).isNull();
        assertThat(result.getComposeRuleId()).isNull();
        assertThat(result.getTypeConversionRuleId()).isEqualTo(104L);
    }

    @Test
    void staticValueModeRequiresStaticValueAndKeepsTypeConversionOnly() {
        FieldMapping result = registry.sanitize(base()
                        .setMappingMode(MappingModeEnum.STATIC_VALUE.getCode())
                        .setStaticValue("ERP")
                        .setValueMappingId(99L)
                        .setDefaultRuleId(101L)
                        .setConditionRuleId(102L)
                        .setComposeRuleId(103L)
                        .setTypeConversionRuleId(104L),
                new FieldMapping(), MappingModeEnum.STATIC_VALUE);

        assertThat(result.getStaticValue()).isEqualTo("ERP");
        assertThat(result.getValueMappingId()).isNull();
        assertThat(result.getDefaultRuleId()).isNull();
        assertThat(result.getConditionRuleId()).isNull();
        assertThat(result.getComposeRuleId()).isNull();
        assertThat(result.getTypeConversionRuleId()).isEqualTo(104L);

        assertThatThrownBy(() -> registry.sanitize(base()
                        .setMappingMode(MappingModeEnum.STATIC_VALUE.getCode()),
                new FieldMapping(), MappingModeEnum.STATIC_VALUE))
                .isInstanceOf(ArgumentException.class)
                .hasMessageContaining("固定值不能为空");
    }

    @Test
    void valueMappingModeRequiresValueMappingIdAndClearsOtherRules() {
        FieldMapping result = registry.sanitize(base()
                        .setMappingMode(MappingModeEnum.VALUE_MAPPING.getCode())
                        .setStaticValue("ERP")
                        .setValueMappingId(99L)
                        .setDefaultRuleId(101L)
                        .setConditionRuleId(102L)
                        .setComposeRuleId(103L)
                        .setTypeConversionRuleId(104L),
                new FieldMapping(), MappingModeEnum.VALUE_MAPPING);

        assertThat(result.getStaticValue()).isNull();
        assertThat(result.getValueMappingId()).isEqualTo(99L);
        assertThat(result.getDefaultRuleId()).isNull();
        assertThat(result.getConditionRuleId()).isNull();
        assertThat(result.getComposeRuleId()).isNull();
        assertThat(result.getTypeConversionRuleId()).isNull();

        assertThatThrownBy(() -> registry.sanitize(base()
                        .setMappingMode(MappingModeEnum.VALUE_MAPPING.getCode()),
                new FieldMapping(), MappingModeEnum.VALUE_MAPPING))
                .isInstanceOf(ArgumentException.class)
                .hasMessageContaining("值映射规则ID不能为空");
    }

    @Test
    void advancedModeKeepsAdvancedRulesAndClearsStaticAndValueMapping() {
        FieldMapping result = registry.sanitize(base()
                        .setMappingMode(MappingModeEnum.ADVANCED.getCode())
                        .setStaticValue("ERP")
                        .setValueMappingId(99L)
                        .setDefaultRuleId(101L)
                        .setConditionRuleId(102L)
                        .setComposeRuleId(103L)
                        .setTypeConversionRuleId(104L),
                new FieldMapping(), MappingModeEnum.ADVANCED);

        assertThat(result.getStaticValue()).isNull();
        assertThat(result.getValueMappingId()).isNull();
        assertThat(result.getDefaultRuleId()).isEqualTo(101L);
        assertThat(result.getConditionRuleId()).isEqualTo(102L);
        assertThat(result.getComposeRuleId()).isEqualTo(103L);
        assertThat(result.getTypeConversionRuleId()).isEqualTo(104L);
    }

    @Test
    void runtimePolicyComesFromModePlugin() {
        MappingFieldStep plainStep = MappingFieldStep.builder().build();
        MappingFieldStep composeStep = MappingFieldStep.builder()
                .composeRule(ComposeRule.builder()
                        .type(ComposeRuleType.TEMPLATE)
                        .sourceFieldPaths(List.of("/firstName", "/lastName"))
                        .template("${firstName} ${lastName}")
                        .build())
                .build();

        MappingModePlugin sourceValue = registry.get(MappingModeEnum.SOURCE_VALUE);
        assertThat(sourceValue.shouldEvaluateCondition(plainStep)).isFalse();
        assertThat(sourceValue.shouldApplyValueMapping(plainStep)).isFalse();
        assertThat(sourceValue.shouldApplyDefault(plainStep)).isTrue();
        assertThat(sourceValue.shouldApplyTypeConversion(plainStep)).isTrue();
        assertThat(sourceValue.shouldValidateSourceBeforeDefault(plainStep)).isTrue();
        assertThat(sourceValue.supportsDefaultValueRule(DefaultValueRule.builder()
                .type(DefaultValueType.CONFIG)
                .key("sourceSystem")
                .build())).isFalse();

        MappingModePlugin staticValue = registry.get(MappingModeEnum.STATIC_VALUE);
        assertThat(staticValue.shouldApplyDefault(plainStep)).isFalse();
        assertThat(staticValue.shouldApplyTypeConversion(plainStep)).isTrue();
        assertThat(staticValue.shouldValidateSourceBeforeDefault(plainStep)).isFalse();

        MappingModePlugin valueMapping = registry.get(MappingModeEnum.VALUE_MAPPING);
        assertThat(valueMapping.shouldApplyValueMapping(plainStep)).isTrue();
        assertThat(valueMapping.shouldApplyDefault(plainStep)).isFalse();
        assertThat(valueMapping.shouldApplyTypeConversion(plainStep)).isFalse();

        MappingModePlugin advanced = registry.get(MappingModeEnum.ADVANCED);
        assertThat(advanced.shouldEvaluateCondition(plainStep)).isTrue();
        assertThat(advanced.shouldMarkComposeApplied(composeStep)).isTrue();
        assertThat(advanced.shouldValidateSourceBeforeDefault(composeStep)).isFalse();
        assertThat(advanced.supportsDefaultValueRule(DefaultValueRule.builder()
                .type(DefaultValueType.CONFIG)
                .key("sourceSystem")
                .build())).isTrue();
    }

    @Test
    void initialValueComesFromModePlugin() {
        MappingExecutionContext context = MappingExecutionContext.from(
                Map.of("status", "SOURCE"),
                SchemaFieldTypeEnum.JSON,
                Map.of(),
                CompiledMappingPlan.builder().mappingId(10L).steps(List.of()).build());
        MappingFieldStep staticStep = MappingFieldStep.builder()
                .staticValue("STATIC")
                .build();
        MappingFieldStep composeStep = MappingFieldStep.builder()
                .composeRule(ComposeRule.builder()
                        .type(ComposeRuleType.TEMPLATE)
                        .sourceFieldPaths(List.of("/firstName", "/lastName"))
                        .template("${firstName} ${lastName}")
                        .build())
                .build();

        assertThat(registry.get(MappingModeEnum.SOURCE_VALUE)
                .initialValue("SOURCE", context, staticStep, (ignoredContext, ignoredStep) -> "COMPOSED"))
                .isEqualTo("SOURCE");
        assertThat(registry.get(MappingModeEnum.STATIC_VALUE)
                .initialValue("SOURCE", context, staticStep, (ignoredContext, ignoredStep) -> "COMPOSED"))
                .isEqualTo("STATIC");
        assertThat(registry.get(MappingModeEnum.ADVANCED)
                .initialValue("SOURCE", context, composeStep, (ignoredContext, ignoredStep) -> "COMPOSED"))
                .isEqualTo("COMPOSED");
        assertThat(registry.get(MappingModeEnum.ADVANCED)
                .initialValue("SOURCE", context, staticStep, (ignoredContext, ignoredStep) -> "COMPOSED"))
                .isEqualTo("SOURCE");
    }

    private static TaskFieldMappingDTO base() {
        return new TaskFieldMappingDTO()
                .setSourceFieldId(10L)
                .setTargetFieldId(20L);
    }
}
