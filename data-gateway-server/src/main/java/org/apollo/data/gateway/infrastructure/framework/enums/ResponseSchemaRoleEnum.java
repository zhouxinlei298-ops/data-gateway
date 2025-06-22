package org.apollo.data.gateway.infrastructure.framework.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * description: 响应结构定义字段用途
 *
 * @author zhouxinlei
 * @since 2025-06-06 09:21:50
 */
@Getter
@AllArgsConstructor
public enum ResponseSchemaRoleEnum {

    STATUS_CODE("status_code", "状态码字段"),
    STATUS_MESSAGE("status_message", "状态消息字段"),
    ERROR_CODE("error_code", "错误码字段"),
    ERROR_MESSAGE("error_message", "错误信息字段"),
    RESULT_DATA("result_data", "结果数据字段"),
    ;

    private final String code;
    private final String message;

    public static ResponseSchemaRoleEnum get(String code) {
        for (ResponseSchemaRoleEnum value : values()) {
            if (value.getCode().equals(code)) {
                return value;
            }
        }
        return null;
    }

}
