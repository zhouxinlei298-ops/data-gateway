package org.apollo.data.gateway.client;

import java.net.URI;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.nio.charset.StandardCharsets;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JavaType;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apollo.data.gateway.client.security.RequestSigner;
import org.apollo.data.gateway.config.PlatformSecurityContextHolder;
import org.apollo.data.gateway.config.RegisteredClient;
import org.apollo.data.gateway.entity.DR;
import org.apollo.data.gateway.entity.SmsRecordResponse;
import org.apollo.data.gateway.entity.SmsSendBatchRequest;
import org.apollo.data.gateway.entity.SmsSendRequest;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestOperations;

/**
 * 基于 HTTP 的数据网关短信操作实现。
 *
 * <p>
 * 短信服务支持与数据网关分开部署，由调用方传入独立基础地址。
 * </p>
 *
 * @author zhouxinlei
 * @since 2026-10-20
 * @see AbstractHttpDataGatewayOperations
 */
public class HttpDataSmsOperations extends AbstractHttpDataGatewayOperations implements DataSmsOperations {

    private static final int DEFAULT_TIMEOUT_MS = 15_000;

    private static final MediaType JSON_CONTENT_TYPE = new MediaType(MediaType.APPLICATION_JSON, StandardCharsets.UTF_8);

    private final RequestSigner requestSigner;

    /**
     * 创建默认超时配置的短信操作对象。
     *
     * @param baseUrl 短信服务基础地址
     */
    public HttpDataSmsOperations(String baseUrl) {
        this(baseUrl, HttpDataGatewayOperations.defaultObjectMapper(), DEFAULT_TIMEOUT_MS, DEFAULT_TIMEOUT_MS);
    }

    /**
     * 创建支持 Spark Signature v1 的短信操作对象。
     *
     * @param baseUrl 短信服务基础地址
     * @param requestSigner Spark 签名器
     */
    public HttpDataSmsOperations(String baseUrl, RequestSigner requestSigner) {
        this(baseUrl, HttpDataGatewayOperations.defaultObjectMapper(),
                HttpDataGatewayOperations.defaultRestTemplate(DEFAULT_TIMEOUT_MS, DEFAULT_TIMEOUT_MS),
                requireRequestSigner(requestSigner));
    }

    /**
     * 创建自带 {@link org.springframework.web.client.RestTemplate} 的短信操作对象。
     *
     * @param baseUrl 短信服务基础地址
     * @param objectMapper JSON 处理器
     * @param connectTimeout 连接超时时间，单位毫秒
     * @param readTimeout 读取超时时间，单位毫秒
     */
    public HttpDataSmsOperations(String baseUrl, ObjectMapper objectMapper, int connectTimeout, int readTimeout) {
        this(baseUrl, objectMapper, HttpDataGatewayOperations.defaultRestTemplate(connectTimeout, readTimeout));
    }

    /**
     * 创建使用指定 HTTP 操作对象的短信操作对象。
     *
     * @param baseUrl 短信服务基础地址
     * @param objectMapper JSON 处理器
     * @param restOperations HTTP 操作对象
     */
    public HttpDataSmsOperations(String baseUrl, ObjectMapper objectMapper, RestOperations restOperations) {
        this(baseUrl, objectMapper, restOperations, null);
    }

    /**
     * 创建使用指定 HTTP 操作对象和签名器的短信操作对象。
     *
     * @param baseUrl 短信服务基础地址
     * @param objectMapper JSON 处理器
     * @param restOperations HTTP 操作对象
     * @param requestSigner Spark 签名器；传入后要求 appId 已登记 V3 签名配置
     */
    public HttpDataSmsOperations(String baseUrl, ObjectMapper objectMapper, RestOperations restOperations,
            RequestSigner requestSigner) {
        super(baseUrl, objectMapper, restOperations);
        this.requestSigner = requestSigner;
    }

    /**
     * 创建 SDK 默认的 JSON 处理器。
     *
     * @return JSON 处理器
     */
    public static ObjectMapper defaultObjectMapper() {
        return HttpDataGatewayOperations.defaultObjectMapper();
    }

