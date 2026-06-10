package org.apollo.data.gateway.infrastructure.framework.mapping;

import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 从映射后的目标请求体中按 targetCode 读取最终值。
 */
@Component
public class MappingTargetReader {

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
