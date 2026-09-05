package org.apollo.open.docking.client;

import org.apollo.open.docking.entity.DR;
import org.apollo.open.docking.entity.OpenApiBasicRequest;
import org.apollo.open.docking.entity.OpenApiSignRequest;
import org.apollo.open.docking.entity.SmsRecordResponse;
import org.apollo.open.docking.entity.SmsSendBatchRequest;
import org.apollo.open.docking.entity.SmsSendRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestOperations;
import org.springframework.web.client.RestTemplate;

import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.TreeMap;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * {@link HttpDataGatewayOperations} 单元测试。
 */
class HttpDataGatewayOperationsTest {

    private static final String SUCCESS_BODY =
            "{\"code\":200,\"message\":\"ok\",\"success\":true,\"result\":\"ok\"}";

    private final RecordingRestOperations recordingRestOperations = new RecordingRestOperations();

    private DataGatewayOperations client;

    /**
     * 创建被测对象。
     */
    @BeforeEach
    void setUp() {
        client = new HttpDataGatewayOperations(
                "http://unit.test/",
                HttpDataGatewayOperations.defaultObjectMapper(),
                recordingRestOperations.asRestOperations());
    }

    /**
     * 验证全部开放接口都通过 {@link RestOperations} 调用。
     */
    @Test
    void invokesAllGatewayEndpointsThroughRestOperations() {
        OpenApiBasicRequest basicRequest = new OpenApiBasicRequest();
        basicRequest.setCode("xe_push_user");
        basicRequest.setParam("encrypted-user");
        DR<String> basicResponse = client.pushData("app-basic", basicRequest);

        OpenApiSignRequest signRequest = new OpenApiSignRequest();
        signRequest.setCode("xe_push_enterprise");
        signRequest.setParam("encrypted-enterprise");
        signRequest.setTimestamp("1789000000000");
        signRequest.setNonce("nonce");
        signRequest.setSign("signature");
        DR<String> signResponse = client.pushDataV2("app-sign", signRequest);

        DR<String> verificationResponse =
                client.sendVerificationCode("138 00138000", "REGISTER");

        SmsSendRequest sendRequest = new SmsSendRequest();
        sendRequest.setRequestId("single-request");
        sendRequest.setPhones(Collections.singleton("13800138000"));
        sendRequest.setSmsTemplate("SMS_217408224");
        TreeMap<String, Object> templateParams = new TreeMap<>();
        templateParams.put("code", "123456");
        sendRequest.setTemplateParams(templateParams);

        recordingRestOperations.nextBody = "{\"code\":200,\"message\":\"ok\",\"success\":true,"
                + "\"result\":{\"id\":1,\"createTime\":\"2026-01-02 03:04:05\"}}";
        DR<SmsRecordResponse> sendResponse = client.sendMessage(sendRequest);

        recordingRestOperations.nextBody = "{\"code\":200,\"message\":\"ok\",\"success\":true,"
                + "\"result\":[{\"id\":1,\"requestId\":\"single-request\"}]}";
        DR<List<SmsRecordResponse>> batchResponse =
                client.sendBatchMessage(new SmsSendBatchRequest());

        assertThat(basicResponse.getResult()).isEqualTo("ok");
        assertThat(signResponse.getResult()).isEqualTo("ok");
        assertThat(verificationResponse.getResult()).isEqualTo("ok");
        assertThat(sendResponse.getResult().getId()).isEqualTo(1L);
        assertThat(sendResponse.getResult().getCreateTime())
                .isEqualTo(LocalDateTime.of(2026, 1, 2, 3, 4, 5));
        assertThat(batchResponse.getResult()).hasSize(1);
        assertThat(batchResponse.getResult().get(0).getRequestId())
                .isEqualTo("single-request");

        assertThat(recordingRestOperations.invocations).extracting(Invocation::getMethod).containsExactly(
                HttpMethod.POST, HttpMethod.POST, HttpMethod.GET, HttpMethod.POST, HttpMethod.POST);
        assertThat(recordingRestOperations.invocations).extracting(Invocation::getUri).containsExactly(
                URI.create("http://unit.test/openapi/pushData"),
                URI.create("http://unit.test/openapi/V2/pushData"),
                URI.create("http://unit.test/sms/sendVerificationCode?mobile=138%2000138000&smsType=REGISTER"),
                URI.create("http://unit.test/sms/sendMessage"),
                URI.create("http://unit.test/sms/sendBatchMessage"));
        assertThat(recordingRestOperations.invocations).extracting(Invocation::getAppId).containsExactly(
                "app-basic", "app-sign", null, null, null);

        HttpEntity<?> basicInvocation = recordingRestOperations.invocations.get(0).getEntity();
        assertThat(basicInvocation.getBody()).isEqualTo(
                "{\"code\":\"xe_push_user\",\"param\":\"encrypted-user\"}");
        assertThat(basicInvocation.getHeaders().getContentType())
                .isEqualTo(MediaType.parseMediaType("application/json; charset=UTF-8"));
        assertThat(recordingRestOperations.invocations.get(2).getEntity().hasBody()).isFalse();
    }

