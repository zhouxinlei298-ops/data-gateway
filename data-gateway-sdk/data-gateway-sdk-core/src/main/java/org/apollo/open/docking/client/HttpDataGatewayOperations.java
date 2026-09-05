package org.apollo.open.docking.client;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JavaType;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalDateTimeDeserializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateTimeSerializer;
import org.apollo.open.docking.entity.DR;
import org.apollo.open.docking.entity.OpenApiBasicRequest;
import org.apollo.open.docking.entity.OpenApiSignRequest;
import org.apollo.open.docking.entity.SmsRecordResponse;
import org.apollo.open.docking.entity.SmsSendBatchRequest;
import org.apollo.open.docking.entity.SmsSendRequest;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.converter.StringHttpMessageConverter;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestOperations;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 基于 HTTP 的数据网关操作实现。
 *
 * <p>实现使用 Jackson 序列化请求和反序列化响应，通过 {@link RestOperations} 执行 HTTP 调用。
 */
public class HttpDataGatewayOperations implements DataGatewayOperations {

    private static final int DEFAULT_TIMEOUT_MS = 15_000;

    private final String baseUrl;

    private final ObjectMapper objectMapper;

    private final RestOperations restOperations;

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
    public HttpDataGatewayOperations(String baseUrl, ObjectMapper objectMapper,
                                     int connectTimeout, int readTimeout) {
        this(baseUrl, objectMapper, defaultRestTemplate(connectTimeout, readTimeout));
    }

    /**
     * 创建使用指定 HTTP 操作对象的数据网关操作对象。
     *
     * @param baseUrl 数据网关基础地址
     * @param objectMapper JSON 处理器
     * @param restOperations HTTP 操作对象
     */
    public HttpDataGatewayOperations(String baseUrl, ObjectMapper objectMapper,
                                     RestOperations restOperations) {
        if (baseUrl == null || baseUrl.trim().isEmpty()) {
            throw new IllegalArgumentException("baseUrl must not be blank");
        }
        if (objectMapper == null) {
            throw new IllegalArgumentException("objectMapper must not be null");
        }
        if (restOperations == null) {
            throw new IllegalArgumentException("restOperations must not be null");
        }
        String normalizedBaseUrl = baseUrl.trim();
        this.baseUrl = normalizedBaseUrl.endsWith("/")
                ? normalizedBaseUrl.substring(0, normalizedBaseUrl.length() - 1)
                : normalizedBaseUrl;
        this.objectMapper = objectMapper;
        this.restOperations = restOperations;
    }

