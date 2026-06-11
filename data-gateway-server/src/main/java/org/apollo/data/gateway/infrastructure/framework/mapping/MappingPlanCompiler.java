package org.apollo.data.gateway.infrastructure.framework.mapping;

import org.apollo.data.gateway.infrastructure.entity.api.ApiRequestField;
import org.apollo.data.gateway.infrastructure.entity.mapping.FieldMapping;
import org.apollo.data.gateway.infrastructure.entity.mapping.MappingRule;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.stream.IntStream;

/**
 * 将数据库字段映射关系编译为请求运行期计划。
 */
@Component
public class MappingPlanCompiler {

    private final MappingRuleConfigParser ruleConfigParser;

    public MappingPlanCompiler() {
        this(new MappingRuleConfigParser());
    }

    public MappingPlanCompiler(MappingRuleConfigParser ruleConfigParser) {
        this.ruleConfigParser = ruleConfigParser;
    }

    public CompiledMappingPlan compile(Long mappingId, List<FieldMapping> mappings) {
        List<MappingRuleConfig> ruleConfigs = mappings.stream()
                .map(this::compileRuleConfig)
                .toList();
        List<MappingFieldStep> steps = IntStream.range(0, mappings.size())
                .mapToObj(index -> compileStep(mappings.get(index), ruleConfigs.get(index)))
                .toList();
        return CompiledMappingPlan.builder()
                .mappingId(mappingId)
                .pluginMappingEnabled(ruleConfigs.stream()
                        .anyMatch(ruleConfig -> Boolean.TRUE.equals(ruleConfig.getPluginMappingEnabled()))
                        || mappings.stream().anyMatch(this::hasReusableRules)
                        || mappings.stream()
                        .map(FieldMapping::getMappingMode)
                        .map(MappingModeEnum::getOrDefault)
                        .anyMatch(MappingModeEnum::requiresPluginMapping))
                .steps(steps)
                .build();
    }

    private MappingRuleConfig compileRuleConfig(FieldMapping mapping) {
        MappingRuleConfig ruleConfig = ruleConfigParser.parse(mapping.getTransformExpr());
        if (mapping.getDefaultRule() != null) {
            ruleConfig.setDefaultValueRule(ruleConfigParser.parseDefaultValueRule(mapping.getDefaultRule()));
        }
        if (mapping.getConditionRule() != null) {
            ruleConfig.setConditionRule(ruleConfigParser.parseConditionRule(mapping.getConditionRule()));
        }
        if (mapping.getComposeRule() != null) {
            ruleConfig.setComposeRule(ruleConfigParser.parseComposeRule(mapping.getComposeRule()));
        }
        if (mapping.getTypeConversionRule() != null) {
            ruleConfig.setTypeConversionRule(ruleConfigParser.parseTypeConversionRule(mapping.getTypeConversionRule()));
        }
        return ruleConfig;
    }

    private boolean hasReusableRules(FieldMapping mapping) {
        return mapping.getDefaultRuleId() != null
                || mapping.getConditionRuleId() != null
                || mapping.getComposeRuleId() != null
                || mapping.getTypeConversionRuleId() != null
                || hasReusableRuleObject(mapping.getDefaultRule())
                || hasReusableRuleObject(mapping.getConditionRule())
                || hasReusableRuleObject(mapping.getComposeRule())
                || hasReusableRuleObject(mapping.getTypeConversionRule());
    }

    private boolean hasReusableRuleObject(MappingRule rule) {
        return rule != null;
    }

    private MappingFieldStep compileStep(FieldMapping mapping, MappingRuleConfig ruleConfig) {
        ApiRequestField source = mapping.getSourceField();
        ApiRequestField target = mapping.getTargetField();
        return MappingFieldStep.builder()
                .sourceFieldPath(source == null ? null : source.getFieldPath())
                .sourceFieldPaths(ruleConfig.getSourceFieldPaths())
                .targetCode(target == null ? null : target.getFieldCode())
                .targetTypeCode(target == null ? null : target.getFieldType())
                .required(Boolean.TRUE.equals(target != null ? target.getRequired() : null))
                .mappingMode(MappingModeEnum.getOrDefault(mapping.getMappingMode()).getCode())
                .staticValue(mapping.getStaticValue())
                .defaultValue(target == null ? null : target.getDefaultValue())
                .valueMapping(mapping.getValueMapping())
                .conditionRule(ruleConfig.getConditionRule())
                .defaultValueRule(ruleConfig.getDefaultValueRule())
                .composeRule(ruleConfig.getComposeRule())
                .typeConversionRule(ruleConfig.getTypeConversionRule())
                .build();
    }
}
