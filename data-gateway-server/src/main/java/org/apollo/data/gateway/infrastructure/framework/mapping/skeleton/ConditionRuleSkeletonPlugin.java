package org.apollo.data.gateway.infrastructure.framework.mapping.skeleton;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apollo.data.gateway.domain.model.vo.mapping.MappingRuleSkeletonVO;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingRuleConfig;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingConditionOperator;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingConditionRule;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingRuleSkeletonComponent;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingRuleSkeletonFieldNames;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingRuleTemplateDefaultStrategy;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingRuleTemplateParamType;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingRuleType;
import org.apollo.data.gateway.infrastructure.framework.mapping.ParamSpec;
import org.apollo.data.gateway.infrastructure.framework.mapping.RuleConfigSpec;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
public class ConditionRuleSkeletonPlugin extends AbstractMappingRuleSkeletonPlugin {

    @Override
    public MappingRuleType ruleType() {
        return MappingRuleType.CONDITION;
    }

    @Override
    public MappingRuleSkeletonVO skeleton() {
        return new MappingRuleSkeletonVO()
                .setRuleType(ruleType().name())
                .setTypeField(MappingRuleSkeletonFieldNames.FIELD_OPERATOR)
                .setTypeLabel("条件结构")
                .setSubtypes(List.of(
                        conditionSubtype(MappingConditionOperator.EQ, "源字段等于固定值", "MappingConditionRule.operator=EQ，需要 leftPath 和 rightValue。", "比较值", null),
                        conditionSubtype(MappingConditionOperator.NE, "源字段不等于固定值", "MappingConditionRule.operator=NE，需要 leftPath 和 rightValue。", "比较值", null),
                        conditionSubtype(MappingConditionOperator.IN, "源字段在候选集合中", "MappingConditionRule.operator=IN，rightValue 使用逗号分隔候选值。", "候选值集合", "多个候选值使用英文逗号分隔，例如 PAID,PENDING。"),
                        conditionSubtype(MappingConditionOperator.NOT_IN, "源字段不在候选集合中", "MappingConditionRule.operator=NOT_IN，rightValue 使用逗号分隔候选值。", "候选值集合", "多个候选值使用英文逗号分隔，例如 PAID,PENDING。"),
                        conditionSubtype(MappingConditionOperator.CONTAINS, "源字段包含固定值", "MappingConditionRule.operator=CONTAINS，需要 leftPath 和 rightValue。", "包含值", null),
                        conditionSubtype(MappingConditionOperator.NOT_CONTAINS, "源字段不包含固定值", "MappingConditionRule.operator=NOT_CONTAINS，需要 leftPath 和 rightValue。", "包含值", null),
                        conditionSubtype(MappingConditionOperator.STARTS_WITH, "源字段以前缀开头", "MappingConditionRule.operator=STARTS_WITH，需要 leftPath 和 rightValue。", "前缀值", null),
                        conditionSubtype(MappingConditionOperator.ENDS_WITH, "源字段以后缀结尾", "MappingConditionRule.operator=ENDS_WITH，需要 leftPath 和 rightValue。", "后缀值", null),
                        subtype(MappingConditionOperator.EMPTY.name(), "源字段为空", "MappingConditionRule.operator=EMPTY，只需要 leftPath。",
                                List.of(field(MappingRuleSkeletonFieldNames.FIELD_LEFT_PATH, "左侧源字段路径", MappingRuleSkeletonComponent.INPUT,
                                        placeholder(MappingRuleSkeletonFieldNames.PARAM_SOURCE_FIELD_PATH), null, null))),
                        subtype(MappingConditionOperator.NOT_EMPTY.name(), "源字段非空", "MappingConditionRule.operator=NOT_EMPTY，只需要 leftPath。",
                                List.of(field(MappingRuleSkeletonFieldNames.FIELD_LEFT_PATH, "左侧源字段路径", MappingRuleSkeletonComponent.INPUT,
                                        placeholder(MappingRuleSkeletonFieldNames.PARAM_SOURCE_FIELD_PATH), null, null)))
                ));
    }

    @Override
    public Map<String, RuleConfigSpec> ruleConfigSpecs() {
        Map<String, RuleConfigSpec> specs = new LinkedHashMap<>();
        for (MappingConditionOperator operator : MappingConditionOperator.values()) {
            if (operator == MappingConditionOperator.EMPTY || operator == MappingConditionOperator.NOT_EMPTY) {
                putRuleSpec(specs, ruleType().name(), operator.name(),
                        List.of(MappingRuleSkeletonFieldNames.FIELD_LEFT_PATH, MappingRuleSkeletonFieldNames.FIELD_OPERATOR),
                        List.of(MappingRuleSkeletonFieldNames.FIELD_LEFT_PATH, MappingRuleSkeletonFieldNames.FIELD_OPERATOR));
            } else {
                putRuleSpec(specs, ruleType().name(), operator.name(),
                        List.of(MappingRuleSkeletonFieldNames.FIELD_LEFT_PATH,
                                MappingRuleSkeletonFieldNames.FIELD_OPERATOR,
                                MappingRuleSkeletonFieldNames.PARAM_RIGHT_VALUE),
                        List.of(MappingRuleSkeletonFieldNames.FIELD_LEFT_PATH,
                                MappingRuleSkeletonFieldNames.FIELD_OPERATOR,
                                MappingRuleSkeletonFieldNames.PARAM_RIGHT_VALUE));
            }
        }
        return specs;
    }

