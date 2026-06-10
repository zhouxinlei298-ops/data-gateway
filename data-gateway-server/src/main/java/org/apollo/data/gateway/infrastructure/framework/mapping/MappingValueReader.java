package org.apollo.data.gateway.infrastructure.framework.mapping;

import com.fasterxml.jackson.databind.JsonNode;
import org.apollo.data.gateway.infrastructure.framework.resolver.DataMappingRequestResolver;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * 从源请求体中按当前 slash path 规则读取映射源值。
 */
@Component
public class MappingValueReader {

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
            List<Object> nonNullValues = values.stream().filter(Objects::nonNull).toList();
            return nonNullValues.isEmpty() ? null : nonNullValues;
        }
        return readSourceObjectValue(sourceNode, sourceFieldPath);
    }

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
            return itemValues.stream().filter(Objects::nonNull).toList();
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
