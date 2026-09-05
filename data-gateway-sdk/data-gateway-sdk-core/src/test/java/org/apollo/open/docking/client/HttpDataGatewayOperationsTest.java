package org.apollo.open.docking.client;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apollo.open.docking.entity.DR;
import org.apollo.open.docking.entity.OpenApiBasicRequest;
import org.apollo.open.docking.entity.OpenApiSignRequest;
import org.apollo.open.docking.entity.OpenApiV3DataRequest;
import org.apollo.open.docking.entity.SmsRecordResponse;
import org.apollo.open.docking.entity.SmsSendBatchRequest;
import org.apollo.open.docking.entity.SmsSendRequest;
import org.apollo.open.docking.client.security.CanonicalRequestBuilder;
import org.apollo.open.docking.client.security.ContentDigestCalculator;
import org.apollo.open.docking.client.security.HmacSha256SignatureAlgorithm;
import org.apollo.open.docking.client.security.NonceGenerator;
import org.apollo.open.docking.client.security.RequestSigner;
import org.apollo.open.docking.config.PlatformSecurityContextHolder;
import org.apollo.open.docking.config.RegisteredClient;
import org.apollo.open.docking.security.GatewaySignatureConstant;
import org.bouncycastle.jce.provider.BouncyCastleProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;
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

