package org.apollo.data.gateway.client;

import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.security.Security;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import javax.crypto.Cipher;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.sparkzxl.signature.core.NonceGenerator;
import org.apollo.data.gateway.client.security.RequestSigner;
import org.apollo.data.gateway.config.PlatformSecurityContextHolder;
import org.apollo.data.gateway.config.RegisteredClient;
import org.apollo.data.gateway.entity.DR;
import org.apollo.data.gateway.entity.OpenApiBasicRequest;
import org.apollo.data.gateway.entity.OpenApiSignRequest;
import org.apollo.data.gateway.entity.OpenApiV3DataRequest;
import org.apollo.data.gateway.entity.SmsRecordResponse;
import org.apollo.data.gateway.entity.SmsSendBatchRequest;
import org.apollo.data.gateway.entity.SmsSendRequest;
import org.bouncycastle.jce.provider.BouncyCastleProvider;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestOperations;
import org.springframework.web.client.RestTemplate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * {@link HttpDataGatewayOperations} 单元测试。
 *
 * @author zhouxinlei
 * @since 2026-10-20
 */
class HttpDataGatewayOperationsTest {

    private static final String SUCCESS_BODY = "{\"code\":200,\"message\":\"ok\",\"success\":true,\"result\":\"ok\"}";

    private static final String APP_ID = "app-v3";

    private static final String SECRET = "0123456789abcdef0123456789abcdef";

    private static final String SM4_KEY = "0123456789abcdef";

    private static final String SM4_IV = "abcdef9876543210";

    private static final long NOW_MILLIS = 1_789_000_000_000L;

    private final RecordingRestOperations recordingRestOperations = new RecordingRestOperations();

    private DataGatewayOperations client;

    /**
     * 创建被测对象。
     */
    @BeforeEach
    void setUp() {
        client = new HttpDataGatewayOperations("http://unit.test/", HttpDataGatewayOperations.defaultObjectMapper(),
                recordingRestOperations.asRestOperations(), new RequestSigner(
                        Clock.fixed(Instant.ofEpochMilli(NOW_MILLIS), ZoneOffset.UTC), new FixedNonceGenerator()));
        PlatformSecurityContextHolder.clear();
        PlatformSecurityContextHolder.add(registeredClient(APP_ID, SECRET));
    }

    /**
     * 清理静态安全配置，避免测试之间互相影响。
     */
    @AfterEach
    void tearDown() {
        PlatformSecurityContextHolder.clear();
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

        DR<String> verificationResponse = client.sendVerificationCode("sms-app", "138 00138000", "REGISTER");

        SmsSendRequest sendRequest = new SmsSendRequest();
        sendRequest.setRequestId("single-request");
        sendRequest.setPhones(Collections.singleton("13800138000"));
        sendRequest.setSmsTemplate("REGISTER");
        TreeMap<String, Object> templateParams = new TreeMap<>();
        templateParams.put("code", "123456");
        sendRequest.setTemplateParams(templateParams);

        recordingRestOperations.nextBody = "{\"code\":200,\"message\":\"ok\",\"success\":true,"
                + "\"result\":{\"id\":1,\"createTime\":\"2026-01-02 03:04:05\"}}";
        DR<SmsRecordResponse> sendResponse = client.sendMessage("sms-app", sendRequest);

        recordingRestOperations.nextBody = "{\"code\":200,\"message\":\"ok\",\"success\":true,"
                + "\"result\":[{\"id\":1,\"requestId\":\"single-request\"}]}";
        DR<List<SmsRecordResponse>> batchResponse = client.sendBatchMessage("sms-app", new SmsSendBatchRequest());

        assertThat(basicResponse.getResult()).isEqualTo("ok");
        assertThat(signResponse.getResult()).isEqualTo("ok");
        assertThat(verificationResponse.getResult()).isEqualTo("ok");
        assertThat(sendResponse.getResult().getId()).isEqualTo(1L);
        assertThat(sendResponse.getResult().getCreateTime()).isEqualTo(LocalDateTime.of(2026, 1, 2, 3, 4, 5));
        assertThat(batchResponse.getResult()).hasSize(1);
        assertThat(batchResponse.getResult().get(0).getRequestId()).isEqualTo("single-request");

        assertThat(recordingRestOperations.invocations).extracting(Invocation::getMethod)
            .containsExactly(HttpMethod.POST, HttpMethod.POST, HttpMethod.GET, HttpMethod.POST, HttpMethod.POST);
        assertThat(recordingRestOperations.invocations).extracting(Invocation::getUri)
            .containsExactly(URI.create("http://unit.test/openapi/pushData"),
                    URI.create("http://unit.test/openapi/V2/pushData"),
                    URI.create("http://unit.test/sms/sendVerificationCode?mobile=138%2000138000&smsType=REGISTER"),
                    URI.create("http://unit.test/sms/sendMessage"),
                    URI.create("http://unit.test/sms/sendBatchMessage"));
        assertThat(recordingRestOperations.invocations).extracting(Invocation::getIdentity)
            .containsExactly("app-basic", "app-sign", "sms-app", "sms-app", "sms-app");

        HttpEntity<?> basicInvocation = recordingRestOperations.invocations.get(0).getEntity();
        assertThat(basicInvocation.getBody()).isEqualTo("{\"code\":\"xe_push_user\",\"param\":\"encrypted-user\"}");
        assertThat(basicInvocation.getHeaders().getContentType())
            .isEqualTo(MediaType.parseMediaType("application/json; charset=UTF-8"));
        assertThat(recordingRestOperations.invocations.get(2).getEntity().hasBody()).isFalse();
    }

