package org.apollo.data.gateway.infrastructure.framework.mapping;

import com.fasterxml.jackson.databind.JsonNode;
import com.github.sparkzxl.core.support.ArgumentException;
import com.github.sparkzxl.core.support.ExceptionAssert;
import org.apollo.data.gateway.infrastructure.framework.entity.DataFieldMapping;
import org.apollo.data.gateway.infrastructure.framework.enums.SchemaFieldTypeEnum;
import org.apollo.data.gateway.infrastructure.framework.resolver.DataMappingRequestResolver;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * <p>
 * 执行编译后的字段映射计划。
 * 启用插件映射时由 {@link MappingPluginPipeline} 和 {@link MappingPluginBodyAssembler} 接管输出；
 * 未启用时仍委托 {@link DataMappingRequestResolver} 作为兼容路径。
 * </p>
 * @author zhouxinlei
 * @since 2026-06-14 11:08:15
 * @version 1.0
 */
@Component
public class MappingPlanExecutor {

    private final MappingValueReader valueReader;
    private final MappingTargetReader targetReader;
    private final MappingPluginPipeline pluginPipeline;
    private final MappingPluginBodyAssembler pluginBodyAssembler;

    public MappingPlanExecutor() {
        this(new MappingValueReader(), new MappingTargetReader(), new MappingPluginPipeline(), new MappingPluginBodyAssembler());
    }

    /**
     * 创建字段映射计划执行器。
     *
     * @param valueReader 源请求体字段读取器
     * @param targetReader 目标请求体字段读取器
     * @param pluginPipeline 字段映射插件执行管线
     * @param pluginBodyAssembler 插件执行结果组装器
     */
    @Autowired
    public MappingPlanExecutor(MappingValueReader valueReader,
                               MappingTargetReader targetReader,
                               MappingPluginPipeline pluginPipeline,
                               MappingPluginBodyAssembler pluginBodyAssembler) {
        this.valueReader = valueReader;
        this.targetReader = targetReader;
        this.pluginPipeline = pluginPipeline;
        this.pluginBodyAssembler = pluginBodyAssembler;
    }

    /**
     * 执行编译后的字段映射计划并返回目标请求体。
     *
     * @param sourceBody 源请求体，支持 JSON 字符串、Map、List 或 JsonNode
     * @param sourceBodyType 源请求体结构类型
     * @param plan 已编译的字段映射计划
     * @return 映射后的目标请求体；对象请求返回 Map，数组请求返回 List
     */
    public Object execute(Object sourceBody, SchemaFieldTypeEnum sourceBodyType, CompiledMappingPlan plan) {
        if (sourceBodyType == null) {
            return Collections.emptyMap();
        }
        if (!sourceBodyType.isJsonObject() && !sourceBodyType.isJsonArray()) {
            ExceptionAssert.argumentError("暂时不支持的请求体类型: " + sourceBodyType);
            return Collections.emptyMap();
        }
        if (plan.isPluginMappingEnabled()) {
            return executePluginMapping(sourceBody, sourceBodyType, plan);
        }
        List<DataFieldMapping> requestFields = toDataFieldMappings(plan);
        if (sourceBodyType.isJsonArray()) {
            return executeArray(sourceBody, requestFields);
        }
        return executeObject(sourceBody, requestFields);
    }

    /**
     * 执行字段映射并返回每个字段步骤的追踪信息。
     *
     * @param sourceBody 源请求体
     * @param sourceBodyType 源请求体结构类型
     * @param plan 已编译的字段映射计划
     * @return 包含目标请求体和字段级追踪信息的执行结果
     */
    public MappingExecutionResult executeWithTrace(Object sourceBody,
                                                   SchemaFieldTypeEnum sourceBodyType,
                                                   CompiledMappingPlan plan) {
        Object body = execute(sourceBody, sourceBodyType, plan);
        MappingExecutionContext context = MappingExecutionContext.from(sourceBody, sourceBodyType, body, plan);
        List<MappingTrace> traces = plan.getSteps().stream()
                .map(step -> traceStep(context, step))
                .toList();
        return new MappingExecutionResult(body, traces);
    }

    @SuppressWarnings("unchecked")
    private Object executeObject(Object sourceBody, List<DataFieldMapping> requestFields) {
        if (sourceBody instanceof Map<?, ?> map) {
            return DataMappingRequestResolver.parseJsonToMap((Map<String, Object>) map, requestFields);
        }
        if (sourceBody instanceof JsonNode jsonNode) {
            return DataMappingRequestResolver.parseJsonToMap(jsonNode, requestFields);
        }
        if (sourceBody instanceof String str) {
            return DataMappingRequestResolver.parseJsonToMap(str, requestFields);
        }
        JsonNode jsonNode = DataMappingRequestResolver.OBJECT_MAPPER.valueToTree(sourceBody);
        return DataMappingRequestResolver.parseJsonToMap(jsonNode, requestFields);
    }

