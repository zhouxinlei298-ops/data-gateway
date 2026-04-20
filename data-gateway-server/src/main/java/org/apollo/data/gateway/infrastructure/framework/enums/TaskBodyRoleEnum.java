package org.apollo.data.gateway.infrastructure.framework.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * description: 任务请求体角色枚举，标识 TaskRequest 中不同用途的请求体
 *
 * @author zhouxinlei
 * @since 2025-06-21 16:56:07
 */
@Getter
@AllArgsConstructor
public enum TaskBodyRoleEnum {

    ORIGINAL("original", "原始加密参数"),
    ORIGINAL_DECRYPT("original_decrypt", "解密后的原始请求体"),
    BODY("body", "实际发送的请求体（转换后）"),
    RE_ENCRYPT("re_encrypt", "重新加密后的请求体");

    private final String code;
    private final String description;

}
