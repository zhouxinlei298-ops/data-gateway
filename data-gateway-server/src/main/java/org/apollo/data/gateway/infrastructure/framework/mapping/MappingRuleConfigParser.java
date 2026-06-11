package org.apollo.data.gateway.infrastructure.framework.mapping;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apollo.data.gateway.infrastructure.entity.mapping.MappingRule;
import org.springframework.stereotype.Component;

/**
 * 字段扩展映射规则解析器。
 */
@Component
public class MappingRuleConfigParser {

    private final ObjectMapper objectMapper;

    public MappingRuleConfigParser() {
        this(new ObjectMapper().configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, true));
    }

    MappingRuleConfigParser(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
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
        return parseRule(rule, MappingRuleType.TYPE_CONVERSION, TypeConversionRule.class);
    }

    private <T> T parseRule(MappingRule rule, MappingRuleType expectedType, Class<T> targetType) {
        if (rule == null) {
            return null;
        }
        if (rule.getRuleType() == null || !expectedType.name().equals(rule.getRuleType())) {
            throw new IllegalArgumentException("映射规则类型不匹配");
        }
        try {
            return objectMapper.readValue(rule.getRuleConfig(), targetType);
        } catch (Exception ex) {
            throw new IllegalArgumentException("非法映射规则配置", ex);
        }
    }
}
