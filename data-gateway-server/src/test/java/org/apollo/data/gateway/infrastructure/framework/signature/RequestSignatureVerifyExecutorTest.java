package org.apollo.data.gateway.infrastructure.framework.signature;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.List;

import com.github.sparkzxl.signature.core.ByteArraySigningKeyProvider;
import com.github.sparkzxl.signature.core.CompositeSignatureCredentialResolver;
import com.github.sparkzxl.signature.core.CredentialVersionState;
import com.github.sparkzxl.signature.core.HeaderField;
import com.github.sparkzxl.signature.core.NonceGenerator;
import com.github.sparkzxl.signature.core.NonceStore;
import com.github.sparkzxl.signature.core.RequestSigner;
import com.github.sparkzxl.signature.core.SignRequest;
import com.github.sparkzxl.signature.core.SignatureCredentialDescriptor;
import com.github.sparkzxl.signature.core.SignatureCredentialSnapshot;
import com.github.sparkzxl.signature.core.SignatureCredentialSource;
import com.github.sparkzxl.signature.core.SignatureHeaderNames;
import com.github.sparkzxl.signature.core.SignatureProfile;
import com.github.sparkzxl.signature.core.SignatureResult;
import org.apollo.data.gateway.infrastructure.framework.entity.ApplicationAPIData;
import org.apollo.data.gateway.infrastructure.framework.entity.RequestDataParam;
import org.apollo.data.gateway.infrastructure.framework.web.DefaultServerApiDataExchange;
import org.apollo.gateway.common.constant.GatewaySignatureConstant;
import org.apollo.gateway.common.entity.ApplicationData;
import org.apollo.gateway.common.exception.DataGatewaySignatureException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * V3 验签适配器测试，覆盖身份绑定、签名错误与防重放失败。
 *
 * @author zhouxinlei
 * @since 2026-10-20
 */
class RequestSignatureVerifyExecutorTest {

    private static final String APP_ID = "external-app";

    private static final String APP_KEY = "external-app-key";

    private static final String SECRET = "0123456789abcdef0123456789abcdef";

    private static final URI REQUEST_URI = URI.create("https://example.com/openapi/V3/exchangeData?z=2&a=1");

    private final NonceStore nonceStore = mock(NonceStore.class);

    private final SignatureMetricsService signatureMetricsService = mock(SignatureMetricsService.class);

    private RequestSignatureVerifyExecutor executor;

    @BeforeEach
    void setUp() {
        executor = executor(Clock.systemUTC(), compositeResolver());
    }

    @Test
    void validSignaturePassesAndClaimsNonceAfterVerification() {
        when(nonceStore.claim(anyString(), anyLong())).thenReturn(true);

        executor.verify(
                exchange(APP_ID, body(), sign(body(), APP_ID)),
                applicationApiData());

        verify(nonceStore).claim(anyString(), anyLong());
        verify(signatureMetricsService).stopVerifyTimer(null, "success");
    }

    @Test
    void replayedSignatureFailsAfterFirstAtomicClaim() {
        when(nonceStore.claim(anyString(), anyLong())).thenReturn(true, false);
        DefaultServerApiDataExchange exchange =
                exchange(APP_ID, body(), sign(body(), APP_ID));

        executor.verify(exchange, applicationApiData());
        assertThatThrownBy(() -> executor.verify(exchange, applicationApiData()))
                .isInstanceOf(DataGatewaySignatureException.class)
                .extracting("signatureErrorCode")
                .isEqualTo(DataGatewaySignatureException.ErrorCode.SIGNATURE_REPLAYED);
        verify(signatureMetricsService).stopVerifyTimer(null, "failed");
        verify(signatureMetricsService)
                .recordFailure(DataGatewaySignatureException.ErrorCode.SIGNATURE_REPLAYED);
    }

    @Test
    void modifiedBodyFailsBeforeNonceClaim() {
        DefaultServerApiDataExchange exchange = exchange(APP_ID, body() + " ", sign(body(), APP_ID));

        assertThatThrownBy(() -> executor.verify(exchange, applicationApiData()))
            .isInstanceOf(DataGatewaySignatureException.class)
            .extracting("signatureErrorCode")
            .isEqualTo(DataGatewaySignatureException.ErrorCode.BODY_DIGEST_INVALID);
        verifyNoInteractions(nonceStore);
    }

    @Test
    void nonceStoreFailureFailsClosedAsServiceUnavailable() {
        when(nonceStore.claim(anyString(), anyLong()))
                .thenThrow(new IllegalStateException("redis unavailable"));

        assertThatThrownBy(() -> executor.verify(
                        exchange(APP_ID, body(), sign(body(), APP_ID)),
                        applicationApiData()))
                .isInstanceOf(DataGatewaySignatureException.class)
                .extracting("signatureErrorCode")
                .isEqualTo(DataGatewaySignatureException.ErrorCode.SERVICE_UNAVAILABLE);
        verify(nonceStore).claim(anyString(), anyLong());
    }

