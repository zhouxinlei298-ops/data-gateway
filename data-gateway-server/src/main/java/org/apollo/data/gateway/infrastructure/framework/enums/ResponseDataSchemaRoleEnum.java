package org.apollo.data.gateway.infrastructure.framework.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 响应结构解析字段用途。
 * <p>
 * 用于 responseDataSchema，从响应模型解析后的业务响应数据中提取真实业务结构。
 *
 * @author zhouxinlei
 * @since 2026-07-04
 */
@Getter
@AllArgsConstructor
public enum ResponseDataSchemaRoleEnum {

    RESPONSE_DATA("response_data", "响应业务数据字段"),
    ;

    private final String code;
    private final String message;

}
