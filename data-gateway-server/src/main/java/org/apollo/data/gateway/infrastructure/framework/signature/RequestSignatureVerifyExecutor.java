package org.apollo.data.gateway.infrastructure.framework.signature;

import org.apollo.data.gateway.infrastructure.framework.entity.ApplicationAPIData;
import org.apollo.data.gateway.infrastructure.framework.entity.RequestDataParam;
import org.apollo.data.gateway.infrastructure.framework.web.ServerApiDataExchange;
import org.apollo.data.gateway.domain.repository.application.ApplicationSignatureKeyRepository;
import org.apollo.data.gateway.infrastructure.entity.application.ApplicationSignatureKey;
import org.apollo.gateway.common.constant.GatewaySignatureConstant;
import org.apollo.gateway.common.entity.ApplicationData;
import org.apollo.gateway.common.exception.DataGatewaySignatureException;
import io.micrometer.core.instrument.Timer;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * V3 请求签名校验执行器。
 * <p>只处理 Header 签名、完整 body 摘要、时间窗口与 nonce 防重放，不参与 param 解密。</p>
 *
 * @author zhouxinlei
 * @since 2026-09-05
 */
@Component
public class RequestSignatureVerifyExecutor {

    private static final Pattern TIMESTAMP_PATTERN = Pattern.compile("^\\d{1,18}$");
    private static final Pattern KEY_VERSION_PATTERN = Pattern.compile("^[1-9]\\d{0,9}$");
    private static final Pattern NONCE_PATTERN =
            Pattern.compile("^(?i)([0-9a-f]{32,64}|[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12})$");

    private final SignatureAlgorithmFactory algorithmFactory;
    private final CanonicalRequestBuilder canonicalRequestBuilder;
    private final ContentDigestCalculator contentDigestCalculator;
    private final NonceStore nonceStore;
    private final Clock clock;
    private final SignatureProperties properties;
    private final ApplicationSignatureKeyRepository applicationSignatureKeyRepository;
    private final SignatureMetricsService signatureMetricsService;

    public RequestSignatureVerifyExecutor(SignatureAlgorithmFactory algorithmFactory,
                                           CanonicalRequestBuilder canonicalRequestBuilder,
                                           ContentDigestCalculator contentDigestCalculator,
                                           NonceStore nonceStore,
                                           Clock clock,
                                           SignatureProperties properties,
                                           ApplicationSignatureKeyRepository applicationSignatureKeyRepository,
                                           SignatureMetricsService signatureMetricsService) {
        this.algorithmFactory = algorithmFactory;
        this.canonicalRequestBuilder = canonicalRequestBuilder;
        this.contentDigestCalculator = contentDigestCalculator;
        this.nonceStore = nonceStore;
        this.clock = clock;
        this.properties = properties;
        this.applicationSignatureKeyRepository = applicationSignatureKeyRepository;
        this.signatureMetricsService = signatureMetricsService;
    }

    /**
     * 校验当前请求签名；应用没有有效签名配置时保持兼容直接返回。
     *
     * @param exchange API请求上下文
     * @param applicationApiData 应用与接口配置
     */
    public void verify(ServerApiDataExchange exchange, ApplicationAPIData applicationApiData) {
        Timer.Sample verifyTimer = signatureMetricsService.startTimer();
        try {
            boolean verified = doVerify(exchange, applicationApiData);
            signatureMetricsService.stopVerifyTimer(verifyTimer, verified ? "success" : "skipped");
        } catch (DataGatewaySignatureException e) {
            signatureMetricsService.stopVerifyTimer(verifyTimer, "failed");
            signatureMetricsService.recordFailure(e.getSignatureErrorCode());
            throw e;
        } catch (RuntimeException e) {
            signatureMetricsService.stopVerifyTimer(verifyTimer, "error");
            signatureMetricsService.recordInternalFailure();
            throw e;
        }
    }

