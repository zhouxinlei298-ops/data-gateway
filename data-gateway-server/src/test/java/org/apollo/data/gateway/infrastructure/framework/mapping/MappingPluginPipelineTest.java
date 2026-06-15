package org.apollo.data.gateway.infrastructure.framework.mapping;

import org.apollo.data.gateway.infrastructure.framework.enums.FieldTypeEnum;
import org.apollo.data.gateway.infrastructure.framework.enums.SchemaFieldTypeEnum;
import org.apollo.data.gateway.infrastructure.framework.mapping.plugin.condition.DefaultMappingConditionPlugin;
import org.apollo.data.gateway.infrastructure.framework.mapping.plugin.condition.MappingConditionPlugin;
import org.apollo.data.gateway.infrastructure.framework.mapping.plugin.defaultvalue.ConfigDefaultValuePlugin;
import org.apollo.data.gateway.infrastructure.framework.mapping.plugin.defaultvalue.DefaultValuePlugin;
import org.apollo.data.gateway.infrastructure.framework.mapping.plugin.defaultvalue.SafeExpressionDefaultValuePlugin;
import org.apollo.data.gateway.infrastructure.framework.mapping.plugin.defaultvalue.StaticDefaultValuePlugin;
import org.apollo.data.gateway.infrastructure.framework.mapping.plugin.compose.TemplateValueComposerPlugin;
import org.apollo.data.gateway.infrastructure.framework.mapping.plugin.typeconversion.StringLowerCaseTypeConversionPlugin;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import org.springframework.mock.env.MockEnvironment;

class MappingPluginPipelineTest {

    private final MappingValueReader valueReader = new MappingValueReader();

    @Test
    void executeUsesStaticDefaultValueRuleWhenSourceIsMissing() {
        MappingPluginPipeline pipeline = new MappingPluginPipeline();
        MappingExecutionContext context = MappingExecutionContext.from(
                Map.of(),
                SchemaFieldTypeEnum.JSON,
                Map.of(),
                CompiledMappingPlan.builder().mappingId(10L).steps(List.of()).build());
        MappingFieldStep step = MappingFieldStep.builder()
                .sourceFieldPath("/sourceSystem")
                .targetFieldCode("sourceSystem")
                .targetFieldType(FieldTypeEnum.STRING.getCode())
                .required(false)
                .defaultValueRule(DefaultValueRule.staticValue("1"))
                .valueMapping(Map.of("1", "UNKNOWN"))
                .build();

        MappingPluginResult result = pipeline.execute(context, step);

        assertThat(result.getFinalValue()).isEqualTo("1");
        assertThat(result.isDefaultApplied()).isTrue();
        assertThat(result.isValueMappingApplied()).isFalse();
    }

    @Test
    void executeParsesStaticDefaultValueRuleByTargetType() {
        MappingPluginPipeline pipeline = new MappingPluginPipeline();
        MappingExecutionContext context = MappingExecutionContext.from(
                Map.of(),
                SchemaFieldTypeEnum.JSON,
                Map.of(),
                CompiledMappingPlan.builder().mappingId(10L).steps(List.of()).build());
        MappingFieldStep step = MappingFieldStep.builder()
                .sourceFieldPath("/objectId")
                .targetFieldCode("objectId")
                .targetFieldType(FieldTypeEnum.NUMBER.getCode())
                .required(false)
                .defaultValueRule(DefaultValueRule.staticValue("1001"))
                .build();

        MappingPluginResult result = pipeline.execute(context, step);

        assertThat(result.getFinalValue()).isEqualTo(1001);
        assertThat(result.isDefaultApplied()).isTrue();
    }

    @Test
    void executeSourceValueModeDoesNotApplyValueMapping() {
        MappingPluginPipeline pipeline = new MappingPluginPipeline();
        MappingExecutionContext context = MappingExecutionContext.from(
                Map.of("status", "1"),
                SchemaFieldTypeEnum.JSON,
                Map.of(),
                CompiledMappingPlan.builder().mappingId(10L).steps(List.of()).build());
        MappingFieldStep step = MappingFieldStep.builder()
                .sourceFieldPath("/status")
                .targetFieldCode("status")
                .targetFieldType(FieldTypeEnum.STRING.getCode())
                .required(false)
                .mappingMode(MappingModeEnum.SOURCE_VALUE.getCode())
                .valueMapping(Map.of("1", "PAID"))
                .build();

        MappingPluginResult result = pipeline.execute(context, step);

        assertThat(result.getFinalValue()).isEqualTo("1");
        assertThat(result.isValueMappingApplied()).isFalse();
    }

    @Test
    void executeStaticValueModeIgnoresSourceAndDefaultButAllowsTypeConversion() {
        MappingPluginPipeline pipeline = new MappingPluginPipeline(
                List.of(),
                List.of(new TestStaticDefaultValuePlugin()),
                List.of(),
                List.of(new StringLowerCaseTypeConversionPlugin()),
                valueReader);
        MappingExecutionContext context = MappingExecutionContext.from(
                Map.of("status", "SOURCE"),
                SchemaFieldTypeEnum.JSON,
                Map.of(),
                CompiledMappingPlan.builder().mappingId(10L).steps(List.of()).build());
        MappingFieldStep step = MappingFieldStep.builder()
                .sourceFieldPath("/status")
                .targetFieldCode("status")
                .targetFieldType(FieldTypeEnum.STRING.getCode())
                .required(false)
                .mappingMode(MappingModeEnum.STATIC_VALUE.getCode())
                .staticValue("FIXED")
                .defaultValueRule(DefaultValueRule.staticValue("DEFAULT"))
                .typeConversionRule(TypeConversionRule.builder()
                        .type(TypeConversionType.STRING_LOWER_CASE)
                        .build())
                .build();

        MappingPluginResult result = pipeline.execute(context, step);

        assertThat(result.getSourceValue()).isEqualTo("SOURCE");
        assertThat(result.getFinalValue()).isEqualTo("fixed");
        assertThat(result.isDefaultApplied()).isFalse();
        assertThat(result.isTypeConversionApplied()).isTrue();
    }

