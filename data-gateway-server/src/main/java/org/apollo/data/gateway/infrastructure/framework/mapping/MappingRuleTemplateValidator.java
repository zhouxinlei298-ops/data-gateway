package org.apollo.data.gateway.infrastructure.framework.mapping;

import com.fasterxml.jackson.databind.JsonNode;
import org.apollo.data.gateway.infrastructure.entity.mapping.MappingRuleTemplate;
import org.apollo.data.gateway.infrastructure.framework.resolver.DataMappingRequestResolver;
import org.springframework.stereotype.Component;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 映射规则模板校验器。
 */
@Component
public class MappingRuleTemplateValidator {

    private static final Pattern PLACEHOLDER_PATTERN = Pattern.compile("\\$\\{([A-Za-z][A-Za-z0-9_]*)}");

    public void validateTemplate(MappingRuleTemplate template) {
        if (template == null) {
            return;
        }
        validateRuleType(template.getRuleType());
        JsonNode ruleConfigNode = parseJson(template.getRuleConfig(), "规则配置");
        if (!ruleConfigNode.isObject()) {
            throw new IllegalArgumentException("规则配置必须是JSON对象");
        }
        JsonNode paramsNode = parseTemplateParams(template.getTemplateParams());
        Set<String> placeholders = extractPlaceholders(template.getRuleConfig());
        for (JsonNode paramNode : paramsNode) {
            String name = text(paramNode, "name");
            if (name == null || name.isBlank()) {
                throw new IllegalArgumentException("模板参数名称不能为空");
            }
            if (!placeholders.contains(name)) {
                throw new IllegalArgumentException("模板参数 " + name + " 未在规则配置中声明");
            }
            if ("SELECT".equals(text(paramNode, "type")) && !hasOptions(paramNode)) {
                throw new IllegalArgumentException("下拉参数 " + name + " 必须配置选项");
            }
        }
    }

    private void validateRuleType(String ruleType) {
        try {
            MappingRuleType.valueOf(ruleType);
        } catch (Exception ex) {
            throw new IllegalArgumentException("不支持的映射规则类型：" + ruleType, ex);
        }
    }

    private JsonNode parseJson(String json, String fieldName) {
        if (json == null || json.isBlank()) {
            throw new IllegalArgumentException(fieldName + "不能为空");
        }
        try {
            return DataMappingRequestResolver.OBJECT_MAPPER.readTree(json);
        } catch (Exception ex) {
            throw new IllegalArgumentException(fieldName + "不是合法JSON", ex);
        }
    }

    private JsonNode parseTemplateParams(String templateParams) {
        if (templateParams == null || templateParams.isBlank()) {
            return DataMappingRequestResolver.OBJECT_MAPPER.createArrayNode();
        }
        JsonNode paramsNode = parseJson(templateParams, "模板参数");
        if (!paramsNode.isArray()) {
            throw new IllegalArgumentException("模板参数配置必须是数组JSON");
        }
        return paramsNode;
    }

    private Set<String> extractPlaceholders(String ruleConfig) {
        Set<String> placeholders = new LinkedHashSet<>();
        Matcher matcher = PLACEHOLDER_PATTERN.matcher(ruleConfig == null ? "" : ruleConfig);
        while (matcher.find()) {
            placeholders.add(matcher.group(1));
        }
        return placeholders;
    }

    private boolean hasOptions(JsonNode paramNode) {
        JsonNode optionsNode = paramNode == null ? null : paramNode.get("options");
        return optionsNode != null && optionsNode.isArray() && !optionsNode.isEmpty();
    }

    private String text(JsonNode node, String fieldName) {
        JsonNode fieldNode = node == null ? null : node.get(fieldName);
        return fieldNode == null || fieldNode.isNull() ? null : fieldNode.asText();
    }
}
