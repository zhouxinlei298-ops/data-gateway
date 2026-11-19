package org.apollo.data.gateway.client;

import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.net.URI;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.TreeMap;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.apollo.data.gateway.entity.DR;
import org.apollo.data.gateway.entity.SmsRecordResponse;
import org.apollo.data.gateway.entity.SmsSendRequest;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.RestOperations;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * {@link HttpDataSmsOperations} 单元测试。
 *
 * @author zhouxinlei
 * @since 2026-10-20
 */
class HttpDataSmsOperationsTest {

    private static final String SUCCESS_BODY = "{\"code\":200,\"message\":\"ok\",\"success\":true,\"result\":\"ok\"}";

    private final RecordingRestOperations restOperations = new RecordingRestOperations();

    private final DataSmsOperations operations = new HttpDataSmsOperations("http://sms.unit.test/",
            HttpDataSmsOperations.defaultObjectMapper(), restOperations.asRestOperations());

    /**
     * 验证短信接口使用独立地址，并通过租户身份 Header 传递租户。
     */
    @Test
    void sendsAllSmsEndpointsToIndependentBaseUrl() {
        DR<String> verificationResponse = operations.sendVerificationCode("tenant-app", "138 00138000", "REGISTER");

        SmsSendRequest sendRequest = new SmsSendRequest();
        sendRequest.setRequestId("single-request");
        sendRequest.setPhones(Collections.singleton("13800138000"));
        sendRequest.setSmsTemplate("REGISTER");
        TreeMap<String, Object> templateParams = new TreeMap<>();
        templateParams.put("code", "123456");
        sendRequest.setTemplateParams(templateParams);

        restOperations.nextBody = "{\"code\":200,\"message\":\"ok\",\"success\":true,"
                + "\"result\":{\"id\":1,\"requestId\":\"single-request\"}}";
        DR<SmsRecordResponse> sendResponse = operations.sendMessage("tenant-app", sendRequest);

        restOperations.nextBody = "{\"code\":200,\"message\":\"ok\",\"success\":true,"
                + "\"result\":[{\"id\":1,\"requestId\":\"single-request\"}]}";
        DR<List<SmsRecordResponse>> batchResponse = operations.sendBatchMessage("tenant-app",
                new org.apollo.data.gateway.entity.SmsSendBatchRequest());

        assertThat(verificationResponse.getResult()).isEqualTo("ok");
        assertThat(sendResponse.getResult().getId()).isEqualTo(1L);
        assertThat(batchResponse.getResult()).hasSize(1);
        assertThat(batchResponse.getResult().get(0).getRequestId()).isEqualTo("single-request");
        assertThat(restOperations.invocations).extracting(Invocation::getMethod)
            .containsExactly(HttpMethod.GET, HttpMethod.POST, HttpMethod.POST);
        assertThat(restOperations.invocations).extracting(Invocation::getUri)
            .containsExactly(
                    URI.create("http://sms.unit.test/sms/sendVerificationCode"
                            + "?mobile=138%2000138000&smsType=REGISTER"),
                    URI.create("http://sms.unit.test/sms/sendMessage"),
                    URI.create("http://sms.unit.test/sms/sendBatchMessage"));
        assertThat(restOperations.invocations).extracting(Invocation::getTenantId)
            .containsExactly("tenant-app", "tenant-app", "tenant-app");
        HttpEntity<?> singleInvocation = restOperations.invocations.get(1).getEntity();
        assertThat(singleInvocation.getHeaders().getContentType())
            .isEqualTo(MediaType.parseMediaType("application/json; charset=UTF-8"));
        assertThat(restOperations.invocations.get(0).getEntity().hasBody()).isFalse();
    }

    /**
     * 验证空白租户ID回退默认租户 master 发送，与服务端允许缺省租户的契约闭环。
     */
    @Test
    void fallsBackToMasterWhenTenantIdIsBlank() {
        restOperations.nextBody = "{\"code\":200,\"message\":\"ok\",\"success\":true,"
                + "\"result\":{\"id\":1,\"requestId\":\"single-request\"}}";

        DR<SmsRecordResponse> sendResponse = operations.sendMessage(" ", new SmsSendRequest());

        assertThat(sendResponse.getResult().getId()).isEqualTo(1L);
        assertThat(restOperations.invocations).hasSize(1);
        assertThat(restOperations.invocations.get(0).getTenantId()).isEqualTo("master");
    }

    /**
     * 验证默认 JSON 处理器可复用。
     */
    @Test
    void exposesDefaultObjectMapper() {
        ObjectMapper objectMapper = HttpDataSmsOperations.defaultObjectMapper();
        assertThat(objectMapper).isNotNull();
    }

    /**
     * 记录 HTTP 调用并返回预设响应的测试替身。
     *
     * @author zhouxinlei
     * @since 2026-10-20
     */
    private static final class RecordingRestOperations {

        private final List<Invocation> invocations = new ArrayList<>();

        private String nextBody = SUCCESS_BODY;

        private RestOperations asRestOperations() {
            return (RestOperations) Proxy.newProxyInstance(RestOperations.class.getClassLoader(),
                    new Class<?>[] { RestOperations.class }, this::invoke);
        }

        private Object invoke(Object proxy, Method method, Object[] args) {
            if ("exchange".equals(method.getName()) && args != null && args.length >= 4 && args[0] instanceof URI
                    && args[3] == String.class) {
                invocations.add(new Invocation((URI) args[0], (HttpMethod) args[1], (HttpEntity<?>) args[2]));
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
     *
     * @author zhouxinlei
     * @since 2026-10-20
     */
    private static final class Invocation {

        private final URI uri;

        private final HttpMethod method;

        private final HttpEntity<?> entity;

        private Invocation(URI uri, HttpMethod method, HttpEntity<?> entity) {
            this.uri = uri;
            this.method = method;
            this.entity = entity;
        }

        private URI getUri() {
            return uri;
        }

        private HttpMethod getMethod() {
            return method;
        }

        private String getTenantId() {
            return entity.getHeaders().getFirst("X-Data-Gateway-Tenant-Id");
        }

        private HttpEntity<?> getEntity() {
            return entity;
        }

    }

}
