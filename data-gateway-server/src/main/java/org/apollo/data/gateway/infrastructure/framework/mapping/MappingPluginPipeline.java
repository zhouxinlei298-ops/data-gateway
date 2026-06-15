package org.apollo.data.gateway.infrastructure.framework.mapping;

import com.github.sparkzxl.core.support.ArgumentException;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.infrastructure.framework.mapping.mode.MappingModePlugin;
import org.apollo.data.gateway.infrastructure.framework.mapping.mode.MappingModePluginRegistry;
import org.apollo.data.gateway.infrastructure.framework.mapping.plugin.compose.ValueComposerPlugin;
import org.apollo.data.gateway.infrastructure.framework.mapping.plugin.compose.ValueComposerPluginRegistry;
import org.apollo.data.gateway.infrastructure.framework.mapping.plugin.condition.MappingConditionPlugin;
import org.apollo.data.gateway.infrastructure.framework.mapping.plugin.condition.MappingConditionPluginRegistry;
import org.apollo.data.gateway.infrastructure.framework.mapping.plugin.defaultvalue.DefaultValuePlugin;
import org.apollo.data.gateway.infrastructure.framework.mapping.plugin.defaultvalue.DefaultValuePluginRegistry;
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
@Slf4j
@Component
public class MappingPluginPipeline {

    private final MappingConditionPluginRegistry conditionPluginRegistry;
    private final DefaultValuePluginRegistry defaultValuePluginRegistry;
    private final ValueComposerPluginRegistry valueComposerPluginRegistry;
    private final TypeConversionPluginRegistry typeConversionPluginRegistry;
    private final MappingValueReader valueReader;
    private final MappingModePluginRegistry mappingModePluginRegistry;

