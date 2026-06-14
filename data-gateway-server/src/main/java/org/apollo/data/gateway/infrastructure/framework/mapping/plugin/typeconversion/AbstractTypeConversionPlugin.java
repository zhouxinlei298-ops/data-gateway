package org.apollo.data.gateway.infrastructure.framework.mapping.plugin.typeconversion;

import org.apollo.data.gateway.infrastructure.framework.mapping.MappingExecutionContext;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingFieldStep;

import java.util.List;

/**
 * 类型转换插件基类，统一处理数组聚合值。
 */
abstract class AbstractTypeConversionPlugin implements TypeConversionPlugin {

    @Override
    public Object convert(Object value, MappingExecutionContext context, MappingFieldStep step) {
        if (value instanceof List<?> values) {
            return values.stream()
                    .map(item -> convertSingle(item, context, step))
                    .toList();
        }
        return convertSingle(value, context, step);
    }

    protected abstract Object convertSingle(Object value, MappingExecutionContext context, MappingFieldStep step);
}
