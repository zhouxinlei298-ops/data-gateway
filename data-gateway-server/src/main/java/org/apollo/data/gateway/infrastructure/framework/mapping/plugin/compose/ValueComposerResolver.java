package org.apollo.data.gateway.infrastructure.framework.mapping.plugin.compose;

import org.apollo.data.gateway.infrastructure.framework.mapping.MappingExecutionContext;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingFieldStep;

/**
 * 字段合成插件解析器。
 */
@FunctionalInterface
public interface ValueComposerResolver {

    Object compose(MappingExecutionContext context, MappingFieldStep step);
}
