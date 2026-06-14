package org.apollo.data.gateway.infrastructure.framework.mapping;

import com.github.sparkzxl.core.support.ArgumentException;
import org.apollo.data.gateway.infrastructure.framework.mapping.mode.MappingModePlugin;
import org.apollo.data.gateway.infrastructure.framework.mapping.mode.MappingModePluginRegistry;
import org.apollo.data.gateway.infrastructure.framework.mapping.plugin.compose.TemplateValueComposerPlugin;
import org.apollo.data.gateway.infrastructure.framework.mapping.plugin.compose.ValueComposerPlugin;
import org.apollo.data.gateway.infrastructure.framework.mapping.plugin.compose.ValueComposerPluginRegistry;
import org.apollo.data.gateway.infrastructure.framework.mapping.plugin.condition.DefaultMappingConditionPlugin;
import org.apollo.data.gateway.infrastructure.framework.mapping.plugin.condition.MappingConditionPlugin;
import org.apollo.data.gateway.infrastructure.framework.mapping.plugin.condition.MappingConditionPluginRegistry;
import org.apollo.data.gateway.infrastructure.framework.mapping.plugin.defaultvalue.DefaultValuePlugin;
import org.apollo.data.gateway.infrastructure.framework.mapping.plugin.defaultvalue.DefaultValuePluginRegistry;
import org.apollo.data.gateway.infrastructure.framework.mapping.plugin.defaultvalue.StaticDefaultValuePlugin;
import org.apollo.data.gateway.infrastructure.framework.mapping.plugin.typeconversion.BooleanNormalizeTypeConversionPlugin;
import org.apollo.data.gateway.infrastructure.framework.mapping.plugin.typeconversion.DateFormatTypeConversionPlugin;
import org.apollo.data.gateway.infrastructure.framework.mapping.plugin.typeconversion.DecimalScaleTypeConversionPlugin;
import org.apollo.data.gateway.infrastructure.framework.mapping.plugin.typeconversion.NumberNormalizeTypeConversionPlugin;
import org.apollo.data.gateway.infrastructure.framework.mapping.plugin.typeconversion.TypeConversionPlugin;
import org.apollo.data.gateway.infrastructure.framework.mapping.plugin.typeconversion.TypeConversionPluginRegistry;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * <p>
 * 字段级映射插件管线。
 * 当编译计划启用插件映射时，本管线接管字段取值、默认值、值映射和扩展转换处理。
 * 执行顺序：
 * <ol>
 *   <li>高级条件映射：仅 {@link MappingModeEnum#ADVANCED} 下条件不满足时跳过字段。</li>
 *   <li>按映射模式取候选值：源值、固定值、值映射或高级合成。</li>
 *   <li>默认值：仅源值/高级模式在候选值缺失时兜底。</li>
 *   <li>类型转换：最后执行类型转换插件，保证转换看到的是最终候选值。</li>
 * </ol>
 * </p>
 * @author zhouxinlei
 * @since 2026-06-14 11:08:15
 * @version 1.0
 */
@Component
public class MappingPluginPipeline {

    private final MappingConditionPluginRegistry conditionPluginRegistry;
    private final DefaultValuePluginRegistry defaultValuePluginRegistry;
    private final ValueComposerPluginRegistry valueComposerPluginRegistry;
    private final TypeConversionPluginRegistry typeConversionPluginRegistry;
    private final MappingValueReader valueReader;
    private final MappingModePluginRegistry mappingModePluginRegistry;

    public MappingPluginPipeline() {
        this(List.of(new DefaultMappingConditionPlugin()),
                List.of(new StaticDefaultValuePlugin()),
                List.of(new TemplateValueComposerPlugin()),
                List.of(new DateFormatTypeConversionPlugin(),
                        new DecimalScaleTypeConversionPlugin(),
                        new BooleanNormalizeTypeConversionPlugin(),
                        new NumberNormalizeTypeConversionPlugin()),
                new MappingValueReader(),
                new MappingModePluginRegistry());
    }

    /**
     * 使用插件列表创建字段映射管线。
     *
     * @param conditionPlugins 条件规则插件列表
     * @param defaultValuePlugins 默认值规则插件列表
     * @param valueComposerPlugins 值合成规则插件列表
     * @param typeConversionPlugins 类型转换规则插件列表
     * @param valueReader 源字段值读取器
     */
    public MappingPluginPipeline(List<MappingConditionPlugin> conditionPlugins,
                                 List<DefaultValuePlugin> defaultValuePlugins,
                                 List<ValueComposerPlugin> valueComposerPlugins,
                                 List<TypeConversionPlugin> typeConversionPlugins,
                                 MappingValueReader valueReader) {
        this(conditionPlugins,
                defaultValuePlugins,
                valueComposerPlugins,
                typeConversionPlugins,
                valueReader,
                new MappingModePluginRegistry());
    }

    /**
     * 使用插件列表和映射模式注册表创建字段映射管线。
     *
     * @param conditionPlugins 条件规则插件列表
     * @param defaultValuePlugins 默认值规则插件列表
     * @param valueComposerPlugins 值合成规则插件列表
     * @param typeConversionPlugins 类型转换规则插件列表
     * @param valueReader 源字段值读取器
     * @param mappingModePluginRegistry 映射模式插件注册表
     */
    public MappingPluginPipeline(List<MappingConditionPlugin> conditionPlugins,
                                 List<DefaultValuePlugin> defaultValuePlugins,
                                 List<ValueComposerPlugin> valueComposerPlugins,
                                 List<TypeConversionPlugin> typeConversionPlugins,
                                 MappingValueReader valueReader,
                                 MappingModePluginRegistry mappingModePluginRegistry) {
        this(new MappingConditionPluginRegistry(conditionPlugins),
                new DefaultValuePluginRegistry(defaultValuePlugins),
                new ValueComposerPluginRegistry(valueComposerPlugins),
                new TypeConversionPluginRegistry(typeConversionPlugins),
                valueReader,
                mappingModePluginRegistry);
    }

    /**
     * 使用分类插件注册表创建字段映射管线。
     *
     * @param conditionPluginRegistry 条件规则插件注册表
     * @param defaultValuePluginRegistry 默认值插件注册表
     * @param valueComposerPluginRegistry 值合成插件注册表
     * @param typeConversionPluginRegistry 类型转换插件注册表
     * @param valueReader 源字段值读取器
     * @param mappingModePluginRegistry 映射模式插件注册表
     */
    @Autowired
    public MappingPluginPipeline(MappingConditionPluginRegistry conditionPluginRegistry,
                                 DefaultValuePluginRegistry defaultValuePluginRegistry,
                                 ValueComposerPluginRegistry valueComposerPluginRegistry,
                                 TypeConversionPluginRegistry typeConversionPluginRegistry,
                                 MappingValueReader valueReader,
                                 MappingModePluginRegistry mappingModePluginRegistry) {
        this.conditionPluginRegistry = conditionPluginRegistry;
        this.defaultValuePluginRegistry = defaultValuePluginRegistry;
        this.valueComposerPluginRegistry = valueComposerPluginRegistry;
        this.typeConversionPluginRegistry = typeConversionPluginRegistry;
        this.valueReader = valueReader;
        this.mappingModePluginRegistry = mappingModePluginRegistry;
    }

    /**
     * 执行单个字段映射步骤。
     *
     * @param context 映射执行上下文
     * @param step 字段映射步骤
     * @return 字段插件执行结果，包含最终值、跳过原因和插件应用标记
     */
    public MappingPluginResult execute(MappingExecutionContext context, MappingFieldStep step) {
        MappingModeEnum mappingMode = MappingModeEnum.getOrDefault(step.getMappingMode());
        MappingModePlugin mappingModePlugin = mappingModePluginRegistry.get(mappingMode);
        if (mappingModePlugin.shouldEvaluateCondition(step) && !shouldMap(context, step)) {
            return MappingPluginResult.builder()
                    .skipped(true)
                    .skipReason("CONDITION_NOT_MATCHED")
                    .build();
        }

        Object sourceValue = valueReader.readSourceValue(context, step.getSourceFieldPath());
        ValueMappingResult valueMappingResult = mappingModePlugin.shouldApplyValueMapping(step)
                ? applyValueMapping(sourceValue, step.getValueMapping())
                : null;
        Object currentValue = valueMappingResult == null
                ? mappingModePlugin.initialValue(sourceValue, context, step, this::composeValue)
                : valueMappingResult.value();
        boolean defaultApplied = false;
        boolean composeApplied = mappingModePlugin.shouldMarkComposeApplied(step);
        boolean valueMappingApplied = valueMappingResult != null && valueMappingResult.applied();
        boolean typeConversionApplied = false;

        DefaultValueRule defaultValueRule = resolveDefaultValueRule(mappingModePlugin, step);
        if (step.isRequired() && mappingModePlugin.shouldValidateSourceBeforeDefault(step) && isRequiredSourceMissing(sourceValue)) {
            throw new ArgumentException("缺少必填字段: " + formatMissingRequiredFields(step, sourceValue));
        }
        if (mappingModePlugin.shouldApplyDefault(step) && isMissing(currentValue) && defaultValueRule != null) {
            currentValue = findDefaultValuePlugin(defaultValueRule).provide(context, step);
            defaultApplied = true;
        } else if (mappingModePlugin.shouldApplyDefault(step) && currentValue instanceof List<?> values && containsMissing(values) && defaultValueRule != null) {
            Object defaultValue = findDefaultValuePlugin(defaultValueRule).provide(context, step);
            currentValue = values.stream()
                    .map(value -> isMissing(value) ? defaultValue : value)
                    .toList();
            defaultApplied = true;
        }
        if (step.isRequired() && isRequiredMissing(currentValue)) {
            throw new ArgumentException("缺少必填字段: " + formatMissingRequiredFields(step, currentValue));
        }

        if (mappingModePlugin.shouldApplyTypeConversion(step) && step.getTypeConversionRule() != null && currentValue != null) {
            currentValue = findTypeConversionPlugin(step.getTypeConversionRule()).convert(currentValue, context, step);
            typeConversionApplied = true;
        }

        return MappingPluginResult.builder()
                .sourceValue(sourceValue)
                .finalValue(currentValue)
                .skipped(false)
                .defaultApplied(defaultApplied)
                .composeApplied(composeApplied)
                .valueMappingApplied(valueMappingApplied)
                .typeConversionApplied(typeConversionApplied)
                .build();
    }

    private boolean shouldMap(MappingExecutionContext context, MappingFieldStep step) {
        MappingConditionRule rule = step.getConditionRule();
        if (rule == null) {
            return true;
        }
        return findConditionPlugin(rule).shouldMap(context, step);
    }

    private Object composeValue(MappingExecutionContext context, MappingFieldStep step) {
        return findValueComposerPlugin(step.getComposeRule()).compose(context, step);
    }

    private MappingConditionPlugin findConditionPlugin(MappingConditionRule rule) {
        return conditionPluginRegistry.find(rule);
    }

    private DefaultValuePlugin findDefaultValuePlugin(DefaultValueRule rule) {
        return defaultValuePluginRegistry.find(rule);
    }

    private DefaultValueRule resolveDefaultValueRule(MappingModePlugin mappingModePlugin, MappingFieldStep step) {
        if (step.getDefaultValueRule() != null) {
            return mappingModePlugin.supportsDefaultValueRule(step.getDefaultValueRule()) ? step.getDefaultValueRule() : null;
        }
        if (step.getDefaultValue() == null || step.getDefaultValue().isEmpty()) {
            return null;
        }
        return DefaultValueRule.fieldMappingValue(step.getDefaultValue());
    }

    private ValueComposerPlugin findValueComposerPlugin(ComposeRule rule) {
        return valueComposerPluginRegistry.find(rule);
    }

    private TypeConversionPlugin findTypeConversionPlugin(TypeConversionRule rule) {
        return typeConversionPluginRegistry.find(rule);
    }

    private ValueMappingResult applyValueMapping(Object value, Map<String, String> valueMapping) {
        if (valueMapping == null || valueMapping.isEmpty() || value == null) {
            return new ValueMappingResult(null, false);
        }
        if (value instanceof List<?> values) {
            List<Object> mappedValues = values.stream()
                    .map(item -> item == null ? null : valueMapping.get(String.valueOf(item)))
                    .map(Object.class::cast)
                    .toList();
            return new ValueMappingResult(mappedValues, mappedValues.stream().anyMatch(item -> item != null));
        }
        String mappedValue = valueMapping.get(String.valueOf(value));
        return mappedValue == null
                ? new ValueMappingResult(null, false)
                : new ValueMappingResult(mappedValue, true);
    }

    private boolean isMissing(Object value) {
        return value == null
                || (value instanceof String str && str.isEmpty())
                || (value instanceof List<?> list && list.isEmpty());
    }

    private boolean containsMissing(List<?> values) {
        return values.stream().anyMatch(this::isMissing);
    }

    private boolean isRequiredSourceMissing(Object value) {
        return value == null || (value instanceof List<?> values && values.stream().anyMatch(item -> item == null));
    }

    private boolean isRequiredMissing(Object value) {
        return value == null || (value instanceof List<?> values && values.stream().anyMatch(item -> item == null));
    }

    private String formatMissingRequiredFields(MappingFieldStep step, Object value) {
        if (value instanceof List<?> values) {
            List<String> missingItems = new ArrayList<>();
            for (int index = 0; index < values.size(); index++) {
                if (values.get(index) == null) {
                    missingItems.add(step.getTargetCode() + " (item " + index + ")");
                }
            }
            if (!missingItems.isEmpty()) {
                return String.join(", ", missingItems);
            }
        }
        return step.getTargetCode();
    }

    private record ValueMappingResult(Object value, boolean applied) {
    }
}
