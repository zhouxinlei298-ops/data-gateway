package org.apollo.data.gateway.infrastructure.framework.mapping;

/**
 * 字段类型转换插件。
 */
public interface TypeConversionPlugin {

    boolean supports(TypeConversionRule rule);

    Object convert(Object value, MappingExecutionContext context, MappingFieldStep step);
}
