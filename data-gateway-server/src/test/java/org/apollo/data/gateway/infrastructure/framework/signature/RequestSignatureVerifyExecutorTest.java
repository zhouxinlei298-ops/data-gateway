package org.apollo.data.gateway.infrastructure.framework.signature;

import org.apollo.data.gateway.infrastructure.framework.entity.ApplicationAPIData;
import org.apollo.data.gateway.infrastructure.framework.entity.RequestDataParam;
import org.apollo.data.gateway.infrastructure.framework.web.DefaultServerApiDataExchange;
import org.apollo.data.gateway.domain.repository.application.ApplicationSignatureKeyRepository;
import org.apollo.data.gateway.infrastructure.entity.application.ApplicationSignatureKey;
import org.apollo.data.gateway.infrastructure.framework.signature.SignatureKeyStatus;
import org.apollo.gateway.common.constant.GatewaySignatureConstant;
import org.apollo.gateway.common.entity.ApplicationData;
import org.apollo.gateway.common.exception.DataGatewaySignatureException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class RequestSignatureVerifyExecutorTest {

    private static final String APP_ID = "external-app";
    private static final String SECRET = "0123456789abcdef0123456789abcdef";
    private static final long NOW_MILLIS = 1_789_000_000_000L;

    private final NonceStore nonceStore = mock(NonceStore.class);
    private final ApplicationSignatureKeyRepository signatureKeyRepository =
            mock(ApplicationSignatureKeyRepository.class);
    private final SignatureMetricsService signatureMetricsService = mock(SignatureMetricsService.class);
    private final CanonicalRequestBuilder canonicalRequestBuilder = new CanonicalRequestBuilder();
    private final ContentDigestCalculator contentDigestCalculator = new ContentDigestCalculator();
    private RequestSignatureVerifyExecutor executor;

    @BeforeEach
    void setUp() {
        SignatureProperties properties = new SignatureProperties();
        properties.setTimestampSkew(Duration.ofMinutes(5));
        properties.setNonceTtl(Duration.ofMinutes(10));
        executor = new RequestSignatureVerifyExecutor(
                new SignatureAlgorithmFactory(List.of(new HmacSha256SignatureAlgorithm())),
                canonicalRequestBuilder,
                contentDigestCalculator,
                nonceStore,
                Clock.fixed(Instant.ofEpochMilli(NOW_MILLIS), ZoneOffset.UTC),
                properties,
                signatureKeyRepository,
                signatureMetricsService);
    }

    @Test
    void validSignaturePassesAndWritesNonceAfterVerification() throws Exception {
        SignedRequest signedRequest = signedRequest(APP_ID, NOW_MILLIS, body());
        when(signatureKeyRepository.findVerifiableKey(eq(APP_ID), eq(1), any(LocalDateTime.class)))
                .thenReturn(signatureKey(1, SignatureKeyStatus.ACTIVE, SECRET));
        when(nonceStore.tryAcquire(APP_ID, signedRequest.nonce(), Duration.ofMinutes(10))).thenReturn(true);

        executor.verify(signedRequest.exchange(), applicationApiData());

        verify(nonceStore).tryAcquire(APP_ID, signedRequest.nonce(), Duration.ofMinutes(10));
        verify(signatureMetricsService).stopVerifyTimer(null, "success");
        verify(signatureMetricsService).stopDigestTimer(null, "success");
        verify(signatureMetricsService).stopSignatureTimer(null, "success");
        verify(signatureMetricsService).stopNonceTimer(null, "acquired");

        assertThat(new String(signedRequest.exchange()
                .getRequiredAttribute(GatewaySignatureConstant.GATEWAY_RAW_REQUEST_BODY), StandardCharsets.UTF_8))
                .isEqualTo(body());
    }

    @Test
    void modifiedBodyFailsBeforeNonceWrite() throws Exception {
        SignedRequest signedRequest = signedRequest(APP_ID, NOW_MILLIS, body());
        signedRequest.exchange().getAttributes().put(
                GatewaySignatureConstant.GATEWAY_RAW_REQUEST_BODY,
                (body() + " ").getBytes(StandardCharsets.UTF_8));

        assertThatThrownBy(() -> executor.verify(signedRequest.exchange(), applicationApiData()))
                .isInstanceOf(DataGatewaySignatureException.class)
                .extracting("signatureErrorCode")
                .isEqualTo(DataGatewaySignatureException.ErrorCode.BODY_DIGEST_INVALID);
        verify(signatureMetricsService).stopDigestTimer(null, "mismatch");
        verify(signatureMetricsService).stopVerifyTimer(null, "failed");
        verify(signatureMetricsService).recordFailure(DataGatewaySignatureException.ErrorCode.BODY_DIGEST_INVALID);
        verifyNoInteractions(nonceStore);
    }

    @Test
    void modifiedAppIdFailsSignatureVerificationBeforeNonceWrite() throws Exception {
        SignedRequest signedRequest = signedRequest("other-app", NOW_MILLIS, body());
        when(signatureKeyRepository.findVerifiableKey(eq(APP_ID), eq(1), any(LocalDateTime.class)))
                .thenReturn(signatureKey(1, SignatureKeyStatus.ACTIVE, SECRET));
        RequestDataParam requestDataParam = signedRequest.exchange().getRequestDataParam();
        assertThat(requestDataParam.getAppId()).isEqualTo(APP_ID);

        assertThatThrownBy(() -> executor.verify(signedRequest.exchange(), applicationApiData()))
                .isInstanceOf(DataGatewaySignatureException.class)
                .extracting("signatureErrorCode")
                .isEqualTo(DataGatewaySignatureException.ErrorCode.SIGNATURE_INVALID);
        verifyNoInteractions(nonceStore);
    }

    @Test
    void expiredTimestampFailsBeforeNonceWrite() throws Exception {
        SignedRequest signedRequest = signedRequest(
                APP_ID, NOW_MILLIS - Duration.ofMinutes(6).toMillis(), body());

        assertThatThrownBy(() -> executor.verify(signedRequest.exchange(), applicationApiData()))
                .isInstanceOf(DataGatewaySignatureException.class)
                .extracting("signatureErrorCode")
                .isEqualTo(DataGatewaySignatureException.ErrorCode.SIGNATURE_EXPIRED);
        verifyNoInteractions(nonceStore);
    }

    @Test
    void replayedNonceIsRejectedAfterSignatureVerification() throws Exception {
        SignedRequest signedRequest = signedRequest(APP_ID, NOW_MILLIS, body());
        when(signatureKeyRepository.findVerifiableKey(eq(APP_ID), eq(1), any(LocalDateTime.class)))
                .thenReturn(signatureKey(1, SignatureKeyStatus.ACTIVE, SECRET));
        when(nonceStore.tryAcquire(APP_ID, signedRequest.nonce(), Duration.ofMinutes(10))).thenReturn(false);

        assertThatThrownBy(() -> executor.verify(signedRequest.exchange(), applicationApiData()))
                .isInstanceOf(DataGatewaySignatureException.class)
                .extracting("signatureErrorCode")
                .isEqualTo(DataGatewaySignatureException.ErrorCode.SIGNATURE_REPLAYED);
    }

    /**
     * 验证轮换窗口内旧版本密钥仍可验签。
     */
    @Test
    void rotatingKeyRemainsValidDuringOverlapWindow() throws Exception {
        String rotatingSecret = "rotating-secret-0123456789abcdef";
        SignedRequest signedRequest = signedRequest(APP_ID, NOW_MILLIS, body(), 2, rotatingSecret);
        when(signatureKeyRepository.findVerifiableKey(eq(APP_ID), eq(2), any(LocalDateTime.class)))
                .thenReturn(signatureKey(2, SignatureKeyStatus.ROTATING, rotatingSecret));
        when(nonceStore.tryAcquire(eq(APP_ID), eq(signedRequest.nonce()), eq(Duration.ofMinutes(10))))
                .thenReturn(true);

        executor.verify(signedRequest.exchange(), applicationApiData());

        verify(nonceStore).tryAcquire(APP_ID, signedRequest.nonce(), Duration.ofMinutes(10));
    }

    /**
     * 验证已撤销或已过期的版本不会被运行时接受。
     */
    @Test
    void revokedOrExpiredKeyFailsClosed() throws Exception {
        SignedRequest signedRequest = signedRequest(APP_ID, NOW_MILLIS, body());
        when(signatureKeyRepository.findVerifiableKey(eq(APP_ID), eq(1), any(LocalDateTime.class)))
                .thenReturn(null);

        assertThatThrownBy(() -> executor.verify(signedRequest.exchange(), applicationApiData()))
                .isInstanceOf(DataGatewaySignatureException.class)
                .extracting("signatureErrorCode")
                .isEqualTo(DataGatewaySignatureException.ErrorCode.KEY_INVALID);
        verifyNoInteractions(nonceStore);
    }

    @Test
    void missingHeadersFailClosed() {
        DefaultServerApiDataExchange exchange = new DefaultServerApiDataExchange(
                new RequestDataParam().setAppId(APP_ID),
                MockServerHttpRequest.post("https://example.com/openapi/V3/pushData").build(),
                null);
        exchange.getAttributes().put(GatewaySignatureConstant.GATEWAY_RAW_REQUEST_BODY, body().getBytes(StandardCharsets.UTF_8));

        assertThatThrownBy(() -> executor.verify(exchange, applicationApiData()))
                .isInstanceOf(DataGatewaySignatureException.class)
                .extracting("signatureErrorCode")
                .isEqualTo(DataGatewaySignatureException.ErrorCode.SIGNATURE_MISSING);
        verifyNoInteractions(nonceStore);
    }

    @Test
    void absentServerConfigurationKeepsCompatibilityForUnsignedApplications() {
        ApplicationData applicationData = new ApplicationData();
        applicationData.setAppId(APP_ID);
        ApplicationAPIData applicationApiData = new ApplicationAPIData();
        applicationApiData.setApplicationData(applicationData);
        DefaultServerApiDataExchange exchange = new DefaultServerApiDataExchange(
                new RequestDataParam().setAppId(APP_ID),
                MockServerHttpRequest.post("https://example.com/openapi/V3/pushData").build(),
                null);

        executor.verify(exchange, applicationApiData);

        verifyNoInteractions(nonceStore);
    }

    @Test
    void incompleteServerConfigurationFailsClosed() {
        ApplicationData applicationData = applicationData();
        applicationData.setSignAlgorithm(" ");
        ApplicationAPIData applicationApiData = new ApplicationAPIData();
        applicationApiData.setApplicationData(applicationData);

        assertThatThrownBy(() -> executor.verify(new DefaultServerApiDataExchange(
                new RequestDataParam().setAppId(APP_ID), null, null), applicationApiData))
                .isInstanceOf(DataGatewaySignatureException.class)
                .extracting("signatureErrorCode")
                .isEqualTo(DataGatewaySignatureException.ErrorCode.KEY_INVALID);
    }

    private SignedRequest signedRequest(String signedAppId, long timestamp, String body) throws Exception {
        return signedRequest(signedAppId, timestamp, body, 1, SECRET);
    }

    private SignedRequest signedRequest(String signedAppId,
                                        long timestamp,
                                        String body,
                                        int keyVersion,
                                        String secret) throws Exception {
        byte[] bodyBytes = body.getBytes(StandardCharsets.UTF_8);
        String nonce = "0123456789abcdef0123456789abcdef";
        String keyVersionValue = String.valueOf(keyVersion);
        String algorithm = "HMAC-SHA256";
        String digest = contentDigestCalculator.calculate(bodyBytes);
        URI uri = URI.create("https://example.com/openapi/V3/pushData?z=2&a=1");
        String canonicalRequest = canonicalRequestBuilder.build(
                signedAppId,
                HttpMethod.POST,
                uri,
                MediaType.APPLICATION_JSON_VALUE,
                digest,
                String.valueOf(timestamp),
                nonce,
                keyVersionValue,
                algorithm);
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        String signature = Base64.getEncoder().encodeToString(mac.doFinal(canonicalRequest.getBytes(StandardCharsets.UTF_8)));

        DefaultServerApiDataExchange exchange = new DefaultServerApiDataExchange(
                new RequestDataParam().setAppId(APP_ID).setCode("code").setParam(body),
                MockServerHttpRequest.post(uri.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .header(GatewaySignatureConstant.TIMESTAMP, String.valueOf(timestamp))
                        .header(GatewaySignatureConstant.NONCE, nonce)
                        .header(GatewaySignatureConstant.KEY_VERSION, keyVersionValue)
                        .header(GatewaySignatureConstant.SIGNATURE_ALGORITHM, algorithm)
                        .header(GatewaySignatureConstant.CONTENT_DIGEST, digest)
                        .header(GatewaySignatureConstant.SIGNATURE, signature)
                        .build(),
                null);
        exchange.getAttributes().put(GatewaySignatureConstant.GATEWAY_RAW_REQUEST_BODY, bodyBytes);
        return new SignedRequest(exchange, nonce);
    }

    private ApplicationAPIData applicationApiData() {
        ApplicationAPIData applicationApiData = new ApplicationAPIData();
        applicationApiData.setApplicationData(applicationData());
        return applicationApiData;
    }

    private ApplicationData applicationData() {
        return new ApplicationData()
                .setAppId(APP_ID)
                .setSignType("STANDARD_SIGNATURE")
                .setSignAlgorithm("HMAC-SHA256")
                .setAppKey("external-app-key")
                .setAppSecret(SECRET)
                .setKeyVersion(1);
    }

    private ApplicationSignatureKey signatureKey(int version, SignatureKeyStatus status, String secret) {
        return new ApplicationSignatureKey()
                .setKeyVersion(version)
                .setAlgorithm("HMAC-SHA256")
                .setSecretKey(secret)
                .setKeyType("SYMMETRIC")
                .setStatus(status.name());
    }

    private String body() {
        return "{\"code\":\"code\",\"param\":\"中文 value\"}";
    }

    private record SignedRequest(DefaultServerApiDataExchange exchange, String nonce) {
    }
}
