package org.apollo.data.gateway.domain.constant.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * description: 验证码类型枚举类
 *
 * @author zhouxinlei
 * @since 2023-11-30 10:45:57
 */
@Getter
@AllArgsConstructor
public enum SmsVerificationCodeTypeEnum {

    REGISTER("SMS_217408224", "注册短信验证码", "【{}】您的短信验证码是{}，如非本人操作，请忽略该短信。"),
    FORGOT_PASSWORD("SMS_217408224", "忘记密码短信验证码", "【{}】您的短信验证码是{}，如非本人操作，请忽略该短信。"),
    UPDATE_APPROVAL_CODE("SMS_217408224", "修改审批密码短信验证码", "【{}】您的短信验证码是{}，如非本人操作，请忽略该短信。"),
    CHANGE_PHONE("SMS_217408224", "更换绑定的手机号验证码", "【{}】您的短信验证码是{}，如非本人操作，请忽略该短信。"),
    MFA_SMS("SMS_217408224", "双因子验证码", "【{}】您的短信验证码是{}，如非本人操作，请忽略该短信。"),
    ;

    private final String id;
    private final String desc;
    private final String template;

    public static SmsVerificationCodeTypeEnum get(String name) {
        for (SmsVerificationCodeTypeEnum codeTypeEnum : SmsVerificationCodeTypeEnum.values()) {
            if (codeTypeEnum.name().equals(name)) {
                return codeTypeEnum;
            }
        }
        return null;
    }
}
