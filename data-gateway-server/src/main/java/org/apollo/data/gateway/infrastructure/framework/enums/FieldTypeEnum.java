package org.apollo.data.gateway.infrastructure.framework.enums;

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

    // STRING, NUMBER, BOOLEAN, BIG_DECIMAL, LOCAL_DATE, LOCAL_DATE_TIME,

    STRING("STRING", "字符"),
    NUMBER("NUMBER", "数字"),
    BOOLEAN("BOOLEAN", "布尔"),
    BIG_DECIMAL("BIG_DECIMAL", "浮点数"),
    LOCAL_DATE("LOCAL_DATE", "日期"),
    LOCAL_DATE_TIME("LOCAL_DATE_TIME", "时间"),

    ARRAY("ARRAY", "数组"),
    ARRAY_STRING("STRING", "数组中字符"),
    ARRAY_NUMBER("NUMBER", "数组中数字"),
    ARRAY_BOOLEAN("BOOLEAN", "数组中布尔"),
    ARRAY_BIG_DECIMAL("BIG_DECIMAL", "数组中浮点数"),
    ARRAY_LOCAL_DATE("LOCAL_DATE", "数组中日期"),
    ARRAY_LOCAL_DATE_TIME("LOCAL_DATE_TIME", "数组中时间"),

    ;

    private final String code;
    private final String message;

    public static FieldTypeEnum get(String code) {
        for (FieldTypeEnum value : values()) {
            if (value.code.equals(code)) {
                return value;
            }
        }
        return null;
    }

}
