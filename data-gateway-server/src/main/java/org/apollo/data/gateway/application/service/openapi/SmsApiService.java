package org.apollo.data.gateway.application.service.openapi;

import org.apollo.data.gateway.domain.model.dto.system.SmsSendBatchDTO;
import org.apollo.data.gateway.infrastructure.entity.system.SmsRecord;
import org.apollo.gateway.common.enums.SmsTemplateEnum;
import org.apollo.data.gateway.domain.model.dto.system.SmsSendDTO;

import java.util.List;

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
    String sendVerificationCode(String mobile, SmsTemplateEnum smsType);

    /**
     * 发送短信
     *
     * @param smsTemplateDTO 短信模版DTO对象
     * @return SmsRecord
     */
    SmsRecord sendMessage(SmsSendDTO smsTemplateDTO);

    /**
     * 批量发送短信
     *
     * @param smsSendBatchDto 批量发送短信对象
     * @return List<SmsRecord>
     */
    List<SmsRecord> sendBatchMessage(SmsSendBatchDTO smsSendBatchDto);

}
