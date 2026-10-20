package org.apollo.gateway.common.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 业务短信用途。厂商模板ID和内容由短信模板表维护。
 *
 * @author zhouxinlei
 * @since 2026-10-20
 * @see #getByName(String)
 */
@Getter
@AllArgsConstructor
public enum SmsTemplateEnum {

    REGISTER("注册短信验证码"),
    FORGOT_PASSWORD("忘记密码短信验证码"),
    UPDATE_APPROVAL_CODE("修改审批密码短信验证码"),
    CHANGE_PHONE("更换绑定的手机号验证码"),
    MFA_SMS("双因子验证码"),
    WARNING_MESSAGE("预警通知"),
    WARNING_TEMPLATE("预警通知"),
    SUPERVISION_TEMPLATE("督办通知"),
    ANNOUNCEMENT_MESSAGE("公告挂网通知");

    /**
     * 业务短信用途说明，不包含厂商模板 ID 或内容。
     */
    private final String desc;

    /**
     * 按业务枚举名称查找短信模板用途；未匹配时返回 {@code null}。
     *
     * @param name 业务模板枚举名称
     * @return 匹配的业务模板枚举；不存在时返回 {@code null}
     */
    public static SmsTemplateEnum getByName(String name) {
        for (SmsTemplateEnum value : values()) {
            if (value.name().equals(name)) {
                return value;
            }
        }
        return null;
    }

}
