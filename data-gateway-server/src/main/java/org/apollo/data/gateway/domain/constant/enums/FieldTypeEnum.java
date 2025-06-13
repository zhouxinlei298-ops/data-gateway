package org.apollo.data.gateway.domain.constant.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * description: 字段类型枚举类
 *
 * @author zhouxinlei
 * @since 2025-06-09 09:14:52
 */
@Getter
@AllArgsConstructor
public enum FieldTypeEnum {
    JSON("JSON", "JSON"),
    JSON_ARRAY("JSON_ARRAY", "JSON数组"),
    STRING("STRING", "字符串"),
    NUMBER("NUMBER", "数字"),
    DECIMAL("DECIMAL", "浮点数"),
    BOOLEAN("BOOLEAN", "布尔"),
    ARRAY("ARRAY", "数组"),
    OBJECT("OBJECT", "对象");

    private final String code;
    private final String message;

}
