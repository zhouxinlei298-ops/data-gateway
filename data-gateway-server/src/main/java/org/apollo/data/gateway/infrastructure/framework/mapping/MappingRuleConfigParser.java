package org.apollo.data.gateway.infrastructure.framework.mapping;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apollo.data.gateway.infrastructure.entity.mapping.MappingRule;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * 字段扩展映射规则解析器。
 */
@Component
public class MappingRuleConfigParser {

    private final ObjectMapper objectMapper;
    private final MappingRuleSkeletonSpecValidator mappingRuleSkeletonSpecValidator;

    public MappingRuleConfigParser() {
        this(new ObjectMapper().configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, true),
                new MappingRuleSkeletonSpecValidator(new MappingRuleSkeletonProvider()));
    }

    MappingRuleConfigParser(ObjectMapper objectMapper) {
        this(objectMapper, new MappingRuleSkeletonSpecValidator(new MappingRuleSkeletonProvider()));
    }

    @Autowired
    public MappingRuleConfigParser(MappingRuleSkeletonSpecValidator mappingRuleSkeletonSpecValidator) {
        this(new ObjectMapper().configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, true),
                mappingRuleSkeletonSpecValidator);
    }

    MappingRuleConfigParser(ObjectMapper objectMapper, MappingRuleSkeletonSpecValidator mappingRuleSkeletonSpecValidator) {
        this.objectMapper = objectMapper;
        this.mappingRuleSkeletonSpecValidator = mappingRuleSkeletonSpecValidator;
    }

    public MappingRuleConfig parse(String transformExpr) {
        if (transformExpr == null || transformExpr.isBlank()) {
            return new MappingRuleConfig();
        }
        try {
            return objectMapper.readValue(transformExpr, MappingRuleConfig.class);
        } catch (Exception ex) {
            throw new IllegalArgumentException("非法映射规则配置", ex);
        }
    }

    public DefaultValueRule parseDefaultValueRule(MappingRule rule) {
        return parseRule(rule, MappingRuleType.DEFAULT, DefaultValueRule.class);
    }

    public MappingConditionRule parseConditionRule(MappingRule rule) {
        return parseRule(rule, MappingRuleType.CONDITION, MappingConditionRule.class);
    }

    public ComposeRule parseComposeRule(MappingRule rule) {
        return parseRule(rule, MappingRuleType.COMPOSE, ComposeRule.class);
    }

    public TypeConversionRule parseTypeConversionRule(MappingRule rule) {
        if (rule == null) {
            return null;
        }
        validateRuleType(rule, MappingRuleType.TYPE_CONVERSION);
        try {
            JsonNode ruleNode = objectMapper.readTree(rule.getRuleConfig());
            mappingRuleSkeletonSpecValidator.validate(MappingRuleType.TYPE_CONVERSION, ruleNode);
            return TypeConversionRule.builder()
                    .type(enumValue(ruleNode, "type", TypeConversionType.class))
                    .sourcePattern(textValue(ruleNode, "sourcePattern"))
                    .targetPattern(textValue(ruleNode, "targetPattern"))
                    .scale(integerValue(ruleNode, "scale"))
                    .roundingMode(textValue(ruleNode, "roundingMode"))
                    .trueValues(listValue(ruleNode, "trueValues"))
                    .falseValues(listValue(ruleNode, "falseValues"))
                    .numberType(textValue(ruleNode, "numberType"))
                    .build();
        } catch (Exception ex) {
            throw new IllegalArgumentException("非法映射规则配置", ex);
        }
    }

    private <T> T parseRule(MappingRule rule, MappingRuleType expectedType, Class<T> targetType) {
        if (rule == null) {
            return null;
        }
        validateRuleType(rule, expectedType);
        try {
            JsonNode ruleNode = objectMapper.readTree(rule.getRuleConfig());
            mappingRuleSkeletonSpecValidator.validate(expectedType, ruleNode);
            return objectMapper.treeToValue(ruleNode, targetType);
        } catch (Exception ex) {
            throw new IllegalArgumentException("非法映射规则配置", ex);
        }
    }

    private void validateRuleType(MappingRule rule, MappingRuleType expectedType) {
        if (rule.getRuleType() == null || !expectedType.name().equals(rule.getRuleType())) {
            throw new IllegalArgumentException("映射规则类型不匹配");
        }
    }

    private <E extends Enum<E>> E enumValue(JsonNode node, String fieldName, Class<E> enumType) {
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
        List<String> values = new ArrayList<>();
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
