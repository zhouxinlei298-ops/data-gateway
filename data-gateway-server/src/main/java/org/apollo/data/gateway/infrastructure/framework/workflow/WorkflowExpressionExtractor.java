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

    /**
     * 按字段路径表达式从数据源提取值，支持 {@code $.a.b} / {@code a.b} / {@code $.items[0].code} 形式。
     * <p>表达式为整根（{@code $}）时返回数据源本身。</p>
     *
     * @param source:     数据源 Map
     * @param expression: 字段路径表达式
     * @return 提取到的值；数据源为空或路径无法命中时返回 {@code null}
     */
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

    /**
     * 按字段路径表达式提取值并转为字符串。
     *
     * @param source:     数据源 Map
     * @param expression: 字段路径表达式
     * @return 提取值的字符串形式；为空时返回 {@code null}
     */
    public String extractAsString(Map<String, Object> source, String expression) {
        Object value = extract(source, expression);
        return value == null ? null : String.valueOf(value);
    }

    /**
     * 归一化表达式：去除 {@code $.} / {@code .} 前缀，整根 {@code $} 归一为空字符串。
     *
     * @param expression: 原始表达式
     * @return 归一化后的路径片段
     */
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

    /**
     * 读取路径中单个片段的值：解析数组下标 {@code field[index]} 并在 Map/List 中逐级取值。
     *
     * @param current: 当前游标值
     * @param segment: 路径片段，可能含数组下标
     * @return 该片段对应的值；类型不匹配或越界时返回 {@code null}
     */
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
