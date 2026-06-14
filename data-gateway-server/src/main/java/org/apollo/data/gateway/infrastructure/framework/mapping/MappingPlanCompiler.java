package org.apollo.data.gateway.infrastructure.framework.mapping;

import org.apollo.data.gateway.infrastructure.entity.api.ApiRequestField;
import org.apollo.data.gateway.infrastructure.entity.mapping.FieldMapping;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.stream.IntStream;

/**
 * <p>
 * 将数据库字段映射关系编译为请求运行期计划。
 * </p>
 * @author zhouxinlei
 * @since 2026-06-14 11:08:15
 * @version 1.0
 */
@Component
public class MappingPlanCompiler {

    private final MappingRuleConfigParser ruleConfigParser;

    public MappingPlanCompiler() {
        this(new MappingRuleConfigParser());
    }

    /**
     * 创建字段映射计划编译器。
     *
     * @param ruleConfigParser 规则配置解析器，用于解析字段内联规则和可复用规则配置
     */
    @Autowired
    public MappingPlanCompiler(MappingRuleConfigParser ruleConfigParser) {
        this.ruleConfigParser = ruleConfigParser;
    }

    /**
     * 将字段映射实体编译为运行期可直接执行的映射计划。
     *
     * @param mappingId 映射配置 ID
     * @param mappings 字段映射实体列表，顺序会保留为执行步骤顺序
     * @return 编译后的字段映射计划
     */
    public CompiledMappingPlan compile(Long mappingId, List<FieldMapping> mappings) {
        List<MappingRuleConfig> ruleConfigs = mappings.stream()
                .map(this::compileRuleConfig)
                .toList();
        List<MappingFieldStep> steps = IntStream.range(0, mappings.size())
                .mapToObj(index -> compileStep(mappings.get(index), ruleConfigs.get(index)))
                .toList();
        return CompiledMappingPlan.builder()
                .mappingId(mappingId)
                .pluginMappingEnabled(mappings.stream().anyMatch(this::hasReusableRules)
                        || mappings.stream()
                        .map(FieldMapping::getMappingMode)
                        .map(MappingModeEnum::getOrDefault)
                        .anyMatch(MappingModeEnum::requiresPluginMapping))
                .steps(steps)
                .build();
    }

    private MappingRuleConfig compileRuleConfig(FieldMapping mapping) {
        MappingRuleConfig ruleConfig = ruleConfigParser.parse(mapping.getTransformExpr());
        for (MappingRuleBindingSlot slot : MappingRuleBindingSlot.list()) {
            ruleConfigParser.mergeRuleIfAbsent(ruleConfig, slot.rule(mapping), slot.ruleType());
        }
        return ruleConfig;
    }

    private boolean hasReusableRules(FieldMapping mapping) {
        return MappingRuleBindingSlot.list().stream()
                .anyMatch(slot -> slot.ruleId(mapping) != null || slot.rule(mapping) != null);
    }

    private MappingFieldStep compileStep(FieldMapping mapping, MappingRuleConfig ruleConfig) {
        ApiRequestField source = mapping.getSourceField();
        ApiRequestField target = mapping.getTargetField();
        return MappingFieldStep.builder()
                .sourceFieldPath(source == null ? null : source.getFieldPath())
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
