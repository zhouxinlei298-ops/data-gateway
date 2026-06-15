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
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingRuntimePlugin;
import org.apollo.data.gateway.infrastructure.framework.mapping.plugin.compose.ValueComposerResolver;

/**
 * <p>
 * 字段映射取值模式插件。
 * </p>
 * @author zhouxinlei
 * @since 2026-06-14 11:08:15
 * @version 1.0
 */
public interface MappingModePlugin extends MappingRuntimePlugin {

    /**
     * 获取插件对应的映射模式。
     *
     * @return 映射模式枚举
     */
    MappingModeEnum mode();

    /**
     * 获取当前模式的能力矩阵。
     *
     * @return 当前模式声明的能力矩阵
     */
    default MappingModeCapability capability() {
        return mode().getCapability();
    }

    /**
     * 按映射模式清理字段映射保存参数中的无效配置。
     *
     * @param source 保存请求 DTO
     * @param target 待保存字段映射实体
     * @return 清理后的字段映射实体
     */
    FieldMapping sanitize(TaskFieldMappingDTO source, FieldMapping target);

    /**
     * 计算当前模式下的初始候选值。
     *
     * @param sourceValue 源字段值
     * @param context 映射执行上下文
     * @param step 字段映射步骤
     * @param valueComposerResolver 组合规则值解析器
     * @return 当前模式下的候选值
     */
    default Object initialValue(Object sourceValue,
                                MappingExecutionContext context,
                                MappingFieldStep step,
                                ValueComposerResolver valueComposerResolver) {
        return sourceValue;
    }

    /**
     * 判断当前步骤是否需要执行条件规则。
     *
     * @param step 字段映射步骤
     * @return 需要执行条件规则时返回 true
     */
    default boolean shouldEvaluateCondition(MappingFieldStep step) {
        return capability().supports(MappingRuleType.CONDITION);
    }

    /**
     * 判断当前步骤是否需要执行值映射。
     *
     * @param step 字段映射步骤
     * @return 需要执行值映射时返回 true
     */
    default boolean shouldApplyValueMapping(MappingFieldStep step) {
        return capability().valueMapping();
    }

    /**
     * 判断当前步骤是否应标记为已执行组合规则。
     *
     * @param step 字段映射步骤
     * @return 组合规则存在且模式支持组合时返回 true
     */
    default boolean shouldMarkComposeApplied(MappingFieldStep step) {
        return capability().supports(MappingRuleType.COMPOSE) && step.getComposeRule() != null;
    }

    /**
     * 判断当前步骤是否需要执行默认值规则。
     *
     * @param step 字段映射步骤
     * @return 模式支持默认值规则时返回 true
     */
    default boolean shouldApplyDefault(MappingFieldStep step) {
        return capability().supports(MappingRuleType.DEFAULT);
    }

    /**
     * 判断当前步骤是否需要执行类型转换规则。
     *
     * @param step 字段映射步骤
     * @return 模式支持类型转换规则时返回 true
     */
    default boolean shouldApplyTypeConversion(MappingFieldStep step) {
        return capability().supports(MappingRuleType.TYPE_CONVERSION);
    }

    /**
     * 判断是否应在默认值兜底前校验源值必填。
     *
     * @param step 字段映射步骤
     * @return 需要先校验源值必填时返回 true
     */
    default boolean shouldValidateSourceBeforeDefault(MappingFieldStep step) {
        return capability().supports(MappingRuleType.DEFAULT)
                && capability().sourceValue()
                && (!capability().supports(MappingRuleType.COMPOSE) || step.getComposeRule() == null);
    }

    /**
     * 判断当前模式是否接受指定默认值规则。
     *
     * @param rule 默认值规则
     * @return 模式允许该默认值规则时返回 true
     */
    default boolean supportsDefaultValueRule(DefaultValueRule rule) {
        if (capability().supports(MappingRuleType.CONDITION) || capability().supports(MappingRuleType.COMPOSE)) {
            return true;
        }
        return rule.getType() == DefaultValueType.STATIC;
    }
}