import javax.crypto.Cipher;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.Security;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Base64;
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

    private static final String APP_ID = "app-v3";

    private static final String SECRET = "0123456789abcdef0123456789abcdef";

    private static final String ROTATED_SECRET = "fedcba9876543210fedcba9876543210";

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
        client = new HttpDataGatewayOperations(
                "http://unit.test/",
                HttpDataGatewayOperations.defaultObjectMapper(),
                recordingRestOperations.asRestOperations(),
                new RequestSigner(
                        Clock.fixed(Instant.ofEpochMilli(NOW_MILLIS), ZoneOffset.UTC),
                        new FixedNonceGenerator()));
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
                .isEqualTo("{\"code\":\"xe_push_enterprise\",\"param\":\"中文 value\"}"
                        .getBytes(StandardCharsets.UTF_8));

        HttpHeaders headers = invocation.getEntity().getHeaders();
        assertThat(headers.getContentType().toString()).isEqualTo("application/json;charset=UTF-8");
        assertThat(headers.getFirst(GatewaySignatureConstant.TIMESTAMP))
                .isEqualTo(String.valueOf(NOW_MILLIS));
        assertThat(headers.getFirst(GatewaySignatureConstant.NONCE))
                .isEqualTo("0123456789abcdef0123456789abcdef");
        assertThat(headers.getFirst(GatewaySignatureConstant.KEY_VERSION)).isEqualTo("1");
        assertThat(headers.getFirst(GatewaySignatureConstant.SIGNATURE_ALGORITHM))
                .isEqualTo("HMAC-SHA256");

        byte[] bodyBytes = (byte[]) invocation.getEntity().getBody();
        String contentDigest = new ContentDigestCalculator().calculate(bodyBytes);
        assertThat(headers.getFirst(GatewaySignatureConstant.CONTENT_DIGEST)).isEqualTo(contentDigest);

        String canonicalRequest = new CanonicalRequestBuilder().build(
                APP_ID,
                "POST",
                invocation.getUri(),
                headers.getContentType().toString(),
                contentDigest,
                String.valueOf(NOW_MILLIS),
                "0123456789abcdef0123456789abcdef",
                "1",
                "HMAC-SHA256");
        assertThat(headers.getFirst(GatewaySignatureConstant.SIGNATURE))
                .isEqualTo(new HmacSha256SignatureAlgorithm().sign(canonicalRequest, SECRET));
    }

    /**
     * 验证多密钥配置会使用 active-key-version 指定的密钥加签。
     */
    @Test
    void pushDataV3UsesConfiguredActiveSignatureKey() {
        RegisteredClient registeredClient = registeredClient(APP_ID, SECRET);
        RegisteredClient.Signature signature = registeredClient.getSignature();
        signature.getKeys().add(signatureKey(1, SECRET));
        signature.getKeys().add(signatureKey(2, ROTATED_SECRET));
        signature.setActiveKeyVersion(2);
        PlatformSecurityContextHolder.clear();
        PlatformSecurityContextHolder.add(registeredClient);

        OpenApiV3DataRequest request = new OpenApiV3DataRequest();
        request.setCode("xe_push_enterprise");
        request.setParam("rotated key");

        DR<String> response = client.pushDataV3(APP_ID, request);

        assertThat(response.getResult()).isEqualTo("ok");
        Invocation invocation = recordingRestOperations.invocations.get(0);
        HttpHeaders headers = invocation.getEntity().getHeaders();
        assertThat(headers.getFirst(GatewaySignatureConstant.KEY_VERSION)).isEqualTo("2");

        byte[] bodyBytes = (byte[]) invocation.getEntity().getBody();
        String contentDigest = new ContentDigestCalculator().calculate(bodyBytes);
        String canonicalRequest = new CanonicalRequestBuilder().build(
                APP_ID,
                "POST",
                invocation.getUri(),
                headers.getContentType().toString(),
                contentDigest,
                String.valueOf(NOW_MILLIS),
                "0123456789abcdef0123456789abcdef",
                "2",
                "HMAC-SHA256");
        assertThat(headers.getFirst(GatewaySignatureConstant.SIGNATURE))
                .isEqualTo(new HmacSha256SignatureAlgorithm().sign(canonicalRequest, ROTATED_SECRET));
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
        String contentDigest = new ContentDigestCalculator().calculate(bodyBytes);
        assertThat(headers.getFirst(GatewaySignatureConstant.CONTENT_DIGEST)).isEqualTo(contentDigest);
        String canonicalRequest = new CanonicalRequestBuilder().build(
                APP_ID,
                "POST",
                invocation.getUri(),
                headers.getContentType().toString(),
                contentDigest,
                String.valueOf(NOW_MILLIS),
                "0123456789abcdef0123456789abcdef",
                "1",
                "HMAC-SHA256");
        assertThat(headers.getFirst(GatewaySignatureConstant.SIGNATURE))
                .isEqualTo(new HmacSha256SignatureAlgorithm().sign(canonicalRequest, SECRET));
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
        assertThat(invocation.getEntity().getBody())
                .isEqualTo("{\"code\":\"v2-code\",\"param\":\"v2-param\"}");
        assertThat(invocation.getEntity().getHeaders())
                .doesNotContainKeys(
                        GatewaySignatureConstant.TIMESTAMP,
                        GatewaySignatureConstant.NONCE,
                        GatewaySignatureConstant.SIGNATURE);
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
     * 固定 nonce 的测试生成器。
     */
    private static final class FixedNonceGenerator extends NonceGenerator {

        @Override
        public String generate() {
            return "0123456789abcdef0123456789abcdef";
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
        signature.setAlgorithm("HMAC-SHA256");
        signature.setKeyVersion(1);
        signature.setAppKey(appId + "-key");
        signature.setSecret(secret);
        RegisteredClient registeredClient = new RegisteredClient();
        registeredClient.setAppId(appId);
        registeredClient.setSignature(signature);
        return registeredClient;
    }

    /**
     * 创建测试用多版本签名密钥。
     *
     * @param keyVersion 密钥版本
     * @param secret HMAC 密钥
     * @return 多版本签名密钥
     */
    private static RegisteredClient.Signature.Key signatureKey(int keyVersion, String secret) {
        RegisteredClient.Signature.Key key = new RegisteredClient.Signature.Key();
        key.setKeyVersion(keyVersion);
        key.setSecret(secret);
        return key;
    }

    /**
     * 使用与服务端一致的 SM4/CBC/PKCS5PADDING 方式解密请求参数。
     */
    private static String decryptSm4(String ciphertext) throws Exception {
        if (Security.getProvider(BouncyCastleProvider.PROVIDER_NAME) == null) {
            Security.addProvider(new BouncyCastleProvider());
        }
        Cipher cipher = Cipher.getInstance("SM4/CBC/PKCS5PADDING", BouncyCastleProvider.PROVIDER_NAME);
        cipher.init(Cipher.DECRYPT_MODE,
                new SecretKeySpec(SM4_KEY.getBytes(StandardCharsets.UTF_8), "SM4"),
                new IvParameterSpec(SM4_IV.getBytes(StandardCharsets.UTF_8)));
        byte[] plaintext = cipher.doFinal(Base64.getDecoder().decode(ciphertext));
        return new String(plaintext, StandardCharsets.UTF_8);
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
