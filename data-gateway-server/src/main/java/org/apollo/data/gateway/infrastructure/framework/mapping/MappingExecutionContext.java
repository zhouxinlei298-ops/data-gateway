package org.apollo.data.gateway.infrastructure.framework.mapping;

import com.fasterxml.jackson.databind.JsonNode;
import com.github.sparkzxl.core.support.ArgumentException;
import org.apollo.data.gateway.infrastructure.framework.enums.SchemaFieldTypeEnum;
import org.apollo.data.gateway.infrastructure.framework.resolver.DataMappingRequestResolver;

/**
 * 单次映射执行的上下文快照。
 *
 * @param sourceNode     源请求体 JsonNode 视图
 * @param sourceBodyType 源请求体类型
 * @param mappedBody     映射后的目标请求体
 * @param plan           编译后的映射计划
 */
public record MappingExecutionContext(JsonNode sourceNode,
                                      SchemaFieldTypeEnum sourceBodyType,
                                      Object mappedBody,
                                      CompiledMappingPlan plan) {

    public static MappingExecutionContext from(Object sourceBody,
                                               SchemaFieldTypeEnum sourceBodyType,
                                               Object mappedBody,
                                               CompiledMappingPlan plan) {
        return new MappingExecutionContext(toJsonNode(sourceBody), sourceBodyType, mappedBody, plan);
    }

    private static JsonNode toJsonNode(Object sourceBody) {
        if (sourceBody instanceof JsonNode jsonNode) {
            return jsonNode;
        }
        if (sourceBody instanceof String str) {
            try {
                return DataMappingRequestResolver.OBJECT_MAPPER.readTree(str);
            } catch (Exception ex) {
                throw new ArgumentException("解析JSON数据失败: " + ex.getMessage());
            }
        }
        return DataMappingRequestResolver.OBJECT_MAPPER.valueToTree(sourceBody);
    }
}