    /**
     * 创建 SDK 默认的 JSON 处理器。
     *
     * <p>默认按 {@code yyyy-MM-dd HH:mm:ss} 处理时间，并忽略未知响应字段。
     *
     * @return JSON 处理器
     */
    public static ObjectMapper defaultObjectMapper() {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        JavaTimeModule module = new JavaTimeModule();
        module.addSerializer(LocalDateTime.class, new LocalDateTimeSerializer(formatter));
        module.addDeserializer(LocalDateTime.class, new LocalDateTimeDeserializer(formatter));
        return new ObjectMapper()
                .registerModule(module)
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
                .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);
    }

    /**
     * 创建 SDK 默认的 HTTP 模板。
     *
     * @param connectTimeout 连接超时时间，单位毫秒
     * @param readTimeout 读取超时时间，单位毫秒
     * @return HTTP 模板
     */
    public static RestTemplate defaultRestTemplate(int connectTimeout, int readTimeout) {
        if (connectTimeout < 0 || readTimeout < 0) {
            throw new IllegalArgumentException("timeout must not be negative");
        }
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(connectTimeout);
        requestFactory.setReadTimeout(readTimeout);
        RestTemplate restTemplate = new RestTemplate(Collections.<HttpMessageConverter<?>>singletonList(
                new StringHttpMessageConverter(StandardCharsets.UTF_8)));
        restTemplate.setRequestFactory(requestFactory);
        return restTemplate;
    }

    /**
     * 获取当前使用的 HTTP 操作对象，主要用于测试。
     *
     * @return HTTP 操作对象
     */
    RestOperations getRestOperations() {
        return restOperations;
    }

    /**
     * 推送单条数据到数据网关。
     *
     * @param appId 应用标识
     * @param request 数据推送请求
     * @return 数据网关响应
     */
    @Override
    public DR<String> pushData(String appId, OpenApiBasicRequest request) {
        return post("/openapi/pushData", appId, request, objectMapper.constructType(String.class));
    }

    /**
     * 推送单条数据到数据网关 V2 接口。
     *
     * <p>当前版本的签名相关字段仅透传，SDK 不自动生成签名。
     *
     * @param appId 应用标识
     * @param request 带预留签名信息的数据推送请求
     * @return 数据网关响应
     */
    @Override
    public DR<String> pushDataV2(String appId, OpenApiSignRequest request) {
        return post("/openapi/V2/pushData", appId, request, objectMapper.constructType(String.class));
    }

    /**
     * 发送短信验证码。
     *
     * @param mobile 手机号
     * @param smsType 短信类型
     * @return 数据网关响应
     */
    @Override
    public DR<String> sendVerificationCode(String mobile, String smsType) {
        Map<String, String> query = new LinkedHashMap<>();
        query.put("mobile", mobile);
        query.put("smsType", smsType);
        return get("/sms/sendVerificationCode", query, objectMapper.constructType(String.class));
    }

    /**
     * 发送单条短信。
     *
     * @param request 短信发送请求
     * @return 短信发送记录
     */
    @Override
    public DR<SmsRecordResponse> sendMessage(SmsSendRequest request) {
        return post("/sms/sendMessage", null, request,
                objectMapper.constructType(SmsRecordResponse.class));
    }

    /**
     * 批量发送短信。
     *
     * @param batchRequest 批量短信发送请求
     * @return 短信发送记录列表
     */
    @Override
    public DR<List<SmsRecordResponse>> sendBatchMessage(SmsSendBatchRequest batchRequest) {
        JavaType resultType = objectMapper.getTypeFactory()
                .constructCollectionType(List.class, SmsRecordResponse.class);
        return post("/sms/sendBatchMessage", null, batchRequest, resultType);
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
        String payload;
        try {
            payload = objectMapper.writeValueAsString(requestBody);
        } catch (JsonProcessingException e) {
            throw new DataGatewayHttpException("Request serialization failed", e);
        }
        return exchange(HttpMethod.POST, path, Collections.<String, String>emptyMap(),
                appId, payload, resultType);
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
    private <T> DR<T> get(String path, Map<String, String> query, JavaType resultType) {
        return exchange(HttpMethod.GET, path, query, null, null, resultType);
    }

    /**
     * 执行 HTTP 请求并统一处理状态码与网络异常。
     *
     * @param method HTTP 方法
     * @param path 请求路径
     * @param query 查询参数
     * @param appId 应用标识
     * @param payload JSON 请求体
     * @param resultType 响应结果类型
     * @param <T> 响应结果类型
     * @return 数据网关响应
     */
    private <T> DR<T> exchange(HttpMethod method, String path, Map<String, String> query,
                               String appId, String payload, JavaType resultType) {
        URI uri = buildUri(path, query);
        HttpEntity<String> entity = buildEntity(appId, payload);
        try {
            ResponseEntity<String> response =
                    restOperations.exchange(uri, method, entity, String.class);
            int statusCode = response.getStatusCodeValue();
            if (statusCode < 200 || statusCode >= 300) {
                throw new DataGatewayHttpException(
                        "Data Gateway returned HTTP " + statusCode,
                        statusCode, response.getBody());
            }
            return parse(response.getBody(), resultType);
        } catch (HttpStatusCodeException e) {
            throw new DataGatewayHttpException(
                    "Data Gateway returned HTTP " + e.getRawStatusCode(),
                    e.getRawStatusCode(), e.getResponseBodyAsString());
        } catch (ResourceAccessException e) {
            throw new DataGatewayHttpException("Data Gateway request failed", e);
        }
    }

    /**
     * 构建完整请求地址。
     *
     * @param path 请求路径
     * @param query 查询参数
     * @return 完整请求地址
     */
    private URI buildUri(String path, Map<String, String> query) {
        UriComponentsBuilder builder = UriComponentsBuilder.fromUriString(baseUrl);
        builder.path(path.startsWith("/") ? path : "/" + path);
        for (Map.Entry<String, String> entry : query.entrySet()) {
            if (entry.getValue() != null) {
                builder.queryParam(entry.getKey(), entry.getValue());
            }
        }
        return builder.build().encode().toUri();
    }

    /**
     * 构建 HTTP 请求实体。
     *
     * @param appId 应用标识
     * @param payload JSON 请求体
     * @return HTTP 请求实体
     */
    private static HttpEntity<String> buildEntity(String appId, String payload) {
        HttpHeaders headers = new HttpHeaders();
        headers.setAccept(Collections.singletonList(MediaType.APPLICATION_JSON));
        if (appId != null) {
            headers.set("appId", appId);
        }
        if (payload != null) {
            headers.setContentType(MediaType.parseMediaType("application/json; charset=UTF-8"));
            return new HttpEntity<>(payload, headers);
        }
        return new HttpEntity<>(headers);
    }

    /**
     * 将响应体反序列化为数据网关统一响应。
     *
     * @param responseBody 响应体
     * @param resultType 响应结果类型
     * @param <T> 响应结果类型
     * @return 数据网关响应
     */
    private <T> DR<T> parse(String responseBody, JavaType resultType) {
        JavaType responseType = objectMapper.getTypeFactory()
                .constructParametricType(DR.class, resultType);
        try {
            return objectMapper.readValue(responseBody, responseType);
        } catch (IOException e) {
            throw new DataGatewayHttpException("Response deserialization failed", e);
        }
    }
}
