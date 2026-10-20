package org.apollo.data.gateway.client;

import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import com.github.sparkzxl.signature.core.NonceGenerator;
import org.apollo.data.gateway.client.security.RequestSigner;
import org.apollo.data.gateway.config.PlatformSecurityContextHolder;
import org.apollo.data.gateway.config.RegisteredClient;
import org.apollo.data.gateway.entity.DR;
import org.apollo.data.gateway.entity.SmsSendRequest;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.RestOperations;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * {@link HttpDataSmsOperations} Spark Signature 集成测试。
 *
 * @author zhouxinlei
 * @since 2026-10-20
 */
class HttpDataSmsOperationsSignatureTest {

    private static final String APP_ID = "signed-sms-app";

    private static final String SECRET = "0123456789abcdef0123456789abcdef";

    private static final Instant NOW = Instant.parse("2026-10-20T01:02:03Z");

    private static final String SUCCESS_BODY = "{\"code\":200,\"message\":\"ok\",\"success\":true,\"result\":null}";

    private final RecordingRestOperations restOperations = new RecordingRestOperations();

    private final HttpDataSmsOperations operations = new HttpDataSmsOperations("http://sms.unit.test",
            HttpDataSmsOperations.defaultObjectMapper(), restOperations.asRestOperations(), fixedRequestSigner());

    /**
     * 登记可重复验证的 V3 签名客户端。
     */
    @BeforeAll
    static void registerSignedClient() {
        RegisteredClient.Signature signature = new RegisteredClient.Signature();
        signature.setAlgorithm("SPARK1-HMAC-SHA256");
        signature.setAppKey("signed-sms-key");
        signature.setSecret(SECRET);
        RegisteredClient registeredClient = new RegisteredClient();
        registeredClient.setAppId(APP_ID);
        registeredClient.setSignature(signature);
        PlatformSecurityContextHolder.clear();
        PlatformSecurityContextHolder.add(registeredClient);
    }

    /**
     * 清理静态签名上下文，避免污染其他测试。
     */
    @AfterAll
    static void clearSignedClient() {
        PlatformSecurityContextHolder.clear();
    }

    /**
     * 验证无请求体的验证码 GET 请求会签名最终 URI 和 appId Header。
     */
    @Test
    void signsVerificationCodeGetRequest() {
        DR<String> response = operations.sendVerificationCode(APP_ID, "13800138000", "REGISTER");

        assertThat(response.getCode()).isEqualTo(200);
        Invocation invocation = restOperations.invocations.get(0);
        assertThat(invocation.getMethod()).isEqualTo(HttpMethod.GET);
        assertThat(invocation.getEntity().getBody()).isNull();
        assertSignedHeaders(invocation, "GET", null, null);
    }

    /**
     * 验证 POST 短信只序列化一次，并对实际发送的 body 字节签名。
     */
    @Test
    void signsSendMessagePostRequestWithSameBodyBytes() {
        SmsSendRequest request = new SmsSendRequest();
        request.setRequestId("request-1");
        request.setPhones(Collections.singleton("13800138000"));
        request.setSmsTemplate("REGISTER");
        TreeMap<String, Object> templateParams = new TreeMap<>();
        templateParams.put("code", "123456");
        request.setTemplateParams(templateParams);

        DR<?> response = operations.sendMessage(APP_ID, request);

        assertThat(response.getCode()).isEqualTo(200);
        Invocation invocation = restOperations.invocations.get(0);
        assertThat(invocation.getMethod()).isEqualTo(HttpMethod.POST);
        byte[] bodyBytes = (byte[]) invocation.getEntity().getBody();
        assertThat(new String(bodyBytes, StandardCharsets.UTF_8)).contains("\"requestId\":\"request-1\"");
        assertSignedHeaders(invocation, "POST",
                invocation.getEntity().getHeaders().getContentType().toString(), bodyBytes);
    }

    /**
     * 验证未登记签名配置的应用保持原有无签名请求，便于多应用灰度。
     */
    @Test
    void sendsUnsignedRequestWhenRegisteredClientIsMissingOrHasNoSignature() {
        RegisteredClient legacyClient = new RegisteredClient();
        legacyClient.setAppId("legacy-sms-app");
        PlatformSecurityContextHolder.add(legacyClient);

        DR<?> legacyResponse = operations.sendMessage("legacy-sms-app", new SmsSendRequest());
        DR<?> unknownResponse = operations.sendMessage("unknown-app", new SmsSendRequest());

        assertThat(legacyResponse.getCode()).isEqualTo(200);
        assertThat(unknownResponse.getCode()).isEqualTo(200);
        assertThat(restOperations.invocations).hasSize(2);
        assertThat(restOperations.invocations).allSatisfy(invocation ->
                assertThat(invocation.getEntity().getHeaders()).doesNotContainKey("X-Spark-Authorization"));
    }

    private void assertSignedHeaders(Invocation invocation, String method, String contentType, byte[] bodyBytes) {
        RequestSigner.SignedRequest expected = fixedRequestSigner()
            .sign(method, APP_ID, invocation.getUri(), contentType, bodyBytes, signature());
        for (Map.Entry<String, String> entry : expected.getHeaders().entrySet()) {
            assertThat(invocation.getEntity().getHeaders().getFirst(entry.getKey())).isEqualTo(entry.getValue());
        }
    }

    private static RequestSigner fixedRequestSigner() {
        return new RequestSigner(Clock.fixed(NOW, ZoneOffset.UTC), new FixedNonceGenerator());
    }

    private static RegisteredClient.Signature signature() {
        RegisteredClient.Signature signature = new RegisteredClient.Signature();
        signature.setAlgorithm("SPARK1-HMAC-SHA256");
        signature.setAppKey("signed-sms-key");
        signature.setSecret(SECRET);
        return signature;
    }

    /**
     * 固定 nonce 的测试生成器。
     */
    private static final class FixedNonceGenerator implements NonceGenerator {

        @Override
        public byte[] nextNonce() {
            return "0123456789abcdef".getBytes(StandardCharsets.UTF_8);
        }

    }

    /**
     * 记录请求并返回统一成功响应。
     */
    private static final class RecordingRestOperations {

        private final List<Invocation> invocations = new ArrayList<>();

        private RestOperations asRestOperations() {
            return (RestOperations) Proxy.newProxyInstance(RestOperations.class.getClassLoader(),
                    new Class<?>[] { RestOperations.class }, this::invoke);
        }

        private Object invoke(Object proxy, Method method, Object[] args) {
            if ("exchange".equals(method.getName()) && args != null && args.length >= 4
                    && args[0] instanceof URI && args[2] instanceof HttpEntity) {
                invocations.add(new Invocation((URI) args[0], (HttpMethod) args[1], (HttpEntity<?>) args[2]));
                return ResponseEntity.ok(SUCCESS_BODY);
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
     * 已记录的 HTTP 请求。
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

        private HttpEntity<?> getEntity() {
            return entity;
        }

    }

}
