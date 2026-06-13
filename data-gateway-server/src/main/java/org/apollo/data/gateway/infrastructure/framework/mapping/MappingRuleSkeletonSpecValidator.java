package org.apollo.data.gateway.infrastructure.framework.mapping;

import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.Iterator;
import java.util.Set;

/**
 * 基于服务端规则骨架校验规则配置结构。
 */
@Component
public class MappingRuleSkeletonSpecValidator {

    private final MappingRuleSkeletonProvider mappingRuleSkeletonProvider;

    @Autowired
    public MappingRuleSkeletonSpecValidator(MappingRuleSkeletonProvider mappingRuleSkeletonProvider) {
        this.mappingRuleSkeletonProvider = mappingRuleSkeletonProvider;
    }

    public void validate(MappingRuleType ruleType, JsonNode ruleNode) {
        if (ruleNode == null || !ruleNode.isObject()) {
            throw new IllegalArgumentException("规则配置必须是JSON对象");
        }
        String subtype = subtype(ruleType, ruleNode);
        MappingRuleSkeletonProvider.RuleConfigSpec spec = mappingRuleSkeletonProvider.findRuleConfigSpec(ruleType.name(), subtype)
                .orElseThrow(() -> new IllegalArgumentException("不支持的规则骨架：" + ruleType.name() + "/" + subtype));
        validateAllowedFields(ruleNode, spec.allowedFields());
        validateRequiredFields(ruleNode, spec.requiredFields());
    }

    private String subtype(MappingRuleType ruleType, JsonNode ruleNode) {
        return switch (ruleType) {
            case CONDITION -> requiredText(ruleNode, "operator");
            case DEFAULT, COMPOSE, TYPE_CONVERSION -> requiredText(ruleNode, "type");
        };
    }

    private void validateAllowedFields(JsonNode ruleNode, Set<String> allowedFields) {
        Iterator<String> fieldNames = ruleNode.fieldNames();
        while (fieldNames.hasNext()) {
            String fieldName = fieldNames.next();
            if (!allowedFields.contains(fieldName)) {
                throw new IllegalArgumentException("不支持的规则配置字段：" + fieldName);
            }
        }
    }

    private void validateRequiredFields(JsonNode ruleNode, Set<String> requiredFields) {
        for (String fieldName : requiredFields) {
            JsonNode fieldNode = ruleNode.get(fieldName);
            if (isMissing(fieldNode)) {
                throw new IllegalArgumentException("规则配置缺少必填字段：" + fieldName);
            }
        }
    }

    private String requiredText(JsonNode ruleNode, String fieldName) {
        JsonNode fieldNode = ruleNode.get(fieldName);
        if (isMissing(fieldNode) || fieldNode.isContainerNode()) {
            throw new IllegalArgumentException("规则配置缺少必填字段：" + fieldName);
        }
        return fieldNode.asText();
    }

    private boolean isMissing(JsonNode fieldNode) {
        if (fieldNode == null || fieldNode.isNull()) {
            return true;
        }
        if (fieldNode.isTextual()) {
            return fieldNode.asText().isBlank();
        }
        if (fieldNode.isArray()) {
            return fieldNode.isEmpty();
        }
        return false;
    }
}
