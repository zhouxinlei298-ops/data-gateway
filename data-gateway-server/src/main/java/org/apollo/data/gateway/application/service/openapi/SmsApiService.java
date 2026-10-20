package org.apollo.data.gateway.application.service.openapi;

import java.util.List;

import org.apollo.data.gateway.domain.model.dto.system.SmsSendBatchDTO;
import org.apollo.data.gateway.domain.model.dto.system.SmsSendDTO;
import org.apollo.data.gateway.infrastructure.entity.system.SmsRecord;
import org.apollo.gateway.common.enums.SmsTemplateEnum;

/**
 * 短信发送 服务类
 *
 * @author zhouxinlei
 * @since 2023-11-30 10:48:00
 * @see org.apollo.data.gateway.domain.model.dto.system.SmsSendBatchDTO
 */
public interface SmsApiService {

    /**
     * 短信验证码发送
     *
     * @param tenantId 租户ID
     * @param mobile 手机号
     * @param smsType 验证码类型枚举类
     * @return 短信发送结果
     */
    String sendVerificationCode(String tenantId, String mobile, SmsTemplateEnum smsType);

    /**
     * 发送短信
     *
     * @param tenantId 租户ID
     * @param smsTemplateDTO 短信模版DTO对象
     * @return 短信发送结果
     */
    SmsRecord sendMessage(String tenantId, SmsSendDTO smsTemplateDTO);

    /**
     * 批量发送短信
     *
     * @param tenantId 租户ID
     * @param smsSendBatchDto 批量发送短信对象
     * @return 短信发送结果
     */
    List<SmsRecord> sendBatchMessage(String tenantId, SmsSendBatchDTO smsSendBatchDto);

}
