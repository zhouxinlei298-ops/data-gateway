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
     * 对外数据面统一前缀。
     */
    String OPENAPI_PATH_PREFIX = "/openapi";

    /**
     * V1 数据交换入口路径（无版本段）。
     */
    String EXCHANGE_DATA_V1_PATH = OPENAPI_PATH_PREFIX + "/exchangeData";

    /**
     * V2 数据交换入口路径。
     */
    String EXCHANGE_DATA_V2_PATH = OPENAPI_PATH_PREFIX + "/V2/exchangeData";

    /**
     * V3 数据交换入口路径，唯一的签名入口。
     */
    String EXCHANGE_DATA_V3_PATH = OPENAPI_PATH_PREFIX + "/V3/exchangeData";

    /**
     * 交换单条数据到数据网关 V1 接口（{@code /openapi/exchangeData}）。
     *
     * <p>
     * V1 不生成签名。
     *
     * @param appId 应用标识
     * @param request 仅包含业务字段的数据交换请求
     * @return 数据网关响应
     */
    DR<String> exchangeDataV1(String appId, OpenApiBasicRequest request);

    /**
     * 交换单条数据到数据网关 V2 接口（{@code /openapi/V2/exchangeData}）。
     *
     * <p>
     * V2 不生成签名；旧请求对象中的签名相关字段仅透传。
     *
     * @param appId 应用标识
     * @param request 带预留签名信息的数据交换请求
     * @return 数据网关响应
     */
    DR<String> exchangeDataV2(String appId, OpenApiSignRequest request);

    /**
     * 交换单条数据到数据网关 V2 接口（{@code /openapi/V2/exchangeData}）。
     *
     * <p>
     * V2 不生成签名。
     *
     * @param appId 应用标识
     * @param request 仅包含业务字段的数据交换请求
     * @return 数据网关响应
     */
    DR<String> exchangeDataV2(String appId, OpenApiBasicRequest request);

    /**
     * 交换单条数据到数据网关签名接口（{@code /openapi/V3/exchangeData}）。
     *
     * <p>
     * SDK 会序列化一次最终 body bytes，并交给 Spark Signature v1 对最终 URI、 业务 Header 和同一份 bytes 签名。
     * 原方法名 {@code pushDataV3} 已并入本方法；V1/V2 入口对应 {@link #exchangeDataV1} 与 {@link #exchangeDataV2}，V4 入口已撤销。
     *
     * @param appId 应用标识
     * @param request 数据交换请求（与原 V3 推送请求结构一致）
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
