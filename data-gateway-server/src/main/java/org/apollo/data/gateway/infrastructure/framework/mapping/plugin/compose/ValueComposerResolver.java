package org.apollo.data.gateway.infrastructure.framework.mapping.plugin.compose;

import org.apollo.data.gateway.infrastructure.framework.mapping.MappingExecutionContext;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingFieldStep;

/**
 * <p>
 * 字段合成插件解析器。
 * </p>
 *
 * @author zhouxinlei
 * @version 1.0
 * @since 2026-06-14 11:08:15
 */
@FunctionalInterface
public interface ValueComposerResolver {

    /**
     * 根据执行上下文和字段步骤生成目标字段值。
     *
     * @param context 当前映射执行上下文
     * @param step    当前目标字段的编译后映射步骤
     * @return 合成后的目标字段值
     */
    Object compose(MappingExecutionContext context, MappingFieldStep step);
}
