package org.apollo.data.gateway.infrastructure.framework.mapping.plugin.compose;

import org.apollo.data.gateway.infrastructure.framework.mapping.ComposeRule;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingExecutionContext;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingFieldStep;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingRuntimePlugin;

/**
 * <p>
 * 多源字段合成插件。
 * </p>
 *
 * @author zhouxinlei
 * @version 1.0
 * @since 2026-06-14 11:08:15
 */
public interface ValueComposerPlugin extends MappingRuntimePlugin {

    /**
     * 判断插件是否支持指定组合规则。
     *
     * @param rule 组合规则配置
     * @return 支持该组合规则时返回 true
     */
    boolean supports(ComposeRule rule);

    /**
     * 合成字段值。
     *
     * @param context 映射执行上下文
     * @param step    字段映射步骤
     * @return 合成后的字段值
     */
    Object compose(MappingExecutionContext context, MappingFieldStep step);
}
