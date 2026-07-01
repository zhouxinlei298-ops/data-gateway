package org.apollo.data.gateway.infrastructure.framework.mapping;

import com.fasterxml.jackson.databind.JsonNode;
import org.apollo.data.gateway.infrastructure.framework.enums.FieldTypeEnum;
import org.springframework.stereotype.Component;

import java.util.*;

/**
 * <p>
 * 将字段插件管线结果组装为目标请求体。
 * 仅支持当前字段映射结构：平铺字段、JSON_ARRAY 平铺聚合、一层对象/数组对象子字段（如 user.name、files.fileId）。
 * </p>
 *
 * @author zhouxinlei
 * @version 1.0
 * @since 2026-06-14 11:08:15
 */
@Component
public class MappingPluginBodyAssembler {

    /**
     * 将字段步骤与插件结果组装为目标请求体。
     *
     * @param context       映射执行上下文
     * @param steps         字段映射步骤列表
     * @param pluginResults 与步骤一一对应的插件执行结果
     * @return 目标请求体；源为数组时返回行列表，否则返回对象 Map
     */
    public Object assemble(MappingExecutionContext context,
                           List<MappingFieldStep> steps,
                           List<MappingPluginResult> pluginResults) {
        JsonNode sourceNode = context.sourceNode();
        if (sourceNode != null && sourceNode.isArray()) {
            return assembleTopLevelArrayBody(sourceNode.size(), steps, pluginResults);
        }
        return assembleObjectBody(steps, pluginResults);
    }

    private Map<String, Object> assembleObjectBody(List<MappingFieldStep> steps,
                                                   List<MappingPluginResult> pluginResults) {
        Map<String, Object> body = new LinkedHashMap<>();
        Map<String, List<Map<String, Object>>> arrayBodies = new LinkedHashMap<>();
        Map<String, Map<String, Object>> objectBodies = new LinkedHashMap<>();
        Set<String> arrayContainerCodes = resolveArrayContainerCodes(steps);
        Set<String> arrayParentsWithChildren = resolveArrayParentsWithChildren(steps, arrayContainerCodes);
        for (int index = 0; index < steps.size(); index++) {
            MappingFieldStep step = steps.get(index);
            MappingPluginResult result = pluginResults.get(index);
            if (shouldSkip(step, result)) {
                continue;
            }
            String targetCode = step.getTargetFieldCode();
            Object finalValue = result.getFinalValue();
            String[] targetParts = splitOneLevelTarget(targetCode);
            if (targetParts.length == 2) {
                if (arrayContainerCodes.contains(targetParts[0])) {
                    mergeArrayChild(arrayBodies, targetParts[0], targetParts[1], finalValue);
                } else {
                    mergeObjectChild(objectBodies, targetParts[0], targetParts[1], finalValue);
                }
                continue;
            }
            if (arrayParentsWithChildren.contains(targetCode) && isArrayContainerType(step)) {
                continue;
            }
            body.put(targetCode, finalValue);
        }
        body.putAll(objectBodies);
        body.putAll(arrayBodies);
        return body;
    }

    private List<Map<String, Object>> assembleTopLevelArrayBody(int rowCount,
                                                                List<MappingFieldStep> steps,
                                                                List<MappingPluginResult> pluginResults) {
        List<Map<String, Object>> rows = new ArrayList<>(rowCount);
        for (int rowIndex = 0; rowIndex < rowCount; rowIndex++) {
            rows.add(assembleObjectBody(steps, resolveRowResults(pluginResults, rowIndex, rowCount)));
        }
        return rows;
    }

