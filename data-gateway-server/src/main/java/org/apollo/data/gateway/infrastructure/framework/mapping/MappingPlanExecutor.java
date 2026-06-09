package org.apollo.data.gateway.infrastructure.framework.mapping;

import com.fasterxml.jackson.databind.JsonNode;
import com.github.sparkzxl.core.support.ExceptionAssert;
import org.apollo.data.gateway.infrastructure.framework.entity.DataFieldMapping;
import org.apollo.data.gateway.infrastructure.framework.enums.SchemaFieldTypeEnum;
import org.apollo.data.gateway.infrastructure.framework.resolver.DataMappingRequestResolver;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 执行编译后的字段映射计划。
 * <p>
 * 兼容阶段仍委托 {@link DataMappingRequestResolver}，避免改变斜杠路径和集合重组语义。
 */
@Component
public class MappingPlanExecutor {

    public Object execute(Object sourceBody, SchemaFieldTypeEnum sourceBodyType, CompiledMappingPlan plan) {
        if (sourceBodyType == null) {
            return Collections.emptyMap();
        }
        if (!sourceBodyType.isJsonObject() && !sourceBodyType.isJsonArray()) {
            ExceptionAssert.argumentError("暂时不支持的请求体类型: " + sourceBodyType);
            return Collections.emptyMap();
        }
        List<DataFieldMapping> requestFields = toDataFieldMappings(plan);
        if (sourceBodyType.isJsonArray()) {
            return executeArray(sourceBody, requestFields);
        }
        return executeObject(sourceBody, requestFields);
    }