    @Test
    void executeValueMappingModeUsesMappedValueWithoutOriginalFallback() {
        MappingPluginPipeline pipeline = new MappingPluginPipeline();
        MappingExecutionContext context = MappingExecutionContext.from(
                Map.of("status", "UNKNOWN"),
                SchemaFieldTypeEnum.JSON,
                Map.of(),
                CompiledMappingPlan.builder().mappingId(10L).steps(List.of()).build());
        MappingFieldStep step = MappingFieldStep.builder()
                .sourceFieldPath("/status")
                .targetFieldCode("status")
                .targetFieldType(FieldTypeEnum.STRING.getCode())
                .required(false)
                .mappingMode(MappingModeEnum.VALUE_MAPPING.getCode())
                .valueMapping(Map.of("1", "PAID"))
                .build();

        MappingPluginResult result = pipeline.execute(context, step);

        assertThat(result.getSourceValue()).isEqualTo("UNKNOWN");
        assertThat(result.getFinalValue()).isNull();
        assertThat(result.isValueMappingApplied()).isFalse();
    }

    @Test
    void executeValueMappingModeIgnoresTypeConversionRule() {
        MappingPluginPipeline pipeline = new MappingPluginPipeline(
                List.of(),
                List.of(),
                List.of(),
                List.of(new StringLowerCaseTypeConversionPlugin()),
                valueReader);
        MappingExecutionContext context = MappingExecutionContext.from(
                Map.of("status", "1"),
                SchemaFieldTypeEnum.JSON,
                Map.of(),
                CompiledMappingPlan.builder().mappingId(10L).steps(List.of()).build());
        MappingFieldStep step = MappingFieldStep.builder()
                .sourceFieldPath("/status")
                .targetFieldCode("status")
                .targetFieldType(FieldTypeEnum.STRING.getCode())
                .required(false)
                .mappingMode(MappingModeEnum.VALUE_MAPPING.getCode())
                .valueMapping(Map.of("1", "PAID"))
                .typeConversionRule(TypeConversionRule.builder()
                        .type(TypeConversionType.STRING_LOWER_CASE)
                        .build())
                .build();

        MappingPluginResult result = pipeline.execute(context, step);

        assertThat(result.getFinalValue()).isEqualTo("PAID");
        assertThat(result.isValueMappingApplied()).isTrue();
        assertThat(result.isTypeConversionApplied()).isFalse();
    }

    @Test
    void executeAdvancedModeAppliesConditionDefaultValueAndTypeConversionInOrder() {
        MappingPluginPipeline pipeline = new MappingPluginPipeline(
                List.of(new EqualsConditionPlugin(valueReader)),
                List.of(new TestStaticDefaultValuePlugin()),
                List.of(),
                List.of(new StringLowerCaseTypeConversionPlugin()),
                valueReader);
        MappingExecutionContext context = MappingExecutionContext.from(
                Map.of("status", "PAID"),
                SchemaFieldTypeEnum.JSON,
                Map.of(),
                CompiledMappingPlan.builder().mappingId(10L).steps(List.of()).build());
        MappingFieldStep step = MappingFieldStep.builder()
                .sourceFieldPath("/statusText")
                .targetFieldCode("statusText")
                .targetFieldType(FieldTypeEnum.STRING.getCode())
                .required(false)
                .mappingMode(MappingModeEnum.ADVANCED.getCode())
                .conditionRule(MappingConditionRule.builder()
                        .leftPath("/status")
                        .operator(MappingConditionOperator.EQ)
                        .rightValue("PAID")
                        .build())
                .defaultValueRule(DefaultValueRule.staticValue("PAID"))
                .typeConversionRule(TypeConversionRule.builder()
                        .type(TypeConversionType.STRING_LOWER_CASE)
                        .build())
                .build();

        MappingPluginResult result = pipeline.execute(context, step);

        assertThat(result.isSkipped()).isFalse();
        assertThat(result.getSourceValue()).isNull();
        assertThat(result.getFinalValue()).isEqualTo("paid");
        assertThat(result.isDefaultApplied()).isTrue();
        assertThat(result.isValueMappingApplied()).isFalse();
        assertThat(result.isTypeConversionApplied()).isTrue();
    }

    @Test
    void sourceValueChainAppliesSourceDefaultTypeConversionThenTarget() {
        MappingPluginPipeline pipeline = new MappingPluginPipeline(
                List.of(),
                List.of(new TestStaticDefaultValuePlugin()),
                List.of(),
                List.of(new StringLowerCaseTypeConversionPlugin()),
                valueReader);
        MappingExecutionContext context = MappingExecutionContext.from(
                Map.of("statusText", ""),
                SchemaFieldTypeEnum.JSON,
                Map.of(),
                CompiledMappingPlan.builder().mappingId(10L).steps(List.of()).build());
        MappingFieldStep step = MappingFieldStep.builder()
                .sourceFieldPath("/statusText")
                .targetFieldCode("statusText")
                .targetFieldType(FieldTypeEnum.STRING.getCode())
                .required(false)
                .mappingMode(MappingModeEnum.SOURCE_VALUE.getCode())
                .defaultValueRule(DefaultValueRule.staticValue("PAID"))
                .typeConversionRule(TypeConversionRule.builder()
                        .type(TypeConversionType.STRING_LOWER_CASE)
                        .build())
                .build();

        MappingPluginResult result = pipeline.execute(context, step);

        assertThat(result.getSourceValue()).isEqualTo("");
        assertThat(result.getFinalValue()).isEqualTo("paid");
        assertThat(result.isDefaultApplied()).isTrue();
        assertThat(result.isTypeConversionApplied()).isTrue();
        assertThat(result.isValueMappingApplied()).isFalse();
        assertThat(result.isComposeApplied()).isFalse();
    }

    @Test
    void staticValueChainAppliesStaticValueTypeConversionThenTargetWithoutReadingSourceAsValue() {
        MappingPluginPipeline pipeline = new MappingPluginPipeline(
                List.of(),
                List.of(new TestStaticDefaultValuePlugin()),
                List.of(),
                List.of(new StringLowerCaseTypeConversionPlugin()),
                valueReader);
        MappingExecutionContext context = MappingExecutionContext.from(
                Map.of("statusText", "SOURCE"),
                SchemaFieldTypeEnum.JSON,
                Map.of(),
                CompiledMappingPlan.builder().mappingId(10L).steps(List.of()).build());
        MappingFieldStep step = MappingFieldStep.builder()
                .sourceFieldPath("/statusText")
                .targetFieldCode("statusText")
                .targetFieldType(FieldTypeEnum.STRING.getCode())
                .required(false)
                .mappingMode(MappingModeEnum.STATIC_VALUE.getCode())
                .staticValue("STATIC")
                .defaultValueRule(DefaultValueRule.staticValue("DEFAULT"))
                .typeConversionRule(TypeConversionRule.builder()
                        .type(TypeConversionType.STRING_LOWER_CASE)
                        .build())
                .build();

        MappingPluginResult result = pipeline.execute(context, step);

        assertThat(result.getSourceValue()).isEqualTo("SOURCE");
        assertThat(result.getFinalValue()).isEqualTo("static");
        assertThat(result.isDefaultApplied()).isFalse();
        assertThat(result.isTypeConversionApplied()).isTrue();
        assertThat(result.isValueMappingApplied()).isFalse();
        assertThat(result.isComposeApplied()).isFalse();
    }

