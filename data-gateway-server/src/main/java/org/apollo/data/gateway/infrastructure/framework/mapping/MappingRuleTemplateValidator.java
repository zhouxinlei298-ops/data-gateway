package org.apollo.data.gateway.infrastructure.framework.mapping;

import com.fasterxml.jackson.databind.JsonNode;
import org.apollo.data.gateway.infrastructure.entity.mapping.MappingRuleTemplate;
import org.apollo.data.gateway.infrastructure.framework.resolver.DataMappingRequestResolver;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * <p>
 * 映射规则模板校验器。
 * </p>
 *
 * @author zhouxinlei
 * @version 1.0
 * @since 2026-06-14 11:08:15
 */
@Component
public class MappingRuleTemplateValidator {

    private static final Pattern PLACEHOLDER_PATTERN = Pattern.compile("\\$\\{([A-Za-z][A-Za-z0-9_]*)}");
    private final MappingRuleSkeletonSpecValidator mappingRuleSkeletonSpecValidator;

    public MappingRuleTemplateValidator() {
        this(new MappingRuleSkeletonSpecValidator(new MappingRuleSkeletonProvider()));
    }

    /**
     * 创建映射规则模板校验器。
     *
     * @param mappingRuleSkeletonSpecValidator 规则配置结构校验器
     */
    @Autowired
    public MappingRuleTemplateValidator(MappingRuleSkeletonSpecValidator mappingRuleSkeletonSpecValidator) {
        this.mappingRuleSkeletonSpecValidator = mappingRuleSkeletonSpecValidator;
    }

    /**
     * 校验规则模板的规则类型、规则配置和模板参数声明。
     *
     * @param template 待校验的规则模板；为空时直接忽略
     * @throws IllegalArgumentException 当规则类型未知、规则配置非法、模板参数缺失或参数类型不匹配时抛出
     */
    public void validateTemplate(MappingRuleTemplate template) {
        if (template == null) {
            return;
        }
        MappingRuleType ruleType = validateRuleType(template.getRuleType());
        JsonNode ruleConfigNode = parseJson(template.getRuleConfig(), "规则配置");
        mappingRuleSkeletonSpecValidator.validate(ruleType, ruleConfigNode);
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
            MappingRuleTemplateParamType paramType = validateParamType(name, text(paramNode, "type"));
            validateDefaultStrategy(name, text(paramNode, "defaultStrategy"), paramType);
            if (paramType == MappingRuleTemplateParamType.SELECT && !hasOptions(paramNode)) {
                throw new IllegalArgumentException("下拉参数 " + name + " 必须配置选项");
            }
        }
    }

    private MappingRuleType validateRuleType(String ruleType) {
        try {
            return MappingRuleType.valueOf(ruleType);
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

    private MappingRuleTemplateParamType validateParamType(String name, String paramType) {
        if (paramType == null || paramType.isBlank()) {
            throw new IllegalArgumentException("模板参数类型不能为空：" + name);
        }
        try {
            return MappingRuleTemplateParamType.valueOf(paramType);
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("不支持的模板参数类型：" + paramType, ex);
        }
    }

    private void validateDefaultStrategy(String name, String defaultStrategy, MappingRuleTemplateParamType paramType) {
        if (defaultStrategy == null || defaultStrategy.isBlank()) {
            return;
        }
        try {
            MappingRuleTemplateDefaultStrategy.valueOf(defaultStrategy);
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("不支持的模板参数默认策略：" + defaultStrategy, ex);
        }
        if (paramType != MappingRuleTemplateParamType.SOURCE_FIELD_PATH) {
            throw new IllegalArgumentException("模板参数默认策略 CURRENT_SOURCE_FIELD 仅支持源字段路径参数：" + name);
        }
    }

    private String text(JsonNode node, String fieldName) {
        JsonNode fieldNode = node == null ? null : node.get(fieldName);
        return fieldNode == null || fieldNode.isNull() ? null : fieldNode.asText();
    }
}
