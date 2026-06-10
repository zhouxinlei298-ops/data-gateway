package org.apollo.data.gateway.infrastructure.framework.mapping;

import com.github.sparkzxl.core.support.ArgumentException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * 字段级映射插件管线。
 * <p>
 * 当编译计划启用插件映射时，本管线接管字段取值、默认值、值映射和扩展转换处理。
 * <p>
 * 执行顺序：
 * <ol>
 *   <li>条件映射：当 {@link MappingConditionRule} 不满足时直接跳过字段。</li>
 *   <li>源值读取：按当前 slash path 规则读取源字段值。</li>
 *   <li>默认值：优先使用 {@link DefaultValueRule}，其次兼容 {@link MappingFieldStep#getDefaultValue()}。</li>
 *   <li>多源合成：当 {@link ComposeRule} 存在时由合成插件生成字段值。</li>
 *   <li>值映射：保留现有 valueMapping 语义，将源值或默认值映射为目标值。</li>
 *   <li>类型转换：最后执行类型转换插件，保证转换看到的是最终候选值。</li>
 * </ol>
 */
@Component
public class MappingPluginPipeline {

    private final List<MappingConditionEvaluator> conditionEvaluators;
    private final List<DefaultValueProvider> defaultValueProviders;
    private final List<ValueComposer> valueComposers;
    private final List<TypeConversionPlugin> typeConversionPlugins;
    private final MappingValueReader valueReader;

    public MappingPluginPipeline() {
        this(List.of(new DefaultMappingConditionEvaluator()),
                List.of(new StaticDefaultValueProvider()),
                List.of(new TemplateValueComposer()),
                List.of(new DateFormatTypeConversionPlugin(),
                        new DecimalScaleTypeConversionPlugin(),
                        new BooleanNormalizeTypeConversionPlugin(),
                        new NumberNormalizeTypeConversionPlugin()),
                new MappingValueReader());
    }

    @Autowired
    public MappingPluginPipeline(List<MappingConditionEvaluator> conditionEvaluators,
                                 List<DefaultValueProvider> defaultValueProviders,
                                 List<ValueComposer> valueComposers,
                                 List<TypeConversionPlugin> typeConversionPlugins,
                                 MappingValueReader valueReader) {
        this.conditionEvaluators = conditionEvaluators == null ? Collections.emptyList() : conditionEvaluators;
        this.defaultValueProviders = defaultValueProviders == null ? Collections.emptyList() : defaultValueProviders;
        this.valueComposers = valueComposers == null ? Collections.emptyList() : valueComposers;
        this.typeConversionPlugins = typeConversionPlugins == null ? Collections.emptyList() : typeConversionPlugins;
        this.valueReader = valueReader;
    }

    public MappingPluginResult execute(MappingExecutionContext context, MappingFieldStep step) {
        if (!shouldMap(context, step)) {
            return MappingPluginResult.builder()
                    .skipped(true)
                    .skipReason("CONDITION_NOT_MATCHED")
                    .build();
        }

        Object sourceValue = valueReader.readSourceValue(context, step.getSourceFieldPath());
        MappingModeEnum mappingMode = MappingModeEnum.getOrDefault(step.getMappingMode());
        Object currentValue = mappingMode == MappingModeEnum.STATIC_VALUE ? step.getStaticValue() : sourceValue;
        boolean defaultApplied = false;
        boolean composeApplied = false;
        boolean valueMappingApplied = false;
        boolean typeConversionApplied = false;

        DefaultValueRule defaultValueRule = resolveDefaultValueRule(step);
        if (step.isRequired() && shouldValidateSourceBeforeDefault(mappingMode, step) && isRequiredSourceMissing(sourceValue)) {
            throw new ArgumentException("缺少必填字段: " + formatMissingRequiredFields(step, sourceValue));
        }
        if (mappingMode != MappingModeEnum.STATIC_VALUE && isMissing(currentValue) && defaultValueRule != null) {
            currentValue = findDefaultValueProvider(defaultValueRule).provide(context, step);
            defaultApplied = true;
        } else if (mappingMode != MappingModeEnum.STATIC_VALUE && currentValue instanceof List<?> values && containsMissing(values) && defaultValueRule != null) {
            Object defaultValue = findDefaultValueProvider(defaultValueRule).provide(context, step);
            currentValue = values.stream()
                    .map(value -> isMissing(value) ? defaultValue : value)
                    .toList();
            defaultApplied = true;
        }
        if (step.getComposeRule() != null) {
            currentValue = findValueComposer(step.getComposeRule()).compose(context, step);
            composeApplied = true;
        }
        if (step.isRequired() && isRequiredMissing(currentValue)) {
            throw new ArgumentException("缺少必填字段: " + formatMissingRequiredFields(step, currentValue));
        }
        ValueMappingResult valueMappingResult = applyValueMapping(currentValue, step.getValueMapping());
        currentValue = valueMappingResult.value();
        valueMappingApplied = valueMappingResult.applied();

        if (step.getTypeConversionRule() != null && currentValue != null) {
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
        return findConditionEvaluator(rule).shouldMap(context, step);
    }

    private MappingConditionEvaluator findConditionEvaluator(MappingConditionRule rule) {
        return conditionEvaluators.stream()
                .filter(evaluator -> evaluator.supports(rule))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("未找到条件映射插件: " + rule.getOperator()));
    }

    private DefaultValueProvider findDefaultValueProvider(DefaultValueRule rule) {
        return defaultValueProviders.stream()
                .filter(provider -> provider.supports(rule))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("未找到默认值插件: " + rule.getType()));
    }

    private DefaultValueRule resolveDefaultValueRule(MappingFieldStep step) {
        if (step.getDefaultValueRule() != null) {
            return step.getDefaultValueRule();
        }
        if (step.getDefaultValue() == null || step.getDefaultValue().isEmpty()) {
            return null;
        }
        return DefaultValueRule.fieldMappingValue(step.getDefaultValue());
    }

    private ValueComposer findValueComposer(ComposeRule rule) {
        return valueComposers.stream()
                .filter(composer -> composer.supports(rule))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("未找到字段合成插件: " + rule.getType()));
    }

    private TypeConversionPlugin findTypeConversionPlugin(TypeConversionRule rule) {
        return typeConversionPlugins.stream()
                .filter(plugin -> plugin.supports(rule))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("未找到类型转换插件: " + rule.getType()));
    }

    private ValueMappingResult applyValueMapping(Object value, Map<String, String> valueMapping) {
        if (valueMapping == null || valueMapping.isEmpty() || value == null) {
            return new ValueMappingResult(value, false);
        }
        if (value instanceof List<?> values) {
            List<Object> mappedValues = values.stream()
                    .map(item -> valueMapping.getOrDefault(String.valueOf(item), item == null ? null : String.valueOf(item)))
                    .map(Object.class::cast)
                    .toList();
            return new ValueMappingResult(mappedValues, true);
        }
        String mappedValue = valueMapping.get(String.valueOf(value));
        return mappedValue == null
                ? new ValueMappingResult(value, false)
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

    private boolean shouldValidateSourceBeforeDefault(MappingModeEnum mappingMode, MappingFieldStep step) {
        return mappingMode != MappingModeEnum.STATIC_VALUE && step.getComposeRule() == null;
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
