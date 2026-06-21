package org.apollo.data.gateway.infrastructure.framework.mapping.mode;

import org.apollo.data.gateway.infrastructure.framework.mapping.MappingModeEnum;
import org.springframework.stereotype.Component;

/**
 * <p>
 * 源字段取值模式插件。
 * 直接使用源字段读取值，并允许绑定当前模式支持的规则插件。
 * </p>
 *
 * @author zhouxinlei
 * @version 1.0
 * @since 2026-06-14 11:08:15
 */
@Component
public class SourceValueMappingModePlugin extends AbstractMappingModePlugin {

    /**
     * 返回该插件负责的映射模式。
     *
     * @return SOURCE_VALUE 模式
     */
    @Override
    public MappingModeEnum mode() {
        return MappingModeEnum.SOURCE_VALUE;
    }
}
