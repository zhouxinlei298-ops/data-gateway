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
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingRuleNumberType;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingRuleRoundingMode;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingRuleSkeletonComponent;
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
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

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
    void defaultRegistryCoversEveryRuleTypeExactlyOnce() {
        assertThat(registry.ruleTypes())
                .containsExactly(MappingRuleType.values());
    }

    @Test
    void ruleClassIsBoundToOwningRuleTypePlugin() {
        assertThat(registry.ruleClass(MappingRuleType.DEFAULT)).contains(DefaultValueRule.class);
        assertThat(registry.ruleClass(MappingRuleType.CONDITION)).contains(MappingConditionRule.class);
        assertThat(registry.ruleClass(MappingRuleType.COMPOSE)).contains(ComposeRule.class);
        assertThat(registry.ruleClass(MappingRuleType.TYPE_CONVERSION)).contains(TypeConversionRule.class);
    }

    @Test
    void registryRejectsMissingRuleTypePlugin() {
        assertThatThrownBy(() -> new MappingRuleSkeletonPluginRegistry(List.of(
                new DefaultRuleSkeletonPlugin(),
                new ConditionRuleSkeletonPlugin(),
                new ComposeRuleSkeletonPlugin())))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("映射规则骨架插件缺失")
                .hasMessageContaining(MappingRuleType.TYPE_CONVERSION.name());
    }

    @Test
    void registryRejectsDuplicateRuleTypePlugin() {
        assertThatThrownBy(() -> new MappingRuleSkeletonPluginRegistry(List.of(
                new DefaultRuleSkeletonPlugin(),
                new DefaultRuleSkeletonPlugin(),
                new ConditionRuleSkeletonPlugin(),
                new ComposeRuleSkeletonPlugin(),
                new TypeConversionRuleSkeletonPlugin())))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("映射规则骨架插件重复")
                .hasMessageContaining(MappingRuleType.DEFAULT.name());
    }

    @Test
    void registryRejectsDuplicateRuleClassBinding() {
        assertThatThrownBy(() -> new MappingRuleSkeletonPluginRegistry(List.of(
                new DefaultRuleSkeletonPlugin(),
                new ConditionRuleSkeletonPlugin(),
                new ComposeRuleSkeletonPlugin(),
                new DuplicateDefaultRuleClassSkeletonPlugin())))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("映射规则骨架规则类重复")
                .hasMessageContaining(DefaultValueRule.class.getName());
    }

    @Test
    void registryRejectsRuleFieldsThatDoNotMatchActualRuleProperties() {
        assertThatThrownBy(() -> new MappingRuleSkeletonPluginRegistry(List.of(
                new DefaultRuleSkeletonPlugin(),
                new ConditionRuleSkeletonPlugin(),
                new ComposeRuleSkeletonPlugin(),
                new BrokenRuleFieldContractSkeletonPlugin())))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("映射规则字段契约不一致")
                .hasMessageContaining(BrokenRuleFieldContract.class.getName());
    }

    @Test
    void registryRejectsSkeletonFieldsOutsideRuleFieldsContract() {
        assertThatThrownBy(() -> new MappingRuleSkeletonPluginRegistry(List.of(
                new DefaultRuleSkeletonPlugin(),
                new ConditionRuleSkeletonPlugin(),
                new ComposeRuleSkeletonPlugin(),
                new WrongSkeletonFieldContractPlugin())))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("规则骨架字段未在规则类 Fields 中声明")
                .hasMessageContaining(DefaultValueRule.Fields.VALUE);
    }

    @Test
    void registryRejectsTemplateParamFieldsOutsideRuleFieldsContract() {
        assertThatThrownBy(() -> new MappingRuleSkeletonPluginRegistry(List.of(
                new DefaultRuleSkeletonPlugin(),
                new ConditionRuleSkeletonPlugin(),
                new ComposeRuleSkeletonPlugin(),
                new WrongTemplateParamFieldContractPlugin())))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("规则模板参数字段未在规则类 Fields 中声明")
                .hasMessageContaining("unknownParam");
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
                        MappingConditionRule.Fields.LEFT_PATH,
                        MappingConditionRule.Fields.OPERATOR);
        assertThat(specs.get("CONDITION:NOT_EMPTY").key()).isEqualTo("CONDITION:NOT_EMPTY");
        assertThat(specs.get("TYPE_CONVERSION:DECIMAL_SCALE").requiredFields())
                .containsExactly("type", "scale", "roundingMode");
    }

    @Test
    void defaultRuleSkeletonDoesNotExposeFieldMappingSubtype() {
        MappingRuleSkeletonVO defaultSkeleton = registry.listSkeletons().stream()
                .filter(skeleton -> MappingRuleType.DEFAULT.name().equals(skeleton.getRuleType()))
                .findFirst()
                .orElseThrow();

        assertThat(defaultSkeleton.getSubtypes())
                .extracting(MappingRuleSkeletonVO.Subtype::getValue)
                .containsExactly(
                        DefaultValueType.STATIC.name(),
                        DefaultValueType.CONFIG.name(),
                        DefaultValueType.EXPRESSION.name());

        assertThat(registry.ruleConfigSpecs().keySet())
                .doesNotContain("DEFAULT:FIELD_MAPPING");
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
                .put(DefaultValueRule.Fields.TYPE, DefaultValueType.STATIC.name());
        ObjectNode configDefaultRule = DataMappingRequestResolver.OBJECT_MAPPER.createObjectNode()
                .put(DefaultValueRule.Fields.TYPE, DefaultValueType.CONFIG.name());
        ObjectNode decimalScaleRule = DataMappingRequestResolver.OBJECT_MAPPER.createObjectNode()
                .put(TypeConversionRule.Fields.TYPE, TypeConversionType.DECIMAL_SCALE.name());

        assertThat(registry.defaultTemplateParamNames(MappingRuleType.DEFAULT, staticDefaultRule))
                .containsExactly(DefaultValueRule.Fields.VALUE);
        assertThat(registry.defaultTemplateParamNames(MappingRuleType.DEFAULT, configDefaultRule))
                .containsExactly(DefaultValueRule.Fields.KEY);
        assertThat(registry.defaultTemplateParamNames(MappingRuleType.TYPE_CONVERSION, decimalScaleRule))
                .containsExactly(
                        TypeConversionRule.Fields.SCALE,
                        TypeConversionRule.Fields.ROUNDING_MODE);
    }

    @Test
    void typeFieldIsDeclaredByRuleTypePlugin() {
        assertThat(registry.typeField(MappingRuleType.DEFAULT))
                .contains(DefaultValueRule.Fields.TYPE);
        assertThat(registry.typeField(MappingRuleType.CONDITION))
                .contains(MappingConditionRule.Fields.OPERATOR);
        assertThat(registry.typeField(MappingRuleType.TYPE_CONVERSION))
                .contains(TypeConversionRule.Fields.TYPE);
    }

    @Test
    void skeletonSubtypesCoverEveryRuleSubtypeEnumExactly() {
        assertThat(subtypeValues(MappingRuleType.DEFAULT))
                .containsExactlyElementsOf(enumNames(DefaultValueType.values()));
        assertThat(subtypeValues(MappingRuleType.CONDITION))
                .containsExactlyElementsOf(enumNames(MappingConditionOperator.values()));
        assertThat(subtypeValues(MappingRuleType.COMPOSE))
                .containsExactlyElementsOf(enumNames(ComposeRuleType.values()));
        assertThat(subtypeValues(MappingRuleType.TYPE_CONVERSION))
                .containsExactlyElementsOf(enumNames(TypeConversionType.values()));
    }

    @Test
    void everySkeletonSubtypeHasMatchingRuleConfigSpecWithTypeField() {
        Map<String, RuleConfigSpec> specs = registry.ruleConfigSpecs();

        for (MappingRuleSkeletonVO skeleton : registry.listSkeletons()) {
            MappingRuleType ruleType = MappingRuleType.valueOf(skeleton.getRuleType());
            String typeField = skeleton.getTypeField();

            for (MappingRuleSkeletonVO.Subtype subtype : skeleton.getSubtypes()) {
                RuleConfigSpec spec = specs.get(ruleType.name() + ":" + subtype.getValue());

                assertThat(spec)
                        .as("rule config spec for %s:%s", ruleType, subtype.getValue())
                        .isNotNull();
                assertThat(spec.allowedFields())
                        .as("allowed fields for %s:%s must include type field", ruleType, subtype.getValue())
                        .contains(typeField);
                assertThat(spec.requiredFields())
                        .as("required fields for %s:%s must include type field", ruleType, subtype.getValue())
                        .contains(typeField);
            }
        }
    }

    @Test
    void skeletonFieldsMatchRuleConfigSpecAllowedFields() {
        Map<String, RuleConfigSpec> specs = registry.ruleConfigSpecs();

        for (MappingRuleSkeletonVO skeleton : registry.listSkeletons()) {
            MappingRuleType ruleType = MappingRuleType.valueOf(skeleton.getRuleType());
            String typeField = skeleton.getTypeField();

            for (MappingRuleSkeletonVO.Subtype subtype : skeleton.getSubtypes()) {
                RuleConfigSpec spec = specs.get(ruleType.name() + ":" + subtype.getValue());
                Set<String> skeletonFields = subtype.getFields().stream()
                        .map(MappingRuleSkeletonVO.Field::getName)
                        .collect(java.util.stream.Collectors.toCollection(java.util.LinkedHashSet::new));

                assertThat(spec.allowedFields())
                        .as("allowed fields for %s:%s must match skeleton fields plus type field", ruleType, subtype.getValue())
                        .containsExactlyInAnyOrderElementsOf(union(skeletonFields, typeField));
            }
        }
    }

    @Test
    void selectSkeletonFieldsExposeOptionsFromBackendEnums() {
        MappingRuleSkeletonVO typeConversionSkeleton = skeleton(MappingRuleType.TYPE_CONVERSION);

        assertThat(field(typeConversionSkeleton, TypeConversionType.DECIMAL_SCALE.name(), TypeConversionRule.Fields.ROUNDING_MODE)
                .getComponent()).isEqualTo(MappingRuleSkeletonComponent.SELECT.value());
        assertThat(field(typeConversionSkeleton, TypeConversionType.DECIMAL_SCALE.name(), TypeConversionRule.Fields.ROUNDING_MODE)
                .getOptions())
                .extracting(MappingRuleSkeletonVO.Option::getValue)
                .containsExactlyElementsOf(enumNames(MappingRuleRoundingMode.values()));

        assertThat(field(typeConversionSkeleton, TypeConversionType.NUMBER_NORMALIZE.name(), TypeConversionRule.Fields.NUMBER_TYPE)
                .getComponent()).isEqualTo(MappingRuleSkeletonComponent.SELECT.value());
        assertThat(field(typeConversionSkeleton, TypeConversionType.NUMBER_NORMALIZE.name(), TypeConversionRule.Fields.NUMBER_TYPE)
                .getOptions())
                .extracting(MappingRuleSkeletonVO.Option::getValue)
                .containsExactlyElementsOf(enumNames(MappingRuleNumberType.values()));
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
                .put(TypeConversionRule.Fields.SCALE, "${scale}");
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

    private List<String> subtypeValues(MappingRuleType ruleType) {
        return skeleton(ruleType).getSubtypes().stream()
                .map(MappingRuleSkeletonVO.Subtype::getValue)
                .toList();
    }

    private MappingRuleSkeletonVO skeleton(MappingRuleType ruleType) {
        return registry.listSkeletons().stream()
                .filter(skeleton -> ruleType.name().equals(skeleton.getRuleType()))
                .findFirst()
                .orElseThrow();
    }

    private MappingRuleSkeletonVO.Field field(MappingRuleSkeletonVO skeleton, String subtypeValue, String fieldName) {
        return skeleton.getSubtypes().stream()
                .filter(subtype -> subtypeValue.equals(subtype.getValue()))
                .flatMap(subtype -> subtype.getFields().stream())
                .filter(field -> fieldName.equals(field.getName()))
                .findFirst()
                .orElseThrow();
    }

    private static List<String> enumNames(Enum<?>[] values) {
        return java.util.Arrays.stream(values)
                .map(Enum::name)
                .toList();
    }

    private static Set<String> union(Set<String> values, String value) {
        java.util.LinkedHashSet<String> union = new java.util.LinkedHashSet<>(values);
        union.add(value);
        return union;
    }

    private static class DuplicateDefaultRuleClassSkeletonPlugin extends DefaultRuleSkeletonPlugin {

        @Override
        public MappingRuleType ruleType() {
            return MappingRuleType.TYPE_CONVERSION;
        }
    }

    private static class BrokenRuleFieldContractSkeletonPlugin implements MappingRuleSkeletonPlugin<BrokenRuleFieldContract> {

        private final TypeConversionRuleSkeletonPlugin delegate = new TypeConversionRuleSkeletonPlugin();

        @Override
        public MappingRuleType ruleType() {
            return MappingRuleType.TYPE_CONVERSION;
        }

        @Override
        public Class<BrokenRuleFieldContract> ruleClass() {
            return BrokenRuleFieldContract.class;
        }

        @Override
        public MappingRuleSkeletonVO skeleton() {
            return delegate.skeleton();
        }

        @Override
        public Map<String, RuleConfigSpec> ruleConfigSpecs() {
            return delegate.ruleConfigSpecs();
        }
    }

    private static class WrongSkeletonFieldContractPlugin implements MappingRuleSkeletonPlugin<TypeConversionRule> {

        private final DefaultRuleSkeletonPlugin delegate = new DefaultRuleSkeletonPlugin();

        @Override
        public MappingRuleType ruleType() {
            return MappingRuleType.TYPE_CONVERSION;
        }

        @Override
        public Class<TypeConversionRule> ruleClass() {
            return TypeConversionRule.class;
        }

        @Override
        public MappingRuleSkeletonVO skeleton() {
            return delegate.skeleton();
        }

        @Override
        public Map<String, RuleConfigSpec> ruleConfigSpecs() {
            return delegate.ruleConfigSpecs();
        }
    }

    private static class WrongTemplateParamFieldContractPlugin extends TypeConversionRuleSkeletonPlugin {

        @Override
        public Map<String, ParamSpec> paramSpecs() {
            Map<String, ParamSpec> specs = new java.util.LinkedHashMap<>(super.paramSpecs());
            specs.put("unknownParam", new ParamSpec("unknownParam", "错误参数",
                    org.apollo.data.gateway.infrastructure.framework.mapping.MappingRuleTemplateParamType.TEXT,
                    null, null, null));
            return specs;
        }
    }

    private static class BrokenRuleFieldContract {

        public static final class Fields {

            public static final String TYPE = "type";
            public static final String MISSING = "missing";

            private Fields() {
            }
        }

        private String type;
        private String actual;
    }
}
