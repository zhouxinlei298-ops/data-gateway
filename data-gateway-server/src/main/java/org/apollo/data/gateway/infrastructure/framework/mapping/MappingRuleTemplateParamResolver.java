package org.apollo.data.gateway.infrastructure.framework.mapping;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.apollo.data.gateway.domain.model.vo.mapping.MappingRuleSkeletonVO;
import org.apollo.data.gateway.infrastructure.framework.resolver.DataMappingRequestResolver;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * <p>
 * 映射通用规则模板参数解析器。
 * </p>
 *
 * @author zhouxinlei
 * @version 1.0
 * @since 2026-06-14 11:08:15
 */
@Component
public class MappingRuleTemplateParamResolver {

    private static final Pattern PLACEHOLDER_PATTERN = Pattern.compile("\\$\\{([A-Za-z][A-Za-z0-9_]*)}");
    private final MappingRuleSkeletonProvider mappingRuleSkeletonProvider;

    public MappingRuleTemplateParamResolver() {
        this(new MappingRuleSkeletonProvider());
    }

    /**
     * 创建模板参数解析器。
     *
     * @param mappingRuleSkeletonProvider 规则骨架聚合入口，用于读取参数规格和默认模板参数
     */
    @Autowired
    public MappingRuleTemplateParamResolver(MappingRuleSkeletonProvider mappingRuleSkeletonProvider) {
        this.mappingRuleSkeletonProvider = mappingRuleSkeletonProvider;
    }

    /**
     * 解析或校验规则模板参数配置。
     *
     * @param ruleType       规则类型名称
     * @param ruleConfig     规则配置 JSON
     * @param templateParams 已配置的模板参数 JSON；为空时按规则配置自动生成
     * @return 可保存的模板参数 JSON
     * @throws IllegalArgumentException 当模板参数 JSON 非法、类型不匹配或缺少占位符参数时抛出
     */
    public String resolve(String ruleType, String ruleConfig, String templateParams) {
        LinkedHashSet<String> placeholders = extractPlaceholders(ruleConfig);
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

    private ArrayNode defaultTemplateParams(String ruleType, String ruleConfig, LinkedHashSet<String> placeholders) {
        ArrayNode params = DataMappingRequestResolver.OBJECT_MAPPER.createArrayNode();
        for (String placeholder : placeholders) {
            params.add(templateParam(placeholder, true));
        }
        addTypeSpecificParams(params, ruleType, ruleConfig);
        return params;
    }

    private void addTypeSpecificParams(ArrayNode params, String ruleType, String ruleConfig) {
        MappingRuleType type = MappingRuleType.valueOf(ruleType);
        try {
            JsonNode ruleNode = DataMappingRequestResolver.OBJECT_MAPPER.readTree(ruleConfig);
            for (String name : mappingRuleSkeletonProvider.defaultTemplateParamNames(type, ruleNode)) {
                addIfAbsent(params, name, true);
            }
        } catch (Exception ex) {
            throw new IllegalArgumentException("生成模板参数失败", ex);
        }
    }

    private LinkedHashSet<String> extractPlaceholders(String ruleConfig) {
        LinkedHashSet<String> placeholders = new LinkedHashSet<>();
        Map<String, ParamSpec> paramSpecs = mappingRuleSkeletonProvider.paramSpecs();
        Matcher matcher = PLACEHOLDER_PATTERN.matcher(ruleConfig == null ? "" : ruleConfig);
        while (matcher.find()) {
            String placeholder = matcher.group(1);
            if (paramSpecs.containsKey(placeholder)) {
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

    private void validateTemplateParams(LinkedHashSet<String> placeholders, JsonNode paramsNode) {
        LinkedHashSet<String> paramNames = new LinkedHashSet<>();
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
        LinkedHashSet<String> missing = new LinkedHashSet<>(placeholders);
        missing.removeAll(paramNames);
        if (!missing.isEmpty()) {
            throw new IllegalArgumentException("模板参数缺少规则占位符：" + missing);
        }
    }

    private void validateParamType(String name, String paramType) {
        ParamSpec spec = mappingRuleSkeletonProvider.findParamSpec(name).orElse(null);
        if (spec == null) {
            return;
        }
        if (paramType == null || paramType.isBlank()) {
            throw new IllegalArgumentException("模板参数类型不能为空：" + name);
        }
        if (!spec.type().name().equals(paramType)) {
            throw new IllegalArgumentException("模板参数类型不匹配：" + name + " 应为 " + spec.type().name());
        }
    }

    private void validateDefaultStrategy(String name, String defaultStrategy) {
        if (defaultStrategy == null || defaultStrategy.isBlank()) {
            return;
        }
        if (!MappingRuleTemplateDefaultStrategy.CURRENT_SOURCE_FIELD.name().equals(defaultStrategy)) {
            throw new IllegalArgumentException("不支持的模板参数默认策略：" + defaultStrategy);
        }
        ParamSpec spec = mappingRuleSkeletonProvider.findParamSpec(name)
                .orElseThrow(() -> new IllegalArgumentException("不支持的模板参数默认策略：" + defaultStrategy));
        if (spec.type() != MappingRuleTemplateParamType.SOURCE_FIELD_PATH) {
            throw new IllegalArgumentException("模板参数默认策略 CURRENT_SOURCE_FIELD 仅支持源字段路径参数：" + name);
        }
    }

    private void addIfAbsent(ArrayNode params, String name, boolean required) {
        for (JsonNode param : params) {
            if (name.equals(text(param, "name"))) {
                return;
            }
        }
        params.add(templateParam(name, required));
    }

    private ObjectNode templateParam(String name, boolean required) {
        ParamSpec spec = mappingRuleSkeletonProvider.findParamSpec(name)
                .orElseThrow(() -> new IllegalArgumentException("不支持的模板参数：" + name));
        ObjectNode param = DataMappingRequestResolver.OBJECT_MAPPER.createObjectNode();
        param.put("name", name);
        param.put("label", spec.label());
        param.put("type", spec.type().name());
        param.put("required", required);
        param.put("placeholder", spec.placeholder());
        if (spec.defaultStrategy() != null) {
            param.put("defaultStrategy", spec.defaultStrategy().name());
        }
        if (spec.options() != null && !spec.options().isEmpty()) {
            param.set("options", optionsNode(spec.options()));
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

    private ArrayNode optionsNode(List<MappingRuleSkeletonVO.Option> options) {
        ArrayNode arrayNode = DataMappingRequestResolver.OBJECT_MAPPER.createArrayNode();
        for (MappingRuleSkeletonVO.Option option : options) {
            ObjectNode optionNode = DataMappingRequestResolver.OBJECT_MAPPER.createObjectNode();
            optionNode.put("label", option.getLabel());
            optionNode.put("value", option.getValue());
            arrayNode.add(optionNode);
        }
        return arrayNode;
    }

    private String text(JsonNode node, String fieldName) {
        JsonNode fieldNode = node == null ? null : node.get(fieldName);
        return fieldNode == null || fieldNode.isNull() ? null : fieldNode.asText();
    }
}
