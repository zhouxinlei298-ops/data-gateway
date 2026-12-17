package org.apollo.data.gateway.client;

import java.net.URI;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JavaType;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apollo.data.gateway.client.security.RequestSigner;
import org.apollo.data.gateway.client.security.Sm4PayloadCipher;
import org.apollo.data.gateway.config.PlatformSecurityContextHolder;
import org.apollo.data.gateway.config.RegisteredClient;
import org.apollo.data.gateway.entity.DR;
import org.apollo.data.gateway.entity.OpenApiBasicRequest;
import org.apollo.data.gateway.entity.OpenApiSignRequest;
import org.apollo.data.gateway.entity.OpenApiV3DataRequest;
import org.apollo.data.gateway.entity.SmsRecordResponse;
import org.apollo.data.gateway.entity.SmsSendBatchRequest;
import org.apollo.data.gateway.entity.SmsSendRequest;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestOperations;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

/**
 * 基于 HTTP 的数据网关操作实现。
 *
 * <p>
 * 实现使用 Jackson 序列化请求和反序列化响应，通过 {@link RestOperations} 执行 HTTP 调用。
 *
 * @author zhouxinlei
 * @since 2026-10-20
 * @see AbstractHttpDataGatewayOperations
 */
public class HttpDataGatewayOperations extends AbstractHttpDataGatewayOperations implements DataGatewayOperations {

    private static final MediaType V3_JSON_CONTENT_TYPE = MediaType.parseMediaType("application/json;charset=UTF-8");

    private final RequestSigner requestSigner;

    private final Sm4PayloadCipher payloadCipher;

    private final DataSmsOperations legacySmsOperations;

    /**
     * 创建默认超时配置的数据网关操作对象。
     *
     * @param baseUrl 数据网关基础地址
     */
    public HttpDataGatewayOperations(String baseUrl) {
        this(baseUrl, defaultObjectMapper(), DEFAULT_TIMEOUT_MS, DEFAULT_TIMEOUT_MS);
    }

    /**
     * 创建自带 {@link RestTemplate} 的数据网关操作对象。
     *
     * @param baseUrl 数据网关基础地址
     * @param objectMapper JSON 处理器
     * @param connectTimeout 连接超时时间，单位毫秒
     * @param readTimeout 读取超时时间，单位毫秒
     */
    public HttpDataGatewayOperations(String baseUrl, ObjectMapper objectMapper, int connectTimeout, int readTimeout) {
        this(baseUrl, objectMapper, defaultRestTemplate(connectTimeout, readTimeout));
    }

    /**
     * 创建使用指定 HTTP 操作对象的数据网关操作对象。
     *
     * @param baseUrl 数据网关基础地址
     * @param objectMapper JSON 处理器
     * @param restOperations HTTP 操作对象
     */
    public HttpDataGatewayOperations(String baseUrl, ObjectMapper objectMapper, RestOperations restOperations) {
        this(baseUrl, objectMapper, restOperations, new RequestSigner());
    }

    /**
     * 创建使用指定 HTTP 操作对象和签名器的数据网关操作对象。
     *
     * @param baseUrl 数据网关基础地址
     * @param objectMapper JSON 处理器
     * @param restOperations HTTP 操作对象
     * @param requestSigner V3 请求签名器
     */
    HttpDataGatewayOperations(String baseUrl, ObjectMapper objectMapper, RestOperations restOperations,
            RequestSigner requestSigner) {
        this(baseUrl, objectMapper, restOperations, requestSigner, new Sm4PayloadCipher());
    }

