package org.apollo.data.gateway.infrastructure.framework.filter;

import java.io.IOException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Collections;
import java.util.List;
import java.util.TreeMap;
import java.util.concurrent.atomic.AtomicBoolean;

import com.github.sparkzxl.signature.core.NonceGenerator;
import com.github.sparkzxl.signature.core.NonceStore;
import com.github.sparkzxl.signature.core.CompositeSignatureCredentialResolver;
import com.github.sparkzxl.signature.core.CredentialVersionState;
import com.github.sparkzxl.signature.core.SignatureCredentialDescriptor;
import com.github.sparkzxl.signature.core.SignatureCredentialSnapshot;
import com.github.sparkzxl.signature.core.SignatureCredentialSource;
import com.github.sparkzxl.signature.core.SignatureProfile;
import com.github.sparkzxl.signature.core.SignatureSecretMaterial;
import jakarta.servlet.ServletException;
import org.apollo.data.gateway.client.HttpDataSmsOperations;
import org.apollo.data.gateway.client.security.RequestSigner;
import org.apollo.data.gateway.config.PlatformSecurityContextHolder;
import org.apollo.data.gateway.config.RegisteredTenant;
import org.apollo.data.gateway.domain.repository.system.TenantSignatureRepository;
import org.apollo.data.gateway.entity.DR;
import org.apollo.data.gateway.entity.SmsSendRequest;
import org.apollo.data.gateway.infrastructure.framework.signature.RequestSignatureVerifyExecutor;
import org.apollo.data.gateway.infrastructure.framework.signature.SignatureMetricsService;
import org.apollo.data.gateway.infrastructure.framework.signature.SignatureProperties;
import org.apollo.data.gateway.infrastructure.entity.system.TenantSignature;
import org.apollo.gateway.common.constant.GatewaySignatureConstant;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.client.RestOperations;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * SDK 签名请求与网关验签链路的契约测试。
 *
 * <p>使用 SDK 实际发出的 URI、Header 和 body bytes，经 body 缓存和短信验签过滤器后交给生产验签执行器。</p>
 *
 * @author zhouxinlei
 * @since 2026-10-20
 */
class SmsSignatureContractTest {

    private static final String TENANT_ID = "sms-contract-tenant";

    private static final String ACCESS_KEY_ID = "sms-contract-key";

    private static final String SECRET = "0123456789abcdef0123456789abcdef";

    private static final Instant NOW = Instant.parse("2026-10-20T01:02:03Z");

