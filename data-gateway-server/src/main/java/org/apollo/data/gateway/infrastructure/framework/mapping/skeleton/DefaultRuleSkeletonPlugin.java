package org.apollo.data.gateway.infrastructure.framework.mapping.skeleton;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apollo.data.gateway.domain.model.vo.mapping.MappingRuleSkeletonVO;
import org.apollo.data.gateway.infrastructure.framework.mapping.DefaultValueRule;
import org.apollo.data.gateway.infrastructure.framework.mapping.DefaultValueType;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingRuleConfig;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingRuleSkeletonComponent;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingRuleSkeletonFieldNames;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingRuleTemplateParamType;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingRuleType;
import org.apollo.data.gateway.infrastructure.framework.mapping.ParamSpec;
import org.apollo.data.gateway.infrastructure.framework.mapping.RuleConfigSpec;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
public class DefaultRuleSkeletonPlugin extends AbstractMappingRuleSkeletonPlugin {

    @Override
    public MappingRuleType ruleType() {
        return MappingRuleType.DEFAULT;
    }

    @Override
    public MappingRuleSkeletonVO skeleton() {
        return new MappingRuleSkeletonVO()
                .setRuleType(ruleType().name())
                .setTypeField(MappingRuleSkeletonFieldNames.FIELD_TYPE)
                .setTypeLabel("默认值来源")
                .setSubtypes(List.of(
                        subtype(DefaultValueType.STATIC.name(), "静态值", "DefaultValueRule.type=STATIC，缺值时直接使用 value。",
                                List.of(field(MappingRuleSkeletonFieldNames.PARAM_VALUE, "默认值", MappingRuleSkeletonComponent.INPUT, null, null))),
                        subtype(DefaultValueType.FIELD_MAPPING.name(), "字段映射默认值", "DefaultValueRule.type=FIELD_MAPPING，用于兼容字段映射 defaultValue。",
                                List.of(field(MappingRuleSkeletonFieldNames.PARAM_VALUE, "字段默认值", MappingRuleSkeletonComponent.INPUT, null, null))),
                        subtype(DefaultValueType.CONFIG.name(), "配置默认值", "DefaultValueRule.type=CONFIG，通过受控配置 key 读取默认值。",
                                List.of(field(MappingRuleSkeletonFieldNames.PARAM_KEY, "配置键", MappingRuleSkeletonComponent.INPUT, null, null))),
                        subtype(DefaultValueType.EXPRESSION.name(), "表达式默认值", "DefaultValueRule.type=EXPRESSION，使用后端白名单表达式。",
                                List.of(field(MappingRuleSkeletonFieldNames.PARAM_EXPRESSION, "表达式", MappingRuleSkeletonComponent.TEXTAREA, null, null)))
                ));
    }

    @Override
    public Map<String, RuleConfigSpec> ruleConfigSpecs() {
        Map<String, RuleConfigSpec> specs = new LinkedHashMap<>();
        putRuleSpec(specs, ruleType().name(), DefaultValueType.STATIC.name(),
                List.of(MappingRuleSkeletonFieldNames.FIELD_TYPE, MappingRuleSkeletonFieldNames.PARAM_VALUE),
                List.of(MappingRuleSkeletonFieldNames.FIELD_TYPE, MappingRuleSkeletonFieldNames.PARAM_VALUE));
        putRuleSpec(specs, ruleType().name(), DefaultValueType.FIELD_MAPPING.name(),
                List.of(MappingRuleSkeletonFieldNames.FIELD_TYPE, MappingRuleSkeletonFieldNames.PARAM_VALUE),
                List.of(MappingRuleSkeletonFieldNames.FIELD_TYPE, MappingRuleSkeletonFieldNames.PARAM_VALUE));
        putRuleSpec(specs, ruleType().name(), DefaultValueType.CONFIG.name(),
                List.of(MappingRuleSkeletonFieldNames.FIELD_TYPE, MappingRuleSkeletonFieldNames.PARAM_KEY),
                List.of(MappingRuleSkeletonFieldNames.FIELD_TYPE, MappingRuleSkeletonFieldNames.PARAM_KEY));
        putRuleSpec(specs, ruleType().name(), DefaultValueType.EXPRESSION.name(),
                List.of(MappingRuleSkeletonFieldNames.FIELD_TYPE, MappingRuleSkeletonFieldNames.PARAM_EXPRESSION),
                List.of(MappingRuleSkeletonFieldNames.FIELD_TYPE, MappingRuleSkeletonFieldNames.PARAM_EXPRESSION));
        return specs;
    }

