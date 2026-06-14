package org.apollo.data.gateway.infrastructure.framework.mapping.mode;

import org.apollo.data.gateway.domain.model.dto.task.TaskFieldMappingDTO;
import org.apollo.data.gateway.infrastructure.entity.mapping.FieldMapping;
import org.apollo.data.gateway.infrastructure.framework.mapping.DefaultValueRule;
import org.apollo.data.gateway.infrastructure.framework.mapping.DefaultValueType;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingExecutionContext;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingFieldStep;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingModeCapability;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingModeEnum;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingRuleType;
import org.apollo.data.gateway.infrastructure.framework.mapping.plugin.compose.ValueComposerResolver;

/**
 * 字段映射取值模式插件。
 */
public interface MappingModePlugin {

    MappingModeEnum mode();

    default MappingModeCapability capability() {
        return mode().getCapability();
    }

    FieldMapping sanitize(TaskFieldMappingDTO source, FieldMapping target);

    default Object initialValue(Object sourceValue,
                                MappingExecutionContext context,
                                MappingFieldStep step,
                                ValueComposerResolver valueComposerResolver) {
        return sourceValue;
    }

    default boolean shouldEvaluateCondition(MappingFieldStep step) {
        return capability().supports(MappingRuleType.CONDITION);
    }

    default boolean shouldApplyValueMapping(MappingFieldStep step) {
        return capability().valueMapping();
    }

    default boolean shouldMarkComposeApplied(MappingFieldStep step) {
        return capability().supports(MappingRuleType.COMPOSE) && step.getComposeRule() != null;
    }

    default boolean shouldApplyDefault(MappingFieldStep step) {
        return capability().supports(MappingRuleType.DEFAULT);
    }

    default boolean shouldApplyTypeConversion(MappingFieldStep step) {
        return capability().supports(MappingRuleType.TYPE_CONVERSION);
    }

    default boolean shouldValidateSourceBeforeDefault(MappingFieldStep step) {
        return capability().supports(MappingRuleType.DEFAULT)
                && capability().sourceValue()
                && (!capability().supports(MappingRuleType.COMPOSE) || step.getComposeRule() == null);
    }

    default boolean supportsDefaultValueRule(DefaultValueRule rule) {
        if (capability().supports(MappingRuleType.CONDITION) || capability().supports(MappingRuleType.COMPOSE)) {
            return true;
        }
        return rule.getType() == DefaultValueType.FIELD_MAPPING || rule.getType() == DefaultValueType.STATIC;
    }
}