    @Test
    void valueMappingChainAppliesValueMappingThenTargetWithoutDefaultOrTypeConversion() {
        MappingPluginPipeline pipeline = new MappingPluginPipeline(
                List.of(),
                List.of(new TestStaticDefaultValuePlugin()),
                List.of(),
                List.of(new StringLowerCaseTypeConversionPlugin()),
                valueReader);
        MappingExecutionContext context = MappingExecutionContext.from(
                Map.of("status", "1"),
                SchemaFieldTypeEnum.JSON,
                Map.of(),
                CompiledMappingPlan.builder().mappingId(10L).steps(List.of()).build());
        MappingFieldStep step = MappingFieldStep.builder()
                .sourceFieldPath("/status")
                .targetFieldCode("status")
                .targetFieldType(FieldTypeEnum.STRING.getCode())
                .required(false)
                .mappingMode(MappingModeEnum.VALUE_MAPPING.getCode())
                .valueMapping(Map.of("1", "PAID"))
                .defaultValueRule(DefaultValueRule.staticValue("DEFAULT"))
                .typeConversionRule(TypeConversionRule.builder()
                        .type(TypeConversionType.STRING_LOWER_CASE)
                        .build())
                .build();

        MappingPluginResult result = pipeline.execute(context, step);

        assertThat(result.getSourceValue()).isEqualTo("1");
        assertThat(result.getFinalValue()).isEqualTo("PAID");
        assertThat(result.isValueMappingApplied()).isTrue();
        assertThat(result.isDefaultApplied()).isFalse();
        assertThat(result.isTypeConversionApplied()).isFalse();
        assertThat(result.isComposeApplied()).isFalse();
    }

    @Test
    void advancedChainAppliesConditionComposeDefaultTypeConversionThenTarget() {
        MappingPluginPipeline pipeline = new MappingPluginPipeline(
                List.of(new EqualsConditionPlugin(valueReader)),
                List.of(new TestStaticDefaultValuePlugin()),
                List.of(new TemplateValueComposerPlugin()),
                List.of(new StringLowerCaseTypeConversionPlugin()),
                valueReader);
        MappingExecutionContext context = MappingExecutionContext.from(
                Map.of("status", "PAID", "firstName", "", "lastName", ""),
                SchemaFieldTypeEnum.JSON,
                Map.of(),
                CompiledMappingPlan.builder().mappingId(10L).steps(List.of()).build());
        MappingFieldStep step = MappingFieldStep.builder()
                .sourceFieldPath("/fallbackName")
                .targetFieldCode("fullName")
                .targetFieldType(FieldTypeEnum.STRING.getCode())
                .required(false)
                .mappingMode(MappingModeEnum.ADVANCED.getCode())
                .conditionRule(MappingConditionRule.builder()
                        .leftPath("/status")
                        .operator(MappingConditionOperator.EQ)
                        .rightValue("PAID")
                        .build())
                .composeRule(ComposeRule.builder()
                        .type(ComposeRuleType.TEMPLATE)
                        .sourceFieldPaths(List.of("/firstName", "/lastName"))
                        .template("${firstName}${lastName}")
                        .build())
                .defaultValueRule(DefaultValueRule.staticValue("UNKNOWN"))
                .typeConversionRule(TypeConversionRule.builder()
                        .type(TypeConversionType.STRING_LOWER_CASE)
                        .build())
                .build();

        MappingPluginResult result = pipeline.execute(context, step);

        assertThat(result.isSkipped()).isFalse();
        assertThat(result.getFinalValue()).isEqualTo("unknown");
        assertThat(result.isComposeApplied()).isTrue();
        assertThat(result.isDefaultApplied()).isTrue();
        assertThat(result.isTypeConversionApplied()).isTrue();
        assertThat(result.isValueMappingApplied()).isFalse();
    }

    @Test
    void advancedChainSkipsTargetWhenConditionDoesNotMatch() {
        MappingPluginPipeline pipeline = new MappingPluginPipeline(
                List.of(new EqualsConditionPlugin(valueReader)),
                List.of(new TestStaticDefaultValuePlugin()),
                List.of(new TemplateValueComposerPlugin()),
                List.of(new StringLowerCaseTypeConversionPlugin()),
                valueReader);
        MappingExecutionContext context = MappingExecutionContext.from(
                Map.of("status", "PENDING", "firstName", "ADA", "lastName", "LOVELACE"),
                SchemaFieldTypeEnum.JSON,
                Map.of(),
                CompiledMappingPlan.builder().mappingId(10L).steps(List.of()).build());
        MappingFieldStep step = MappingFieldStep.builder()
                .sourceFieldPath("/fallbackName")
                .targetFieldCode("fullName")
                .targetFieldType(FieldTypeEnum.STRING.getCode())
                .required(false)
                .mappingMode(MappingModeEnum.ADVANCED.getCode())
                .conditionRule(MappingConditionRule.builder()
                        .leftPath("/status")
                        .operator(MappingConditionOperator.EQ)
                        .rightValue("PAID")
                        .build())
                .composeRule(ComposeRule.builder()
                        .type(ComposeRuleType.TEMPLATE)
                        .sourceFieldPaths(List.of("/firstName", "/lastName"))
                        .template("${firstName} ${lastName}")
                        .build())
                .defaultValueRule(DefaultValueRule.staticValue("UNKNOWN"))
                .typeConversionRule(TypeConversionRule.builder()
                        .type(TypeConversionType.STRING_LOWER_CASE)
                        .build())
                .build();

        MappingPluginResult result = pipeline.execute(context, step);

        assertThat(result.isSkipped()).isTrue();
        assertThat(result.getSkipReason()).isEqualTo("CONDITION_NOT_MATCHED");
        assertThat(result.getFinalValue()).isNull();
        assertThat(result.isComposeApplied()).isFalse();
        assertThat(result.isDefaultApplied()).isFalse();
        assertThat(result.isTypeConversionApplied()).isFalse();
    }