    /**
     * 创建使用指定 HTTP 操作对象、签名器和参数加密器的数据网关操作对象。
     *
     * @param baseUrl 数据网关基础地址
     * @param objectMapper JSON 处理器
     * @param restOperations HTTP 操作对象
     * @param requestSigner V3 请求签名器
     * @param payloadCipher V3 参数加密器
     */
    HttpDataGatewayOperations(String baseUrl, ObjectMapper objectMapper, RestOperations restOperations,
            RequestSigner requestSigner, Sm4PayloadCipher payloadCipher) {
        super(baseUrl, objectMapper, restOperations);
        this.requestSigner = requestSigner;
        this.payloadCipher = payloadCipher;
        this.legacySmsOperations = new HttpDataSmsOperations(baseUrl, objectMapper, restOperations);
    }

    /**
     * 创建 SDK 默认的 JSON 处理器。
     *
     * <p>
     * 默认按 {@code yyyy-MM-dd HH:mm:ss} 处理时间，并忽略未知响应字段。
     *
     * @return JSON 处理器
     */
    public static ObjectMapper defaultObjectMapper() {
        return AbstractHttpDataGatewayOperations.defaultObjectMapper();
    }

    /**
     * 创建 SDK 默认的 HTTP 模板。
     *
     * @param connectTimeout 连接超时时间，单位毫秒
     * @param readTimeout 读取超时时间，单位毫秒
     * @return HTTP 模板
     */
    public static RestTemplate defaultRestTemplate(int connectTimeout, int readTimeout) {
        return AbstractHttpDataGatewayOperations.defaultRestTemplate(connectTimeout, readTimeout);
    }

    /**
     * 获取当前使用的 HTTP 操作对象，主要用于测试。
     *
     * @return HTTP 操作对象
     */
    RestOperations getRestOperations() {
        return super.getRestOperations();
    }

    /**
     * 推送单条数据到数据网关。
     *
     * @param tenantId 租户ID
     * @param request 数据推送请求
     * @return 数据网关响应
     */
    @Override
    public DR<String> pushData(String appId, OpenApiBasicRequest request) {
        return post("/openapi/pushData", appId, request, getObjectMapper().constructType(String.class));
    }

    /**
     * 推送单条数据到数据网关 V2 接口。
     *
     * <p>
     * 当前版本的签名相关字段仅透传，SDK 不自动生成签名。
     *
     * @param appId 应用标识
     * @param request 带预留签名信息的数据推送请求
     * @return 数据网关响应
     */
    @Override
    public DR<String> pushDataV2(String appId, OpenApiSignRequest request) {
        return post("/openapi/V2/pushData", appId, request, getObjectMapper().constructType(String.class));
    }

    /**
     * 推送单条数据到数据网关 V2 接口。
     *
     * @param appId 应用标识
     * @param request 仅包含业务字段的数据推送请求
     * @return 数据网关响应
     */
    @Override
    public DR<String> pushDataV2(String appId, OpenApiBasicRequest request) {
        return post("/openapi/V2/pushData", appId, request, getObjectMapper().constructType(String.class));
    }

    /**
     * 推送单条数据到数据网关 V3 接口。
     *
     * <p>
     * V3 路径保留兼容，新集成推荐使用 {@link #exchangeData(String, OpenApiV3DataRequest)}。
     * 请求 body 只会序列化一次；摘要与签名均基于这份 byte array，HTTP 也发送同一份 byte array。
     * </p>
     *
     * @param appId 应用标识
     * @param request V3 数据推送请求
     * @return 数据网关响应
     */
    @Override
    public DR<String> pushDataV3(String appId, OpenApiV3DataRequest request) {
        return exchange(appId, request, "/openapi/V3/pushData");
    }

    /**
     * 交换单条数据到数据网关 V4 接口。
     *
     * <p>
     * V4 数据交换入口，与 V3 推送同请求体、同签名体系；命名与数据网关的双向数据通道定位对齐，
     * 推荐新集成使用。请求 body 只会序列化一次；摘要与签名均基于这份 byte array，
     * HTTP 也发送同一份 byte array。
     * </p>
     *
     * @param appId 应用标识
     * @param request 数据交换请求（与 V3 推送请求结构一致）
     * @return 数据网关响应
     */
    @Override
    public DR<String> exchangeData(String appId, OpenApiV3DataRequest request) {
        return exchange(appId, request, "/openapi/V4/exchangeData");
    }

