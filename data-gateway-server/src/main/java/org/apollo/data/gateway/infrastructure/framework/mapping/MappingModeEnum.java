package org.apollo.data.gateway.infrastructure.framework.mapping;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * <p>
 * 字段映射取值模式。
 * </p>
 *
 * @author zhouxinlei
 * @version 1.0
 * @since 2026-06-14 11:08:15
 */
@Getter
@AllArgsConstructor
public enum MappingModeEnum {

    SOURCE_VALUE("SOURCE_VALUE", "取源字段原值",
            new MappingModeCapability(true, false, false, true, false, false, true)),
    STATIC_VALUE("STATIC_VALUE", "固定值",
            new MappingModeCapability(false, true, false, false, false, false, true)),
    VALUE_MAPPING("VALUE_MAPPING", "值映射",
            new MappingModeCapability(true, false, true, false, false, false, false)),
    ADVANCED("ADVANCED", "高级规则",
            new MappingModeCapability(true, false, false, true, true, true, true));

    private final String code;
    private final String message;
    private final MappingModeCapability capability;

    /**
     * 按模式编码查找映射模式。
     *
     * @param code 映射模式编码
     * @return 匹配的映射模式；不存在时返回 null
     */
    public static MappingModeEnum get(String code) {
        for (MappingModeEnum value : values()) {
            if (value.code.equals(code)) {
                return value;
            }
        }
        return null;
    }

    /**
     * 按模式编码查找映射模式，未命中时回退为源值模式。
     *
     * @param code 映射模式编码
     * @return 匹配的映射模式，或 {@link #SOURCE_VALUE}
     */
    public static MappingModeEnum getOrDefault(String code) {
        MappingModeEnum mappingMode = get(code);
        return mappingMode == null ? SOURCE_VALUE : mappingMode;
    }

    /**
     * 判断当前模式是否需要走插件化映射链路。
     *
     * @return 当前实现中所有模式均通过插件链路执行，返回 true
     */
    public boolean requiresPluginMapping() {
        return true;
    }
}