    @Test
    void executeUsesConfigDefaultValueFromAllowedNamespace() {
        MockEnvironment environment = new MockEnvironment()
                .withProperty("gateway.mapping.defaults.defaultLimit", "1001");
        MappingPluginPipeline pipeline = new MappingPluginPipeline(
                List.of(),
                List.of(new TestStaticDefaultValuePlugin(),
                        new ConfigDefaultValuePlugin(environment)),
                List.of(),
                List.of(),
                valueReader);
        MappingExecutionContext context = MappingExecutionContext.from(
                Map.of(),
                SchemaFieldTypeEnum.JSON,
                Map.of(),
                CompiledMappingPlan.builder().mappingId(10L).steps(List.of()).build());
        MappingFieldStep step = MappingFieldStep.builder()
                .sourceFieldPath("/defaultLimit")
                .targetFieldCode("defaultLimit")
                .targetFieldType(FieldTypeEnum.NUMBER.getCode())
                .required(false)
                .mappingMode(MappingModeEnum.ADVANCED.getCode())
                .defaultValueRule(DefaultValueRule.configValue("defaultLimit"))
                .build();

        MappingPluginResult result = pipeline.execute(context, step);

        assertThat(result.getFinalValue()).isEqualTo(1001);
        assertThat(result.isDefaultApplied()).isTrue();
    }

    @Test
    void executeSourceValueModeIgnoresConfigDefaultValueRule() {
        MockEnvironment environment = new MockEnvironment()
                .withProperty("gateway.mapping.defaults.defaultLimit", "1001");
        MappingPluginPipeline pipeline = new MappingPluginPipeline(
                List.of(),
                List.of(new TestStaticDefaultValuePlugin(), new ConfigDefaultValuePlugin(environment)),
                List.of(),
                List.of(),
                valueReader);
        MappingExecutionContext context = MappingExecutionContext.from(
                Map.of(),
                SchemaFieldTypeEnum.JSON,
                Map.of(),
                CompiledMappingPlan.builder().mappingId(10L).steps(List.of()).build());
        MappingFieldStep step = MappingFieldStep.builder()
                .sourceFieldPath("/defaultLimit")
                .targetFieldCode("defaultLimit")
                .targetFieldType(FieldTypeEnum.NUMBER.getCode())
                .required(false)
                .mappingMode(MappingModeEnum.SOURCE_VALUE.getCode())
                .defaultValueRule(DefaultValueRule.configValue("defaultLimit"))
                .build();

        MappingPluginResult result = pipeline.execute(context, step);

        assertThat(result.getFinalValue()).isNull();
        assertThat(result.isDefaultApplied()).isFalse();
    }

    @Test
    void configDefaultValuePluginRejectsArbitraryConfigKey() {
        ConfigDefaultValuePlugin provider = new ConfigDefaultValuePlugin(new MockEnvironment()
                .withProperty("spring.datasource.password", "secret"));
        MappingFieldStep step = MappingFieldStep.builder()
                .sourceFieldPath("/password")
                .targetFieldCode("password")
                .targetFieldType(FieldTypeEnum.STRING.getCode())
                .required(false)
                .defaultValueRule(DefaultValueRule.configValue("spring.datasource.password"))
                .build();
        MappingExecutionContext context = MappingExecutionContext.from(
                Map.of(),
                SchemaFieldTypeEnum.JSON,
                Map.of(),
                CompiledMappingPlan.builder().mappingId(10L).steps(List.of()).build());

        assertThatThrownBy(() -> provider.provide(context, step))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("不允许读取默认值配置");
    }

    @Test
    void executeMapsFieldWhenDefaultConditionPluginMatches() {
        MappingPluginPipeline pipeline = new MappingPluginPipeline();
        MappingExecutionContext context = MappingExecutionContext.from(
                Map.of("status", "PAID", "paymentTime", "2026-06-09 10:30:00"),
                SchemaFieldTypeEnum.JSON,
                Map.of(),
                CompiledMappingPlan.builder().mappingId(10L).steps(List.of()).build());
        MappingFieldStep step = MappingFieldStep.builder()
                .sourceFieldPath("/paymentTime")
                .targetFieldCode("paymentTime")
                .targetFieldType(FieldTypeEnum.STRING.getCode())
                .required(false)
                .mappingMode(MappingModeEnum.ADVANCED.getCode())
                .conditionRule(MappingConditionRule.builder()
                        .leftPath("/status")
                        .operator(MappingConditionOperator.EQ)
                        .rightValue("PAID")
                        .build())
                .build();

        MappingPluginResult result = pipeline.execute(context, step);

        assertThat(result.isSkipped()).isFalse();
        assertThat(result.getFinalValue()).isEqualTo("2026-06-09 10:30:00");
    }

    @Test
    void executeSkipsFieldWhenDefaultConditionPluginDoesNotMatch() {
        MappingPluginPipeline pipeline = new MappingPluginPipeline();
        MappingExecutionContext context = MappingExecutionContext.from(
                Map.of("status", "PENDING", "paymentTime", "2026-06-09 10:30:00"),
                SchemaFieldTypeEnum.JSON,
                Map.of(),
                CompiledMappingPlan.builder().mappingId(10L).steps(List.of()).build());
        MappingFieldStep step = MappingFieldStep.builder()
                .sourceFieldPath("/paymentTime")
                .targetFieldCode("paymentTime")
                .targetFieldType(FieldTypeEnum.STRING.getCode())
                .required(false)
                .mappingMode(MappingModeEnum.ADVANCED.getCode())
                .conditionRule(MappingConditionRule.builder()
                        .leftPath("/status")
                        .operator(MappingConditionOperator.EQ)
                        .rightValue("PAID")
                        .build())
                .build();

        MappingPluginResult result = pipeline.execute(context, step);

        assertThat(result.isSkipped()).isTrue();
        assertThat(result.getSkipReason()).isEqualTo("CONDITION_NOT_MATCHED");
        assertThat(result.getFinalValue()).isNull();
    }