    @Test
    void expiredSignedRequestFailsBeforeSignatureAndNonceChecks() {
        Instant signedAt = Instant.parse("2026-01-01T00:00:00Z");
        RequestSignatureVerifyExecutor laterExecutor = executorWithResolver(
                Clock.fixed(signedAt.plus(Duration.ofMinutes(10)), ZoneOffset.UTC));
        DefaultServerApiDataExchange exchange = exchange(APP_ID, body(),
                sign(body(), APP_ID, Clock.fixed(signedAt, ZoneOffset.UTC)));

        assertThatThrownBy(() -> laterExecutor.verify(exchange, applicationApiData()))
            .isInstanceOf(DataGatewaySignatureException.class)
            .extracting("signatureErrorCode")
            .isEqualTo(DataGatewaySignatureException.ErrorCode.SIGNATURE_EXPIRED);
        verifyNoInteractions(nonceStore);
    }

    @Test
    void signedAppIdMismatchFailsAuthorizationAfterValidSignature() {
        when(nonceStore.claim(anyString(), anyLong())).thenReturn(true);

        assertThatThrownBy(() -> executor.verify(
						exchange("other-app", body(), sign(body(), "other-app")),
                        applicationApiData()))
                .isInstanceOf(DataGatewaySignatureException.class)
                .extracting("signatureErrorCode")
                .isEqualTo(DataGatewaySignatureException.ErrorCode.SIGNATURE_INVALID);
        verify(nonceStore).claim(anyString(), anyLong());
    }

    @Test
    void missingSignedAppIdFailsBeforeSignatureAndNonceChecks() {
        DefaultServerApiDataExchange exchange = exchange(List.of(), APP_ID, body(), sign(body(), APP_ID));

        assertThatThrownBy(() -> executor.verify(exchange, applicationApiData()))
            .isInstanceOf(DataGatewaySignatureException.class)
            .extracting("signatureErrorCode")
            .isEqualTo(DataGatewaySignatureException.ErrorCode.SIGNATURE_INVALID);
        verifyNoInteractions(nonceStore);
    }

    @Test
    void duplicateSignedAppIdFailsBeforeSignatureAndNonceChecks() {
        DefaultServerApiDataExchange exchange = exchange(List.of(APP_ID, APP_ID), APP_ID, body(), sign(body(), APP_ID));

        assertThatThrownBy(() -> executor.verify(exchange, applicationApiData()))
            .isInstanceOf(DataGatewaySignatureException.class)
            .extracting("signatureErrorCode")
            .isEqualTo(DataGatewaySignatureException.ErrorCode.SIGNATURE_INVALID);
        verifyNoInteractions(nonceStore);
    }

    @Test
    void missingApplicationConfigurationFailsClosed() {
        ApplicationAPIData missing = new ApplicationAPIData();

        assertThatThrownBy(() -> executor.verify(exchange(APP_ID, body(), sign(body(), APP_ID)), missing))
            .isInstanceOf(DataGatewaySignatureException.class)
            .extracting("signatureErrorCode")
            .isEqualTo(DataGatewaySignatureException.ErrorCode.KEY_INVALID);
        verifyNoInteractions(nonceStore);
    }

    @Test
    void invalidCurrentSigningConfigurationFailsClosed() {
        ApplicationData invalid = applicationData().setAppSecret("short-secret");
        ApplicationAPIData applicationApiData = new ApplicationAPIData();
        applicationApiData.setApplicationData(invalid);

        assertThatThrownBy(() -> executor.verify(exchange(APP_ID, body(), sign(body(), APP_ID)), applicationApiData))
            .isInstanceOf(DataGatewaySignatureException.class)
            .extracting("signatureErrorCode")
            .isEqualTo(DataGatewaySignatureException.ErrorCode.KEY_INVALID);
        verifyNoInteractions(nonceStore);
    }

    private RequestSignatureVerifyExecutor executor(Clock clock,
            CompositeSignatureCredentialResolver credentials) {
        SignatureProperties properties = new SignatureProperties();
        properties.setTimestampSkew(Duration.ofMinutes(5));
        properties.setNonceTtl(Duration.ofMinutes(10));
        return new RequestSignatureVerifyExecutor(nonceStore, clock, properties,
                signatureMetricsService, credentials,
                // T3 骨架:关闭态重验支撑(isEnabled=false → 失败直接抛原异常,行为与现状一致)
                new org.apollo.data.gateway.infrastructure.framework.cache.CredentialReverifySupport(
                        new org.apollo.data.gateway.infrastructure.framework.cache.SignatureCredentialCache(
                                new org.apollo.data.gateway.infrastructure.framework.cache.GatewayPerformanceProperties())));
    }