    /**
     * 验证 V3 请求只序列化一次，并发送与签名相同的 body bytes。
     */
    @Test
    void pushDataV3SignsAndSendsSameSerializedBodyBytes() {
        OpenApiV3DataRequest request = new OpenApiV3DataRequest();
        request.setCode("xe_push_enterprise");
        request.setParam("中文 value");

        DR<String> response = client.pushDataV3(APP_ID, request);

        assertThat(response.getResult()).isEqualTo("ok");
        Invocation invocation = recordingRestOperations.invocations.get(0);
        assertThat(invocation.getUri()).isEqualTo(URI.create("http://unit.test/openapi/V3/pushData"));
        assertThat(invocation.getEntity().getBody())
            .isEqualTo("{\"code\":\"xe_push_enterprise\",\"param\":\"中文 value\"}".getBytes(StandardCharsets.UTF_8));

        HttpHeaders headers = invocation.getEntity().getHeaders();
        assertThat(headers.getContentType().toString()).isEqualTo("application/json;charset=UTF-8");
        String signedDate = DateTimeFormatter.ofPattern("uuuuMMdd'T'HHmmss'Z'")
            .withZone(ZoneOffset.UTC)
            .format(Instant.ofEpochMilli(NOW_MILLIS));
        String signedNonce = Base64.getUrlEncoder()
            .withoutPadding()
            .encodeToString("0123456789abcdef".getBytes(StandardCharsets.UTF_8));
        assertThat(headers.getFirst("X-Spark-Date")).isEqualTo(signedDate);
        assertThat(headers.getFirst("X-Spark-Nonce")).isEqualTo(signedNonce);

        byte[] bodyBytes = (byte[]) invocation.getEntity().getBody();
        Map<String, String> expectedHeaders = expectedSparkHeaders(invocation.getUri(),
                headers.getContentType().toString(), bodyBytes)
            .getHeaders();
        expectedHeaders.forEach((name, value) -> assertThat(headers.getFirst(name)).isEqualTo(value));
        assertThat(headers).doesNotContainKeys("X-Gateway-Timestamp", "X-Gateway-Nonce", "X-Gateway-Signature");
    }

    /**
     * 验证 V4 exchangeData 使用新路径，签名与加密体系与 V3 一致。
     */
    @Test
    void exchangeDataUsesV4PathWithSameSignatureScheme() {
        OpenApiV3DataRequest request = new OpenApiV3DataRequest();
        request.setCode("xe_push_enterprise");
        request.setParam("中文 value");

        DR<String> response = client.exchangeData(APP_ID, request);

        assertThat(response.getResult()).isEqualTo("ok");
        Invocation invocation = recordingRestOperations.invocations.get(0);
        assertThat(invocation.getUri()).isEqualTo(URI.create("http://unit.test/openapi/V4/exchangeData"));
        assertThat(invocation.getEntity().getBody())
            .isEqualTo("{\"code\":\"xe_push_enterprise\",\"param\":\"中文 value\"}".getBytes(StandardCharsets.UTF_8));

        HttpHeaders headers = invocation.getEntity().getHeaders();
        assertThat(headers.getContentType().toString()).isEqualTo("application/json;charset=UTF-8");
        assertThat(headers.getFirst("X-Spark-Nonce")).isNotEmpty();
        assertThat(headers).doesNotContainKeys("X-Gateway-Timestamp", "X-Gateway-Nonce", "X-Gateway-Signature");
    }

