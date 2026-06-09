package org.apollo.data.gateway.infrastructure.framework.mapping;

import com.fasterxml.jackson.databind.JsonNode;
import com.github.sparkzxl.core.support.ExceptionAssert;
import org.apollo.data.gateway.infrastructure.framework.entity.DataFieldMapping;
import org.apollo.data.gateway.infrastructure.framework.enums.SchemaFieldTypeEnum;
import org.apollo.data.gateway.infrastructure.framework.resolver.DataMappingRequestResolver;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;
import java.util.Map;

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
}
