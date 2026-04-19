package org.apollo.data.gateway.infrastructure.framework.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * description: Schema字段类型枚举类
 *
 * @author zhouxinlei
 * @since 2025-06-09 09:14:52
 */
@Getter
@AllArgsConstructor
public enum SchemaFieldTypeEnum {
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

    /**
     * 判断是否为JSON对象类型（JSON或OBJECT）
     * JSON和OBJECT在业务中等价，都表示键值对对象结构
     *
     * @return true if this is JSON or OBJECT type
     */
    public boolean isJsonObject() {
        return this == JSON || this == OBJECT;
    }

    /**
     * 判断是否为字符串类型
     *
     * @return true if this is STRING type
     */
    public boolean isString() {
        return this == STRING;
    }

    /**
     * 判断是否为JSON数组类型
     *
     * @return true if this is JSON_ARRAY type
     */
    public boolean isJsonArray() {
        return this == JSON_ARRAY;
    }

    /**
     * 判断是否为对象类型（OBJECT）
     * 用于嵌套对象处理的精确判断
     *
     * @return true if this is OBJECT type
     */
    public boolean isObject() {
        return this == OBJECT;
    }

    /**
     * 根据 code 获取对应的枚举值
     *
     * @param code 类型编码
     * @return 对应的枚举值，不存在则返回 null
     */
    public static SchemaFieldTypeEnum fromCode(String code) {
        for (SchemaFieldTypeEnum value : values()) {
            if (value.code.equals(code)) {
                return value;
            }
        }
        return null;
    }

}
