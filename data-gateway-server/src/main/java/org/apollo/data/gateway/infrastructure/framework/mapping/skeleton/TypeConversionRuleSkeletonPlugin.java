package org.apollo.data.gateway.infrastructure.framework.mapping.skeleton;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apollo.data.gateway.domain.model.vo.mapping.MappingRuleSkeletonVO;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingRuleConfig;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingRuleNumberType;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingRuleRoundingMode;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingRuleSkeletonComponent;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingRuleSkeletonFieldNames;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingRuleTemplateParamType;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingRuleType;
import org.apollo.data.gateway.infrastructure.framework.mapping.ParamSpec;
import org.apollo.data.gateway.infrastructure.framework.mapping.RuleConfigSpec;
import org.apollo.data.gateway.infrastructure.framework.mapping.TypeConversionRule;
import org.apollo.data.gateway.infrastructure.framework.mapping.TypeConversionType;
import org.apache.commons.collections4.CollectionUtils;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
public class TypeConversionRuleSkeletonPlugin extends AbstractMappingRuleSkeletonPlugin {

    private static final List<MappingRuleSkeletonVO.Option> ROUNDING_MODE_OPTIONS = List.of(
            Arrays.stream(MappingRuleRoundingMode.values())
                    .map(item -> new MappingRuleSkeletonVO.Option().setLabel(item.label()).setValue(item.name()))
                    .toArray(MappingRuleSkeletonVO.Option[]::new));

    private static final List<MappingRuleSkeletonVO.Option> NUMBER_TYPE_OPTIONS = List.of(
            Arrays.stream(MappingRuleNumberType.values())
                    .map(item -> new MappingRuleSkeletonVO.Option().setLabel(item.label()).setValue(item.name()))
                    .toArray(MappingRuleSkeletonVO.Option[]::new));

    @Override
    public MappingRuleType ruleType() {
        return MappingRuleType.TYPE_CONVERSION;
    }

    @Override
    public MappingRuleSkeletonVO skeleton() {
        return new MappingRuleSkeletonVO()
                .setRuleType(ruleType().name())
                .setTypeField(MappingRuleSkeletonFieldNames.FIELD_TYPE)
                .setTypeLabel("转换类型")
                .setSubtypes(List.of(
                        subtype(TypeConversionType.DATE_FORMAT.name(), "日期格式转换", "TypeConversionRule.type=DATE_FORMAT，需要 sourcePattern 和 targetPattern。",
                                List.of(
                                        field(MappingRuleSkeletonFieldNames.PARAM_SOURCE_PATTERN, "源日期格式", MappingRuleSkeletonComponent.INPUT, null, null),
                                        field(MappingRuleSkeletonFieldNames.PARAM_TARGET_PATTERN, "目标日期格式", MappingRuleSkeletonComponent.INPUT, null, null)
                                )),
                        subtype(TypeConversionType.DECIMAL_SCALE.name(), "小数精度转换", "TypeConversionRule.type=DECIMAL_SCALE，需要 scale 和 roundingMode。",
                                List.of(
                                        field(MappingRuleSkeletonFieldNames.PARAM_SCALE, "小数位数", MappingRuleSkeletonComponent.INPUT, null, null),
                                        field(MappingRuleSkeletonFieldNames.PARAM_ROUNDING_MODE, "舍入模式", MappingRuleSkeletonComponent.SELECT, null, ROUNDING_MODE_OPTIONS)
                                )),
                        subtype(TypeConversionType.BOOLEAN_NORMALIZE.name(), "布尔值标准化", "TypeConversionRule.type=BOOLEAN_NORMALIZE，需要 trueValues 和 falseValues。",
                                List.of(
                                        field(MappingRuleSkeletonFieldNames.PARAM_TRUE_VALUES, "真值集合", MappingRuleSkeletonComponent.TAGS, null, null),
                                        field(MappingRuleSkeletonFieldNames.PARAM_FALSE_VALUES, "假值集合", MappingRuleSkeletonComponent.TAGS, null, null)
                                )),
                        subtype(TypeConversionType.NUMBER_NORMALIZE.name(), "数字类型转换", "TypeConversionRule.type=NUMBER_NORMALIZE，需要 numberType。",
                                List.of(field(MappingRuleSkeletonFieldNames.PARAM_NUMBER_TYPE, "数字类型", MappingRuleSkeletonComponent.SELECT, null, NUMBER_TYPE_OPTIONS)))
                ));
    }