    private RequestSignatureVerifyExecutor executorWithResolver(Clock clock) {
        return executor(clock, compositeResolver());
    }

    private CompositeSignatureCredentialResolver compositeResolver() {
        return new CompositeSignatureCredentialResolver(List.of(new StaticCredentialSource()));
    }

    private static final class StaticCredentialSource implements SignatureCredentialSource {
        @Override
        public int priority() {
            return 0;
        }

        @Override
        public SignatureCredentialSnapshot resolve(String accessKeyId, String keyVersion) {
            if (!APP_KEY.equals(accessKeyId) || !"1".equals(keyVersion)) {
                return null;
            }
            SignatureCredentialDescriptor descriptor = new SignatureCredentialDescriptor(
                    APP_KEY, APP_ID, "1", true,
                    Instant.EPOCH, Instant.ofEpochSecond(253402300799L), 0,
                    "TEST", SignatureProfile.SCHEME, CredentialVersionState.ACTIVE);
            return new SignatureCredentialSnapshot(descriptor,
                    new com.github.sparkzxl.signature.core.SignatureSecretMaterial(
                            SECRET.getBytes(StandardCharsets.UTF_8)));
        }
    }

    private SignatureResult sign(String body, String appId) {
        return sign(body, appId, Clock.systemUTC());
    }

    private SignatureResult sign(String body, String appId, Clock clock) {
        NonceGenerator nonceGenerator = new NonceGenerator() {
            /**
             * {@inheritDoc}
             */
            @Override
            public byte[] nextNonce() {
                return "0123456789abcdef".getBytes(StandardCharsets.UTF_8);
            }
        };
        try (ByteArraySigningKeyProvider signingKeys = new ByteArraySigningKeyProvider(APP_KEY,
                SECRET.getBytes(StandardCharsets.UTF_8))) {
            return new RequestSigner(profile(), signingKeys, clock, nonceGenerator).sign(signRequest(body, appId));
        }
    }

    private SignRequest signRequest(String body, String appId) {
        return new SignRequest("POST", REQUEST_URI,
                Arrays.asList(new HeaderField("Host", REQUEST_URI.getRawAuthority()),
                        new HeaderField("Content-Type", MediaType.APPLICATION_JSON_VALUE),
                        new HeaderField("appId", appId)),
                body.getBytes(StandardCharsets.UTF_8));
    }

    private DefaultServerApiDataExchange exchange(String appId, String body, SignatureResult signatureResult) {
        return exchange(List.of(appId), appId, body, signatureResult);
    }

    private DefaultServerApiDataExchange exchange(List<String> requestAppIds, String configuredAppId, String body,
            SignatureResult signatureResult) {
        MockServerHttpRequest.BaseBuilder<?> request = MockServerHttpRequest.post(REQUEST_URI.toString())
            .header("Host", REQUEST_URI.getRawAuthority())
            .contentType(MediaType.APPLICATION_JSON);
        requestAppIds.forEach(requestAppId -> request.header(GatewaySignatureConstant.APP_ID_HEADER, requestAppId));
        for (HeaderField field : signatureResult.getHeadersToApply()) {
            request.header(field.getName(), field.getValue());
        }
        DefaultServerApiDataExchange exchange = new DefaultServerApiDataExchange(
                new RequestDataParam().setAppId(configuredAppId), request.build(), null);
        exchange.getAttributes()
            .put(GatewaySignatureConstant.GATEWAY_RAW_REQUEST_BODY, body.getBytes(StandardCharsets.UTF_8));
        return exchange;
    }

    private SignatureProfile profile() {
        return new SignatureProfile(new SignatureHeaderNames("X-Spark-Authorization", "X-Spark-"), "spark",
                "data-gateway");
    }

    private ApplicationAPIData applicationApiData() {
        ApplicationAPIData applicationApiData = new ApplicationAPIData();
        applicationApiData.setApplicationData(applicationData());
        return applicationApiData;
    }

    private ApplicationData applicationData() {
        return new ApplicationData().setAppId(APP_ID)
            .setSignType("STANDARD_SIGNATURE")
            .setSignAlgorithm(GatewaySignatureConstant.SPARK1_HMAC_SHA256_ALGORITHM)
            .setAppKey(APP_KEY)
            .setAppSecret(SECRET)
            .setKeyVersion(1);
    }

    private String body() {
        return "{\"code\":\"code\",\"param\":\"中文 value\"}";
    }

}
