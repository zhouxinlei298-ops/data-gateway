package org.apollo.data.gateway.infrastructure.framework.mapping.plugin.typeconversion;

import org.apollo.data.gateway.infrastructure.framework.mapping.MappingExecutionContext;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingFieldStep;

import java.util.List;

/**
 * <p>
 * 类型转换插件基类，统一处理数组聚合值。
 * </p>
 *
 * @author zhouxinlei
 * @version 1.0
 * @since 2026-06-14 11:08:15
 */
abstract class AbstractTypeConversionPlugin implements TypeConversionPlugin {

    /**
     * 转换单值或数组聚合值。
     *
     * @param value   待转换的源值，允许为单值或 List
     * @param context 当前映射执行上下文
     * @param step    当前目标字段的编译后映射步骤
     * @return 转换后的值；输入为 List 时返回逐项转换后的 List
     */
    @Override
    public Object convert(Object value, MappingExecutionContext context, MappingFieldStep step) {
        if (value instanceof List<?> values) {
            return values.stream()
                    .map(item -> convertSingle(item, context, step))
                    .toList();
        }
        return convertSingle(value, context, step);
    }

    /**
     * 转换单个源值。
     *
     * @param value   单个源值
     * @param context 当前映射执行上下文
     * @param step    当前目标字段的编译后映射步骤
     * @return 转换后的单值
     */
    protected abstract Object convertSingle(Object value, MappingExecutionContext context, MappingFieldStep step);
}
