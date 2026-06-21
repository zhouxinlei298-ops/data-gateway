package org.apollo.data.gateway.infrastructure.framework.mapping;

import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * <p>
 * 从映射后的目标请求体中按 targetCode 读取最终值。
 * </p>
 *
 * @author zhouxinlei
 * @version 1.0
 * @since 2026-06-14 11:08:15
 */
@Component
public class MappingTargetReader {

    /**
     * 从目标请求体中读取字段最终值。
     *
     * @param context    映射执行上下文
     * @param targetCode 目标字段编码，支持平铺字段和一层数组子字段编码（如 {@code files.fileId}）
     * @return 目标字段值；数组请求或数组子字段会返回非空值列表
     */
    public Object readTargetValue(MappingExecutionContext context, String targetCode) {
        return readTargetValue(context.mappedBody(), targetCode);
    }

    @SuppressWarnings("unchecked")
    private Object readTargetValue(Object body, String targetCode) {
        if (body instanceof List<?> list) {
            List<Object> values = list.stream()
                    .map(item -> readTargetValue(item, targetCode))
                    .filter(Objects::nonNull)
                    .toList();
            return values.isEmpty() ? null : values;
        }
        if (!(body instanceof Map<?, ?> map) || targetCode == null || targetCode.isBlank()) {
            return null;
        }
        if (!targetCode.contains(".")) {
            return map.get(targetCode);
        }
        String[] parts = targetCode.split("\\.", 2);
        Object parent = map.get(parts[0]);
        if (!(parent instanceof List<?> list)) {
            return null;
        }
        List<Object> values = list.stream()
                .filter(Map.class::isInstance)
                .map(item -> ((Map<String, Object>) item).get(parts[1]))
                .filter(Objects::nonNull)
                .toList();
        return values.isEmpty() ? null : values;
    }
}
