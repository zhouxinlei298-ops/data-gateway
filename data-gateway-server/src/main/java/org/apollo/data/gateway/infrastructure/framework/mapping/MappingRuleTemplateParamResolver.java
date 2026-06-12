package org.apollo.data.gateway.infrastructure.framework.mapping;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.apollo.data.gateway.infrastructure.framework.resolver.DataMappingRequestResolver;
import org.springframework.stereotype.Component;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 映射通用规则模板参数解析器。
 */
@Component
public class MappingRuleTemplateParamResolver {

    private static final Pattern PLACEHOLDER_PATTERN = Pattern.compile("\\$\\{([A-Za-z][A-Za-z0-9_]*)}");
    private static final Set<String> SUPPORTED_RULE_PLACEHOLDERS = Set.of(
            "sourceFieldPath",
            "sourceFieldPaths",
            "separator",
            "rightValue",
            "template",
            "value",
            "key",
            "expression",
            "sourcePattern",
            "targetPattern",
            "scale",
            "roundingMode",
            "trueValues",
            "falseValues",
            "numberType"
    );

    public String resolve(String ruleType, String ruleConfig, String templateParams) {
        Set<String> placeholders = extractPlaceholders(ruleConfig);
        if (templateParams == null || templateParams.isBlank()) {
            return writeTemplateParams(defaultTemplateParams(ruleType, ruleConfig, placeholders));
        }
        JsonNode paramsNode = parseTemplateParams(templateParams);
        if (!paramsNode.isArray()) {
            throw new IllegalArgumentException("模板参数配置必须是数组JSON");
        }
        validateTemplateParams(placeholders, paramsNode);
        return templateParams;
    }

    private ArrayNode defaultTemplateParams(String ruleType, String ruleConfig, Set<String> placeholders) {
        ArrayNode params = DataMappingRequestResolver.OBJECT_MAPPER.createArrayNode();
        for (String placeholder : placeholders) {
            params.add(templateParam(placeholder, label(placeholder), type(placeholder), true));
        }
        addTypeSpecificParams(params, ruleType, ruleConfig);
        return params;
    }

    private void addTypeSpecificParams(ArrayNode params, String ruleType, String ruleConfig) {
        MappingRuleType type = MappingRuleType.valueOf(ruleType);
        try {
            JsonNode ruleNode = DataMappingRequestResolver.OBJECT_MAPPER.readTree(ruleConfig);
            if (type == MappingRuleType.TYPE_CONVERSION) {
                String conversionType = text(ruleNode, "type");
                if (TypeConversionType.DATE_FORMAT.name().equals(conversionType)) {
                    addIfAbsent(params, "sourcePattern", "源日期格式", "TEXT", true);
                    addIfAbsent(params, "targetPattern", "目标日期格式", "TEXT", true);
                } else if (TypeConversionType.DECIMAL_SCALE.name().equals(conversionType)) {
                    addIfAbsent(params, "scale", "小数位数", "NUMBER", true);
                    addIfAbsent(params, "roundingMode", "舍入模式", "SELECT", true);
                } else if (TypeConversionType.BOOLEAN_NORMALIZE.name().equals(conversionType)) {
                    addIfAbsent(params, "trueValues", "真值集合", "TEXT_ARRAY", true);
                    addIfAbsent(params, "falseValues", "假值集合", "TEXT_ARRAY", true);
                } else if (TypeConversionType.NUMBER_NORMALIZE.name().equals(conversionType)) {
                    addIfAbsent(params, "numberType", "数字类型", "SELECT", true);
                }
            } else if (type == MappingRuleType.DEFAULT) {
                String defaultType = text(ruleNode, "type");
                if (DefaultValueType.FIELD_MAPPING.name().equals(defaultType) || DefaultValueType.STATIC.name().equals(defaultType)) {
                    addIfAbsent(params, "value", "默认值", "TEXT", false);
                } else if (DefaultValueType.CONFIG.name().equals(defaultType)) {
                    addIfAbsent(params, "key", "配置键", "TEXT", true);
                } else if (DefaultValueType.EXPRESSION.name().equals(defaultType)) {
                    addIfAbsent(params, "expression", "默认值表达式", "EXPRESSION", true);
                }
            }
        } catch (Exception ex) {
            throw new IllegalArgumentException("生成模板参数失败", ex);
        }
    }

    private Set<String> extractPlaceholders(String ruleConfig) {
        Set<String> placeholders = new LinkedHashSet<>();
        Matcher matcher = PLACEHOLDER_PATTERN.matcher(ruleConfig == null ? "" : ruleConfig);
        while (matcher.find()) {
            String placeholder = matcher.group(1);
            if (SUPPORTED_RULE_PLACEHOLDERS.contains(placeholder)) {
                placeholders.add(placeholder);
            }
        }
        return placeholders;
    }

