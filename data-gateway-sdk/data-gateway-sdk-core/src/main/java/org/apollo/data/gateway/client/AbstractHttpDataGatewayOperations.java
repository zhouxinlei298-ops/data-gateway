package org.apollo.data.gateway.client;

import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.Collections;
import java.util.Map;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JavaType;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalDateTimeDeserializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateTimeSerializer;
import org.apollo.data.gateway.entity.DR;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.http.converter.ByteArrayHttpMessageConverter;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.converter.StringHttpMessageConverter;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestOperations;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

/**
 * 数据网关 HTTP 操作公共实现。
 *
 * <p>
 * 统一处理基础地址、JSON 序列化、{@code appId} Header、统一响应解析和 HTTP 异常转换。
 *
 * @author zhouxinlei
 * @since 2026-10-20
 */
abstract class AbstractHttpDataGatewayOperations {

    static final int DEFAULT_TIMEOUT_MS = 15_000;

    private final String baseUrl;

    private final ObjectMapper objectMapper;

    private final RestOperations restOperations;

    AbstractHttpDataGatewayOperations(String baseUrl, ObjectMapper objectMapper, RestOperations restOperations) {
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
        this.baseUrl = normalizedBaseUrl.endsWith("/") ? normalizedBaseUrl.substring(0, normalizedBaseUrl.length() - 1)
                : normalizedBaseUrl;
        this.objectMapper = objectMapper;
        this.restOperations = restOperations;
    }

    static ObjectMapper defaultObjectMapper() {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        JavaTimeModule module = new JavaTimeModule();
        module.addSerializer(LocalDateTime.class, new LocalDateTimeSerializer(formatter));
        module.addDeserializer(LocalDateTime.class, new LocalDateTimeDeserializer(formatter));
        return new ObjectMapper().registerModule(module)
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
            .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);
    }

    static RestTemplate defaultRestTemplate(int connectTimeout, int readTimeout) {
        if (connectTimeout < 0 || readTimeout < 0) {
            throw new IllegalArgumentException("timeout must not be negative");
        }
        SimpleClientHttpRequestFactory requestFactory = new NoRedirectSimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(connectTimeout);
        requestFactory.setReadTimeout(readTimeout);
        RestTemplate restTemplate = new RestTemplate(Arrays.<HttpMessageConverter<?>>asList(
                new ByteArrayHttpMessageConverter(), new StringHttpMessageConverter(StandardCharsets.UTF_8)));
        restTemplate.setRequestFactory(requestFactory);
        return restTemplate;
    }

    /**
     * 禁止 JDK HttpURLConnection 自动跟随重定向，避免签名请求被转发到其它 authority。
     *
     * @author zhouxinlei
     * @since 2026-11-12
     */
    static final class NoRedirectSimpleClientHttpRequestFactory extends SimpleClientHttpRequestFactory {

        /** {@inheritDoc} */
        @Override
        protected void prepareConnection(HttpURLConnection connection, String httpMethod) throws IOException {
            super.prepareConnection(connection, httpMethod);
            connection.setInstanceFollowRedirects(false);
        }
    }

    RestOperations getRestOperations() {
        return restOperations;
    }

    ObjectMapper getObjectMapper() {
        return objectMapper;
    }

    <T> DR<T> exchange(HttpMethod method, String path, Map<String, String> query, String appId, Object requestBody,
            JavaType resultType) {
        return exchange(method, path, query, "appId", appId, requestBody, resultType);
    }

    <T> DR<T> exchange(HttpMethod method, String path, Map<String, String> query, String identityHeader,
            String identityValue, Object requestBody, JavaType resultType) {
        String payload = null;
        if (requestBody != null) {
            try {
                payload = objectMapper.writeValueAsString(requestBody);
            }
            catch (JsonProcessingException e) {
                throw new DataGatewayHttpException("Request serialization failed", e);
            }
        }
        URI uri = buildUri(path, query);
        return exchangeEntity(method, uri, buildEntity(identityHeader, identityValue, payload), resultType);
    }

    <T> DR<T> exchangeEntity(HttpMethod method, URI uri, HttpEntity<?> entity, JavaType resultType) {
        try {
            ResponseEntity<String> response = restOperations.exchange(uri, method, entity, String.class);
            int statusCode = response.getStatusCodeValue();
            if (statusCode < 200 || statusCode >= 300) {
                throw new DataGatewayHttpException("Data Gateway returned HTTP " + statusCode, statusCode,
                        response.getBody());
            }
            return parse(response.getBody(), resultType);
        }
        catch (HttpStatusCodeException e) {
            throw new DataGatewayHttpException("Data Gateway returned HTTP " + e.getRawStatusCode(),
                    e.getRawStatusCode(), e.getResponseBodyAsString());
        }
        catch (ResourceAccessException e) {
            throw new DataGatewayHttpException("Data Gateway request failed", e);
        }
    }

    static String requireIdentity(String identityValue, String fieldName) {
        if (identityValue == null || identityValue.trim().isEmpty()) {
            throw new IllegalArgumentException(fieldName + " must not be blank");
        }
        return identityValue;
    }

    static String requireAppId(String appId) {
        return requireIdentity(appId, "appId");
    }

    static String requireTenantId(String tenantId) {
        return requireIdentity(tenantId, "tenantId");
    }

    protected URI buildUri(String path, Map<String, String> query) {
        UriComponentsBuilder builder = UriComponentsBuilder.fromUriString(baseUrl);
        builder.path(path.startsWith("/") ? path : "/" + path);
        for (Map.Entry<String, String> entry : query.entrySet()) {
            if (entry.getValue() != null) {
                builder.queryParam(entry.getKey(), entry.getValue());
            }
        }
        return builder.build().encode().toUri();
    }

    private static HttpEntity<String> buildEntity(String identityHeader, String identityValue, String payload) {
        HttpHeaders headers = new HttpHeaders();
        headers.setAccept(Collections.singletonList(MediaType.APPLICATION_JSON));
        if (identityValue != null) {
            headers.set(identityHeader, identityValue);
        }
        if (payload != null) {
            headers.setContentType(MediaType.parseMediaType("application/json; charset=UTF-8"));
            return new HttpEntity<>(payload, headers);
        }
        return new HttpEntity<>(headers);
    }

    private <T> DR<T> parse(String responseBody, JavaType resultType) {
        JavaType responseType = objectMapper.getTypeFactory().constructParametricType(DR.class, resultType);
        try {
            return objectMapper.readValue(responseBody, responseType);
        }
        catch (IOException e) {
            throw new DataGatewayHttpException("Response deserialization failed", e);
        }
    }

}
