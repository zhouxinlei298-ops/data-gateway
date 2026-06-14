package org.apollo.data.gateway.infrastructure.framework.mapping.plugin.defaultvalue;

import org.apollo.data.gateway.infrastructure.framework.mapping.DefaultValueRule;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingExecutionContext;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingFieldStep;

/**
 * 默认值提供插件。
 */
public interface DefaultValuePlugin {

    boolean supports(DefaultValueRule rule);

    Object provide(MappingExecutionContext context, MappingFieldStep step);
}