    @Test
    void executeMapsFieldWhenDefaultConditionPluginMatchesNotEquals() {
        MappingPluginPipeline pipeline = new MappingPluginPipeline();
        MappingExecutionContext context = MappingExecutionContext.from(
                Map.of("status", "PENDING", "paymentTime", "2026-06-09 10:30:00"),
                SchemaFieldTypeEnum.JSON,
                Map.of(),
                CompiledMappingPlan.builder().mappingId(10L).steps(List.of()).build());
        MappingFieldStep step = MappingFieldStep.builder()
                .sourceFieldPath("/paymentTime")
                .targetFieldCode("paymentTime")
                .targetFieldType(FieldTypeEnum.STRING.getCode())
                .required(false)
                .mappingMode(MappingModeEnum.ADVANCED.getCode())
                .conditionRule(MappingConditionRule.builder()
                        .leftPath("/status")
                        .operator(MappingConditionOperator.NE)
                        .rightValue("PAID")
                        .build())
                .build();

        MappingPluginResult result = pipeline.execute(context, step);

        assertThat(result.isSkipped()).isFalse();
        assertThat(result.getFinalValue()).isEqualTo("2026-06-09 10:30:00");
    }

    @Test
    void executeMapsFieldWhenDefaultConditionPluginMatchesEmptyAndNotEmpty() {
        MappingPluginPipeline pipeline = new MappingPluginPipeline();
        MappingExecutionContext context = MappingExecutionContext.from(
                Map.of("status", "PAID"),
                SchemaFieldTypeEnum.JSON,
                Map.of(),
                CompiledMappingPlan.builder().mappingId(10L).steps(List.of()).build());
        MappingFieldStep emptyStep = MappingFieldStep.builder()
                .sourceFieldPath("/paymentTime")
                .targetFieldCode("paymentTime")
                .targetFieldType(FieldTypeEnum.STRING.getCode())
                .required(false)
                .mappingMode(MappingModeEnum.ADVANCED.getCode())
                .defaultValueRule(DefaultValueRule.staticValue("2026-06-09 10:30:00"))
                .conditionRule(MappingConditionRule.builder()
                        .leftPath("/paymentTime")
                        .operator(MappingConditionOperator.EMPTY)
                        .build())
                .build();
        MappingFieldStep notEmptyStep = MappingFieldStep.builder()
                .sourceFieldPath("/status")
                .targetFieldCode("status")
                .targetFieldType(FieldTypeEnum.STRING.getCode())
                .required(false)
                .mappingMode(MappingModeEnum.ADVANCED.getCode())
                .conditionRule(MappingConditionRule.builder()
                        .leftPath("/status")
                        .operator(MappingConditionOperator.NOT_EMPTY)
                        .build())
                .build();

        MappingPluginResult emptyResult = pipeline.execute(context, emptyStep);
        MappingPluginResult notEmptyResult = pipeline.execute(context, notEmptyStep);

        assertThat(emptyResult.isSkipped()).isFalse();
        assertThat(emptyResult.getFinalValue()).isEqualTo("2026-06-09 10:30:00");
        assertThat(emptyResult.isDefaultApplied()).isTrue();
        assertThat(notEmptyResult.isSkipped()).isFalse();
        assertThat(notEmptyResult.getFinalValue()).isEqualTo("PAID");
    }

    @Test
    void executeMapsFieldWhenDefaultConditionPluginMatchesInCandidates() {
        MappingPluginPipeline pipeline = new MappingPluginPipeline();
        MappingExecutionContext context = MappingExecutionContext.from(
                Map.of("status", "PAID", "paymentTime", "2026-06-09 10:30:00"),
                SchemaFieldTypeEnum.JSON,
                Map.of(),
                CompiledMappingPlan.builder().mappingId(10L).steps(List.of()).build());
        MappingFieldStep step = MappingFieldStep.builder()
                .sourceFieldPath("/paymentTime")
                .targetFieldCode("paymentTime")
                .targetFieldType(FieldTypeEnum.STRING.getCode())
                .required(false)
                .mappingMode(MappingModeEnum.ADVANCED.getCode())
                .conditionRule(MappingConditionRule.builder()
                        .leftPath("/status")
                        .operator(MappingConditionOperator.IN)
                        .rightValue("PENDING, PAID")
                        .build())
                .build();

        MappingPluginResult result = pipeline.execute(context, step);

        assertThat(result.isSkipped()).isFalse();
        assertThat(result.getFinalValue()).isEqualTo("2026-06-09 10:30:00");
    }

    @Test
    void executeSkipsFieldWhenDefaultConditionPluginMatchesNotInCandidates() {
        MappingPluginPipeline pipeline = new MappingPluginPipeline();
        MappingExecutionContext context = MappingExecutionContext.from(
                Map.of("status", "PAID", "paymentTime", "2026-06-09 10:30:00"),
                SchemaFieldTypeEnum.JSON,
                Map.of(),
                CompiledMappingPlan.builder().mappingId(10L).steps(List.of()).build());
        MappingFieldStep step = MappingFieldStep.builder()
                .sourceFieldPath("/paymentTime")
                .targetFieldCode("paymentTime")
                .targetFieldType(FieldTypeEnum.STRING.getCode())
                .required(false)
                .mappingMode(MappingModeEnum.ADVANCED.getCode())
                .conditionRule(MappingConditionRule.builder()
                        .leftPath("/status")
                        .operator(MappingConditionOperator.NOT_IN)
                        .rightValue("PENDING, PAID")
                        .build())
                .build();

        MappingPluginResult result = pipeline.execute(context, step);

        assertThat(result.isSkipped()).isTrue();
        assertThat(result.getSkipReason()).isEqualTo("CONDITION_NOT_MATCHED");
    }

    @Test
    void executeMapsFieldWhenDefaultConditionPluginMatchesStringOperators() {
        MappingPluginPipeline pipeline = new MappingPluginPipeline();
        MappingExecutionContext context = MappingExecutionContext.from(
                Map.of("orderNo", "ORD-20260609-001", "paymentTime", "2026-06-09 10:30:00"),
                SchemaFieldTypeEnum.JSON,
                Map.of(),
                CompiledMappingPlan.builder().mappingId(10L).steps(List.of()).build());

        assertThat(executeCondition(pipeline, context, "/orderNo", MappingConditionOperator.CONTAINS, "20260609").isSkipped()).isFalse();
        assertThat(executeCondition(pipeline, context, "/orderNo", MappingConditionOperator.STARTS_WITH, "ORD-").isSkipped()).isFalse();
        assertThat(executeCondition(pipeline, context, "/orderNo", MappingConditionOperator.ENDS_WITH, "-001").isSkipped()).isFalse();
        assertThat(executeCondition(pipeline, context, "/orderNo", MappingConditionOperator.NOT_CONTAINS, "REFUND").isSkipped()).isFalse();
    }

