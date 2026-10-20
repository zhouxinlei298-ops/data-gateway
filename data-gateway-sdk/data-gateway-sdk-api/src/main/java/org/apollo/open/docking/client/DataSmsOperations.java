package org.apollo.open.docking.client;

import java.util.List;

import org.apollo.open.docking.entity.DR;
import org.apollo.open.docking.entity.SmsRecordResponse;
import org.apollo.open.docking.entity.SmsSendBatchRequest;
import org.apollo.open.docking.entity.SmsSendRequest;

/**
 * 数据网关短信开放接口操作契约。
 *
 * @author zhouxinlei
 * @since 2026-10-20
 * @version 1.0
 * @see org.apollo.open.docking.entity.DR
 */
public interface DataSmsOperations {

    /**
     * 发送短信验证码。
     *
     * @param appId 应用标识，用于解析租户
     * @param mobile 手机号
     * @param smsType 短信类型
     * @return 数据网关响应
     */
    DR<String> sendVerificationCode(String appId, String mobile, String smsType);

    /**
     * 发送单条短信。
     *
     * @param appId 应用标识，用于解析租户
     * @param request 短信发送请求
     * @return 短信发送记录
     */
    DR<SmsRecordResponse> sendMessage(String appId, SmsSendRequest request);

    /**
     * 批量发送短信。
     *
     * @param appId 应用标识，用于解析租户
     * @param batchRequest 批量短信发送请求
     * @return 短信发送记录列表
     */
    DR<List<SmsRecordResponse>> sendBatchMessage(String appId, SmsSendBatchRequest batchRequest);

}
