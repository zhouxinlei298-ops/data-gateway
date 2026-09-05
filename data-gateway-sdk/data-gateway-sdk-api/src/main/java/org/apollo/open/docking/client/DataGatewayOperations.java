package org.apollo.open.docking.client;

import org.apollo.open.docking.entity.DR;
import org.apollo.open.docking.entity.OpenApiBasicRequest;
import org.apollo.open.docking.entity.OpenApiSignRequest;
import org.apollo.open.docking.entity.OpenApiV3DataRequest;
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
     * <p>V2 不生成签名；旧请求对象中的签名相关字段已废弃。
     *
     * @param appId 应用标识
     * @param request 带预留签名信息的数据推送请求
     * @return 数据网关响应
     */
    DR<String> pushDataV2(String appId, OpenApiSignRequest request);

    /**
     * 推送单条数据到数据网关 V2 接口。
     *
     * @param appId 应用标识
     * @param request 仅包含业务字段的数据推送请求
     * @return 数据网关响应
     */
    DR<String> pushDataV2(String appId, OpenApiBasicRequest request);

    /**
     * 推送单条数据到数据网关 V3 接口。
     *
     * <p>SDK 会序列化一次最终 body bytes，基于同一份 bytes 计算摘要和 HMAC-SHA256 签名，
     * 并把全部签名材料放入 Header 后发送。
     *
     * @param appId 应用标识
     * @param request V3 数据推送请求
     * @return 数据网关响应
     */
    DR<String> pushDataV3(String appId, OpenApiV3DataRequest request);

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