    @Test
    void executeMapsFieldWhenDefaultConditionPluginMatchesAnyListValue() {
        MappingPluginPipeline pipeline = new MappingPluginPipeline();
        MappingExecutionContext context = MappingExecutionContext.from(
                Map.of("tags", List.of("vip", "paid"), "paymentTime", "2026-06-09 10:30:00"),
                SchemaFieldTypeEnum.JSON,
                Map.of(),
                CompiledMappingPlan.builder().mappingId(10L).steps(List.of()).build());

        assertThat(executeCondition(pipeline, context, "/tags", MappingConditionOperator.IN, "paid,refunded").isSkipped()).isFalse();
        assertThat(executeCondition(pipeline, context, "/tags", MappingConditionOperator.CONTAINS, "ai").isSkipped()).isFalse();
    }

    @Test
    void defaultConditionPluginSupportsOnlyBuiltInOperators() {
        DefaultMappingConditionPlugin evaluator = new DefaultMappingConditionPlugin(valueReader);
        Set<MappingConditionOperator> supportedOperators = Set.of(
                MappingConditionOperator.EQ,
                MappingConditionOperator.NE,
                MappingConditionOperator.IN,
                MappingConditionOperator.NOT_IN,
                MappingConditionOperator.CONTAINS,
                MappingConditionOperator.NOT_CONTAINS,
                MappingConditionOperator.STARTS_WITH,
                MappingConditionOperator.ENDS_WITH,
                MappingConditionOperator.EMPTY,
                MappingConditionOperator.NOT_EMPTY);

        for (MappingConditionOperator operator : MappingConditionOperator.values()) {
            assertThat(evaluator.supports(MappingConditionRule.builder().operator(operator).build()))
                    .as("operator %s", operator)
                    .isEqualTo(supportedOperators.contains(operator));
        }
        assertThat(evaluator.supports(MappingConditionRule.builder().build())).isFalse();
    }

    @Test
    void executeComposesTemplateValueFromMultipleSourceFields() {
        MappingPluginPipeline pipeline = new MappingPluginPipeline();
        MappingExecutionContext context = MappingExecutionContext.from(
                Map.of("firstName", "Ada", "lastName", "Lovelace"),
                SchemaFieldTypeEnum.JSON,
                Map.of(),
                CompiledMappingPlan.builder().mappingId(10L).steps(List.of()).build());
        MappingFieldStep step = MappingFieldStep.builder()
                .targetFieldCode("fullName")
                .targetFieldType(FieldTypeEnum.STRING.getCode())
                .required(false)
                .mappingMode(MappingModeEnum.ADVANCED.getCode())
                .composeRule(ComposeRule.builder()
                        .type(ComposeRuleType.TEMPLATE)
                        .sourceFieldPaths(List.of("/firstName", "/lastName"))
                        .template("${firstName} ${lastName}")
                        .build())
                .build();

        MappingPluginResult result = pipeline.execute(context, step);

        assertThat(result.getFinalValue()).isEqualTo("Ada Lovelace");
        assertThat(result.isComposeApplied()).isTrue();
    }

    private MappingPluginResult executeCondition(MappingPluginPipeline pipeline,
                                                 MappingExecutionContext context,
                                                 String leftPath,
                                                 MappingConditionOperator operator,
                                                 String rightValue) {
        MappingFieldStep step = MappingFieldStep.builder()
                .sourceFieldPath("/paymentTime")
                .targetFieldCode("paymentTime")
                .targetFieldType(FieldTypeEnum.STRING.getCode())
                .required(false)
                .mappingMode(MappingModeEnum.ADVANCED.getCode())
                .conditionRule(MappingConditionRule.builder()
                        .leftPath(leftPath)
                        .operator(operator)
                        .rightValue(rightValue)
                        .build())
                .build();
        return pipeline.execute(context, step);
    }

    @Test
    void executeKeepsUnknownTemplatePlaceholderLiteralWithoutEvaluatingExpression() {
        MappingPluginPipeline pipeline = new MappingPluginPipeline();
        MappingExecutionContext context = MappingExecutionContext.from(
                Map.of("firstName", "Ada"),
                SchemaFieldTypeEnum.JSON,
                Map.of(),
                CompiledMappingPlan.builder().mappingId(10L).steps(List.of()).build());
        MappingFieldStep step = MappingFieldStep.builder()
                .targetFieldCode("fullName")
                .targetFieldType(FieldTypeEnum.STRING.getCode())
                .required(false)
                .mappingMode(MappingModeEnum.ADVANCED.getCode())
                .composeRule(ComposeRule.builder()
                        .type(ComposeRuleType.TEMPLATE)
                        .sourceFieldPaths(List.of("/firstName"))
                        .template("${firstName} ${T(java.lang.Runtime).getRuntime().exec('whoami')}")
                        .build())
                .build();

        MappingPluginResult result = pipeline.execute(context, step);

        assertThat(result.getFinalValue())
                .isEqualTo("Ada ${T(java.lang.Runtime).getRuntime().exec('whoami')}");
        assertThat(result.isComposeApplied()).isTrue();
    }

    @Test
    void executeComposesTemplateValuesForJsonArrayBody() {
        MappingPluginPipeline pipeline = new MappingPluginPipeline();
        MappingExecutionContext context = MappingExecutionContext.from(
                List.of(
                        Map.of("firstName", "Ada", "lastName", "Lovelace"),
                        Map.of("firstName", "Alan", "lastName", "Turing")),
                SchemaFieldTypeEnum.JSON_ARRAY,
                List.of(),
                CompiledMappingPlan.builder().mappingId(10L).steps(List.of()).build());
        MappingFieldStep step = MappingFieldStep.builder()
                .targetFieldCode("fullName")
                .targetFieldType(FieldTypeEnum.ARRAY_STRING.getCode())
                .required(false)
                .mappingMode(MappingModeEnum.ADVANCED.getCode())
                .composeRule(ComposeRule.builder()
                        .type(ComposeRuleType.TEMPLATE)
                        .sourceFieldPaths(List.of("/firstName", "/lastName"))
                        .template("${firstName} ${lastName}")
                        .build())
                .build();

        MappingPluginResult result = pipeline.execute(context, step);

        assertThat(result.getFinalValue()).isEqualTo(List.of("Ada Lovelace", "Alan Turing"));
        assertThat(result.isComposeApplied()).isTrue();
    }

