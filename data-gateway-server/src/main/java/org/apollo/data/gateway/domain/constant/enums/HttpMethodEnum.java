package org.apollo.data.gateway.domain.constant.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * description: Http方法枚举
 *
 * @author zhouxinlei
 * @since 2025-06-04 17:12:34
 */
@AllArgsConstructor
@Getter
public enum HttpMethodEnum {

    GET("GET", "GET请求"),
    POST("POST", "POST请求"),
    PUT("PUT", "PUT请求"),
    DELETE("DELETE", "DELETE请求"),
    ;

    private final String value;
    private final String name;

}
