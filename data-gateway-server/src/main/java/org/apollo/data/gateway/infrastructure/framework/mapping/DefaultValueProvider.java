package org.apollo.data.gateway.infrastructure.framework.mapping;

/**
 * 默认值提供插件。
 */
public interface DefaultValueProvider {

    boolean supports(DefaultValueRule rule);

    Object provide(MappingExecutionContext context, MappingFieldStep step);
}