    private DR<String> exchange(String appId, OpenApiV3DataRequest request, String path) {
        if (request == null) {
            throw new IllegalArgumentException("request must not be null");
        }
        RegisteredClient registeredClient = PlatformSecurityContextHolder.getRegisteredClient(appId);
        String encryptedParam = payloadCipher.encrypt(request.getCode(), registeredClient, request.getParam());
        OpenApiV3DataRequest payloadRequest = new OpenApiV3DataRequest();
        payloadRequest.setCode(request.getCode());
        payloadRequest.setParam(encryptedParam);
        byte[] payload;
        try {
            payload = getObjectMapper().writeValueAsBytes(payloadRequest);
        }
        catch (JsonProcessingException e) {
            throw new DataGatewayHttpException("Request serialization failed", e);
        }
        URI uri = buildUri(path, Collections.emptyMap());
        RequestSigner.SignedRequest signedRequest = requestSigner.sign(appId, uri, V3_JSON_CONTENT_TYPE.toString(),
                payload, registeredClient.getSignature());

        HttpHeaders headers = new HttpHeaders();
        headers.setAccept(Collections.singletonList(MediaType.APPLICATION_JSON));
        headers.set("appId", appId);
        headers.setContentType(V3_JSON_CONTENT_TYPE);
        for (Map.Entry<String, String> entry : signedRequest.getHeaders().entrySet()) {
            headers.set(entry.getKey(), entry.getValue());
        }
        return exchangeEntity(HttpMethod.POST, uri, new HttpEntity<>(payload, headers),
                getObjectMapper().constructType(String.class));
    }

    /**
     * 发送短信验证码。
     *
     * @param appId 应用标识
     * @param mobile 手机号
     * @param smsType 短信类型
     * @return 数据网关响应
     * @deprecated 使用 {@link HttpDataSmsOperations} 和独立短信配置
     */
    @Deprecated
    @Override
    public DR<String> sendVerificationCode(String tenantId, String mobile, String smsType) {
        return legacySmsOperations.sendVerificationCode(tenantId, mobile, smsType);
    }

    /**
     * 发送单条短信。
     *
     * @param tenantId 租户ID
     * @param request 短信发送请求
     * @return 短信发送记录
     * @deprecated 使用 {@link HttpDataSmsOperations} 和独立短信配置
     */
    @Deprecated
    @Override
    public DR<SmsRecordResponse> sendMessage(String tenantId, SmsSendRequest request) {
        return legacySmsOperations.sendMessage(tenantId, request);
    }

    /**
     * 批量发送短信。
     *
     * @param tenantId 租户ID
     * @param batchRequest 批量短信发送请求
     * @return 短信发送记录列表
     * @deprecated 使用 {@link HttpDataSmsOperations} 和独立短信配置
     */
    @Deprecated
    @Override
    public DR<List<SmsRecordResponse>> sendBatchMessage(String tenantId, SmsSendBatchRequest batchRequest) {
        return legacySmsOperations.sendBatchMessage(tenantId, batchRequest);
    }

    /**
     * 执行 POST 请求并解析数据网关响应。
     *
     * @param path 请求路径
     * @param appId 应用标识
     * @param requestBody 请求对象
     * @param resultType 响应结果类型
     * @param <T> 响应结果类型
     * @return 数据网关响应
     */
    private <T> DR<T> post(String path, String appId, Object requestBody, JavaType resultType) {
        return exchange(HttpMethod.POST, path, Collections.<String, String>emptyMap(), requireAppId(appId), requestBody,
                resultType);
    }

    /**
     * 执行 GET 请求并解析数据网关响应。
     *
     * @param path 请求路径
     * @param query 查询参数
     * @param resultType 响应结果类型
     * @param <T> 响应结果类型
     * @return 数据网关响应
     */
}