    @Test
    void executeSkipsFieldWhenConditionDoesNotMatch() {
        MappingPluginPipeline pipeline = new MappingPluginPipeline(
                List.of(new EqualsConditionPlugin(valueReader)),
                List.of(new TestStaticDefaultValuePlugin()),
                List.of(),
                List.of(),
                valueReader);
        MappingExecutionContext context = MappingExecutionContext.from(
                Map.of("status", "PENDING"),
                SchemaFieldTypeEnum.JSON,
                Map.of(),
                CompiledMappingPlan.builder().mappingId(10L).steps(List.of()).build());
        MappingFieldStep step = MappingFieldStep.builder()
                .sourceFieldPath("/paymentTime")
                .targetFieldCode("paymentTime")
                .targetFieldType(FieldTypeEnum.STRING.getCode())
                .required(false)
                .mappingMode(MappingModeEnum.ADVANCED.getCode())
                .conditionRule(MappingConditionRule.builder()
                        .leftPath("/status")
                        .operator(MappingConditionOperator.EQ)
                        .rightValue("PAID")
                        .build())
                .defaultValueRule(DefaultValueRule.staticValue("2026-06-09 10:30:00"))
                .build();

        MappingPluginResult result = pipeline.execute(context, step);

        assertThat(result.isSkipped()).isTrue();
        assertThat(result.getSkipReason()).isEqualTo("CONDITION_NOT_MATCHED");
        assertThat(result.getFinalValue()).isNull();
        assertThat(result.isDefaultApplied()).isFalse();
    }

    @Test
    void safeExpressionDefaultPluginRejectsArbitrarySpelExpressions() {
        SafeExpressionDefaultValuePlugin provider = new SafeExpressionDefaultValuePlugin(
                Clock.fixed(Instant.parse("2026-06-09T02:30:00Z"), ZoneId.of("Asia/Shanghai")));
        MappingFieldStep step = MappingFieldStep.builder()
                .sourceFieldPath("/createdAt")
                .targetFieldCode("createdAt")
                .targetFieldType(FieldTypeEnum.STRING.getCode())
                .required(false)
                .defaultValueRule(DefaultValueRule.expression("T(java.lang.Runtime).getRuntime().exec('whoami')"))
                .build();
        MappingExecutionContext context = MappingExecutionContext.from(
                Map.of(),
                SchemaFieldTypeEnum.JSON,
                Map.of(),
                CompiledMappingPlan.builder().mappingId(10L).steps(List.of()).build());

        assertThat(provider.supports(step.getDefaultValueRule())).isTrue();
        assertThatThrownBy(() -> provider.provide(context, step))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("不支持的默认值表达式");
    }

    @Test
    void safeExpressionDefaultPluginEvaluatesWhitelistedNowExpression() {
        SafeExpressionDefaultValuePlugin provider = new SafeExpressionDefaultValuePlugin(
                Clock.fixed(Instant.parse("2026-06-09T02:30:00Z"), ZoneId.of("Asia/Shanghai")));
        MappingFieldStep step = MappingFieldStep.builder()
                .sourceFieldPath("/createdAt")
                .targetFieldCode("createdAt")
                .targetFieldType(FieldTypeEnum.STRING.getCode())
                .required(false)
                .defaultValueRule(DefaultValueRule.expression("now('yyyy-MM-dd HH:mm:ss')"))
                .build();
        MappingExecutionContext context = MappingExecutionContext.from(
                Map.of(),
                SchemaFieldTypeEnum.JSON,
                Map.of(),
                CompiledMappingPlan.builder().mappingId(10L).steps(List.of()).build());

        assertThat(provider.provide(context, step)).isEqualTo("2026-06-09 10:30:00");
    }

    @Test
    void safeExpressionDefaultPluginEvaluatesWhitelistedUuidExpression() {
        SafeExpressionDefaultValuePlugin provider = new SafeExpressionDefaultValuePlugin(
                Clock.fixed(Instant.parse("2026-06-09T02:30:00Z"), ZoneId.of("Asia/Shanghai")));
        MappingFieldStep step = MappingFieldStep.builder()
                .sourceFieldPath("/requestId")
                .targetFieldCode("requestId")
                .targetFieldType(FieldTypeEnum.STRING.getCode())
                .required(false)
                .defaultValueRule(DefaultValueRule.expression("uuid()"))
                .build();
        MappingExecutionContext context = MappingExecutionContext.from(
                Map.of(),
                SchemaFieldTypeEnum.JSON,
                Map.of(),
                CompiledMappingPlan.builder().mappingId(10L).steps(List.of()).build());

        Object value = provider.provide(context, step);

        assertThat(value).isInstanceOf(String.class);
        assertThat(UUID.fromString(String.valueOf(value))).isNotNull();
    }

    @Test
    void executeFormatsDateValueWithBuiltInTypeConversionPlugin() {
        MappingPluginPipeline pipeline = new MappingPluginPipeline();
        MappingExecutionContext context = MappingExecutionContext.from(
                Map.of("businessDate", "20260610"),
                SchemaFieldTypeEnum.JSON,
                Map.of(),
                CompiledMappingPlan.builder().mappingId(10L).steps(List.of()).build());
        MappingFieldStep step = MappingFieldStep.builder()
                .sourceFieldPath("/businessDate")
                .targetFieldCode("businessDate")
                .targetFieldType(FieldTypeEnum.STRING.getCode())
                .required(false)
                .typeConversionRule(TypeConversionRule.builder()
                        .type(TypeConversionType.DATE_FORMAT)
                        .sourcePattern("yyyyMMdd")
                        .targetPattern("yyyy-MM-dd")
                        .build())
                .build();

        MappingPluginResult result = pipeline.execute(context, step);

        assertThat(result.getFinalValue()).isEqualTo("2026-06-10");
        assertThat(result.isTypeConversionApplied()).isTrue();
    }

    @Test
    void executeScalesDecimalValueWithBuiltInTypeConversionPlugin() {
        MappingPluginPipeline pipeline = new MappingPluginPipeline();
        MappingExecutionContext context = MappingExecutionContext.from(
                Map.of("amount", "12.345"),
                SchemaFieldTypeEnum.JSON,
                Map.of(),
                CompiledMappingPlan.builder().mappingId(10L).steps(List.of()).build());
        MappingFieldStep step = MappingFieldStep.builder()
                .sourceFieldPath("/amount")
                .targetFieldCode("amount")
                .targetFieldType(FieldTypeEnum.BIG_DECIMAL.getCode())
                .required(false)
                .typeConversionRule(TypeConversionRule.builder()
                        .type(TypeConversionType.DECIMAL_SCALE)
                        .scale(2)
                        .roundingMode("HALF_UP")
                        .build())
                .build();

        MappingPluginResult result = pipeline.execute(context, step);

        assertThat((BigDecimal) result.getFinalValue()).isEqualByComparingTo(new BigDecimal("12.35"));
        assertThat(result.isTypeConversionApplied()).isTrue();
    }