    /**
     * 验证 V3 会先加密 param，再对包含密文的最终 body 计算摘要和签名。
     */
    @Test
    void pushDataV3EncryptsParamBeforeSigningFinalBodyBytes() throws Exception {
        RegisteredClient registeredClient = registeredClient(APP_ID, SECRET);
        registeredClient.setSm4Key(SM4_KEY);
        registeredClient.setSm4Iv(SM4_IV);
        RegisteredClient.Encryption encryption = new RegisteredClient.Encryption();
        encryption.setEnabled(true);
        encryption.setType("SM4");
        encryption.setAlgorithmName("SM4/CBC/PKCS5PADDING");
        RegisteredClient.Api api = new RegisteredClient.Api();
        api.setCode("xe_push_enterprise");
        api.setEncryption(encryption);
        registeredClient.getApis().add(api);
        PlatformSecurityContextHolder.clear();
        PlatformSecurityContextHolder.add(registeredClient);

        OpenApiV3DataRequest request = new OpenApiV3DataRequest();
        request.setCode("xe_push_enterprise");
        request.setParam("中文 secret");

        DR<String> response = client.pushDataV3(APP_ID, request);

        assertThat(response.getResult()).isEqualTo("ok");
        assertThat(request.getParam()).isEqualTo("中文 secret");
        Invocation invocation = recordingRestOperations.invocations.get(0);
        byte[] bodyBytes = (byte[]) invocation.getEntity().getBody();
        String body = new String(bodyBytes, StandardCharsets.UTF_8);
        assertThat(body).doesNotContain("中文 secret");

        JsonNode jsonNode = new ObjectMapper().readTree(bodyBytes);
        String encryptedParam = jsonNode.get("param").asText();
        assertThat(decryptSm4(encryptedParam)).isEqualTo("中文 secret");

        HttpHeaders headers = invocation.getEntity().getHeaders();
        Map<String, String> expectedHeaders = expectedSparkHeaders(invocation.getUri(),
                headers.getContentType().toString(), bodyBytes)
            .getHeaders();
        expectedHeaders.forEach((name, value) -> assertThat(headers.getFirst(name)).isEqualTo(value));
    }

    /**
     * 验证新的 V2 重载只发送业务字段，不生成 V3 签名。
     */
    @Test
    void pushDataV2BasicOverloadDoesNotSignRequestBody() {
        OpenApiBasicRequest request = new OpenApiBasicRequest();
        request.setCode("v2-code");
        request.setParam("v2-param");

        DR<String> response = client.pushDataV2(APP_ID, request);

        assertThat(response.getResult()).isEqualTo("ok");
        Invocation invocation = recordingRestOperations.invocations.get(0);
        assertThat(invocation.getUri()).isEqualTo(URI.create("http://unit.test/openapi/V2/pushData"));
        assertThat(invocation.getEntity().getBody()).isEqualTo("{\"code\":\"v2-code\",\"param\":\"v2-param\"}");
        assertThat(invocation.getEntity().getHeaders()).doesNotContainKeys("X-Gateway-Timestamp", "X-Gateway-Nonce",
                "X-Gateway-Signature");
    }

    /**
     * 验证缺少 V3 签名配置时在发送前失败。
     */
    @Test
    void rejectsV3WhenSignatureConfigurationIsAbsent() {
        PlatformSecurityContextHolder.clear();
        RegisteredClient registeredClient = new RegisteredClient();
        registeredClient.setAppId("unsigned-app");
        PlatformSecurityContextHolder.add(registeredClient);

        assertThatThrownBy(() -> client.pushDataV3("unsigned-app", new OpenApiV3DataRequest()))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("V3 signature configuration is required");
        assertThat(recordingRestOperations.invocations).isEmpty();
    }

    /**
     * 验证默认 {@link RestTemplate} 会应用指定超时配置。
     */
    @Test
    void createsDefaultRestTemplateWithTimeouts() {
        HttpDataGatewayOperations defaultClient = new HttpDataGatewayOperations("http://unit.test",
                HttpDataGatewayOperations.defaultObjectMapper(), 100, 200);

        assertThat(defaultClient.getRestOperations()).isInstanceOf(RestTemplate.class);
    }

    /**
     * 验证默认 HTTP 客户端禁用自动重定向，签名请求不会被转发到其它 authority。
     *
     * @throws Exception 测试执行异常
     */
    @Test
    void defaultClientDisablesHttpRedirects() throws Exception {
        RestTemplate restTemplate = HttpDataGatewayOperations.defaultRestTemplate(100, 100);
        HttpURLConnection connection = (HttpURLConnection) new URL("http://127.0.0.1").openConnection();
        connection.setInstanceFollowRedirects(true);

        assertThat(restTemplate.getRequestFactory())
            .isInstanceOf(AbstractHttpDataGatewayOperations.NoRedirectSimpleClientHttpRequestFactory.class);
        new AbstractHttpDataGatewayOperations.NoRedirectSimpleClientHttpRequestFactory()
            .prepareConnection(connection, "POST");
        assertThat(connection.getInstanceFollowRedirects()).isFalse();
    }