    private static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);

    private final TenantSignatureRepository tenantSignatureRepository = mock(TenantSignatureRepository.class);

    private final NonceStore nonceStore = mock(NonceStore.class);

    private final RecordingRestOperations restOperations = new RecordingRestOperations();

    private final HttpDataSmsOperations operations = new HttpDataSmsOperations("http://sms.contract.test:8080",
            HttpDataSmsOperations.defaultObjectMapper(), restOperations.asRestOperations(), fixedRequestSigner());

    /**
     * 登记与网关验签配置一致的租户签名凭据。
     */
    @BeforeAll
    static void registerSignedTenant() {
        RegisteredTenant tenant = new RegisteredTenant();
        tenant.setTenantId(TENANT_ID);
        tenant.setSignature(signatureConfig());
        PlatformSecurityContextHolder.clear();
        PlatformSecurityContextHolder.addTenant(tenant);
    }

    /**
     * 清理共享签名上下文。
     */
    @AfterAll
    static void clearSignedTenant() {
        PlatformSecurityContextHolder.clear();
    }

    /**
     * 验证 SDK 签名的 GET 请求可通过网关原始 body 缓存和验签过滤器。
     */
    @Test
    void verifiesSdkSignedGetVerificationCodeRequest() throws Exception {
        DR<String> response = operations.sendVerificationCode(TENANT_ID, "13800138000", "REGISTER");

        assertThat(response.getCode()).isEqualTo(200);
        verifySdkRequestPassesGateway(restOperations.invocations.get(0), new byte[0]);
    }

    /**
     * 验证 SDK 签名的 POST 请求使用同一份 body bytes，并通过网关完整验签链路。
     */
    @Test
    void verifiesSdkSignedPostSendMessageRequest() throws Exception {
        SmsSendRequest request = new SmsSendRequest();
        request.setRequestId("contract-request");
        request.setPhones(Collections.singleton("13800138000"));
        request.setSmsTemplate("REGISTER");
        TreeMap<String, Object> templateParams = new TreeMap<>();
        templateParams.put("code", "123456");
        request.setTemplateParams(templateParams);

        DR<?> response = operations.sendMessage(TENANT_ID, request);

        assertThat(response.getCode()).isEqualTo(200);
        verifySdkRequestPassesGateway(restOperations.invocations.get(0),
                (byte[]) restOperations.invocations.get(0).entity.getBody());
    }

    private void verifySdkRequestPassesGateway(Invocation invocation, byte[] expectedBodyBytes)
            throws IOException, ServletException {
        when(tenantSignatureRepository.getByTenantId(TENANT_ID)).thenReturn(tenantSignature());
        when(nonceStore.claim(anyString(), anyLong())).thenReturn(true);

        SignatureProperties properties = new SignatureProperties();
        RequestSignatureVerifyExecutor executor = new RequestSignatureVerifyExecutor(nonceStore, CLOCK,
                properties, new SignatureMetricsService(null), credentialResolver(),
                org.mockito.Mockito.mock(org.apollo.data.gateway.infrastructure.framework.cache.CredentialReverifySupport.class));
        SmsRequestSignatureVerifyFilter smsFilter = new SmsRequestSignatureVerifyFilter(tenantSignatureRepository,
                executor);
        CachingRequestBodyFilter cachingFilter = new CachingRequestBodyFilter(properties,
                new SignatureMetricsService(null));

        MockHttpServletRequest servletRequest = servletRequest(invocation, expectedBodyBytes);
        AtomicBoolean controllerReached = new AtomicBoolean(false);

        cachingFilter.doFilter(servletRequest, new MockHttpServletResponse(), (cachedRequest, cachedResponse) ->
                smsFilter.doFilter(cachedRequest, cachedResponse, (finalRequest, finalResponse) -> {
                    controllerReached.set(true);
                    assertThat(finalRequest.getAttribute(GatewaySignatureConstant.GATEWAY_RAW_REQUEST_BODY))
                        .isEqualTo(expectedBodyBytes);
                }));

        assertThat(controllerReached).isTrue();
        verify(nonceStore).claim(anyString(), anyLong());
    }

    private MockHttpServletRequest servletRequest(Invocation invocation, byte[] bodyBytes) {
        URI uri = invocation.uri();
        MockHttpServletRequest request = new MockHttpServletRequest(invocation.method().name(), uri.getRawPath());
        request.setScheme(uri.getScheme());
        request.setServerName(uri.getHost());
        request.setServerPort(uri.getPort());
        request.setRequestURI(uri.getRawPath());
        request.setServletPath(uri.getRawPath());
        request.setQueryString(uri.getRawQuery());
        request.setContent(bodyBytes);
        request.addHeader("Host", uri.getRawAuthority());
        invocation.entity().getHeaders().forEach((headerName, headerValues) ->
                headerValues.forEach(headerValue -> request.addHeader(headerName, headerValue)));
        return request;
    }

    private static RequestSigner fixedRequestSigner() {
        NonceGenerator nonceGenerator = () -> "0123456789abcdef".getBytes(StandardCharsets.UTF_8);
        return new RequestSigner(CLOCK, nonceGenerator);
    }

    private static RegisteredTenant.Signature signatureConfig() {
        RegisteredTenant.Signature signature = new RegisteredTenant.Signature();
        signature.setAlgorithm(GatewaySignatureConstant.SPARK1_HMAC_SHA256_ALGORITHM);
        signature.setAppKey(ACCESS_KEY_ID);
        signature.setSecret(SECRET);
        return signature;
    }

    private TenantSignature tenantSignature() {
        return new TenantSignature()
            .setTenantId(TENANT_ID)
            .setAccessKeyId(ACCESS_KEY_ID)
            .setAccessKeySecret(SECRET)
            .setSignAlgorithm(GatewaySignatureConstant.SPARK1_HMAC_SHA256_ALGORITHM)
            .setKeyVersion(1)
            .setStatus(true)
            .setIsDelete(false);
    }

    private static CompositeSignatureCredentialResolver credentialResolver() {
        return new CompositeSignatureCredentialResolver(
                Collections.singletonList(new TenantCredentialSource()));
    }

    private static final class TenantCredentialSource implements SignatureCredentialSource {
        @Override
        public int priority() {
            return 0;
        }

        @Override
        public SignatureCredentialSnapshot resolve(String accessKeyId, String keyVersion) {
            if (!ACCESS_KEY_ID.equals(accessKeyId) || !"1".equals(keyVersion)) {
                return null;
            }
            return new SignatureCredentialSnapshot(
                    new SignatureCredentialDescriptor(
                            ACCESS_KEY_ID, TENANT_ID, "1", true, Instant.EPOCH,
                            Instant.ofEpochSecond(253402300799L), 0, "TEST",
                            SignatureProfile.SCHEME, CredentialVersionState.ACTIVE),
                    new SignatureSecretMaterial(SECRET.getBytes(StandardCharsets.UTF_8)));
        }
    }

    /**
     * 捕获 RestOperations 请求的测试替身。
     */
    private static final class RecordingRestOperations {

        private final List<Invocation> invocations = new java.util.ArrayList<>();

        private RestOperations asRestOperations() {
            return (RestOperations) Proxy.newProxyInstance(RestOperations.class.getClassLoader(),
                    new Class<?>[] { RestOperations.class }, this::invoke);
        }

        private Object invoke(Object proxy, Method method, Object[] args) {
            if ("exchange".equals(method.getName()) && args != null && args.length >= 4
                    && args[0] instanceof URI requestUri && args[1] instanceof HttpMethod requestMethod
                    && args[2] instanceof HttpEntity<?> entity) {
                invocations.add(new Invocation(requestUri, requestMethod, entity));
                return ResponseEntity.ok("{\"code\":200,\"message\":\"ok\",\"success\":true,\"result\":null}");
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

    private record Invocation(URI uri, HttpMethod method, HttpEntity<?> entity) {
    }

}
