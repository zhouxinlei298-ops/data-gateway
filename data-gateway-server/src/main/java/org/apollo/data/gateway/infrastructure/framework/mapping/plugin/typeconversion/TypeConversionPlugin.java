package org.apollo.data.gateway.infrastructure.framework.mapping.plugin.typeconversion;

import org.apollo.data.gateway.infrastructure.framework.mapping.MappingExecutionContext;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingFieldStep;
import org.apollo.data.gateway.infrastructure.framework.mapping.TypeConversionRule;

/**
 * 字段类型转换插件。
 */
public interface TypeConversionPlugin {

    boolean supports(TypeConversionRule rule);

    Object convert(Object value, MappingExecutionContext context, MappingFieldStep step);
}
