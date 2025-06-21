package org.apollo.data.gateway.infrastructure.framework.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * description:
 *
 * @author zhouxinlei
 * @since 2025-06-19 09:14:09
 */
@Getter
@AllArgsConstructor
public enum ApiTypeEnum {

    CREATE("CREATE", "新增"),
    UPDATE("UPDATE", "修改"),
    VIEW("VIEW", "查看"),
    PAGE("PAGE", "分页"),
    LIST("LIST", "列表"),
    DELETE("DELETE", "删除")
    ;

    private final String code;
    private final String description;

    public static ApiTypeEnum get(String code) {
        for (ApiTypeEnum value : values()) {
            if (value.code.equals(code)) {
                return value;
            }
        }
        return null;
    }

}
