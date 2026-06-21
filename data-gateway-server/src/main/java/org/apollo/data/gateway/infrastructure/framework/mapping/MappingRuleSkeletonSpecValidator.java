package org.apollo.data.gateway.infrastructure.framework.mapping;

import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.Iterator;
import java.util.Set;

/**
 * <p>
 * 基于服务端规则骨架校验规则配置结构。
 * </p>
 *
 * @author zhouxinlei
 * @version 1.0
 * @since 2026-06-14 11:08:15
 */
@Component
public class MappingRuleSkeletonSpecValidator {

    private final MappingRuleSkeletonProvider mappingRuleSkeletonProvider;

    /**
     * 创建规则配置结构校验器。
     *
     * @param mappingRuleSkeletonProvider 规则骨架聚合入口
     */
    @Autowired
    public MappingRuleSkeletonSpecValidator(MappingRuleSkeletonProvider mappingRuleSkeletonProvider) {
        this.mappingRuleSkeletonProvider = mappingRuleSkeletonProvider;
    }

    /**
     * 校验规则配置 JSON 是否符合服务端骨架声明。
     *
     * @param ruleType 规则类型
     * @param ruleNode 规则配置 JSON 节点
     * @throws IllegalArgumentException 当配置不是对象、子类型未知、包含非法字段或缺少必填字段时抛出
     */
    public void validate(MappingRuleType ruleType, JsonNode ruleNode) {
        if (ruleNode == null || !ruleNode.isObject()) {
            throw new IllegalArgumentException("规则配置必须是JSON对象");
        }
        String subtype = subtype(ruleType, ruleNode);
        RuleConfigSpec spec = mappingRuleSkeletonProvider.findRuleConfigSpec(ruleType, subtype)
                .orElseThrow(() -> new IllegalArgumentException("不支持的规则骨架：" + ruleType.name() + "/" + subtype));
        validateAllowedFields(ruleNode, spec.allowedFields());
        validateRequiredFields(ruleNode, spec.requiredFields());
    }

    private String subtype(MappingRuleType ruleType, JsonNode ruleNode) {
        String typeField = mappingRuleSkeletonProvider.typeField(ruleType)
                .orElseThrow(() -> new IllegalArgumentException("不支持的规则骨架：" + ruleType.name()));
        return requiredText(ruleNode, typeField);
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
