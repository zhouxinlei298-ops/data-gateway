package org.apollo.data.gateway.infrastructure.framework.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * description: 数据映射类型
 *
 * @author zhouxinlei
 * @since 2025-06-19 09:14:09
 */
@Getter
@AllArgsConstructor
public enum MappingTypeEnum {

    REQUEST("request", "请求参数"),
    RESPONSE("response", "响应参数"),
    ;

    private final String code;
    private final String description;

    public static MappingTypeEnum get(String code) {
        for (MappingTypeEnum value : values()) {
            if (value.code.equals(code)) {
                return value;
            }
        }
        return null;
    }

}