    private JsonNode parseTemplateParams(String templateParams) {
        try {
            return DataMappingRequestResolver.OBJECT_MAPPER.readTree(templateParams);
        } catch (Exception ex) {
            throw new IllegalArgumentException("模板参数配置不是合法JSON", ex);
        }
    }

    private void validateTemplateParams(Set<String> placeholders, JsonNode paramsNode) {
        Set<String> paramNames = new LinkedHashSet<>();
        if (paramsNode.isArray()) {
            for (JsonNode paramNode : paramsNode) {
                String name = text(paramNode, "name");
                if (name != null && !name.isBlank()) {
                    paramNames.add(name);
                    validateParamType(name, text(paramNode, "type"));
                    validateDefaultStrategy(name, text(paramNode, "defaultStrategy"));
                }
            }
        }
        Set<String> missing = new LinkedHashSet<>(placeholders);
        missing.removeAll(paramNames);
        if (!missing.isEmpty()) {
            throw new IllegalArgumentException("模板参数缺少规则占位符：" + missing);
        }
    }

    private void validateParamType(String name, String paramType) {
        if (!SUPPORTED_RULE_PLACEHOLDERS.contains(name)) {
            return;
        }
        String expectedType = type(name);
        if (paramType == null || paramType.isBlank()) {
            throw new IllegalArgumentException("模板参数类型不能为空：" + name);
        }
        if (!expectedType.equals(paramType)) {
            throw new IllegalArgumentException("模板参数类型不匹配：" + name + " 应为 " + expectedType);
        }
    }

    private void validateDefaultStrategy(String name, String defaultStrategy) {
        if (defaultStrategy == null || defaultStrategy.isBlank()) {
            return;
        }
        if (!"CURRENT_SOURCE_FIELD".equals(defaultStrategy)) {
            throw new IllegalArgumentException("不支持的模板参数默认策略：" + defaultStrategy);
        }
        if (!"SOURCE_FIELD_PATH".equals(type(name))) {
            throw new IllegalArgumentException("模板参数默认策略 CURRENT_SOURCE_FIELD 仅支持源字段路径参数：" + name);
        }
    }

    private void addIfAbsent(ArrayNode params, String name, String label, String type, boolean required) {
        for (JsonNode param : params) {
            if (name.equals(text(param, "name"))) {
                return;
            }
        }
        params.add(templateParam(name, label, type, required));
    }

    private ObjectNode templateParam(String name, String label, String type, boolean required) {
        ObjectNode param = DataMappingRequestResolver.OBJECT_MAPPER.createObjectNode();
        param.put("name", name);
        param.put("label", label);
        param.put("type", type);
        param.put("required", required);
        if ("sourceFieldPath".equals(name)) {
            param.put("defaultStrategy", "CURRENT_SOURCE_FIELD");
        }
        return param;
    }

    private String writeTemplateParams(ArrayNode params) {
        try {
            return DataMappingRequestResolver.OBJECT_MAPPER.writeValueAsString(params);
        } catch (Exception ex) {
            throw new IllegalArgumentException("生成模板参数失败", ex);
        }
    }

    private String label(String name) {
        return switch (name) {
            case "sourceFieldPath" -> "源字段";
            case "sourceFieldPaths" -> "源字段集合";
            case "separator" -> "分隔符";
            case "rightValue" -> "比较值";
            case "template" -> "合成模板";
            case "value" -> "默认值";
            case "key" -> "配置键";
            case "expression" -> "默认值表达式";
            case "sourcePattern" -> "源格式";
            case "targetPattern" -> "目标格式";
            case "scale" -> "小数位数";
            case "roundingMode" -> "舍入模式";
            case "trueValues" -> "真值集合";
            case "falseValues" -> "假值集合";
            case "numberType" -> "数字类型";
            default -> name;
        };
    }

    private String type(String name) {
        return switch (name) {
            case "sourceFieldPath" -> "SOURCE_FIELD_PATH";
            case "sourceFieldPaths" -> "SOURCE_FIELD_PATHS";
            case "separator" -> "TEXT";
            case "expression" -> "EXPRESSION";
            case "scale" -> "NUMBER";
            case "trueValues", "falseValues" -> "TEXT_ARRAY";
            case "roundingMode", "numberType" -> "SELECT";
            default -> "TEXT";
        };
    }

    private String text(JsonNode node, String fieldName) {
        JsonNode fieldNode = node == null ? null : node.get(fieldName);
        return fieldNode == null || fieldNode.isNull() ? null : fieldNode.asText();
    }
}
