package org.apollo.data.gateway.infrastructure.framework.mapping;

/**
 * 多源字段合成插件。
 */
public interface ValueComposer {

    boolean supports(ComposeRule rule);

    Object compose(MappingExecutionContext context, MappingFieldStep step);
}
