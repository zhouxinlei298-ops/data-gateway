package org.apollo.data.gateway.infrastructure.framework.enums;

import lombok.Getter;

/**
 * description: 加密算法模式
 *
 * @author zhouxinlei
 * @since 2025-06-11 14:05:25
 */
@Getter
public enum AlgorithmEnum {
    ECB("SM4/ECB/PKCS5PADDING"),
    CBC("SM4/CBC/PKCS5PADDING"),
    CTR("SM4/CTR/PKCS5PADDING");

    private final String code;

    AlgorithmEnum(String code) {
        this.code = code;
    }

}