    /**
     * 执行验签；返回 false 表示应用未配置签名，按兼容策略跳过。
     *
     * @param exchange API请求上下文
     * @param applicationApiData 应用与接口配置
     * @return 是否执行签名校验
     */
    private boolean doVerify(ServerApiDataExchange exchange, ApplicationAPIData applicationApiData) {
        ApplicationData applicationData = applicationApiData.getApplicationData();
        if (!hasSignatureConfiguration(applicationData)) {
            return false;
        }
        validateServerConfiguration(applicationData);

        RequestDataParam requestDataParam = exchange.getRequestDataParam();
        Map<String, String> signatureHeaders = readSignatureHeaders(exchange);
        String algorithmName = signatureHeaders.get(GatewaySignatureConstant.SIGNATURE_ALGORITHM);
        SignatureAlgorithm algorithm = algorithmFactory.getAlgorithm(algorithmName);
        if (algorithm == null || !applicationData.getSignAlgorithm().equals(algorithmName)) {
            throw invalid(DataGatewaySignatureException.ErrorCode.SIGNATURE_INVALID);
        }

        String keyVersion = signatureHeaders.get(GatewaySignatureConstant.KEY_VERSION);
        if (!KEY_VERSION_PATTERN.matcher(keyVersion).matches()) {
            throw invalid(DataGatewaySignatureException.ErrorCode.KEY_INVALID);
        }
        String timestamp = signatureHeaders.get(GatewaySignatureConstant.TIMESTAMP);
        if (!TIMESTAMP_PATTERN.matcher(timestamp).matches()) {
            throw invalid(DataGatewaySignatureException.ErrorCode.SIGNATURE_INVALID);
        }
        validateTimestamp(timestamp);

        String nonce = signatureHeaders.get(GatewaySignatureConstant.NONCE);
        if (!NONCE_PATTERN.matcher(nonce).matches()) {
            throw invalid(DataGatewaySignatureException.ErrorCode.SIGNATURE_INVALID);
        }

        byte[] bodyBytes = exchange.getRequiredAttribute(GatewaySignatureConstant.GATEWAY_RAW_REQUEST_BODY);
        String contentDigest = signatureHeaders.get(GatewaySignatureConstant.CONTENT_DIGEST);
        if (!matchesBodyDigest(contentDigest, bodyBytes)) {
            throw invalid(DataGatewaySignatureException.ErrorCode.BODY_DIGEST_INVALID);
        }

        ApplicationSignatureKey key = applicationSignatureKeyRepository.findVerifiableKey(
                requestDataParam.getAppId(), Integer.valueOf(keyVersion), LocalDateTime.now(clock));
        if (key == null
                || !key.getAlgorithm().equals(algorithmName)
                || !"SYMMETRIC".equals(key.getKeyType())
                || (SignatureKeyStatus.ACTIVE.name().equals(key.getStatus())
                && !applicationData.getKeyVersion().equals(key.getKeyVersion()))) {
            throw invalid(DataGatewaySignatureException.ErrorCode.KEY_INVALID);
        }

        String canonicalRequest = canonicalRequestBuilder.build(
                requestDataParam.getAppId(),
                exchange.getRequest().getMethod(),
                exchange.getRequest().getURI(),
                exchange.getRequest().getHeaders().getFirst(HttpHeaders.CONTENT_TYPE),
                contentDigest,
                timestamp,
                nonce,
                keyVersion,
                algorithmName);

        byte[] signature = decodeBase64(signatureHeaders.get(GatewaySignatureConstant.SIGNATURE));
        boolean verified = verifySignature(algorithm, canonicalRequest, key.getSecretKey(), signature);
        if (!verified) {
            throw invalid(DataGatewaySignatureException.ErrorCode.SIGNATURE_INVALID);
        }

        if (!tryAcquireNonce(requestDataParam.getAppId(), nonce.toLowerCase(), properties.getNonceTtl())) {
            throw invalid(DataGatewaySignatureException.ErrorCode.SIGNATURE_REPLAYED);
        }
        return true;
    }

    /**
     * 校验原始 body 摘要并记录阶段耗时。
     */
    private boolean matchesBodyDigest(String contentDigest, byte[] bodyBytes) {
        Timer.Sample digestTimer = signatureMetricsService.startTimer();
        try {
            boolean matches = contentDigestCalculator.matches(contentDigest, bodyBytes);
            signatureMetricsService.stopDigestTimer(digestTimer, matches ? "success" : "mismatch");
            return matches;
        } catch (RuntimeException e) {
            signatureMetricsService.stopDigestTimer(digestTimer, "error");
            throw e;
        }
    }

    /**
     * 校验 HMAC 签名并记录阶段耗时。
     */
    private boolean verifySignature(SignatureAlgorithm algorithm,
                                    String canonicalRequest,
                                    String secretKey,
                                    byte[] signature) {
        Timer.Sample signatureTimer = signatureMetricsService.startTimer();
        try {
            boolean verified = algorithm.verify(
                    canonicalRequest.getBytes(StandardCharsets.UTF_8),
                    secretKey.getBytes(StandardCharsets.UTF_8),
                    signature);
            signatureMetricsService.stopSignatureTimer(signatureTimer, verified ? "success" : "mismatch");
            return verified;
        } catch (RuntimeException e) {
            signatureMetricsService.stopSignatureTimer(signatureTimer, "error");
            throw e;
        }
    }

