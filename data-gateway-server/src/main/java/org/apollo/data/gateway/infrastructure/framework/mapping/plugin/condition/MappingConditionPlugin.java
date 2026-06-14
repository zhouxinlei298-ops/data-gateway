package org.apollo.data.gateway.infrastructure.framework.mapping.plugin.condition;

import org.apollo.data.gateway.infrastructure.framework.mapping.MappingConditionRule;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingExecutionContext;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingFieldStep;

/**
 * 条件映射插件。
 */
public interface MappingConditionPlugin {

    boolean supports(MappingConditionRule rule);

    boolean shouldMap(MappingExecutionContext context, MappingFieldStep step);
}
