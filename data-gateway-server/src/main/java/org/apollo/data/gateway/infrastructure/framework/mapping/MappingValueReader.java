package org.apollo.data.gateway.infrastructure.framework.mapping;

import com.fasterxml.jackson.databind.JsonNode;
import org.apollo.data.gateway.infrastructure.framework.resolver.DataMappingRequestResolver;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * <p>
 * 从源请求体中按当前 slash path 规则读取映射源值。
 * </p>
 *
 * @author zhouxinlei
 * @version 1.0
 * @since 2026-06-14 11:08:15
 */
@Component
public class MappingValueReader {

    /**
     * 从源请求体中读取字段值。
     *
     * @param context         映射执行上下文
     * @param sourceFieldPath 源字段路径，当前支持 {@code /field} 和 {@code /array/field}
     * @return 字段值；源为数组时返回每行值列表；不存在时返回 null
     */
    public Object readSourceValue(MappingExecutionContext context, String sourceFieldPath) {
        JsonNode sourceNode = context.sourceNode();
        if (sourceNode == null || sourceNode.isNull() || sourceFieldPath == null || sourceFieldPath.isBlank()) {
            return null;
        }
        if (sourceNode.isArray()) {
            List<Object> values = new ArrayList<>();
            for (JsonNode itemNode : sourceNode) {
                values.add(readSourceObjectValue(itemNode, sourceFieldPath));
            }
            return values.stream().allMatch(Objects::isNull) ? null : values;
        }
        return readSourceObjectValue(sourceNode, sourceFieldPath);
    }

    /**
     * 判断源字段是否缺失或为空。
     *
     * @param context         映射执行上下文
     * @param sourceFieldPath 源字段路径
     * @return 源字段不存在、为空字符串、空数组或数组任一行为空时返回 true
     */
    public boolean isMissingOrEmptySource(MappingExecutionContext context, String sourceFieldPath) {
        return isMissingOrEmptySource(context.sourceNode(), sourceFieldPath);
    }

    private Object readSourceObjectValue(JsonNode sourceNode, String sourceFieldPath) {
        String[] pathParts = normalizePath(sourceFieldPath);
        if (pathParts.length == 1) {
            return convertJsonNodeToValue(sourceNode.get(pathParts[0]));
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
            return itemValues;
        }
        return null;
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

    private String[] normalizePath(String path) {
        return path.replaceFirst("^/", "").split("/");
    }

    private Object convertJsonNodeToValue(JsonNode node) {
        if (node == null || node.isNull()) {
            return null;
        }
        return DataMappingRequestResolver.OBJECT_MAPPER.convertValue(node, Object.class);
    }
}
