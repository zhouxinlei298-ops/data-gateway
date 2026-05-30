package org.apollo.data.gateway.infrastructure.framework.enums;

/**
 * description: HTTP 调用指令
 *
 * @author zhouxinlei
 * @since 2025-06-05 15:15:14
 */
public enum HttpCommandType {

    UNKNOWN,
    GET,
    POST,
    PUT,
    DELETE,
    PATCH,
    OPTIONS,
    ;

    public static HttpCommandType get(String name) {
        if (name == null) {
            return null;
        }
        for (HttpCommandType value : values()) {
            if (value.name().equalsIgnoreCase(name)) {
                return value;
            }
        }
        return null;
    }

}
