package org.apollo.data.gateway.infrastructure.framework.enums;

import lombok.Getter;

/**
 * description: 数据转换枚举类
 *
 * @author zhouxinlei
 * @since 2025-06-12 15:58:03
 */
@Getter
public enum DataTransformEnum {

    PASS_THROUGH("pass_through", "直接透传"),
    FIELD_MAPPING("field_mapping", "字段映射转换"),
    ;

    private final String code;
    private final String message;

    DataTransformEnum(String code, String message) {
        this.code = code;
        this.message = message;
    }

}
