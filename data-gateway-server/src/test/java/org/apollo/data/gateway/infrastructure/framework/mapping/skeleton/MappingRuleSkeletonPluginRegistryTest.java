package org.apollo.data.gateway.infrastructure.framework.mapping.skeleton;

import com.fasterxml.jackson.databind.node.ObjectNode;
import org.apollo.data.gateway.domain.model.vo.mapping.MappingRuleSkeletonVO;
import org.apollo.data.gateway.infrastructure.framework.mapping.DefaultValueRule;
import org.apollo.data.gateway.infrastructure.framework.mapping.DefaultValueType;
import org.apollo.data.gateway.infrastructure.framework.mapping.ComposeRule;
import org.apollo.data.gateway.infrastructure.framework.mapping.ComposeRuleType;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingConditionOperator;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingConditionRule;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingRuleConfig;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingRuleSkeletonFieldNames;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingRuleSkeletonProvider;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingRuleType;
import org.apollo.data.gateway.infrastructure.framework.mapping.ParamSpec;
import org.apollo.data.gateway.infrastructure.framework.mapping.RuleConfigSpec;
import org.apollo.data.gateway.infrastructure.framework.mapping.TypeConversionRule;
import org.apollo.data.gateway.infrastructure.framework.mapping.TypeConversionType;
import org.apollo.data.gateway.infrastructure.framework.resolver.DataMappingRequestResolver;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class MappingRuleSkeletonPluginRegistryTest {

    private final MappingRuleSkeletonPluginRegistry registry = new MappingRuleSkeletonPluginRegistry();

    @Test
    void listSkeletonsComesFromRuleSkeletonPluginsInRuleTypeOrder() {
        List<MappingRuleSkeletonVO> skeletons = registry.listSkeletons();

        assertThat(skeletons)
                .extracting(MappingRuleSkeletonVO::getRuleType)
                .containsExactly(
                        MappingRuleType.DEFAULT.name(),
                        MappingRuleType.CONDITION.name(),
                        MappingRuleType.COMPOSE.name(),
                        MappingRuleType.TYPE_CONVERSION.name());
    }

    @Test
    void ruleConfigSpecsAreAggregatedFromPlugins() {
        Map<String, RuleConfigSpec> specs = registry.ruleConfigSpecs();

        assertThat(specs).containsKeys(
                "DEFAULT:STATIC",
                "CONDITION:NOT_EMPTY",
                "COMPOSE:TEMPLATE",
                "TYPE_CONVERSION:DECIMAL_SCALE");
        assertThat(specs.get("CONDITION:NOT_EMPTY").allowedFields())
                .containsExactly(
                        MappingRuleSkeletonFieldNames.FIELD_LEFT_PATH,
                        MappingRuleSkeletonFieldNames.FIELD_OPERATOR);
        assertThat(specs.get("CONDITION:NOT_EMPTY").key()).isEqualTo("CONDITION:NOT_EMPTY");
        assertThat(specs.get("TYPE_CONVERSION:DECIMAL_SCALE").requiredFields())
                .containsExactly("type", "scale", "roundingMode");
    }

    @Test
    void paramSpecsAreAggregatedFromPlugins() {
        Map<String, ParamSpec> specs = registry.paramSpecs();

        assertThat(specs).containsKeys(
                "sourceFieldPath",
                "sourceFieldPaths",
                "value",
                "sourcePattern",
                "roundingMode");
        assertThat(specs.get("sourceFieldPath").type().name()).isEqualTo("SOURCE_FIELD_PATH");
        assertThat(specs.get("roundingMode").options()).isNotEmpty();
    }

    @Test
    void templateParamResolutionIsDelegatedToOwningPlugin() {
        MappingRuleConfig unresolvedCondition = new MappingRuleConfig()
                .setConditionRule(MappingConditionRule.builder()
                        .leftPath("${sourceFieldPath}")
                        .operator(MappingConditionOperator.EQ)
                        .rightValue("PAID")
                        .build());
        MappingRuleConfig resolvedCondition = new MappingRuleConfig()
                .setConditionRule(MappingConditionRule.builder()
                        .leftPath("/status")
                        .operator(MappingConditionOperator.EQ)
                        .rightValue("PAID")
                        .build());
        MappingRuleConfig resolvedTypeConversion = new MappingRuleConfig()
                .setTypeConversionRule(TypeConversionRule.builder()
                        .type(TypeConversionType.DECIMAL_SCALE)
                        .scale(2)
                        .roundingMode("HALF_UP")
                        .build());

        assertThat(registry.isTemplateParamResolved("sourceFieldPath", unresolvedCondition)).isFalse();
        assertThat(registry.isTemplateParamResolved("sourceFieldPath", resolvedCondition)).isTrue();
        assertThat(registry.isTemplateParamResolved("roundingMode", resolvedTypeConversion)).isTrue();
        assertThat(registry.isTemplateParamResolved("unknown", new MappingRuleConfig())).isTrue();
    }

    @Test
    void defaultTemplateParamNamesAreDelegatedToRuleTypePlugin() {
        ObjectNode staticDefaultRule = DataMappingRequestResolver.OBJECT_MAPPER.createObjectNode()
                .put(MappingRuleSkeletonFieldNames.FIELD_TYPE, DefaultValueType.STATIC.name());
        ObjectNode configDefaultRule = DataMappingRequestResolver.OBJECT_MAPPER.createObjectNode()
                .put(MappingRuleSkeletonFieldNames.FIELD_TYPE, DefaultValueType.CONFIG.name());
        ObjectNode decimalScaleRule = DataMappingRequestResolver.OBJECT_MAPPER.createObjectNode()
                .put(MappingRuleSkeletonFieldNames.FIELD_TYPE, TypeConversionType.DECIMAL_SCALE.name());

        assertThat(registry.defaultTemplateParamNames(MappingRuleType.DEFAULT, staticDefaultRule))
                .containsExactly(MappingRuleSkeletonFieldNames.PARAM_VALUE);
        assertThat(registry.defaultTemplateParamNames(MappingRuleType.DEFAULT, configDefaultRule))
                .containsExactly(MappingRuleSkeletonFieldNames.PARAM_KEY);
        assertThat(registry.defaultTemplateParamNames(MappingRuleType.TYPE_CONVERSION, decimalScaleRule))
                .containsExactly(
                        MappingRuleSkeletonFieldNames.PARAM_SCALE,
                        MappingRuleSkeletonFieldNames.PARAM_ROUNDING_MODE);
    }

    @Test
    void typeFieldIsDeclaredByRuleTypePlugin() {
        assertThat(registry.typeField(MappingRuleType.DEFAULT))
                .contains(MappingRuleSkeletonFieldNames.FIELD_TYPE);
        assertThat(registry.typeField(MappingRuleType.CONDITION))
                .contains(MappingRuleSkeletonFieldNames.FIELD_OPERATOR);
        assertThat(registry.typeField(MappingRuleType.TYPE_CONVERSION))
                .contains(MappingRuleSkeletonFieldNames.FIELD_TYPE);
    }

    @Test
    void mergeTemplateRuleDelegatesToConditionPlugin() {
        MappingRuleConfig bindingRuleConfig = new MappingRuleConfig()
                .setConditionRule(MappingConditionRule.builder()
                        .rightValue("SUCCESS")
                        .build());
        MappingRuleConfig templateRuleConfig = new MappingRuleConfig()
                .setConditionRule(MappingConditionRule.builder()
                        .leftPath("${sourceFieldPath}")
                        .operator(MappingConditionOperator.EQ)
                        .rightValue("${rightValue}")
                        .build());

        registry.mergeTemplateRule(
                MappingRuleType.CONDITION,
                bindingRuleConfig,
                templateRuleConfig,
                new RuleTemplateBindingContext(null, "/status"));

        assertThat(bindingRuleConfig.getConditionRule().getLeftPath()).isEqualTo("/status");
        assertThat(bindingRuleConfig.getConditionRule().getOperator()).isEqualTo(MappingConditionOperator.EQ);
        assertThat(bindingRuleConfig.getConditionRule().getRightValue()).isEqualTo("SUCCESS");
    }

    @Test
    void mergeTemplateRuleDelegatesToComposePlugin() {
        MappingRuleConfig bindingRuleConfig = new MappingRuleConfig()
                .setComposeRule(ComposeRule.builder()
                        .sourceFieldPaths(List.of("/files/fileName", "/files/fileUrl"))
                        .separator(":")
                        .build());
        MappingRuleConfig templateRuleConfig = new MappingRuleConfig()
                .setComposeRule(ComposeRule.builder()
                        .type(ComposeRuleType.TEMPLATE)
                        .sourceFieldPaths(List.of("${sourceFieldPaths}"))
                        .separator("${separator}")
                        .build());

        registry.mergeTemplateRule(
                MappingRuleType.COMPOSE,
                bindingRuleConfig,
                templateRuleConfig,
                new RuleTemplateBindingContext(null, null));

        assertThat(bindingRuleConfig.getComposeRule().getSourceFieldPaths())
                .containsExactly("/files/fileName", "/files/fileUrl");
        assertThat(bindingRuleConfig.getComposeRule().getSeparator()).isEqualTo(":");
        assertThat(bindingRuleConfig.getComposeRule().getTemplate()).isEqualTo("${fileName}:${fileUrl}");
    }

    @Test
    void mergeTemplateRuleDelegatesToTypeConversionPlugin() {
        ObjectNode templateRuleNode = DataMappingRequestResolver.OBJECT_MAPPER.createObjectNode()
                .put(MappingRuleSkeletonFieldNames.PARAM_SCALE, "${scale}");
        MappingRuleConfig bindingRuleConfig = new MappingRuleConfig()
                .setTypeConversionRule(TypeConversionRule.builder()
                        .scale(4)
                        .roundingMode("HALF_UP")
                        .build());
        MappingRuleConfig templateRuleConfig = new MappingRuleConfig()
                .setTypeConversionRule(TypeConversionRule.builder()
                        .type(TypeConversionType.DECIMAL_SCALE)
                        .roundingMode("${roundingMode}")
                        .build());

        registry.mergeTemplateRule(
                MappingRuleType.TYPE_CONVERSION,
                bindingRuleConfig,
                templateRuleConfig,
                new RuleTemplateBindingContext(templateRuleNode, null));

        assertThat(bindingRuleConfig.getTypeConversionRule().getType()).isEqualTo(TypeConversionType.DECIMAL_SCALE);
        assertThat(bindingRuleConfig.getTypeConversionRule().getScale()).isEqualTo(4);
        assertThat(bindingRuleConfig.getTypeConversionRule().getRoundingMode()).isEqualTo("HALF_UP");
    }

    @Test
    void ruleConfigSlotOperationsAreDelegatedToRuleTypePlugin() {
        MappingRuleConfig targetRuleConfig = new MappingRuleConfig();
        MappingRuleConfig sourceRuleConfig = new MappingRuleConfig()
                .setDefaultValueRule(DefaultValueRule.builder()
                        .type(DefaultValueType.STATIC)
                        .value("UNKNOWN")
                        .build());

        assertThat(registry.hasRuleConfig(MappingRuleType.DEFAULT, targetRuleConfig)).isFalse();

        registry.mergeRuleConfig(MappingRuleType.DEFAULT, targetRuleConfig, sourceRuleConfig);

        assertThat(registry.hasRuleConfig(MappingRuleType.DEFAULT, targetRuleConfig)).isTrue();
        assertThat(targetRuleConfig.getDefaultValueRule().getValue()).isEqualTo("UNKNOWN");
    }
}
