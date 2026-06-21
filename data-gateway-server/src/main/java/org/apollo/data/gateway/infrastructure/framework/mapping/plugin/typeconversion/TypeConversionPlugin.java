package org.apollo.data.gateway.infrastructure.framework.mapping.plugin.typeconversion;

import org.apollo.data.gateway.infrastructure.framework.mapping.MappingExecutionContext;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingFieldStep;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingRuntimePlugin;
import org.apollo.data.gateway.infrastructure.framework.mapping.TypeConversionRule;

/**
 * <p>
 * 字段类型转换插件。
 * </p>
 *
 * @author zhouxinlei
 * @version 1.0
 * @since 2026-06-14 11:08:15
 */
public interface TypeConversionPlugin extends MappingRuntimePlugin {

    /**
     * 判断插件是否支持指定类型转换规则。
     *
     * @param rule 类型转换规则配置
     * @return 支持该类型转换规则时返回 true
     */
    boolean supports(TypeConversionRule rule);

    /**
     * 执行类型转换。
     *
     * @param value   待转换值，可能是单值或列表
     * @param context 映射执行上下文
     * @param step    字段映射步骤
     * @return 转换后的值
     */
    Object convert(Object value, MappingExecutionContext context, MappingFieldStep step);
}
