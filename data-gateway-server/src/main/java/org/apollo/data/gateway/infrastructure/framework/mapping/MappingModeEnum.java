package org.apollo.data.gateway.infrastructure.framework.mapping;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 字段映射取值模式。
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

    public static MappingModeEnum get(String code) {
        for (MappingModeEnum value : values()) {
            if (value.code.equals(code)) {
                return value;
            }
        }
        return null;
    }

    public static MappingModeEnum getOrDefault(String code) {
        MappingModeEnum mappingMode = get(code);
        return mappingMode == null ? SOURCE_VALUE : mappingMode;
    }

    public boolean requiresPluginMapping() {
        return true;
    }
}