    @Override
    public Map<String, ParamSpec> paramSpecs() {
        Map<String, ParamSpec> specs = new LinkedHashMap<>();
        putParamSpec(specs, MappingRuleSkeletonFieldNames.PARAM_VALUE, "默认值", MappingRuleTemplateParamType.TEXT,
                "请输入默认值", null, null);
        putParamSpec(specs, MappingRuleSkeletonFieldNames.PARAM_KEY, "配置键", MappingRuleTemplateParamType.TEXT,
                "请输入配置键", null, null);
        putParamSpec(specs, MappingRuleSkeletonFieldNames.PARAM_EXPRESSION, "默认值表达式", MappingRuleTemplateParamType.EXPRESSION,
                "请输入默认值表达式", null, null);
        return specs;
    }

    @Override
    public List<String> defaultTemplateParamNames(JsonNode ruleNode) {
        String defaultType = text(ruleNode, MappingRuleSkeletonFieldNames.FIELD_TYPE);
        if (DefaultValueType.STATIC.name().equals(defaultType) || DefaultValueType.FIELD_MAPPING.name().equals(defaultType)) {
            return List.of(MappingRuleSkeletonFieldNames.PARAM_VALUE);
        }
        if (DefaultValueType.CONFIG.name().equals(defaultType)) {
            return List.of(MappingRuleSkeletonFieldNames.PARAM_KEY);
        }
        if (DefaultValueType.EXPRESSION.name().equals(defaultType)) {
            return List.of(MappingRuleSkeletonFieldNames.PARAM_EXPRESSION);
        }
        return List.of();
    }

    @Override
    public boolean isTemplateParamResolved(String name, MappingRuleConfig ruleConfig) {
        return switch (name) {
            case MappingRuleSkeletonFieldNames.PARAM_VALUE -> ruleConfig.getDefaultValueRule() != null
                    && ruleConfig.getDefaultValueRule().getValue() != null;
            case MappingRuleSkeletonFieldNames.PARAM_KEY -> ruleConfig.getDefaultValueRule() != null
                    && hasText(ruleConfig.getDefaultValueRule().getKey());
            case MappingRuleSkeletonFieldNames.PARAM_EXPRESSION -> ruleConfig.getDefaultValueRule() != null
                    && hasText(ruleConfig.getDefaultValueRule().getExpression());
            default -> true;
        };
    }

    @Override
    public void parseRuleConfig(JsonNode ruleNode, ObjectMapper objectMapper, MappingRuleConfig ruleConfig) throws Exception {
        ruleConfig.setDefaultValueRule(objectMapper.treeToValue(ruleNode, DefaultValueRule.class));
    }

    @Override
    public boolean hasRuleConfig(MappingRuleConfig ruleConfig) {
        return ruleConfig != null && ruleConfig.getDefaultValueRule() != null;
    }

    @Override
    public void mergeRuleConfig(MappingRuleConfig targetRuleConfig, MappingRuleConfig sourceRuleConfig) {
        if (targetRuleConfig != null && sourceRuleConfig != null) {
            targetRuleConfig.setDefaultValueRule(sourceRuleConfig.getDefaultValueRule());
        }
    }

    @Override
    public void mergeTemplateRule(MappingRuleConfig bindingRuleConfig,
                                  MappingRuleConfig templateRuleConfig,
                                  RuleTemplateBindingContext context) {
        DefaultValueRule templateRule = templateRuleConfig.getDefaultValueRule();
        if (templateRule == null) {
            return;
        }
        DefaultValueRule bindingRule = bindingRuleConfig.getDefaultValueRule();
        bindingRuleConfig.setDefaultValueRule(DefaultValueRule.builder()
                .type(templateRule.getType())
                .value(resolveStringTemplate(
                        templateRule.getValue(),
                        bindingRule == null ? null : bindingRule.getValue(),
                        placeholder(MappingRuleSkeletonFieldNames.PARAM_VALUE)))
                .key(resolveStringTemplate(
                        templateRule.getKey(),
                        bindingRule == null ? null : bindingRule.getKey(),
                        placeholder(MappingRuleSkeletonFieldNames.PARAM_KEY)))
                .expression(resolveStringTemplate(
                        templateRule.getExpression(),
                        bindingRule == null ? null : bindingRule.getExpression(),
                        placeholder(MappingRuleSkeletonFieldNames.PARAM_EXPRESSION)))
                .build());
    }
}
