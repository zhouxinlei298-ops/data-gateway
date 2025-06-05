package org.apollo.data.gateway.domain.constant.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum FieldTypeEnum {
    STRING("STRING", "字符串"),
    NUMBER("NUMBER", "数字"),
    DECIMAL("DECIMAL", "浮点数"),
    BOOLEAN("BOOLEAN", "布尔"),
    ARRAY("ARRAY", "数组"),
    OBJECT("OBJECT", "对象");

    private final String code;
    private final String message;

}
