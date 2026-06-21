package org.apollo.data.gateway.infrastructure.framework.mapping.plugin.defaultvalue;

import org.apollo.data.gateway.infrastructure.framework.mapping.DefaultValueRule;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingExecutionContext;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingFieldStep;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingRuntimePlugin;

/**
 * <p>
 * 默认值提供插件。
 * </p>
 *
 * @author zhouxinlei
 * @version 1.0
 * @since 2026-06-14 11:08:15
 */
public interface DefaultValuePlugin extends MappingRuntimePlugin {

    /**
     * 判断插件是否支持指定默认值规则。
     *
     * @param rule 默认值规则配置
     * @return 支持该默认值规则时返回 true
     */
    boolean supports(DefaultValueRule rule);

    /**
     * 生成默认值。
     *
     * @param context 映射执行上下文
     * @param step    字段映射步骤
     * @return 当前规则生成的默认值
     */
    Object provide(MappingExecutionContext context, MappingFieldStep step);
}
