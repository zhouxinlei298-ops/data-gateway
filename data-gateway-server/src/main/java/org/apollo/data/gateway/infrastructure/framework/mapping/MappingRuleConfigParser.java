package org.apollo.data.gateway.infrastructure.framework.mapping;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apollo.data.gateway.infrastructure.entity.mapping.MappingRule;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * 字段扩展映射规则解析器。
 */
@Component
public class MappingRuleConfigParser {

    private final ObjectMapper objectMapper;
    private final MappingRuleSkeletonSpecValidator mappingRuleSkeletonSpecValidator;
    private final MappingRuleSkeletonProvider mappingRuleSkeletonProvider;

    public MappingRuleConfigParser() {
        this(new ObjectMapper().configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, true),
                new MappingRuleSkeletonProvider());
    }

    MappingRuleConfigParser(ObjectMapper objectMapper) {
        this(objectMapper, new MappingRuleSkeletonProvider());
    }

    @Autowired
    public MappingRuleConfigParser(MappingRuleSkeletonProvider mappingRuleSkeletonProvider) {
        this(new ObjectMapper().configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, true),
                mappingRuleSkeletonProvider);
    }

    MappingRuleConfigParser(ObjectMapper objectMapper, MappingRuleSkeletonProvider mappingRuleSkeletonProvider) {
        this.objectMapper = objectMapper;
        this.mappingRuleSkeletonProvider = mappingRuleSkeletonProvider;
        this.mappingRuleSkeletonSpecValidator = new MappingRuleSkeletonSpecValidator(mappingRuleSkeletonProvider);
    }

    public MappingRuleConfig parse(String transformExpr) {
        if (transformExpr == null || transformExpr.isBlank()) {
            return new MappingRuleConfig();
        }
        try {
            return objectMapper.readValue(transformExpr, MappingRuleConfig.class);
        } catch (Exception ex) {
            throw invalidRuleConfig(ex);
        }
    }

    public MappingRuleConfig parseRule(MappingRule rule, MappingRuleType expectedType) {
        return parseRuleConfig(rule, expectedType);
    }

    public void mergeRuleIfAbsent(MappingRuleConfig targetRuleConfig, MappingRule rule, MappingRuleType expectedType) {
        if (targetRuleConfig == null || rule == null
                || mappingRuleSkeletonProvider.hasRuleConfig(expectedType, targetRuleConfig)) {
            return;
        }
        mappingRuleSkeletonProvider.mergeRuleConfig(expectedType, targetRuleConfig, parseRuleConfig(rule, expectedType));
    }

    public void validateRule(MappingRule rule) {
        if (rule == null) {
            return;
        }
        parseRuleConfig(rule, ruleType(rule.getRuleType()));
    }

    private MappingRuleConfig parseRuleConfig(MappingRule rule, MappingRuleType expectedType) {
        if (rule == null) {
            return new MappingRuleConfig();
        }
        validateRuleType(rule, expectedType);
        try {
            JsonNode ruleNode = objectMapper.readTree(rule.getRuleConfig());
            mappingRuleSkeletonSpecValidator.validate(expectedType, ruleNode);
            MappingRuleConfig ruleConfig = new MappingRuleConfig();
            mappingRuleSkeletonProvider.parseRuleConfig(expectedType, ruleNode, objectMapper, ruleConfig);
            return ruleConfig;
        } catch (Exception ex) {
            throw invalidRuleConfig(ex);
        }
    }

    private IllegalArgumentException invalidRuleConfig(Exception ex) {
        String message = ex.getMessage();
        if (message == null || message.isBlank()) {
            return new IllegalArgumentException("非法映射规则配置", ex);
        }
        return new IllegalArgumentException("非法映射规则配置：" + message, ex);
    }

    private void validateRuleType(MappingRule rule, MappingRuleType expectedType) {
        if (rule.getRuleType() == null || !expectedType.name().equals(rule.getRuleType())) {
            throw new IllegalArgumentException("映射规则类型不匹配");
        }
    }

    private MappingRuleType ruleType(String ruleType) {
        try {
            return MappingRuleType.valueOf(ruleType);
        } catch (Exception ex) {
            throw new IllegalArgumentException("不支持的映射规则类型：" + ruleType, ex);
        }
    }
}
