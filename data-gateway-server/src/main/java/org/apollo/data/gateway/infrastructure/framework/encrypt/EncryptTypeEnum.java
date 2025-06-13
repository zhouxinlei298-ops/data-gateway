package org.apollo.data.gateway.infrastructure.framework.encrypt;

import lombok.Getter;

/**
 * description: 加密类型
 *
 * @author zhouxinlei
 * @since 2022-11-25 11:00:17
 */
@Getter
public enum EncryptTypeEnum {

    SM4("SM4"),
    RSA("RSA"),
    ;
    private final String code;

    EncryptTypeEnum(String code) {
        this.code = code;
    }

    public static EncryptTypeEnum getEnumByCode(String code) {
        for (EncryptTypeEnum item : EncryptTypeEnum.values()) {
            if (item.getCode().equals(code)) {
                return item;
            }
        }
        return null;
    }

}
