package org.apollo.data.gateway.infrastructure.framework.workflow;

import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 轻量字段路径提取器，支持 $.a.b / a.b / $.items[0].code。
 * <p>表达式首次使用时预编译为 {@link CompiledSegment} 数组并缓存，后续请求直接按预编译路径逐级取值，
 * 避免每次请求重复执行字符串 trim / split / bracket 解析。</p>
 *
 * @author zhouxinlei
 * @since 2026-06-19
 */
@Component
public class WorkflowExpressionExtractor {

    /**
     * 表达式编译缓存：expression -> 预编译路径片段数组。
     * <p>表达式来自工作流触发规则配置，总量有限且不变，无需淘汰。</p>
     */
    private final ConcurrentHashMap<String, CompiledSegment[]> compileCache = new ConcurrentHashMap<>();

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
        CompiledSegment[] segments = compile(expression);
        if (segments.length == 0) {
            return source;
        }
        Object current = source;
        for (CompiledSegment segment : segments) {
            current = segment.read(current);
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
     * 编译表达式为路径片段数组，优先读缓存。
     *
     * @param expression: 原始表达式
     * @return 预编译路径片段数组；整根表达式返回空数组
     */
    private CompiledSegment[] compile(String expression) {
        return compileCache.computeIfAbsent(expression, this::doCompile);
    }

    /**
     * 归一化表达式并编译为路径片段数组。
     *
     * @param expression: 原始表达式
     * @return 预编译路径片段数组；整根表达式返回空数组
     */
    private CompiledSegment[] doCompile(String expression) {
        String normalized = normalize(expression);
        if (StringUtils.isBlank(normalized)) {
            return new CompiledSegment[0];
        }
        String[] rawSegments = normalized.split("\\.");
        CompiledSegment[] compiled = new CompiledSegment[rawSegments.length];
        for (int i = 0; i < rawSegments.length; i++) {
            compiled[i] = CompiledSegment.of(rawSegments[i]);
        }
        return compiled;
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
     * 预编译的路径片段：字段名 + 可选数组下标，避免每次请求重复解析 bracket。
     */
    private static final class CompiledSegment {

        private final String field;
        private final Integer index;

        private CompiledSegment(String field, Integer index) {
            this.field = field;
            this.index = index;
        }

        /**
         * 从原始路径片段（如 {@code items[0]}）编译为预编译片段。
         *
         * @param rawSegment: 原始路径片段
         * @return 预编译片段
         */
        static CompiledSegment of(String rawSegment) {
            if (StringUtils.isBlank(rawSegment)) {
                return new CompiledSegment(null, null);
            }
            String field = rawSegment;
            Integer index = null;
            int bracketStart = rawSegment.indexOf('[');
            if (bracketStart >= 0 && rawSegment.endsWith("]")) {
                field = rawSegment.substring(0, bracketStart);
                String indexText = rawSegment.substring(bracketStart + 1, rawSegment.length() - 1);
                if (StringUtils.isNumeric(indexText)) {
                    index = Integer.parseInt(indexText);
                }
            }
            return new CompiledSegment(field, index);
        }

        @SuppressWarnings("unchecked")
        Object read(Object current) {
            if (current == null) {
                return null;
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
}
