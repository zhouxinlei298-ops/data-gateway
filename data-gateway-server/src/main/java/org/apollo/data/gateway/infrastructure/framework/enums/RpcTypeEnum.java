package org.apollo.data.gateway.infrastructure.framework.enums;

import lombok.Getter;

/**
 * description: RPC类型枚举类
 *
 * @author zhouxinlei
 * @since 2025-06-11 14:05:25
 */
@Getter
public enum RpcTypeEnum {
    HTTP("http"),
    DUBBO("dubbo"),
    WEBSOCKET("websocket");

    RpcTypeEnum(String code) {
        this.code = code;
    }

    private final String code;

    public static RpcTypeEnum get(String code) {
        for (RpcTypeEnum value : values()) {
            if (value.getCode().equals(code)) {
                return value;
            }
        }
        return null;
    }

}
