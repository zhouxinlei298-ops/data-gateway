package org.apollo.data.gateway.infrastructure.framework.mapping.plugin.compose;

import org.apollo.data.gateway.infrastructure.framework.mapping.ComposeRule;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingExecutionContext;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingFieldStep;

/**
 * 多源字段合成插件。
 */
public interface ValueComposerPlugin {

    boolean supports(ComposeRule rule);

    Object compose(MappingExecutionContext context, MappingFieldStep step);
}
