package org.apollo.data.gateway.infrastructure.framework.mapping;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apollo.data.gateway.infrastructure.entity.mapping.MappingRule;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * <p>
 * 字段扩展映射规则解析器。
 * </p>
 *
 * @author zhouxinlei
 * @version 1.0
 * @since 2026-06-14 11:08:15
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

    /**
     * 创建规则配置解析器。
     *
     * @param mappingRuleSkeletonProvider 规则骨架聚合入口，用于按规则类型解析和校验配置
     */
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

    /**
     * 解析字段映射内联规则 JSON。
     *
     * @param transformExpr 字段映射中的 transformExpr JSON
     * @return 解析后的规则配置；空字符串返回空配置对象
     * @throws IllegalArgumentException 当 JSON 非法或包含未知字段时抛出
     */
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

    /**
     * 按期望规则类型解析可复用规则配置。
     *
     * @param rule         可复用映射规则实体
     * @param expectedType 调用方期望的规则类型
     * @return 解析后的规则配置
     * @throws IllegalArgumentException 当规则类型不匹配或规则配置非法时抛出
     */
    public MappingRuleConfig parseRule(MappingRule rule, MappingRuleType expectedType) {
        return parseRuleConfig(rule, expectedType);
    }

    /**
     * 当目标配置尚未包含指定类型规则时，合并可复用规则配置。
     *
     * @param targetRuleConfig 待补充的目标规则配置
     * @param rule             可复用规则实体
     * @param expectedType     需要合并的规则类型
     */
    public void mergeRuleIfAbsent(MappingRuleConfig targetRuleConfig, MappingRule rule, MappingRuleType expectedType) {
        if (targetRuleConfig == null || rule == null
                || mappingRuleSkeletonProvider.hasRuleConfig(expectedType, targetRuleConfig)) {
            return;
        }
        mappingRuleSkeletonProvider.mergeRuleConfig(expectedType, targetRuleConfig, parseRuleConfig(rule, expectedType));
    }

    /**
     * 校验可复用规则配置是否符合其声明的规则类型和骨架字段规格。
     *
     * @param rule 待校验的规则实体；为空时直接忽略
     * @throws IllegalArgumentException 当规则类型未知、规则配置非法或字段规格不匹配时抛出
     */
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
