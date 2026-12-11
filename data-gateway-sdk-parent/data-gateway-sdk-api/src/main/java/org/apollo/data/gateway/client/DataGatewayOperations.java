package org.apollo.data.gateway.client;

import java.util.List;

import org.apollo.data.gateway.entity.DR;
import org.apollo.data.gateway.entity.OpenApiBasicRequest;
import org.apollo.data.gateway.entity.OpenApiSignRequest;
import org.apollo.data.gateway.entity.OpenApiV3DataRequest;
import org.apollo.data.gateway.entity.SmsRecordResponse;
import org.apollo.data.gateway.entity.SmsSendBatchRequest;
import org.apollo.data.gateway.entity.SmsSendRequest;

/**
 * <p>
 * 数据网关开放接口操作契约。
 * </p>
 *
 * @author zhouxinlei
 * @since 2026-09-05 10:56:22
 * @version 1.0
 * @see org.apollo.data.gateway.entity.DR
 */
public interface DataGatewayOperations {

    /**
     * 推送单条数据到数据网关。
     *
     * @param tenantId 租户ID
     * @param request 数据推送请求
     * @return 数据网关响应
     */
    DR<String> pushData(String appId, OpenApiBasicRequest request);

    /**
     * 推送单条数据到数据网关 V2 接口。
     *
     * <p>
     * V2 不生成签名；旧请求对象中的签名相关字段已废弃。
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
     * <p>
     * SDK 会序列化一次最终 body bytes，并交给 Spark Signature v1 对最终 URI、 业务 Header 和同一份 bytes 签名。
     *
     * @param appId 应用标识
     * @param request V3 数据推送请求
     * @return 数据网关响应
     */
    DR<String> pushDataV3(String appId, OpenApiV3DataRequest request);

    /**
     * 交换单条数据到数据网关 V4 接口。
     *
     * <p>
     * V4 数据交换入口，请求体与签名体系与 V3 一致（Spark Signature v1），
     * 命名与数据网关的双向数据通道定位对齐，推荐新集成使用。
     * 服务端同时保留 /openapi/V3/pushData 兼容路径，两者共用同一实现。
     * </p>
     *
     * @param appId 应用标识
     * @param request 数据交换请求（与 V3 推送请求结构一致）
     * @return 数据网关响应
     */
    DR<String> exchangeData(String appId, OpenApiV3DataRequest request);

    /**
     * 发送短信验证码。
     *
     * @param appId 应用标识
     * @param mobile 手机号
     * @param smsType 短信类型
     * @return 数据网关响应
     * @deprecated 使用
     * {@link DataSmsOperations#sendVerificationCode(String, String, String)}；
     * 旧方法已废弃，仅保留二进制兼容。
     */
    @Deprecated
    DR<String> sendVerificationCode(String tenantId, String mobile, String smsType);

    /**
     * 发送单条短信。
     *
     * @param tenantId 租户ID
     * @param request 短信发送请求
     * @return 短信发送记录
     * @deprecated 使用 {@link DataSmsOperations#sendMessage(String, SmsSendRequest)}；
     * 旧方法已废弃，仅保留二进制兼容。
     */
    @Deprecated
    DR<SmsRecordResponse> sendMessage(String tenantId, SmsSendRequest request);

    /**
     * 批量发送短信。
     *
     * @param tenantId 租户ID
     * @param batchRequest 批量短信发送请求
     * @return 短信发送记录列表
     * @deprecated 使用
     * {@link DataSmsOperations#sendBatchMessage(String, SmsSendBatchRequest)}；
     * 旧方法已废弃，仅保留二进制兼容。
     */
    @Deprecated
    DR<List<SmsRecordResponse>> sendBatchMessage(String tenantId, SmsSendBatchRequest batchRequest);

}
