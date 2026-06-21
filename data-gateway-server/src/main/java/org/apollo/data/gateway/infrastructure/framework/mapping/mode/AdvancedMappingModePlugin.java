package org.apollo.data.gateway.infrastructure.framework.mapping.mode;

import org.apollo.data.gateway.infrastructure.framework.mapping.MappingExecutionContext;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingFieldStep;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingModeEnum;
import org.apollo.data.gateway.infrastructure.framework.mapping.plugin.compose.ValueComposerResolver;
import org.springframework.stereotype.Component;

/**
 * <p>
 * 高级取值模式插件。
 * 在源字段值基础上启用合成等高级规则，未配置合成规则时保留源值。
 * </p>
 *
 * @author zhouxinlei
 * @version 1.0
 * @since 2026-06-14 11:08:15
 */
@Component
public class AdvancedMappingModePlugin extends AbstractMappingModePlugin {

    /**
     * 返回该插件负责的映射模式。
     *
     * @return ADVANCED 模式
     */
    @Override
    public MappingModeEnum mode() {
        return MappingModeEnum.ADVANCED;
    }

    /**
     * 根据合成规则计算初始值；没有合成规则时返回源字段值。
     *
     * @param sourceValue           已读取的源值
     * @param context               当前映射执行上下文
     * @param step                  当前目标字段的编译后映射步骤
     * @param valueComposerResolver 字段合成解析器
     * @return 高级模式计算出的初始值
     */
    @Override
    public Object initialValue(Object sourceValue,
                               MappingExecutionContext context,
                               MappingFieldStep step,
                               ValueComposerResolver valueComposerResolver) {
        if (step.getComposeRule() == null) {
            return sourceValue;
        }
        return valueComposerResolver.compose(context, step);
    }
}
