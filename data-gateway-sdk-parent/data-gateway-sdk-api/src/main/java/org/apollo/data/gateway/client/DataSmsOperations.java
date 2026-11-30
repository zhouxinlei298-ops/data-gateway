package org.apollo.data.gateway.client;

import java.util.List;

import org.apollo.data.gateway.entity.DR;
import org.apollo.data.gateway.entity.SmsRecordResponse;
import org.apollo.data.gateway.entity.SmsSendBatchRequest;
import org.apollo.data.gateway.entity.SmsSendRequest;

/**
 * 数据网关短信开放接口操作契约。
 *
 * @author zhouxinlei
 * @since 2026-10-20
 * @version 1.0
 * @see org.apollo.data.gateway.entity.DR
 */
public interface DataSmsOperations {

    /**
     * 发送短信验证码。
     *
     * @param tenantId 租户ID，允许为空；为空或空白时服务端回退 master 默认租户与短信配置
     * @param mobile 手机号
     * @param smsType 短信类型
     * @return 数据网关响应
     */
    DR<String> sendVerificationCode(String tenantId, String mobile, String smsType);

    /**
     * 发送单条短信。
     *
     * @param tenantId 租户ID，允许为空；为空或空白时服务端回退 master 默认租户与短信配置
     * @param request 短信发送请求
     * @return 短信发送记录
     */
    DR<SmsRecordResponse> sendMessage(String tenantId, SmsSendRequest request);

    /**
     * 批量发送短信。
     *
     * @param tenantId 租户ID，允许为空；为空或空白时服务端回退 master 默认租户与短信配置
     * @param batchRequest 批量短信发送请求
     * @return 短信发送记录列表
     */
    DR<List<SmsRecordResponse>> sendBatchMessage(String tenantId, SmsSendBatchRequest batchRequest);

}
