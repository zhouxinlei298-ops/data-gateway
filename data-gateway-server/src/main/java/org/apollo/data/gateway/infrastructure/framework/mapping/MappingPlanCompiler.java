package org.apollo.data.gateway.infrastructure.framework.mapping;

import org.apollo.data.gateway.infrastructure.entity.api.ApiRequestField;
import org.apollo.data.gateway.infrastructure.entity.mapping.FieldMapping;
import org.springframework.stereotype.Component;

import java.util.List;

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
        List<MappingFieldStep> steps = mappings.stream()
                .map(this::compileStep)
                .toList();
        return CompiledMappingPlan.builder()
                .mappingId(mappingId)
                .steps(steps)
                .build();
    }

    private MappingFieldStep compileStep(FieldMapping mapping) {
        ApiRequestField source = mapping.getSourceField();
        ApiRequestField target = mapping.getTargetField();
        MappingRuleConfig ruleConfig = ruleConfigParser.parse(mapping.getTransformExpr());
        return MappingFieldStep.builder()
                .sourceFieldPath(source == null ? null : source.getFieldPath())
                .sourceFieldPaths(ruleConfig.getSourceFieldPaths())
                .targetCode(target == null ? null : target.getFieldCode())
                .targetTypeCode(target == null ? null : target.getFieldType())
                .required(Boolean.TRUE.equals(target != null ? target.getRequired() : null))
                .defaultValue(target == null ? null : target.getDefaultValue())
                .valueMapping(target == null ? null : target.getValueMapping())
                .conditionRule(ruleConfig.getConditionRule())
                .defaultValueRule(ruleConfig.getDefaultValueRule())
                .composeRule(ruleConfig.getComposeRule())
                .typeConversionRule(ruleConfig.getTypeConversionRule())
                .build();
    }
}