    @Override
    public Map<String, RuleConfigSpec> ruleConfigSpecs() {
        Map<String, RuleConfigSpec> specs = new LinkedHashMap<>();
        putRuleSpec(specs, ruleType().name(), TypeConversionType.DATE_FORMAT.name(),
                List.of(MappingRuleSkeletonFieldNames.FIELD_TYPE,
                        MappingRuleSkeletonFieldNames.PARAM_SOURCE_PATTERN,
                        MappingRuleSkeletonFieldNames.PARAM_TARGET_PATTERN),
                List.of(MappingRuleSkeletonFieldNames.FIELD_TYPE,
                        MappingRuleSkeletonFieldNames.PARAM_SOURCE_PATTERN,
                        MappingRuleSkeletonFieldNames.PARAM_TARGET_PATTERN));
        putRuleSpec(specs, ruleType().name(), TypeConversionType.DECIMAL_SCALE.name(),
                List.of(MappingRuleSkeletonFieldNames.FIELD_TYPE,
                        MappingRuleSkeletonFieldNames.PARAM_SCALE,
                        MappingRuleSkeletonFieldNames.PARAM_ROUNDING_MODE),
                List.of(MappingRuleSkeletonFieldNames.FIELD_TYPE,
                        MappingRuleSkeletonFieldNames.PARAM_SCALE,
                        MappingRuleSkeletonFieldNames.PARAM_ROUNDING_MODE));
        putRuleSpec(specs, ruleType().name(), TypeConversionType.BOOLEAN_NORMALIZE.name(),
                List.of(MappingRuleSkeletonFieldNames.FIELD_TYPE,
                        MappingRuleSkeletonFieldNames.PARAM_TRUE_VALUES,
                        MappingRuleSkeletonFieldNames.PARAM_FALSE_VALUES),
                List.of(MappingRuleSkeletonFieldNames.FIELD_TYPE,
                        MappingRuleSkeletonFieldNames.PARAM_TRUE_VALUES,
                        MappingRuleSkeletonFieldNames.PARAM_FALSE_VALUES));
        putRuleSpec(specs, ruleType().name(), TypeConversionType.NUMBER_NORMALIZE.name(),
                List.of(MappingRuleSkeletonFieldNames.FIELD_TYPE, MappingRuleSkeletonFieldNames.PARAM_NUMBER_TYPE),
                List.of(MappingRuleSkeletonFieldNames.FIELD_TYPE, MappingRuleSkeletonFieldNames.PARAM_NUMBER_TYPE));
        return specs;
    }

    @Override
    public Map<String, ParamSpec> paramSpecs() {
        Map<String, ParamSpec> specs = new LinkedHashMap<>();
        putParamSpec(specs, MappingRuleSkeletonFieldNames.PARAM_SOURCE_PATTERN, "源日期格式", MappingRuleTemplateParamType.TEXT,
                "例如 yyyyMMdd", null, null);
        putParamSpec(specs, MappingRuleSkeletonFieldNames.PARAM_TARGET_PATTERN, "目标日期格式", MappingRuleTemplateParamType.TEXT,
                "例如 yyyy-MM-dd", null, null);
        putParamSpec(specs, MappingRuleSkeletonFieldNames.PARAM_SCALE, "小数位数", MappingRuleTemplateParamType.NUMBER,
                "请输入小数位数", null, null);
        putParamSpec(specs, MappingRuleSkeletonFieldNames.PARAM_ROUNDING_MODE, "舍入模式", MappingRuleTemplateParamType.SELECT,
                "请选择舍入模式", null, ROUNDING_MODE_OPTIONS);
        putParamSpec(specs, MappingRuleSkeletonFieldNames.PARAM_TRUE_VALUES, "真值集合", MappingRuleTemplateParamType.TEXT_ARRAY,
                "输入后回车添加，例如 true、Y、1", null, null);
        putParamSpec(specs, MappingRuleSkeletonFieldNames.PARAM_FALSE_VALUES, "假值集合", MappingRuleTemplateParamType.TEXT_ARRAY,
                "输入后回车添加，例如 false、N、0", null, null);
        putParamSpec(specs, MappingRuleSkeletonFieldNames.PARAM_NUMBER_TYPE, "数字类型", MappingRuleTemplateParamType.SELECT,
                "请选择数字类型", null, NUMBER_TYPE_OPTIONS);
        return specs;
    }