    @Override
    public Map<String, ParamSpec> paramSpecs() {
        Map<String, ParamSpec> specs = new LinkedHashMap<>();
        putParamSpec(specs, MappingRuleSkeletonFieldNames.PARAM_SOURCE_FIELD_PATH, "条件源字段", MappingRuleTemplateParamType.SOURCE_FIELD_PATH,
                "请选择条件源字段", MappingRuleTemplateDefaultStrategy.CURRENT_SOURCE_FIELD, null);
        putParamSpec(specs, MappingRuleSkeletonFieldNames.PARAM_RIGHT_VALUE, "比较值", MappingRuleTemplateParamType.TEXT,
                "请输入比较值", null, null);
        return specs;
    }

    @Override
    public boolean supportsTemplateParam(String name) {
        return super.supportsTemplateParam(name) || MappingRuleSkeletonFieldNames.FIELD_LEFT_PATH.equals(name);
    }

    @Override
    public boolean isTemplateParamResolved(String name, MappingRuleConfig ruleConfig) {
        return switch (name) {
            case MappingRuleSkeletonFieldNames.PARAM_SOURCE_FIELD_PATH, MappingRuleSkeletonFieldNames.FIELD_LEFT_PATH ->
                    ruleConfig.getConditionRule() != null
                            && hasText(ruleConfig.getConditionRule().getLeftPath())
                            && !placeholder(MappingRuleSkeletonFieldNames.PARAM_SOURCE_FIELD_PATH).equals(ruleConfig.getConditionRule().getLeftPath());
            case MappingRuleSkeletonFieldNames.PARAM_RIGHT_VALUE -> ruleConfig.getConditionRule() != null
                    && hasText(ruleConfig.getConditionRule().getRightValue());
            default -> true;
        };
    }

    @Override
    public void parseRuleConfig(JsonNode ruleNode, ObjectMapper objectMapper, MappingRuleConfig ruleConfig) throws Exception {
        ruleConfig.setConditionRule(objectMapper.treeToValue(ruleNode, MappingConditionRule.class));
    }

    @Override
    public boolean hasRuleConfig(MappingRuleConfig ruleConfig) {
        return ruleConfig != null && ruleConfig.getConditionRule() != null;
    }

    @Override
    public void mergeRuleConfig(MappingRuleConfig targetRuleConfig, MappingRuleConfig sourceRuleConfig) {
        if (targetRuleConfig != null && sourceRuleConfig != null) {
            targetRuleConfig.setConditionRule(sourceRuleConfig.getConditionRule());
        }
    }

    @Override
    public void mergeTemplateRule(MappingRuleConfig bindingRuleConfig,
                                  MappingRuleConfig templateRuleConfig,
                                  RuleTemplateBindingContext context) {
        MappingConditionRule templateRule = templateRuleConfig.getConditionRule();
        if (templateRule == null) {
            return;
        }
        MappingConditionRule bindingRule = bindingRuleConfig.getConditionRule();
        String leftPath = resolveSourceFieldPathTemplate(
                templateRule.getLeftPath(),
                bindingRule == null ? null : bindingRule.getLeftPath(),
                context == null ? null : context.sourceFieldPath());
        bindingRuleConfig.setConditionRule(MappingConditionRule.builder()
                .leftPath(leftPath)
                .operator(templateRule.getOperator())
                .rightValue(resolveStringTemplate(
                        templateRule.getRightValue(),
                        bindingRule == null ? null : bindingRule.getRightValue(),
                        placeholder(MappingRuleSkeletonFieldNames.PARAM_RIGHT_VALUE)))
                .build());
    }

    private MappingRuleSkeletonVO.Subtype conditionSubtype(MappingConditionOperator operator,
                                                           String label,
                                                           String description,
                                                           String rightValueLabel,
                                                           String rightValueHelp) {
        return subtype(operator.name(), label, description, List.of(
                field(MappingRuleSkeletonFieldNames.FIELD_LEFT_PATH, "左侧源字段路径", MappingRuleSkeletonComponent.INPUT,
                        placeholder(MappingRuleSkeletonFieldNames.PARAM_SOURCE_FIELD_PATH), null, null),
                field(MappingRuleSkeletonFieldNames.PARAM_RIGHT_VALUE, rightValueLabel, MappingRuleSkeletonComponent.INPUT, rightValueHelp, null)
        ));
    }
}
