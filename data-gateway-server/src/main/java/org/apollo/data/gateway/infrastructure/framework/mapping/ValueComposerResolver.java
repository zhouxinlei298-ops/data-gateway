package org.apollo.data.gateway.infrastructure.framework.mapping;

/**
 * 字段合成插件解析器。
 */
@FunctionalInterface
public interface ValueComposerResolver {

    Object compose(MappingExecutionContext context, MappingFieldStep step);
}