    /**
     * 创建 SDK 默认的 HTTP 模板。
     *
     * @param connectTimeout 连接超时时间，单位毫秒
     * @param readTimeout 读取超时时间，单位毫秒
     * @return HTTP 模板
     */
    public static org.springframework.web.client.RestTemplate defaultRestTemplate(int connectTimeout, int readTimeout) {
        return HttpDataGatewayOperations.defaultRestTemplate(connectTimeout, readTimeout);
    }

    private static RequestSigner requireRequestSigner(RequestSigner requestSigner) {
        if (requestSigner == null) {
            throw new IllegalArgumentException("requestSigner must not be null");
        }
        return requestSigner;
    }

    /**
     * 发送短信验证码。
     *
     * @param appId 应用标识，用于解析租户
     * @param mobile 手机号
     * @param smsType 短信类型
     * @return 数据网关响应
     */
    @Override
    public DR<String> sendVerificationCode(String appId, String mobile, String smsType) {
        Map<String, String> query = new LinkedHashMap<>();
        query.put("mobile", mobile);
        query.put("smsType", smsType);
        if (requestSigner != null) {
            return exchangeSigned(HttpMethod.GET, "/sms/sendVerificationCode", query, null,
                    getObjectMapper().constructType(String.class), requireAppId(appId));
        }
        return exchange(HttpMethod.GET, "/sms/sendVerificationCode", query, requireAppId(appId), null,
                getObjectMapper().constructType(String.class));
    }

    /**
     * 发送单条短信。
     *
     * @param appId 应用标识，用于解析租户
     * @param request 短信发送请求
     * @return 短信发送记录
     */
    @Override
    public DR<SmsRecordResponse> sendMessage(String appId, SmsSendRequest request) {
        return post("/sms/sendMessage", appId, request, getObjectMapper().constructType(SmsRecordResponse.class));
    }

    /**
     * 批量发送短信。
     *
     * @param appId 应用标识，用于解析租户
     * @param batchRequest 批量短信发送请求
     * @return 短信发送记录列表
     */
    @Override
    public DR<List<SmsRecordResponse>> sendBatchMessage(String appId, SmsSendBatchRequest batchRequest) {
        JavaType resultType = getObjectMapper().getTypeFactory()
            .constructCollectionType(List.class, SmsRecordResponse.class);
        return post("/sms/sendBatchMessage", appId, batchRequest, resultType);
    }

    private <T> DR<T> post(String path, String appId, Object requestBody, JavaType resultType) {
        if (requestSigner != null) {
            return exchangeSigned(HttpMethod.POST, path, Collections.emptyMap(), requestBody, resultType,
                    requireAppId(appId));
        }
        return exchange(HttpMethod.POST, path, Collections.emptyMap(), requireAppId(appId), requestBody,
                resultType);
    }

    private <T> DR<T> exchangeSigned(HttpMethod method, String path, Map<String, String> query, Object requestBody,
            JavaType resultType, String appId) {
        RegisteredClient registeredClient = PlatformSecurityContextHolder.findRegisteredClient(appId);
        if (registeredClient == null || registeredClient.getSignature() == null) {
            return exchange(method, path, query, appId, requestBody, resultType);
        }

        byte[] bodyBytes = null;
        if (requestBody != null) {
            try {
                bodyBytes = getObjectMapper().writeValueAsBytes(requestBody);
            }
            catch (JsonProcessingException e) {
                throw new DataGatewayHttpException("Request serialization failed", e);
            }
        }

        URI uri = buildUri(path, query);
        RegisteredClient.Signature signatureConfig = registeredClient.getSignature();
        RequestSigner.SignedRequest signedRequest = requestSigner.sign(method.name(), appId, uri,
                bodyBytes == null ? null : JSON_CONTENT_TYPE.toString(), bodyBytes, signatureConfig);

        HttpHeaders headers = new HttpHeaders();
        headers.setAccept(Collections.singletonList(MediaType.APPLICATION_JSON));
        headers.set("appId", appId);
        if (bodyBytes != null) {
            headers.setContentType(JSON_CONTENT_TYPE);
        }
        signedRequest.getHeaders().forEach(headers::set);

        HttpEntity<?> entity = bodyBytes == null ? new HttpEntity<>(headers) : new HttpEntity<>(bodyBytes, headers);
        return exchangeEntity(method, uri, entity, resultType);
    }

}
