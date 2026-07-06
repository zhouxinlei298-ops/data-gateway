package org.apollo.data.gateway.infrastructure.framework.mapping;

import org.apollo.data.gateway.infrastructure.entity.mapping.MappingRule;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MappingRuleConfigParserTest {

    private final MappingRuleConfigParser parser = new MappingRuleConfigParser();

    private static MappingRule mappingRule(MappingRuleType ruleType, String ruleConfig) {
        return new MappingRule()
                .setRuleType(ruleType.name())
                .setRuleConfig(ruleConfig);
    }

    @Test
    void parseRuleDelegatesDefaultRuleParsingToRuleSkeletonPlugin() {
        MappingRuleConfig ruleConfig = parser.parseRule(mappingRule(MappingRuleType.DEFAULT, """
                {"type":"STATIC","value":"UNKNOWN"}
                """), MappingRuleType.DEFAULT);

        assertThat(ruleConfig.getDefaultValueRule().getType()).isEqualTo(DefaultValueType.STATIC);
        assertThat(ruleConfig.getDefaultValueRule().getValue()).isEqualTo("UNKNOWN");
    }

    @Test
    void parseRuleDelegatesTypeConversionParsingToRuleSkeletonPlugin() {
        MappingRuleConfig ruleConfig = parser.parseRule(mappingRule(MappingRuleType.TYPE_CONVERSION, """
                {
                  "type": "BOOLEAN_NORMALIZE",
                  "trueValues": ["${trueValues}"],
                  "falseValues": ["N", "NO"]
                }
                """), MappingRuleType.TYPE_CONVERSION);

        assertThat(ruleConfig.getTypeConversionRule().getType()).isEqualTo(TypeConversionType.BOOLEAN_NORMALIZE);
        assertThat(ruleConfig.getTypeConversionRule().getTrueValues()).containsExactly("${trueValues}");
        assertThat(ruleConfig.getTypeConversionRule().getFalseValues()).containsExactly("N", "NO");
    }

    @Test
    void parseTypeConversionRulePreservesNumericPlaceholderAsUnresolvedValue() {
        MappingRuleConfig ruleConfig = parser.parseRule(mappingRule(MappingRuleType.TYPE_CONVERSION, """
                {"type":"DECIMAL_SCALE","scale":"${scale}","roundingMode":"${roundingMode}"}
                """), MappingRuleType.TYPE_CONVERSION);

        TypeConversionRule rule = ruleConfig.getTypeConversionRule();
        assertThat(rule.getType()).isEqualTo(TypeConversionType.DECIMAL_SCALE);
        assertThat(rule.getScale()).isNull();
        assertThat(rule.getRoundingMode()).isEqualTo("${roundingMode}");
    }

    @Test
    void parseRuleRejectsMismatchedRuleType() {
        assertThatThrownBy(() -> parser.parseRule(mappingRule(MappingRuleType.DEFAULT, """
                {"type":"STATIC","value":"UNKNOWN"}
                """), MappingRuleType.CONDITION))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("映射规则类型不匹配");
    }

    @Test
    void parseRuleRejectsUnsupportedRuleConfigField() {
        assertThatThrownBy(() -> parser.parseRule(mappingRule(MappingRuleType.DEFAULT, """
                {"type":"STATIC","value":"UNKNOWN","spel":"bad"}
                """), MappingRuleType.DEFAULT))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("不支持的规则配置字段：spel");
    }
}
