package org.apollo.data.gateway.application.service.openapi;

import org.apollo.data.gateway.domain.constant.enums.SmsVerificationCodeTypeEnum;
import org.apollo.data.gateway.domain.model.dto.system.SmsTemplateDTO;

/**
 * description: 短信发送 服务类
 *
 * @author zhouxinlei
 * @since 2023-11-30 10:48:00
 */
public interface SmsApiService {

    /**
     * 短信验证码发送
     *
     * @param mobile  手机号
     * @param smsType 验证码类型枚举类
     * @return String
     */
    String sendVerificationCode(String mobile, SmsVerificationCodeTypeEnum smsType);

    /**
     * 发送短信
     *
     * @param smsTemplateDTO 短信模版DTO对象
     * @return Boolean
     */
    Boolean sendMessage(SmsTemplateDTO smsTemplateDTO);
}