    /**
     * 验签成功后原子写入 nonce，并记录阶段耗时。
     */
    private boolean tryAcquireNonce(String appId, String nonce, Duration ttl) {
        Timer.Sample nonceTimer = signatureMetricsService.startTimer();
        try {
            boolean acquired = nonceStore.tryAcquire(appId, nonce, ttl);
            signatureMetricsService.stopNonceTimer(nonceTimer, acquired ? "acquired" : "replayed");
            return acquired;
        } catch (RuntimeException e) {
            signatureMetricsService.stopNonceTimer(nonceTimer, "error");
            throw e;
        }
    }

    private boolean hasSignatureConfiguration(ApplicationData applicationData) {
        return StringUtils.hasText(applicationData.getSignType())
                || StringUtils.hasText(applicationData.getSignAlgorithm())
                || StringUtils.hasText(applicationData.getAppKey())
                || StringUtils.hasText(applicationData.getAppSecret())
                || StringUtils.hasText(applicationData.getSignAlgorithmName())
                || applicationData.getKeyVersion() != null;
    }

    private void validateServerConfiguration(ApplicationData applicationData) {
        if (!StringUtils.hasText(applicationData.getSignAlgorithm())
                || !StringUtils.hasText(applicationData.getAppKey())
                || applicationData.getKeyVersion() == null
                || applicationData.getKeyVersion() <= 0
                || properties.getNonceTtl() == null
                || properties.getNonceTtl().isZero()
                || properties.getNonceTtl().isNegative()) {
            throw invalid(DataGatewaySignatureException.ErrorCode.KEY_INVALID);
        }
    }

    private Map<String, String> readSignatureHeaders(ServerApiDataExchange exchange) {
        HttpHeaders headers = exchange.getRequest().getHeaders();
        Map<String, String> values = new LinkedHashMap<>();
        putIfPresent(values, GatewaySignatureConstant.TIMESTAMP, headers.getFirst(GatewaySignatureConstant.TIMESTAMP));
        putIfPresent(values, GatewaySignatureConstant.NONCE, headers.getFirst(GatewaySignatureConstant.NONCE));
        putIfPresent(values, GatewaySignatureConstant.KEY_VERSION, headers.getFirst(GatewaySignatureConstant.KEY_VERSION));
        putIfPresent(values, GatewaySignatureConstant.SIGNATURE_ALGORITHM, headers.getFirst(GatewaySignatureConstant.SIGNATURE_ALGORITHM));
        putIfPresent(values, GatewaySignatureConstant.CONTENT_DIGEST, headers.getFirst(GatewaySignatureConstant.CONTENT_DIGEST));
        putIfPresent(values, GatewaySignatureConstant.SIGNATURE, headers.getFirst(GatewaySignatureConstant.SIGNATURE));
        if (values.size() != 6 || !StringUtils.hasText(headers.getFirst(HttpHeaders.CONTENT_TYPE))) {
            throw invalid(DataGatewaySignatureException.ErrorCode.SIGNATURE_MISSING);
        }
        return values;
    }

    private void putIfPresent(Map<String, String> values, String name, String value) {
        if (StringUtils.hasText(value)) {
            values.put(name, value.trim());
        }
    }

    private void validateTimestamp(String timestamp) {
        Instant requestTime = Instant.ofEpochMilli(Long.parseLong(timestamp));
        Duration skew = properties.getTimestampSkew();
        if (skew == null || skew.isZero() || skew.isNegative()) {
            throw invalid(DataGatewaySignatureException.ErrorCode.KEY_INVALID);
        }
        Duration difference = Duration.between(requestTime, clock.instant()).abs();
        if (difference.compareTo(skew) > 0) {
            throw invalid(DataGatewaySignatureException.ErrorCode.SIGNATURE_EXPIRED);
        }
    }

    private byte[] decodeBase64(String value) {
        try {
            byte[] decoded = Base64.getDecoder().decode(value);
            return decoded.length == 0 ? new byte[0] : decoded;
        } catch (IllegalArgumentException e) {
            throw invalid(DataGatewaySignatureException.ErrorCode.SIGNATURE_INVALID);
        }
    }

    private DataGatewaySignatureException invalid(DataGatewaySignatureException.ErrorCode errorCode) {
        return new DataGatewaySignatureException(errorCode);
    }
}
