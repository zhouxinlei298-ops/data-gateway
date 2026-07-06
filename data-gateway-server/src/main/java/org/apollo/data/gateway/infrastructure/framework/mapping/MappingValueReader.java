package org.apollo.data.gateway.infrastructure.framework.mapping;

import com.fasterxml.jackson.databind.JsonNode;
import org.apollo.data.gateway.infrastructure.framework.resolver.DataMappingRequestResolver;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Arrays;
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
     * @param sourceFieldPath 源字段路径，支持 {@code /field}、{@code /object/field} 嵌套对象属性与 {@code /array/field} 数组元素字段，可任意层级组合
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
        // 按路径段逐层下钻：对象节点直接取属性，数组节点对每个元素递归剩余路径，
        // 从而同时支持 /field、/object/field 嵌套对象属性与 /array/field 数组元素字段。
        String[] pathParts = normalizePath(sourceFieldPath);
        JsonNode current = sourceNode;
        for (int index = 0; index < pathParts.length; index++) {
            if (current == null || current.isNull()) {
                return null;
            }
            if (current.isArray()) {
                String remainingPath = buildRemainingPath(pathParts, index);
                List<Object> itemValues = new ArrayList<>();
                for (JsonNode itemNode : current) {
                    itemValues.add(readSourceObjectValue(itemNode, remainingPath));
                }
                return itemValues;
            }
            current = current.get(pathParts[index]);
        }
        return convertJsonNodeToValue(current);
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
        JsonNode current = sourceNode;
        for (int index = 0; index < pathParts.length; index++) {
            if (current == null || current.isNull()) {
                return true;
            }
            if (current.isArray()) {
                if (current.isEmpty()) {
                    return true;
                }
                String remainingPath = buildRemainingPath(pathParts, index);
                for (JsonNode itemNode : current) {
                    if (isMissingOrEmptySource(itemNode, remainingPath)) {
                        return true;
                    }
                }
                return false;
            }
            current = current.get(pathParts[index]);
        }
        return isEmptyValueNode(current);
    }

    private boolean isEmptyValueNode(JsonNode valueNode) {
        return valueNode == null
                || valueNode.isNull()
                || (valueNode.isTextual() && valueNode.asText().isEmpty());
    }

    private String[] normalizePath(String path) {
        return path.replaceFirst("^/", "").split("/");
    }

    private String buildRemainingPath(String[] pathParts, int startIndex) {
        return "/" + String.join("/", Arrays.copyOfRange(pathParts, startIndex, pathParts.length));
    }

    private Object convertJsonNodeToValue(JsonNode node) {
        if (node == null || node.isNull()) {
            return null;
        }
        return DataMappingRequestResolver.OBJECT_MAPPER.convertValue(node, Object.class);
    }
}
