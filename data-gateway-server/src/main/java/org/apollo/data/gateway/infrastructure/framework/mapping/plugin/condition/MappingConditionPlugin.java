package org.apollo.data.gateway.infrastructure.framework.mapping.plugin.condition;

import org.apollo.data.gateway.infrastructure.framework.mapping.MappingConditionRule;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingExecutionContext;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingFieldStep;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingRuntimePlugin;

/**
 * <p>
 * 条件映射插件。
 * </p>
 *
 * @author zhouxinlei
 * @version 1.0
 * @since 2026-06-14 11:08:15
 */
public interface MappingConditionPlugin extends MappingRuntimePlugin {

    /**
     * 判断插件是否支持指定条件规则。
     *
     * @param rule 条件规则配置
     * @return 支持该条件规则时返回 true
     */
    boolean supports(MappingConditionRule rule);

    /**
     * 执行条件判断。
     *
     * @param context 映射执行上下文
     * @param step    字段映射步骤
     * @return 条件满足时返回 true；不满足时字段映射会被跳过
     */
    boolean shouldMap(MappingExecutionContext context, MappingFieldStep step);
}
