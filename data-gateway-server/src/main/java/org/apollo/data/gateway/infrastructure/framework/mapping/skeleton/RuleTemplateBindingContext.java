package org.apollo.data.gateway.infrastructure.framework.mapping.skeleton;

import com.fasterxml.jackson.databind.JsonNode;

import java.util.Collections;
import java.util.List;

/**
 * <p>
 * 规则模板绑定上下文。
 * </p>
 * @author zhouxinlei
 * @since 2026-06-14 11:08:15
 * @version 1.0
 *
 * @param templateRuleNode 模板中的规则配置 JSON
 * @param sourceFieldPath  当前绑定字段的源字段路径
 */
public record RuleTemplateBindingContext(JsonNode templateRuleNode, String sourceFieldPath) {

    /**
     * 判断模板规则中的字段是否保持为同名占位符。
     *
     * @param fieldName 规则字段名
     * @return 字段值等于 {@code ${fieldName}} 时返回 true
     */
    public boolean isRuleFieldPlaceholder(String fieldName) {
        JsonNode fieldNode = templateRuleNode == null ? null : templateRuleNode.get(fieldName);
        return fieldNode != null
                && fieldNode.isTextual()
                && RuleTemplateBindingParams.placeholder(fieldName).equals(fieldNode.asText());
    }

    /**
     * 将当前源字段路径包装为单元素列表，供多源字段规则复用。
     *
     * @return 源字段路径列表；路径为空时返回 null
     */
    public List<String> singletonSourceFieldPath() {
        return sourceFieldPath == null || sourceFieldPath.isBlank()
                ? null
                : Collections.singletonList(sourceFieldPath);
    }
}