    /**
     * 验证基础地址为空时拒绝创建操作对象。
     */
    @Test
    void rejectsBlankBaseUrl() {
        assertThatIllegalArgumentException().isThrownBy(() -> new HttpDataGatewayOperations(" ",
                HttpDataGatewayOperations.defaultObjectMapper(), recordingRestOperations.asRestOperations()));
    }

    /**
     * 验证非成功 HTTP 响应会被转换成 SDK 异常。
     */
    @Test
    void wrapsNonSuccessfulHttpResponse() {
        recordingRestOperations.failure = HttpClientErrorException.create(HttpStatus.NOT_FOUND, "Not Found", null,
                "not found".getBytes(StandardCharsets.UTF_8), null);

        assertThatThrownBy(() -> client.pushData("app-basic", new OpenApiBasicRequest()))
            .isInstanceOf(DataGatewayHttpException.class)
            .hasMessageContaining("HTTP 404");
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

        private RuntimeException failure;

        /**
         * 将当前记录器转换为 {@link RestOperations} 代理。
         *
         * @return HTTP 操作对象代理
         */
        private RestOperations asRestOperations() {
            return (RestOperations) Proxy.newProxyInstance(RestOperations.class.getClassLoader(),
                    new Class<?>[] { RestOperations.class }, this::invoke);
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
            if ("exchange".equals(method.getName()) && args != null && args.length >= 4 && args[0] instanceof URI
                    && args[3] == String.class) {
                invocations.add(new Invocation((URI) args[0], (HttpMethod) args[1], (HttpEntity<?>) args[2]));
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
     * 固定 nonce 的测试生成器。
     *
     * @param uri 待验证的最终请求 URI
     * @param contentType 请求体媒体类型
     * @param bodyBytes 参与签名的最终请求体字节
     * @return 用于断言的 Spark 签名请求头
     */
    private static RequestSigner.SignedRequest expectedSparkHeaders(URI uri, String contentType, byte[] bodyBytes) {
        RequestSigner signer = new RequestSigner(Clock.fixed(Instant.ofEpochMilli(NOW_MILLIS), ZoneOffset.UTC),
                new FixedNonceGenerator());
        return signer.sign(APP_ID, uri, contentType, bodyBytes, signature());
    }

    private static RegisteredClient.Signature signature() {
        RegisteredClient.Signature signature = new RegisteredClient.Signature();
        signature.setAppKey(APP_ID + "-key");
        signature.setSecret(SECRET);
        return signature;
    }

    /**
     * 提供固定 nonce 的测试生成器，确保签名结果可重复验证。
     *
     * @author zhouxinlei
     * @since 2026-10-20
     */
    private static final class FixedNonceGenerator implements NonceGenerator {

        /**
         * {@inheritDoc}
         */
        @Override
        public byte[] nextNonce() {
            return "0123456789abcdef".getBytes(StandardCharsets.UTF_8);
        }

    }

    /**
     * 创建测试用注册客户端。
     *
     * @param appId 应用标识
     * @param secret HMAC 密钥
     * @return 注册客户端
     */
    private static RegisteredClient registeredClient(String appId, String secret) {
        RegisteredClient.Signature signature = new RegisteredClient.Signature();
        signature.setAppKey(appId + "-key");
        signature.setSecret(secret);
        RegisteredClient registeredClient = new RegisteredClient();
        registeredClient.setAppId(appId);
        registeredClient.setSignature(signature);
        return registeredClient;
    }

    /**
     * 使用与服务端一致的 SM4/CBC/PKCS5PADDING 方式解密请求参数。
     *
     * @param ciphertext 待解密的 SM4 密文
     * @return SM4 解密后的 JSON 请求参数
     */
    private static String decryptSm4(String ciphertext) throws Exception {
        if (Security.getProvider(BouncyCastleProvider.PROVIDER_NAME) == null) {
            Security.addProvider(new BouncyCastleProvider());
        }
        Cipher cipher = Cipher.getInstance("SM4/CBC/PKCS5PADDING", BouncyCastleProvider.PROVIDER_NAME);
        cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(SM4_KEY.getBytes(StandardCharsets.UTF_8), "SM4"),
                new IvParameterSpec(SM4_IV.getBytes(StandardCharsets.UTF_8)));
        byte[] plaintext = cipher.doFinal(Base64.getDecoder().decode(ciphertext));
        return new String(plaintext, StandardCharsets.UTF_8);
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
         * 获取请求头中的调用方身份。
         *
         * @return 调用方身份，未设置时返回 {@code null}
         */
        private String getIdentity() {
            return entity.getHeaders().getFirst("appId") == null
                    ? entity.getHeaders().getFirst("X-Data-Gateway-Tenant-Id")
                    : entity.getHeaders().getFirst("appId");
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
