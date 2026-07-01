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
    OBJECT("OBJECT", "对象"),

    ARRAY("ARRAY", "数组"),
    ARRAY_STRING("ARRAY_STRING", "数组-字符"),
    ARRAY_NUMBER("ARRAY_NUMBER", "数组-数字"),
    ARRAY_BOOLEAN("ARRAY_BOOLEAN", "数组-布尔"),
    ARRAY_BIG_DECIMAL("ARRAY_BIG_DECIMAL", "数组-浮点数"),
    ARRAY_LOCAL_DATE("ARRAY_LOCAL_DATE", "数组-日期"),
    ARRAY_LOCAL_DATE_TIME("ARRAY_LOCAL_DATE_TIME", "数组-时间"),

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
