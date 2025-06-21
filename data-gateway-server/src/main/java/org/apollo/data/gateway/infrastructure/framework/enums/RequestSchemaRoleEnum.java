package org.apollo.data.gateway.infrastructure.framework.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * description: 请求结构定义字段用途
 *
 * @author zhouxinlei
 * @since 2025-06-06 09:21:50
 */
@Getter
@AllArgsConstructor
public enum RequestSchemaRoleEnum {

    REQUEST_DATA("request_data", "请求数据字段"),
    BODY("body", "请求体字段"),
    ;

    private final String code;
    private final String message;

}
