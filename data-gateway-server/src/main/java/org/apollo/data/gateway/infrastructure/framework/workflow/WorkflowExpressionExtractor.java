package org.apollo.data.gateway.infrastructure.framework.workflow;

import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * 轻量字段路径提取器，支持 $.a.b / a.b / $.items[0].code。
 *
 * @author zhouxinlei
 * @since 2026-06-19
 */
@Component
public class WorkflowExpressionExtractor {

    public Object extract(Map<String, Object> source, String expression) {
        if (source == null || StringUtils.isBlank(expression)) {
            return null;
        }
        String normalized = normalize(expression);
        if (StringUtils.isBlank(normalized)) {
            return source;
        }
        Object current = source;
        for (String segment : normalized.split("\\.")) {
            current = readSegment(current, segment);
            if (current == null) {
                return null;
            }
        }
        return current;
    }

    public String extractAsString(Map<String, Object> source, String expression) {
        Object value = extract(source, expression);
        return value == null ? null : String.valueOf(value);
    }

    private String normalize(String expression) {
        String value = expression.trim();
        if ("$".equals(value)) {
            return "";
        }
        if (value.startsWith("$.")) {
            return value.substring(2);
        }
        if (value.startsWith(".")) {
            return value.substring(1);
        }
        return value;
    }

    @SuppressWarnings("unchecked")
    private Object readSegment(Object current, String segment) {
        if (current == null || StringUtils.isBlank(segment)) {
            return null;
        }
        String field = segment;
        Integer index = null;
        int bracketStart = segment.indexOf('[');
        if (bracketStart >= 0 && segment.endsWith("]")) {
            field = segment.substring(0, bracketStart);
            String indexText = segment.substring(bracketStart + 1, segment.length() - 1);
            if (StringUtils.isNumeric(indexText)) {
                index = Integer.parseInt(indexText);
            }
        }
        Object value = current;
        if (StringUtils.isNotBlank(field)) {
            if (!(current instanceof Map<?, ?> map)) {
                return null;
            }
            value = ((Map<String, Object>) map).get(field);
        }
        if (index != null) {
            if (!(value instanceof List<?> list) || index < 0 || index >= list.size()) {
                return null;
            }
            value = list.get(index);
        }
        return value;
    }
}
