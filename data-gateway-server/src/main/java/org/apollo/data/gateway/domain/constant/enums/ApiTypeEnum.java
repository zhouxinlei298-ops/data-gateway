package org.apollo.data.gateway.domain.constant.enums;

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

    SAVE(10, "新增"),
    UPDATE(20, "修改"),
    VIEW(30, "查看"),
    PAGE(40, "分页"),
    LIST(41, "列表"),
    DELETE(50, "删除")
    ;

    private final Integer code;
    private final String description;

    public static ApiTypeEnum get(Integer code) {
        for (ApiTypeEnum value : values()) {
            if (value.code.equals(code)) {
                return value;
            }
        }
        return null;
    }

}
