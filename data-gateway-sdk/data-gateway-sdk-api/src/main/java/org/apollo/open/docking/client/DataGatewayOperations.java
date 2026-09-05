package org.apollo.open.docking.client;

import org.apollo.open.docking.entity.DR;
import org.apollo.open.docking.entity.OpenApiBasicRequest;
import org.apollo.open.docking.entity.OpenApiSignRequest;
import org.apollo.open.docking.entity.SmsRecordResponse;
import org.apollo.open.docking.entity.SmsSendBatchRequest;
import org.apollo.open.docking.entity.SmsSendRequest;

import java.util.List;

/**
 * <p>
 * 数据网关开放接口操作契约。
 * </p>
 * @author zhouxinlei
 * @since 2026-09-05 10:56:22
 * @version 1.0
 */
public interface DataGatewayOperations {

    /**
     * 推送单条数据到数据网关。
     *
     * @param appId 应用标识
     * @param request 数据推送请求
     * @return 数据网关响应
     */
    DR<String> pushData(String appId, OpenApiBasicRequest request);

    /**
     * 推送单条数据到数据网关 V2 接口。
     *
     * <p>当前版本的签名相关字段仅透传，SDK 不自动生成签名。
     *
     * @param appId 应用标识
     * @param request 带预留签名信息的数据推送请求
     * @return 数据网关响应
     */
    DR<String> pushDataV2(String appId, OpenApiSignRequest request);

    /**
     * 发送短信验证码。
     *
     * @param mobile 手机号
     * @param smsType 短信类型
     * @return 数据网关响应
     */
    DR<String> sendVerificationCode(String mobile, String smsType);

    /**
     * 发送单条短信。
     *
     * @param request 短信发送请求
     * @return 短信发送记录
     */
    DR<SmsRecordResponse> sendMessage(SmsSendRequest request);

    /**
     * 批量发送短信。
     *
     * @param batchRequest 批量短信发送请求
     * @return 短信发送记录列表
     */
    DR<List<SmsRecordResponse>> sendBatchMessage(SmsSendBatchRequest batchRequest);
}