    @SuppressWarnings("unchecked")
    private Object executeArray(Object sourceBody, List<DataFieldMapping> requestFields) {
        if (sourceBody instanceof JsonNode jsonNode) {
            return DataMappingRequestResolver.parseJsonToList(jsonNode, requestFields);
        }
        if (sourceBody instanceof List<?> list && list.stream().allMatch(Map.class::isInstance)) {
            return DataMappingRequestResolver.parseJsonToList((List<Map<String, Object>>) sourceBody, requestFields);
        }
        if (sourceBody instanceof String str) {
            return DataMappingRequestResolver.parseJsonToList(str, requestFields);
        }
        JsonNode jsonNode = DataMappingRequestResolver.OBJECT_MAPPER.valueToTree(sourceBody);
        return DataMappingRequestResolver.parseJsonToList(jsonNode, requestFields);
    }

    private Object executePluginMapping(Object sourceBody, SchemaFieldTypeEnum sourceBodyType, CompiledMappingPlan plan) {
        MappingExecutionContext context = MappingExecutionContext.from(sourceBody, sourceBodyType, null, plan);
        List<MappingPluginResult> pluginResults = new ArrayList<>(plan.getSteps().size());
        List<String> missingRequiredFields = new ArrayList<>();
        for (MappingFieldStep step : plan.getSteps()) {
            try {
                pluginResults.add(pluginPipeline.execute(context, step));
            } catch (ArgumentException ex) {
                String missingRequiredField = resolveMissingRequiredField(ex);
                if (missingRequiredField == null) {
                    throw ex;
                }
                missingRequiredFields.add(missingRequiredField);
                pluginResults.add(MappingPluginResult.builder()
                        .skipped(true)
                        .skipReason("REQUIRED_FIELD_MISSING")
                        .build());
            }
        }
        if (!missingRequiredFields.isEmpty()) {
            throw new ArgumentException("缺少必填字段: " + String.join(", ", missingRequiredFields));
        }
        return pluginBodyAssembler.assemble(context, plan.getSteps(), pluginResults);
    }

    private String resolveMissingRequiredField(ArgumentException ex) {
        String message = ex.getMessage();
        String prefix = "缺少必填字段: ";
        if (message == null || !message.startsWith(prefix)) {
            return null;
        }
        return message.substring(prefix.length());
    }

    private List<DataFieldMapping> toDataFieldMappings(CompiledMappingPlan plan) {
        return plan.getSteps().stream()
                .map(step -> DataFieldMapping.builder()
                        .paramCode(step.getTargetCode())
                        .paramType(step.getTargetTypeCode())
                        .required(step.isRequired())
                        .paramPath(step.getSourceFieldPath())
                        .defaultValue(step.getDefaultValue())
                        .valueMapping(step.getValueMapping())
                        .build())
                .toList();
    }

    private MappingTrace traceStep(MappingExecutionContext context, MappingFieldStep step) {
        try {
            MappingPluginResult pluginResult = pluginPipeline.execute(context, step);
            boolean mapped = !pluginResult.isSkipped() && pluginResult.getFinalValue() != null;
            return MappingTrace.builder()
                    .sourceFieldPath(step.getSourceFieldPath())
                    .targetCode(step.getTargetCode())
                    .sourceValue(pluginResult.getSourceValue())
                    .finalValue(pluginResult.getFinalValue())
                    .conditionMatched(!pluginResult.isSkipped())
                    .defaultApplied(pluginResult.isDefaultApplied())
                    .composeApplied(pluginResult.isComposeApplied())
                    .valueMappingApplied(pluginResult.isValueMappingApplied())
                    .typeConversionApplied(pluginResult.isTypeConversionApplied())
                    .mapped(mapped)
                    .skipReason(resolvePluginSkipReason(context, step, pluginResult, mapped))
                    .build();
        } catch (RuntimeException ex) {
            return traceStepFallback(context, step, ex);
        }
    }

    private MappingTrace traceStepFallback(MappingExecutionContext context, MappingFieldStep step, RuntimeException ex) {
        Object sourceValue = valueReader.readSourceValue(context, step.getSourceFieldPath());
        Object finalValue = targetReader.readTargetValue(context, step.getTargetCode());
        boolean mapped = finalValue != null;
        return MappingTrace.builder()
                .sourceFieldPath(step.getSourceFieldPath())
                .targetCode(step.getTargetCode())
                .sourceValue(sourceValue)
                .finalValue(finalValue)
                .conditionMatched(true)
                .mapped(mapped)
                .skipReason(mapped ? null : resolveSkipReason(context, step))
                .errorMessage(ex.getMessage())
                .build();
    }

    private String resolvePluginSkipReason(MappingExecutionContext context,
                                           MappingFieldStep step,
                                           MappingPluginResult pluginResult,
                                           boolean mapped) {
        if (pluginResult.isSkipped()) {
            return pluginResult.getSkipReason();
        }
        return mapped ? null : resolveSkipReason(context, step);
    }

    private String resolveSkipReason(MappingExecutionContext context, MappingFieldStep step) {
        if (step.getSourceFieldPath() == null || step.getSourceFieldPath().isBlank()) {
            return "SOURCE_PATH_EMPTY";
        }
        if (valueReader.isMissingOrEmptySource(context, step.getSourceFieldPath())) {
            return "SOURCE_VALUE_EMPTY";
        }
        return "TARGET_VALUE_EMPTY";
    }
}
