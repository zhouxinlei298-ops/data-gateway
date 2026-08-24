package org.apollo.gateway.common.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * description: 短信模板枚举类
 *
 * @author zhouxinlei
 * @since 2023-11-30 10:45:57
 */
@Getter
@AllArgsConstructor
public enum SmsTemplateEnum {

    REGISTER("SMS_217408224", "注册短信验证码", "【{}】您的短信验证码是{}，如非本人操作，请忽略该短信。"),
    FORGOT_PASSWORD("SMS_217408224", "忘记密码短信验证码", "【{}】您的短信验证码是{}，如非本人操作，请忽略该短信。"),
    UPDATE_APPROVAL_CODE("SMS_217408224", "修改审批密码短信验证码", "【{}】您的短信验证码是{}，如非本人操作，请忽略该短信。"),
    CHANGE_PHONE("SMS_217408224", "更换绑定的手机号验证码", "【{}】您的短信验证码是{}，如非本人操作，请忽略该短信。"),
    MFA_SMS("SMS_217408224", "双因子验证码", "【{}】您的短信验证码是{}，如非本人操作，请忽略该短信。"),
    WARNING_MESSAGE("SMS_504600005", "预警通知", "【{}】{systemName} 尊敬的用户您好，您有{number1}条黄色预警、{number2}条橙色预警、{number3}条红色预警监管记录需处理，请注意查收。"),
    WARNING_TEMPLATE("SMS_506820039", "预警通知", "【{}】{systemName} 尊敬的用户您好，您有{number1}条黄色预警、{number2}条橙色预警、{number3}条红色预警需处理，请注意查收。"),
    SUPERVISION_TEMPLATE("SMS_509645045", "督办通知", "【{}】{systemName} 尊敬的用户您好，您有{number1}条黄色预警、{number2}条橙色预警、{number3}红色预警已受理督办需处理，请注意查收。"),
    ANNOUNCEMENT_MESSAGE("SMS_511590130", "公告挂网通知", "【{}】${systemName} 尊敬的用户您好，【${projectName}】项目的【${title}】公告已挂网，请及时核验信息。")
    ;

    private final String id;
    private final String desc;
    private final String template;

    public static SmsTemplateEnum getById(String id) {
        for (SmsTemplateEnum smsTemplateEnum : SmsTemplateEnum.values()) {
            if (smsTemplateEnum.getId().equals(id)) {
                return smsTemplateEnum;
            }
        }
        return null;
    }

    public static SmsTemplateEnum getByName(String name) {
        for (SmsTemplateEnum smsTemplateEnum : SmsTemplateEnum.values()) {
            if (smsTemplateEnum.name().equals(name)) {
                return smsTemplateEnum;
            }
        }
        return null;
    }
}
