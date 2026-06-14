package org.apollo.data.gateway.infrastructure.framework.mapping;

import com.fasterxml.jackson.databind.JsonNode;
import com.github.sparkzxl.core.support.ArgumentException;
import org.apollo.data.gateway.infrastructure.framework.enums.SchemaFieldTypeEnum;
import org.apollo.data.gateway.infrastructure.framework.resolver.DataMappingRequestResolver;

/**
 * <p>
 * 单次映射执行的上下文快照。
 * </p>
 * @author zhouxinlei
 * @since 2026-06-14 11:08:15
 * @version 1.0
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

    /**
     * 根据原始源请求体创建执行上下文。
     *
     * @param sourceBody     原始源请求体，支持 JsonNode、JSON 字符串或普通对象
     * @param sourceBodyType 源请求体类型
     * @param mappedBody     当前映射结果对象
     * @param plan           编译后的映射计划
     * @return 单次映射执行上下文
     */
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
