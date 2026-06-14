package org.apollo.data.gateway.infrastructure.framework.mapping.skeleton;

import com.fasterxml.jackson.databind.JsonNode;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingRuleSkeletonFieldNames;

import java.util.Collections;
import java.util.List;

/**
 * 规则模板绑定上下文。
 */
public record RuleTemplateBindingContext(JsonNode templateRuleNode, String sourceFieldPath) {

    public boolean isRuleFieldPlaceholder(String fieldName) {
        JsonNode fieldNode = templateRuleNode == null ? null : templateRuleNode.get(fieldName);
        return fieldNode != null
                && fieldNode.isTextual()
                && MappingRuleSkeletonFieldNames.placeholder(fieldName).equals(fieldNode.asText());
    }

    public List<String> singletonSourceFieldPath() {
        return sourceFieldPath == null || sourceFieldPath.isBlank()
                ? null
                : Collections.singletonList(sourceFieldPath);
    }
}
