package org.apollo.data.gateway.infrastructure.framework.mapping;

import com.github.sparkzxl.core.support.ArgumentException;
import com.github.sparkzxl.core.support.ExceptionAssert;
import org.apollo.data.gateway.infrastructure.framework.enums.SchemaFieldTypeEnum;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * <p>
 * 执行编译后的字段映射计划。
 * 运行期统一由 {@link MappingPluginPipeline} 执行字段步骤，再由 {@link MappingPluginBodyAssembler} 组装目标结构。
 * </p>
 *
 * @author zhouxinlei
 * @version 1.0
 * @since 2026-06-14 11:08:15
 */
@Component
public class MappingPlanExecutor {

    private final MappingValueReader valueReader;
    private final MappingPluginPipeline pluginPipeline;
    private final MappingPluginBodyAssembler pluginBodyAssembler;

    public MappingPlanExecutor() {
        this(new MappingValueReader(), new MappingPluginPipeline(), new MappingPluginBodyAssembler());
    }

    /**
     * 创建字段映射计划执行器。
     *
     * @param valueReader         源请求体字段读取器
     * @param pluginPipeline      字段映射插件执行管线
     * @param pluginBodyAssembler 插件执行结果组装器
     */
    @Autowired
    public MappingPlanExecutor(MappingValueReader valueReader,
                               MappingPluginPipeline pluginPipeline,
                               MappingPluginBodyAssembler pluginBodyAssembler) {
        this.valueReader = valueReader;
        this.pluginPipeline = pluginPipeline;
        this.pluginBodyAssembler = pluginBodyAssembler;
    }

    /**
     * 执行编译后的字段映射计划并返回目标请求体。
     *
     * @param sourceBody     源请求体，支持 JSON 字符串、Map、List 或 JsonNode
     * @param sourceBodyType 源请求体结构类型
     * @param plan           已编译的字段映射计划
     * @return 映射后的目标请求体；对象请求返回 Map，数组请求返回 List
     */
    public Object execute(Object sourceBody, SchemaFieldTypeEnum sourceBodyType, CompiledMappingPlan plan) {
        return executeCore(sourceBody, sourceBodyType, plan).body();
    }

    /**
     * 执行字段映射并返回每个字段步骤的追踪信息。
     *
     * @param sourceBody     源请求体
     * @param sourceBodyType 源请求体结构类型
     * @param plan           已编译的字段映射计划
     * @return 包含目标请求体和字段级追踪信息的执行结果
     */
    public MappingExecutionResult executeWithTrace(Object sourceBody,
                                                   SchemaFieldTypeEnum sourceBodyType,
                                                   CompiledMappingPlan plan) {
        MappingCoreExecution coreExecution = executeCore(sourceBody, sourceBodyType, plan);
        MappingExecutionContext context = MappingExecutionContext.from(sourceBody, sourceBodyType, coreExecution.body(), plan);
        int traceSize = Math.min(plan.getSteps().size(), coreExecution.pluginResults().size());
        List<MappingTrace> traces = new ArrayList<>(traceSize);
        for (int index = 0; index < traceSize; index++) {
            traces.add(traceStep(context, plan.getSteps().get(index), coreExecution.pluginResults().get(index)));
        }
        return new MappingExecutionResult(coreExecution.body(), traces);
    }

    private MappingCoreExecution executeCore(Object sourceBody, SchemaFieldTypeEnum sourceBodyType, CompiledMappingPlan plan) {
        if (sourceBodyType == null) {
            return new MappingCoreExecution(Collections.emptyMap(), Collections.emptyList());
        }
        if (!sourceBodyType.isJsonObject() && !sourceBodyType.isJsonArray()) {
            ExceptionAssert.argumentError("暂时不支持的请求体类型: " + sourceBodyType);
            return new MappingCoreExecution(Collections.emptyMap(), Collections.emptyList());
        }
        return executePluginMapping(sourceBody, sourceBodyType, plan);
    }

    private MappingCoreExecution executePluginMapping(Object sourceBody, SchemaFieldTypeEnum sourceBodyType, CompiledMappingPlan plan) {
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
                        .pluginNames(Collections.emptyList())
                        .build());
            }
        }
        if (!missingRequiredFields.isEmpty()) {
            throw new ArgumentException("缺少必填字段: " + String.join(", ", missingRequiredFields));
        }
        Object body = pluginBodyAssembler.assemble(context, plan.getSteps(), pluginResults);
        return new MappingCoreExecution(body, pluginResults);
    }

    private String resolveMissingRequiredField(ArgumentException ex) {
        String message = ex.getMessage();
        String prefix = "缺少必填字段: ";
        if (message == null || !message.startsWith(prefix)) {
            return null;
        }
        return message.substring(prefix.length());
    }

    private MappingTrace traceStep(MappingExecutionContext context, MappingFieldStep step, MappingPluginResult pluginResult) {
        boolean mapped = !pluginResult.isSkipped() && pluginResult.getFinalValue() != null;
        return MappingTrace.builder()
                .sourceFieldPath(step.getSourceFieldPath())
                .targetCode(step.getTargetFieldCode())
                .sourceValue(pluginResult.getSourceValue())
                .finalValue(pluginResult.getFinalValue())
                .conditionMatched(!pluginResult.isSkipped())
                .defaultApplied(pluginResult.isDefaultApplied())
                .composeApplied(pluginResult.isComposeApplied())
                .valueMappingApplied(pluginResult.isValueMappingApplied())
                .typeConversionApplied(pluginResult.isTypeConversionApplied())
                .mapped(mapped)
                .skipReason(resolvePluginSkipReason(context, step, pluginResult, mapped))
                .pluginNames(pluginResult.getPluginNames())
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

    private record MappingCoreExecution(Object body, List<MappingPluginResult> pluginResults) {
    }
}
