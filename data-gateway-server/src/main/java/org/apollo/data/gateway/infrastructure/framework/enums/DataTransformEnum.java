package org.apollo.data.gateway.infrastructure.framework.enums;

import lombok.Getter;

/**
 * description: 数据转换枚举类
 *
 * @author zhouxinlei
 * @since 2025-06-12 15:58:03
 */
@Getter
public enum DataTransformEnum {

    DEFAULT_TRANSFORM("response_transform", "默认数据转换"),
    REQUEST_TRANSFORM("request_transform", "请求数据转换"),
    RESPONSE_TRANSFORM("response_transform", "响应数据转换"),
    ;

    DataTransformEnum(String code, String message) {
        this.code = code;
        this.message = message;
    }

    private final String code;
    private final String message;

}