    @Override
    public List<String> defaultTemplateParamNames(JsonNode ruleNode) {
        String conversionType = text(ruleNode, MappingRuleSkeletonFieldNames.FIELD_TYPE);
        if (TypeConversionType.DATE_FORMAT.name().equals(conversionType)) {
            return List.of(MappingRuleSkeletonFieldNames.PARAM_SOURCE_PATTERN,
                    MappingRuleSkeletonFieldNames.PARAM_TARGET_PATTERN);
        }
        if (TypeConversionType.DECIMAL_SCALE.name().equals(conversionType)) {
            return List.of(MappingRuleSkeletonFieldNames.PARAM_SCALE,
                    MappingRuleSkeletonFieldNames.PARAM_ROUNDING_MODE);
        }
        if (TypeConversionType.BOOLEAN_NORMALIZE.name().equals(conversionType)) {
            return List.of(MappingRuleSkeletonFieldNames.PARAM_TRUE_VALUES,
                    MappingRuleSkeletonFieldNames.PARAM_FALSE_VALUES);
        }
        if (TypeConversionType.NUMBER_NORMALIZE.name().equals(conversionType)) {
            return List.of(MappingRuleSkeletonFieldNames.PARAM_NUMBER_TYPE);
        }
        return List.of();
    }

    @Override
    public boolean isTemplateParamResolved(String name, MappingRuleConfig ruleConfig) {
        return switch (name) {
            case MappingRuleSkeletonFieldNames.PARAM_SOURCE_PATTERN -> ruleConfig.getTypeConversionRule() != null
                    && hasText(ruleConfig.getTypeConversionRule().getSourcePattern());
            case MappingRuleSkeletonFieldNames.PARAM_TARGET_PATTERN -> ruleConfig.getTypeConversionRule() != null
                    && hasText(ruleConfig.getTypeConversionRule().getTargetPattern());
            case MappingRuleSkeletonFieldNames.PARAM_SCALE -> ruleConfig.getTypeConversionRule() != null
                    && ruleConfig.getTypeConversionRule().getScale() != null;
            case MappingRuleSkeletonFieldNames.PARAM_ROUNDING_MODE -> ruleConfig.getTypeConversionRule() != null
                    && hasText(ruleConfig.getTypeConversionRule().getRoundingMode());
            case MappingRuleSkeletonFieldNames.PARAM_TRUE_VALUES -> ruleConfig.getTypeConversionRule() != null
                    && CollectionUtils.isNotEmpty(ruleConfig.getTypeConversionRule().getTrueValues());
            case MappingRuleSkeletonFieldNames.PARAM_FALSE_VALUES -> ruleConfig.getTypeConversionRule() != null
                    && CollectionUtils.isNotEmpty(ruleConfig.getTypeConversionRule().getFalseValues());
            case MappingRuleSkeletonFieldNames.PARAM_NUMBER_TYPE -> ruleConfig.getTypeConversionRule() != null
                    && hasText(ruleConfig.getTypeConversionRule().getNumberType());
            default -> true;
        };
    }

    @Override
    public void parseRuleConfig(JsonNode ruleNode, ObjectMapper objectMapper, MappingRuleConfig ruleConfig) {
        ruleConfig.setTypeConversionRule(TypeConversionRule.builder()
                .type(enumValue(ruleNode, MappingRuleSkeletonFieldNames.FIELD_TYPE, TypeConversionType.class))
                .sourcePattern(textValue(ruleNode, MappingRuleSkeletonFieldNames.PARAM_SOURCE_PATTERN))
                .targetPattern(textValue(ruleNode, MappingRuleSkeletonFieldNames.PARAM_TARGET_PATTERN))
                .scale(integerValue(ruleNode, MappingRuleSkeletonFieldNames.PARAM_SCALE))
                .roundingMode(textValue(ruleNode, MappingRuleSkeletonFieldNames.PARAM_ROUNDING_MODE))
                .trueValues(listValue(ruleNode, MappingRuleSkeletonFieldNames.PARAM_TRUE_VALUES))
                .falseValues(listValue(ruleNode, MappingRuleSkeletonFieldNames.PARAM_FALSE_VALUES))
                .numberType(textValue(ruleNode, MappingRuleSkeletonFieldNames.PARAM_NUMBER_TYPE))
                .build());
    }

    @Override
    public boolean hasRuleConfig(MappingRuleConfig ruleConfig) {
        return ruleConfig != null && ruleConfig.getTypeConversionRule() != null;
    }

    @Override
    public void mergeRuleConfig(MappingRuleConfig targetRuleConfig, MappingRuleConfig sourceRuleConfig) {
        if (targetRuleConfig != null && sourceRuleConfig != null) {
            targetRuleConfig.setTypeConversionRule(sourceRuleConfig.getTypeConversionRule());
        }
    }