    /**
     * 验证默认 {@link RestTemplate} 会应用指定超时配置。
     */
    @Test
    void createsDefaultRestTemplateWithTimeouts() {
        HttpDataGatewayOperations defaultClient = new HttpDataGatewayOperations(
                "http://unit.test", HttpDataGatewayOperations.defaultObjectMapper(), 100, 200);

        assertThat(defaultClient.getRestOperations()).isInstanceOf(RestTemplate.class);
    }

    /**
     * 验证基础地址为空时拒绝创建操作对象。
     */
    @Test
    void rejectsBlankBaseUrl() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new HttpDataGatewayOperations(
                        " ", HttpDataGatewayOperations.defaultObjectMapper(),
                        recordingRestOperations.asRestOperations()));
    }

    /**
     * 验证非成功 HTTP 响应会被转换成 SDK 异常。
     */
    @Test
    void wrapsNonSuccessfulHttpResponse() {
        recordingRestOperations.failure = HttpClientErrorException.create(
                HttpStatus.NOT_FOUND, "Not Found", null,
                "not found".getBytes(StandardCharsets.UTF_8), null);

        assertThatThrownBy(() -> client.pushData("app-basic", new OpenApiBasicRequest()))
                .isInstanceOf(DataGatewayHttpException.class)
                .hasMessageContaining("HTTP 404");
    }

    /**
     * 记录 HTTP 调用并返回预设响应的测试替身。
     */
    private static final class RecordingRestOperations {

        private final List<Invocation> invocations = new ArrayList<>();

        private String nextBody = SUCCESS_BODY;

        private RuntimeException failure;

        /**
         * 将当前记录器转换为 {@link RestOperations} 代理。
         *
         * @return HTTP 操作对象代理
         */
        private RestOperations asRestOperations() {
            return (RestOperations) Proxy.newProxyInstance(
                    RestOperations.class.getClassLoader(),
                    new Class<?>[]{RestOperations.class},
                    this::invoke);
        }

        /**
         * 处理代理方法调用。
         *
         * @param proxy 代理对象
         * @param method 被调用的方法
         * @param args 方法参数
         * @return 方法返回值
         */
        private Object invoke(Object proxy, Method method, Object[] args) {
            if ("exchange".equals(method.getName()) && args != null && args.length >= 4
                    && args[0] instanceof URI && args[3] == String.class) {
                invocations.add(new Invocation((URI) args[0], (HttpMethod) args[1],
                        (HttpEntity<?>) args[2]));
                if (failure != null) {
                    throw failure;
                }
                return ResponseEntity.ok(nextBody);
            }
            if ("toString".equals(method.getName()) && args == null) {
                return "RecordingRestOperations";
            }
            if ("hashCode".equals(method.getName()) && args == null) {
                return System.identityHashCode(this);
            }
            if ("equals".equals(method.getName()) && args != null && args.length == 2) {
                return proxy == args[0];
            }
            throw new UnsupportedOperationException(method.getName());
        }
    }

    /**
     * 已记录的 HTTP 调用信息。
     */
    private static final class Invocation {

        private final URI uri;

        private final HttpMethod method;

        private final HttpEntity<?> entity;

        /**
         * 创建 HTTP 调用记录。
         *
         * @param uri 请求地址
         * @param method HTTP 方法
         * @param entity HTTP 请求实体
         */
        private Invocation(URI uri, HttpMethod method, HttpEntity<?> entity) {
            this.uri = uri;
            this.method = method;
            this.entity = entity;
        }

        /**
         * 获取请求地址。
         *
         * @return 请求地址
         */
        private URI getUri() {
            return uri;
        }

        /**
         * 获取 HTTP 方法。
         *
         * @return HTTP 方法
         */
        private HttpMethod getMethod() {
            return method;
        }

        /**
         * 获取请求头中的应用标识。
         *
         * @return 应用标识，未设置时返回 {@code null}
         */
        private String getAppId() {
            return entity.getHeaders().getFirst("appId");
        }

        /**
         * 获取 HTTP 请求实体。
         *
         * @return HTTP 请求实体
         */
        private HttpEntity<?> getEntity() {
            return entity;
        }
    }
}