    public MappingExecutionResult executeWithTrace(Object sourceBody,
                                                   SchemaFieldTypeEnum sourceBodyType,
                                                   CompiledMappingPlan plan) {
        JsonNode sourceNode = toJsonNode(sourceBody);
        Object body = execute(sourceBody, sourceBodyType, plan);
        List<MappingTrace> traces = plan.getSteps().stream()
                .map(step -> traceStep(sourceNode, body, step))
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

    private MappingTrace traceStep(JsonNode sourceNode, Object body, MappingFieldStep step) {
        Object sourceValue = readSourceValue(sourceNode, step.getSourceFieldPath());
        Object finalValue = readTargetValue(body, step.getTargetCode());
        boolean defaultApplied = isDefaultApplied(sourceNode, step);
        boolean valueMappingApplied = isValueMappingApplied(sourceValue, finalValue, defaultApplied, step);
        boolean mapped = finalValue != null;
        return MappingTrace.builder()
                .sourceFieldPath(step.getSourceFieldPath())
                .targetCode(step.getTargetCode())
                .sourceValue(sourceValue)
                .finalValue(finalValue)
                .defaultApplied(defaultApplied)
                .valueMappingApplied(valueMappingApplied)
                .mapped(mapped)
                .skipReason(mapped ? null : resolveSkipReason(sourceNode, step))
                .build();
    }

    private JsonNode toJsonNode(Object sourceBody) {
        if (sourceBody instanceof JsonNode jsonNode) {
            return jsonNode;
        }
        if (sourceBody instanceof String str) {
            try {
                return DataMappingRequestResolver.OBJECT_MAPPER.readTree(str);
            } catch (Exception ignored) {
                return null;
            }
        }
        return DataMappingRequestResolver.OBJECT_MAPPER.valueToTree(sourceBody);
    }

    private Object readSourceValue(JsonNode sourceNode, String sourceFieldPath) {
        if (sourceNode == null || sourceNode.isNull() || sourceFieldPath == null || sourceFieldPath.isBlank()) {
            return null;
        }
        if (sourceNode.isArray()) {
            List<Object> values = new ArrayList<>();
            for (JsonNode itemNode : sourceNode) {
                values.add(readSourceObjectValue(itemNode, sourceFieldPath));
            }
            List<Object> nonNullValues = values.stream().filter(Objects::nonNull).toList();
            return nonNullValues.isEmpty() ? null : nonNullValues;
        }
        return readSourceObjectValue(sourceNode, sourceFieldPath);
    }

    private Object readSourceObjectValue(JsonNode sourceNode, String sourceFieldPath) {
        String[] pathParts = normalizePath(sourceFieldPath);
        if (pathParts.length == 1) {
            JsonNode valueNode = sourceNode.get(pathParts[0]);
            return convertJsonNodeToValue(valueNode);
        }
        if (pathParts.length == 2) {
            JsonNode arrayNode = sourceNode.get(pathParts[0]);
            if (arrayNode == null || !arrayNode.isArray()) {
                return null;
            }
            List<Object> itemValues = new ArrayList<>();
            for (JsonNode itemNode : arrayNode) {
                itemValues.add(convertJsonNodeToValue(itemNode.get(pathParts[1])));
            }
            return itemValues.stream().filter(Objects::nonNull).toList();
        }
        return null;
    }

    private boolean isDefaultApplied(JsonNode sourceNode, MappingFieldStep step) {
        if (step.getDefaultValue() == null || step.getDefaultValue().isEmpty()) {
            return false;
        }
        return isMissingOrEmptySource(sourceNode, step.getSourceFieldPath());
    }

    private boolean isMissingOrEmptySource(JsonNode sourceNode, String sourceFieldPath) {
        if (sourceNode == null || sourceNode.isNull() || sourceFieldPath == null || sourceFieldPath.isBlank()) {
            return true;
        }
        if (sourceNode.isArray()) {
            if (sourceNode.isEmpty()) {
                return true;
            }
            for (JsonNode itemNode : sourceNode) {
                if (isMissingOrEmptySource(itemNode, sourceFieldPath)) {
                    return true;
                }
            }
            return false;
        }
        String[] pathParts = normalizePath(sourceFieldPath);
        if (pathParts.length == 1) {
            return isEmptyValueNode(sourceNode.get(pathParts[0]));
        }
        if (pathParts.length == 2) {
            JsonNode arrayNode = sourceNode.get(pathParts[0]);
            if (arrayNode == null || !arrayNode.isArray() || arrayNode.isEmpty()) {
                return true;
            }
            for (JsonNode itemNode : arrayNode) {
                if (isEmptyValueNode(itemNode.get(pathParts[1]))) {
                    return true;
                }
            }
        }
        return false;
    }

    private boolean isEmptyValueNode(JsonNode valueNode) {
        return valueNode == null
                || valueNode.isNull()
                || (valueNode.isTextual() && valueNode.asText().isEmpty());
    }

    private boolean isValueMappingApplied(Object sourceValue,
                                          Object finalValue,
                                          boolean defaultApplied,
                                          MappingFieldStep step) {
        Map<String, String> valueMapping = step.getValueMapping();
        if (valueMapping == null || valueMapping.isEmpty() || finalValue == null) {
            return false;
        }
        Object valueBeforeMapping = sourceValue != null ? sourceValue : (defaultApplied ? step.getDefaultValue() : null);
        if (valueBeforeMapping instanceof List<?> values) {
            return values.stream().anyMatch(value -> isSingleValueMappingApplied(value, finalValue, valueMapping));
        }
        return isSingleValueMappingApplied(valueBeforeMapping, finalValue, valueMapping);
    }

    private boolean isSingleValueMappingApplied(Object valueBeforeMapping,
                                                Object finalValue,
                                                Map<String, String> valueMapping) {
        if (valueBeforeMapping == null) {
            return false;
        }
        String mappedValue = valueMapping.get(String.valueOf(valueBeforeMapping));
        if (mappedValue == null) {
            return false;
        }
        if (finalValue instanceof List<?> values) {
            return values.contains(mappedValue);
        }
        return Objects.equals(mappedValue, finalValue);
    }

    private String resolveSkipReason(JsonNode sourceNode, MappingFieldStep step) {
        if (step.getSourceFieldPath() == null || step.getSourceFieldPath().isBlank()) {
            return "SOURCE_PATH_EMPTY";
        }
        if (isMissingOrEmptySource(sourceNode, step.getSourceFieldPath())) {
            return "SOURCE_VALUE_EMPTY";
        }
        return "TARGET_VALUE_EMPTY";
    }

    private String[] normalizePath(String path) {
        return path.replaceFirst("^/", "").split("/");
    }

    private Object convertJsonNodeToValue(JsonNode node) {
        if (node == null || node.isNull()) {
            return null;
        }
        return DataMappingRequestResolver.OBJECT_MAPPER.convertValue(node, Object.class);
    }

    @SuppressWarnings("unchecked")
    private Object readTargetValue(Object body, String targetCode) {
        if (body instanceof List<?> list) {
            List<Object> values = list.stream()
                    .map(item -> readTargetValue(item, targetCode))
                    .filter(Objects::nonNull)
                    .toList();
            return values.isEmpty() ? null : values;
        }
        if (!(body instanceof Map<?, ?> map) || targetCode == null || targetCode.isBlank()) {
            return null;
        }
        if (!targetCode.contains(".")) {
            return map.get(targetCode);
        }
        String[] parts = targetCode.split("\\.", 2);
        Object parent = map.get(parts[0]);
        if (!(parent instanceof List<?> list)) {
            return null;
        }
        List<Object> values = list.stream()
                .filter(Map.class::isInstance)
                .map(item -> ((Map<String, Object>) item).get(parts[1]))
                .filter(Objects::nonNull)
                .toList();
        return values.isEmpty() ? null : values;
    }
}
