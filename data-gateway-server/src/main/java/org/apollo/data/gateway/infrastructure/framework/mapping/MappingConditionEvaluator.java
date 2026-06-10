package org.apollo.data.gateway.infrastructure.framework.mapping;

/**
 * 条件映射插件。
 */
public interface MappingConditionEvaluator {

    boolean supports(MappingConditionRule rule);

    boolean shouldMap(MappingExecutionContext context, MappingFieldStep step);
}