    public MappingPluginPipeline() {
        this(new MappingConditionPluginRegistry(),
                new DefaultValuePluginRegistry(),
                new ValueComposerPluginRegistry(),
                new TypeConversionPluginRegistry(),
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
        ConditionEvaluationResult conditionResult = evaluateCondition(context, step, mappingModePlugin);
        if (!conditionResult.matched()) {
            MappingPluginResult pluginResult = MappingPluginResult.builder()
                    .skipped(true)
                    .skipReason("CONDITION_NOT_MATCHED")
                    .build();
            logExecution(step,
                    mappingMode,
                    mappingModePlugin,
                    conditionResult.plugin(),
                    null,
                    null,
                    null,
                    pluginResult);
            return pluginResult;
        }

        Object sourceValue = valueReader.readSourceValue(context, step.getSourceFieldPath());
        ValueMappingResult valueMappingResult = mappingModePlugin.shouldApplyValueMapping(step)
                ? applyValueMapping(sourceValue, step.getValueMapping())
                : null;
        ValueComposerPlugin[] valueComposerPlugin = new ValueComposerPlugin[1];
        Object currentValue = valueMappingResult == null
                ? mappingModePlugin.initialValue(sourceValue, context, step, (currentContext, currentStep) ->
                        composeValue(currentContext, currentStep, valueComposerPlugin))
                : valueMappingResult.value();
        boolean defaultApplied = false;
        boolean composeApplied = mappingModePlugin.shouldMarkComposeApplied(step);
        boolean valueMappingApplied = valueMappingResult != null && valueMappingResult.applied();
        boolean typeConversionApplied = false;
        DefaultValuePlugin defaultValuePlugin = null;
        TypeConversionPlugin typeConversionPlugin = null;

        DefaultValueRule defaultValueRule = resolveDefaultValueRule(mappingModePlugin, step);
        if (step.isRequired() && mappingModePlugin.shouldValidateSourceBeforeDefault(step) && isRequiredSourceMissing(sourceValue)) {
            throw new ArgumentException("缺少必填字段: " + formatMissingRequiredFields(step, sourceValue));
        }
        if (mappingModePlugin.shouldApplyDefault(step) && isMissing(currentValue) && defaultValueRule != null) {
            defaultValuePlugin = findDefaultValuePlugin(defaultValueRule);
            currentValue = defaultValuePlugin.provide(context, step);
            defaultApplied = true;
        } else if (mappingModePlugin.shouldApplyDefault(step) && currentValue instanceof List<?> values && containsMissing(values) && defaultValueRule != null) {
            defaultValuePlugin = findDefaultValuePlugin(defaultValueRule);
            Object defaultValue = defaultValuePlugin.provide(context, step);
            currentValue = values.stream()
                    .map(value -> isMissing(value) ? defaultValue : value)
                    .toList();
            defaultApplied = true;
        }
        if (step.isRequired() && isRequiredMissing(currentValue)) {
            throw new ArgumentException("缺少必填字段: " + formatMissingRequiredFields(step, currentValue));
        }

        if (mappingModePlugin.shouldApplyTypeConversion(step) && step.getTypeConversionRule() != null && currentValue != null) {
            typeConversionPlugin = findTypeConversionPlugin(step.getTypeConversionRule());
            currentValue = typeConversionPlugin.convert(currentValue, context, step);
            typeConversionApplied = true;
        }

        MappingPluginResult pluginResult = MappingPluginResult.builder()
                .sourceValue(sourceValue)
                .finalValue(currentValue)
                .skipped(false)
                .defaultApplied(defaultApplied)
                .composeApplied(composeApplied)
                .valueMappingApplied(valueMappingApplied)
                .typeConversionApplied(typeConversionApplied)
                .build();
        logExecution(step,
                mappingMode,
                mappingModePlugin,
                conditionResult.plugin(),
                valueComposerPlugin[0],
                defaultValuePlugin,
                typeConversionPlugin,
                pluginResult);
        return pluginResult;
    }

    /**
     * 按当前映射模式判断是否需要执行条件插件，并返回条件命中结果。
     *
     * @param context 映射执行上下文
     * @param step 字段映射步骤
     * @param mappingModePlugin 当前字段所属映射模式插件
     * @return 条件评估结果，包含是否命中以及实际执行的条件插件
     */
    private ConditionEvaluationResult evaluateCondition(MappingExecutionContext context,
                                                        MappingFieldStep step,
                                                        MappingModePlugin mappingModePlugin) {
        if (!mappingModePlugin.shouldEvaluateCondition(step)) {
            return new ConditionEvaluationResult(true, null);
        }
        MappingConditionRule rule = step.getConditionRule();
        if (rule == null) {
            return new ConditionEvaluationResult(true, null);
        }
        MappingConditionPlugin plugin = findConditionPlugin(rule);
        return new ConditionEvaluationResult(plugin.shouldMap(context, step), plugin);
    }

    /**
     * 执行字段合成插件，并记录实际命中的合成插件实例用于执行日志。
     *
     * @param context 映射执行上下文
     * @param step 字段映射步骤
     * @param valueComposerPlugin 用于回传已执行合成插件的引用容器
     * @return 合成后的字段值
     */
    private Object composeValue(MappingExecutionContext context,
                                MappingFieldStep step,
                                ValueComposerPlugin[] valueComposerPlugin) {
        ValueComposerPlugin plugin = findValueComposerPlugin(step.getComposeRule());
        valueComposerPlugin[0] = plugin;
        return plugin.compose(context, step);
    }

    /**
     * 查找支持当前条件规则的条件插件。
     *
     * @param rule 条件规则配置
     * @return 条件插件
     */
    private MappingConditionPlugin findConditionPlugin(MappingConditionRule rule) {
        return conditionPluginRegistry.find(rule);
    }

    /**
     * 查找支持当前默认值规则的默认值插件。
     *
     * @param rule 默认值规则配置
     * @return 默认值插件
     */
    private DefaultValuePlugin findDefaultValuePlugin(DefaultValueRule rule) {
        return defaultValuePluginRegistry.find(rule);
    }

    /**
     * 根据映射模式能力收敛默认值规则，模式不支持时返回空。
     *
     * @param mappingModePlugin 当前字段所属映射模式插件
     * @param step 字段映射步骤
     * @return 可执行的默认值规则；无可执行规则时返回 null
     */
    private DefaultValueRule resolveDefaultValueRule(MappingModePlugin mappingModePlugin, MappingFieldStep step) {
        if (step.getDefaultValueRule() != null) {
            return mappingModePlugin.supportsDefaultValueRule(step.getDefaultValueRule()) ? step.getDefaultValueRule() : null;
        }
        return null;
    }

    /**
     * 查找支持当前合成规则的字段合成插件。
     *
     * @param rule 合成规则配置
     * @return 字段合成插件
     */
    private ValueComposerPlugin findValueComposerPlugin(ComposeRule rule) {
        return valueComposerPluginRegistry.find(rule);
    }

    /**
     * 查找支持当前类型转换规则的类型转换插件。
     *
     * @param rule 类型转换规则配置
     * @return 类型转换插件
     */
    private TypeConversionPlugin findTypeConversionPlugin(TypeConversionRule rule) {
        return typeConversionPluginRegistry.find(rule);
    }

    /**
     * 执行值映射字典转换。
     *
     * @param value 待映射的源值，支持单值和列表
     * @param valueMapping 源值到目标值的映射字典
     * @return 值映射结果，包含映射后的值和是否命中映射
     */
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

    /**
     * 判断字段值是否属于可兜底的空值。
     *
     * @param value 待判断字段值
     * @return 值为空时返回 true
     */
    private boolean isMissing(Object value) {
        return value == null
                || (value instanceof String str && str.isEmpty())
                || (value instanceof List<?> list && list.isEmpty());
    }

    /**
     * 判断列表中是否存在可兜底的空值元素。
     *
     * @param values 待判断列表
     * @return 列表中存在空值元素时返回 true
     */
    private boolean containsMissing(List<?> values) {
        return values.stream().anyMatch(this::isMissing);
    }

    /**
     * 判断默认值兜底前必填源值是否缺失。
     *
     * @param value 源字段值
     * @return 必填源值缺失时返回 true
     */
    private boolean isRequiredSourceMissing(Object value) {
        return value == null || (value instanceof List<?> values && values.stream().anyMatch(item -> item == null));
    }

    /**
     * 判断最终必填字段值是否缺失。
     *
     * @param value 最终字段值
     * @return 必填字段值缺失时返回 true
     */
    private boolean isRequiredMissing(Object value) {
        return value == null || (value instanceof List<?> values && values.stream().anyMatch(item -> item == null));
    }

    /**
     * 格式化缺失必填字段提示，数组字段会标记缺失元素下标。
     *
     * @param step 字段映射步骤
     * @param value 缺失校验时的字段值
     * @return 缺失字段提示文本
     */
    private String formatMissingRequiredFields(MappingFieldStep step, Object value) {
        if (value instanceof List<?> values) {
            List<String> missingItems = new ArrayList<>();
            for (int index = 0; index < values.size(); index++) {
                if (values.get(index) == null) {
                    missingItems.add(step.getTargetFieldCode() + " (item " + index + ")");
                }
            }
            if (!missingItems.isEmpty()) {
                return String.join(", ", missingItems);
            }
        }
        return step.getTargetFieldCode();
    }

    /**
     * 打印字段映射执行日志，只输出本次实际启用的插件。
     *
     * @param step 字段映射步骤
     * @param mappingMode 字段映射模式
     * @param mappingModePlugin 当前字段所属映射模式插件
     * @param conditionPlugin 实际执行的条件插件
     * @param valueComposerPlugin 实际执行的合成插件
     * @param defaultValuePlugin 实际执行的默认值插件
     * @param typeConversionPlugin 实际执行的类型转换插件
     * @param pluginResult 字段插件执行结果
     */
    private void logExecution(MappingFieldStep step,
                              MappingModeEnum mappingMode,
                              MappingModePlugin mappingModePlugin,
                              MappingConditionPlugin conditionPlugin,
                              ValueComposerPlugin valueComposerPlugin,
                              DefaultValuePlugin defaultValuePlugin,
                              TypeConversionPlugin typeConversionPlugin,
                              MappingPluginResult pluginResult) {
        if (!log.isInfoEnabled()) {
            return;
        }
        log.info("字段映射插件执行: targetFieldCode={}, sourceFieldPath={}, mappingMode={}, plugins={}, skipped={}, skipReason={}",
                step.getTargetFieldCode(),
                step.getSourceFieldPath(),
                mappingMode,
                enabledPluginNames(mappingModePlugin, conditionPlugin, valueComposerPlugin, defaultValuePlugin, typeConversionPlugin),
                pluginResult.isSkipped(),
                pluginResult.getSkipReason());
    }

    /**
     * 提取非空插件的实现类名。
     *
     * @param plugins 候选插件实例
     * @return 实际启用插件的类名列表
     */
    private List<String> enabledPluginNames(Object... plugins) {
        List<String> pluginNames = new ArrayList<>();
        for (Object plugin : plugins) {
            if (plugin != null) {
                pluginNames.add(plugin.getClass().getSimpleName());
            }
        }
        return pluginNames;
    }

    /**
     * 条件规则评估结果。
     *
     * @param matched 条件是否命中
     * @param plugin 实际执行的条件插件；未配置条件规则时为空
     */
    private record ConditionEvaluationResult(boolean matched, MappingConditionPlugin plugin) {
    }

    /**
     * 值映射执行结果。
     *
     * @param value 映射后的值
     * @param applied 是否命中值映射字典
     */
    private record ValueMappingResult(Object value, boolean applied) {
    }
}
