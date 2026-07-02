package org.apollo.data.gateway.infrastructure.framework.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;

/**
 * API接口用途角色。
 *
 * @author zhouxinlei
 */
@Getter
@AllArgsConstructor
public enum ApiRoleEnum {

    SOURCE("SOURCE", "入站源接口"),
    TARGET("TARGET", "出站目标接口");

    private final String code;
    private final String desc;

    public static ApiRoleEnum get(String code) {
        return Arrays.stream(values())
                .filter(item -> item.getCode().equals(code))
                .findFirst()
                .orElse(null);
    }

    public static boolean valid(String code) {
        return get(code) != null;
    }
}