    @Override
    public void mergeTemplateRule(MappingRuleConfig bindingRuleConfig,
                                  MappingRuleConfig templateRuleConfig,
                                  RuleTemplateBindingContext context) {
        TypeConversionRule templateRule = templateRuleConfig.getTypeConversionRule();
        if (templateRule == null) {
            return;
        }
        TypeConversionRule bindingRule = bindingRuleConfig.getTypeConversionRule();
        bindingRuleConfig.setTypeConversionRule(TypeConversionRule.builder()
                .type(templateRule.getType())
                .sourcePattern(resolveStringTemplate(
                        templateRule.getSourcePattern(),
                        bindingRule == null ? null : bindingRule.getSourcePattern(),
                        placeholder(MappingRuleSkeletonFieldNames.PARAM_SOURCE_PATTERN)))
                .targetPattern(resolveStringTemplate(
                        templateRule.getTargetPattern(),
                        bindingRule == null ? null : bindingRule.getTargetPattern(),
                        placeholder(MappingRuleSkeletonFieldNames.PARAM_TARGET_PATTERN)))
                .scale(resolveIntegerTemplate(
                        context != null && context.isRuleFieldPlaceholder(MappingRuleSkeletonFieldNames.PARAM_SCALE),
                        templateRule.getScale(),
                        bindingRule == null ? null : bindingRule.getScale()))
                .roundingMode(resolveStringTemplate(
                        templateRule.getRoundingMode(),
                        bindingRule == null ? null : bindingRule.getRoundingMode(),
                        placeholder(MappingRuleSkeletonFieldNames.PARAM_ROUNDING_MODE)))
                .trueValues(resolveListTemplate(
                        templateRule.getTrueValues(),
                        bindingRule == null ? null : bindingRule.getTrueValues(),
                        placeholder(MappingRuleSkeletonFieldNames.PARAM_TRUE_VALUES)))
                .falseValues(resolveListTemplate(
                        templateRule.getFalseValues(),
                        bindingRule == null ? null : bindingRule.getFalseValues(),
                        placeholder(MappingRuleSkeletonFieldNames.PARAM_FALSE_VALUES)))
                .numberType(resolveStringTemplate(
                        templateRule.getNumberType(),
                        bindingRule == null ? null : bindingRule.getNumberType(),
                        placeholder(MappingRuleSkeletonFieldNames.PARAM_NUMBER_TYPE)))
                .build());
    }

    private TypeConversionType enumValue(JsonNode node, String fieldName, Class<TypeConversionType> enumType) {
        JsonNode fieldNode = node.get(fieldName);
        if (fieldNode == null || fieldNode.isNull()) {
            return null;
        }
        return Enum.valueOf(enumType, fieldNode.asText());
    }

    private String textValue(JsonNode node, String fieldName) {
        JsonNode fieldNode = node.get(fieldName);
        if (fieldNode == null || fieldNode.isNull()) {
            return null;
        }
        if (fieldNode.isContainerNode()) {
            throw new IllegalArgumentException("规则配置字段不是合法文本：" + fieldName);
        }
        return fieldNode.asText();
    }

    private Integer integerValue(JsonNode node, String fieldName) {
        JsonNode fieldNode = node.get(fieldName);
        if (fieldNode == null || fieldNode.isNull()) {
            return null;
        }
        if (fieldNode.canConvertToInt()) {
            return fieldNode.asInt();
        }
        if (fieldNode.isTextual()) {
            String text = fieldNode.asText();
            if (isPlaceholder(text)) {
                return null;
            }
            try {
                return Integer.valueOf(text);
            } catch (NumberFormatException ex) {
                throw new IllegalArgumentException("规则配置字段不是合法数字：" + fieldName, ex);
            }
        }
        throw new IllegalArgumentException("规则配置字段不是合法数字：" + fieldName);
    }

    private List<String> listValue(JsonNode node, String fieldName) {
        JsonNode fieldNode = node.get(fieldName);
        if (fieldNode == null || fieldNode.isNull()) {
            return null;
        }
        if (fieldNode.isTextual() && isPlaceholder(fieldNode.asText())) {
            return List.of(fieldNode.asText());
        }
        if (!fieldNode.isArray()) {
            throw new IllegalArgumentException("规则配置字段不是合法数组：" + fieldName);
        }
        List<String> values = new java.util.ArrayList<>();
        for (JsonNode itemNode : fieldNode) {
            if (itemNode.isContainerNode()) {
                throw new IllegalArgumentException("规则配置字段不是合法文本数组：" + fieldName);
            }
            values.add(itemNode.asText());
        }
        return values;
    }

    private boolean isPlaceholder(String value) {
        return value != null && value.startsWith("${") && value.endsWith("}");
    }
}