    private List<MappingPluginResult> resolveRowResults(List<MappingPluginResult> pluginResults,
                                                        int rowIndex,
                                                        int rowCount) {
        return pluginResults.stream()
                .map(result -> result == null ? null : MappingPluginResult.builder()
                                                       .sourceValue(resolveRowValue(result.getSourceValue(), rowIndex, rowCount))
                                                       .finalValue(resolveRowValue(result.getFinalValue(), rowIndex, rowCount))
                                                       .skipped(result.isSkipped())
                                                       .skipReason(result.getSkipReason())
                                                       .defaultApplied(result.isDefaultApplied())
                                                       .valueMappingApplied(result.isValueMappingApplied())
                                                       .composeApplied(result.isComposeApplied())
                                                       .typeConversionApplied(result.isTypeConversionApplied())
                                                       .pluginNames(result.getPluginNames())
                                                       .build())
                .toList();
    }

    private Set<String> resolveArrayContainerCodes(List<MappingFieldStep> steps) {
        Set<String> containers = new LinkedHashSet<>();
        for (MappingFieldStep step : steps) {
            if (isArrayContainerType(step) && step.getTargetFieldCode() != null && !step.getTargetFieldCode().isBlank()) {
                containers.add(step.getTargetFieldCode());
            }
        }
        return containers;
    }

    private Set<String> resolveArrayParentsWithChildren(List<MappingFieldStep> steps, Set<String> arrayContainerCodes) {
        Set<String> parents = new LinkedHashSet<>();
        for (MappingFieldStep step : steps) {
            String[] targetParts = splitOneLevelTarget(step.getTargetFieldCode());
            if (targetParts.length == 2 && arrayContainerCodes.contains(targetParts[0])) {
                parents.add(targetParts[0]);
            }
        }
        return parents;
    }

    private void mergeArrayChild(Map<String, List<Map<String, Object>>> arrayBodies,
                                 String parentCode,
                                 String childCode,
                                 Object finalValue) {
        List<?> values = resolveArrayChildValues(finalValue);
        if (values == null) {
            return;
        }
        List<Map<String, Object>> rows = arrayBodies.computeIfAbsent(parentCode, key -> new ArrayList<>());
        ensureRows(rows, values.size());
        for (int index = 0; index < values.size(); index++) {
            Object value = values.get(index);
            if (value != null) {
                if ("id".equals(childCode)) {
                    rows.get(index).clear();
                }
                rows.get(index).put(childCode, value);
            }
        }
    }

    private void mergeObjectChild(Map<String, Map<String, Object>> objectBodies,
                                  String parentCode,
                                  String childCode,
                                  Object finalValue) {
        Map<String, Object> objectBody = objectBodies.computeIfAbsent(parentCode, key -> new LinkedHashMap<>());
        objectBody.put(childCode, finalValue);
    }

    private List<?> resolveArrayChildValues(Object finalValue) {
        if (finalValue instanceof List<?> values) {
            return values;
        }
        return List.of(finalValue);
    }

    private void ensureRows(List<Map<String, Object>> rows, int size) {
        while (rows.size() < size) {
            rows.add(new LinkedHashMap<>());
        }
    }

    private Object resolveRowValue(Object value, int rowIndex, int rowCount) {
        if (value instanceof List<?> values && values.size() == rowCount) {
            return values.get(rowIndex);
        }
        return value;
    }

    private boolean shouldSkip(MappingFieldStep step, MappingPluginResult result) {
        return result == null
                || result.isSkipped()
                || result.getFinalValue() == null
                || step.getTargetFieldCode() == null
                || step.getTargetFieldCode().isBlank();
    }

    private String[] splitOneLevelTarget(String targetCode) {
        if (targetCode == null || targetCode.isBlank() || !targetCode.contains(".")) {
            return new String[]{targetCode};
        }
        String[] parts = targetCode.split("\\.", 2);
        if (parts[0].isBlank() || parts[1].isBlank() || parts[1].contains(".")) {
            return new String[]{targetCode};
        }
        return parts;
    }

    private boolean isArrayContainerType(MappingFieldStep step) {
        FieldTypeEnum fieldType = FieldTypeEnum.get(step.getTargetFieldType());
        return FieldTypeEnum.ARRAY == fieldType;
    }

}