    @Test
    void executeNormalizesBooleanValueWithBuiltInTypeConversionPlugin() {
        MappingPluginPipeline pipeline = new MappingPluginPipeline();
        MappingExecutionContext context = MappingExecutionContext.from(
                Map.of("enabled", "Y"),
                SchemaFieldTypeEnum.JSON,
                Map.of(),
                CompiledMappingPlan.builder().mappingId(10L).steps(List.of()).build());
        MappingFieldStep step = MappingFieldStep.builder()
                .sourceFieldPath("/enabled")
                .targetFieldCode("enabled")
                .targetFieldType(FieldTypeEnum.BOOLEAN.getCode())
                .required(false)
                .typeConversionRule(TypeConversionRule.builder()
                        .type(TypeConversionType.BOOLEAN_NORMALIZE)
                        .trueValues(List.of("Y", "1"))
                        .falseValues(List.of("N", "0"))
                        .build())
                .build();

        MappingPluginResult result = pipeline.execute(context, step);

        assertThat(result.getFinalValue()).isEqualTo(Boolean.TRUE);
        assertThat(result.isTypeConversionApplied()).isTrue();
    }

    @Test
    void executeParsesNumberValueWithBuiltInTypeConversionPlugin() {
        MappingPluginPipeline pipeline = new MappingPluginPipeline();
        MappingExecutionContext context = MappingExecutionContext.from(
                Map.of("objectId", "1001"),
                SchemaFieldTypeEnum.JSON,
                Map.of(),
                CompiledMappingPlan.builder().mappingId(10L).steps(List.of()).build());
        MappingFieldStep step = MappingFieldStep.builder()
                .sourceFieldPath("/objectId")
                .targetFieldCode("objectId")
                .targetFieldType(FieldTypeEnum.NUMBER.getCode())
                .required(false)
                .typeConversionRule(TypeConversionRule.builder()
                        .type(TypeConversionType.NUMBER_NORMALIZE)
                        .numberType("LONG")
                        .build())
                .build();

        MappingPluginResult result = pipeline.execute(context, step);

        assertThat(result.getFinalValue()).isEqualTo(1001L);
        assertThat(result.isTypeConversionApplied()).isTrue();
    }

    @Test
    void executeConvertsStringToLowerCaseWithBuiltInTypeConversionPlugin() {
        MappingPluginPipeline pipeline = new MappingPluginPipeline();
        MappingExecutionContext context = MappingExecutionContext.from(
                Map.of("status", "PaId"),
                SchemaFieldTypeEnum.JSON,
                Map.of(),
                CompiledMappingPlan.builder().mappingId(10L).steps(List.of()).build());
        MappingFieldStep step = MappingFieldStep.builder()
                .sourceFieldPath("/status")
                .targetFieldCode("status")
                .targetFieldType(FieldTypeEnum.STRING.getCode())
                .required(false)
                .typeConversionRule(TypeConversionRule.builder()
                        .type(TypeConversionType.STRING_LOWER_CASE)
                        .build())
                .build();

        MappingPluginResult result = pipeline.execute(context, step);

        assertThat(result.getFinalValue()).isEqualTo("paid");
        assertThat(result.isTypeConversionApplied()).isTrue();
    }

    @Test
    void executeConvertsArrayValuesWithBuiltInTypeConversionPlugins() {
        MappingPluginPipeline pipeline = new MappingPluginPipeline();
        MappingExecutionContext context = MappingExecutionContext.from(
                List.of(
                        Map.of("enabled", "Y", "amount", "1.234"),
                        Map.of("enabled", "N", "amount", "5.678")),
                SchemaFieldTypeEnum.JSON_ARRAY,
                List.of(),
                CompiledMappingPlan.builder().mappingId(10L).steps(List.of()).build());
        MappingFieldStep booleanStep = MappingFieldStep.builder()
                .sourceFieldPath("/enabled")
                .targetFieldCode("enabled")
                .targetFieldType(FieldTypeEnum.ARRAY_BOOLEAN.getCode())
                .required(false)
                .typeConversionRule(TypeConversionRule.builder()
                        .type(TypeConversionType.BOOLEAN_NORMALIZE)
                        .trueValues(List.of("Y"))
                        .falseValues(List.of("N"))
                        .build())
                .build();
        MappingFieldStep decimalStep = MappingFieldStep.builder()
                .sourceFieldPath("/amount")
                .targetFieldCode("amount")
                .targetFieldType(FieldTypeEnum.ARRAY_BIG_DECIMAL.getCode())
                .required(false)
                .typeConversionRule(TypeConversionRule.builder()
                        .type(TypeConversionType.DECIMAL_SCALE)
                        .scale(2)
                        .roundingMode("HALF_UP")
                        .build())
                .build();

        MappingPluginResult booleanResult = pipeline.execute(context, booleanStep);
        MappingPluginResult decimalResult = pipeline.execute(context, decimalStep);

        assertThat(booleanResult.getFinalValue()).isEqualTo(List.of(Boolean.TRUE, Boolean.FALSE));
        assertThat(((List<?>) decimalResult.getFinalValue()).stream()
                .map(BigDecimal.class::cast)
                .toList())
                .containsExactly(new BigDecimal("1.23"), new BigDecimal("5.68"));
    }

    private record EqualsConditionPlugin(MappingValueReader valueReader) implements MappingConditionPlugin {

        @Override
        public boolean supports(MappingConditionRule rule) {
            return rule != null && rule.getOperator() == MappingConditionOperator.EQ;
        }

        @Override
        public boolean shouldMap(MappingExecutionContext context, MappingFieldStep step) {
            MappingConditionRule rule = step.getConditionRule();
            Object leftValue = valueReader.readSourceValue(context, rule.getLeftPath());
            return rule.getRightValue().equals(String.valueOf(leftValue));
        }
    }

    private static class TestStaticDefaultValuePlugin implements DefaultValuePlugin {

        @Override
        public boolean supports(DefaultValueRule rule) {
            return rule != null && rule.getType() == DefaultValueType.STATIC;
        }

        @Override
        public Object provide(MappingExecutionContext context, MappingFieldStep step) {
            return step.getDefaultValueRule().getValue();
        }
    }

}
