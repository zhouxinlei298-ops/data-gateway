package org.apollo.open.docking.client.security;

import org.apollo.open.docking.config.RegisteredClient;
import org.apollo.open.docking.security.GatewaySignatureConstant;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * V3 请求签名执行器。
 */
public class RequestSigner {

    private final CanonicalRequestBuilder canonicalRequestBuilder;

    private final ContentDigestCalculator contentDigestCalculator;

    private final HmacSha256SignatureAlgorithm signatureAlgorithm;

    private final NonceGenerator nonceGenerator;

    private final Clock clock;

    /**
     * 创建默认时间与安全随机源的签名执行器。
     */
    public RequestSigner() {
        this(Clock.systemUTC(), new NonceGenerator());
    }

    /**
     * 创建可注入时间与随机源的签名执行器。
     *
     * @param clock 时钟
     * @param nonceGenerator nonce 生成器
     */
    public RequestSigner(Clock clock, NonceGenerator nonceGenerator) {
        this.clock = clock;
        this.nonceGenerator = nonceGenerator;
        this.canonicalRequestBuilder = new CanonicalRequestBuilder();
        this.contentDigestCalculator = new ContentDigestCalculator();
        this.signatureAlgorithm = new HmacSha256SignatureAlgorithm();
    }

    /**
     * 基于最终发送 body bytes 生成 V3 签名 Header。
     *
     * @param appId 应用标识
     * @param uri 完整请求地址
     * @param contentType 实际发送的 Content-Type
     * @param bodyBytes 最终发送 body bytes
     * @param signatureConfig 应用签名配置
     * @return 签名 Header
     */
    public SignedRequest sign(String appId,
                              URI uri,
                              String contentType,
                              byte[] bodyBytes,
                              RegisteredClient.Signature signatureConfig) {
        validate(appId, uri, contentType, bodyBytes, signatureConfig);
        SignatureKey signatureKey = selectSignatureKey(signatureConfig);
        String timestamp = String.valueOf(clock.millis());
        String nonce = nonceGenerator.generate();
        String keyVersion = String.valueOf(signatureKey.getKeyVersion());
        String algorithm = signatureConfig.getAlgorithm();
        String contentDigest = contentDigestCalculator.calculate(bodyBytes);
        String canonicalRequest = canonicalRequestBuilder.build(
                appId,
                "POST",
                uri,
                contentType,
                contentDigest,
                timestamp,
                nonce,
                keyVersion,
                algorithm);
        String signature = signatureAlgorithm.sign(
                canonicalRequest,
                signatureKey.getSecret());

        Map<String, String> headers = new LinkedHashMap<>();
        headers.put(GatewaySignatureConstant.TIMESTAMP, timestamp);
        headers.put(GatewaySignatureConstant.NONCE, nonce);
        headers.put(GatewaySignatureConstant.KEY_VERSION, keyVersion);
        headers.put(GatewaySignatureConstant.SIGNATURE_ALGORITHM, algorithm);
        headers.put(GatewaySignatureConstant.CONTENT_DIGEST, contentDigest);
        headers.put(GatewaySignatureConstant.SIGNATURE, signature);
        return new SignedRequest(headers, canonicalRequest.getBytes(StandardCharsets.UTF_8));
    }

    private void validate(String appId,
                          URI uri,
                          String contentType,
                          byte[] bodyBytes,
                          RegisteredClient.Signature signatureConfig) {
        if (appId == null || appId.trim().isEmpty()) {
            throw new IllegalArgumentException("appId must not be blank");
        }
        if (uri == null || contentType == null || contentType.trim().isEmpty() || bodyBytes == null) {
            throw new IllegalArgumentException("V3 signature request is incomplete");
        }
        if (signatureConfig == null) {
            throw new IllegalArgumentException("V3 signature configuration is required");
        }
        if (!HmacSha256SignatureAlgorithm.ALGORITHM_NAME.equals(signatureConfig.getAlgorithm())
                || !hasText(signatureConfig.getAppKey())) {
            throw new IllegalArgumentException("V3 signature configuration is invalid");
        }
    }

    /**
     * 选择当前签名密钥；多密钥配置优先于兼容的单密钥配置。
     *
     * @param signatureConfig V3 签名配置
     * @return 选中的签名密钥
     */
    private SignatureKey selectSignatureKey(RegisteredClient.Signature signatureConfig) {
        if (signatureConfig.getKeys() == null || signatureConfig.getKeys().isEmpty()) {
            if (signatureConfig.getKeyVersion() == null || signatureConfig.getKeyVersion() <= 0
                    || !isValidSecret(signatureConfig.getSecret())) {
                throw new IllegalArgumentException("V3 signature key configuration is invalid");
            }
            return new SignatureKey(signatureConfig.getKeyVersion(), signatureConfig.getSecret());
        }

        Map<Integer, String> keys = new HashMap<>();
        for (RegisteredClient.Signature.Key key : signatureConfig.getKeys()) {
            if (key == null || key.getKeyVersion() == null || key.getKeyVersion() <= 0
                    || !isValidSecret(key.getSecret())) {
                throw new IllegalArgumentException("V3 signature key configuration is invalid");
            }
            if (keys.put(key.getKeyVersion(), key.getSecret()) != null) {
                throw new IllegalArgumentException("V3 signature key version is duplicated");
            }
        }

        Integer activeKeyVersion = signatureConfig.getActiveKeyVersion();
        if (activeKeyVersion == null) {
            activeKeyVersion = keys.keySet().stream().max(Integer::compare).get();
        }
        String secret = keys.get(activeKeyVersion);
        if (secret == null) {
            throw new IllegalArgumentException("V3 active signature key is not configured");
        }
        return new SignatureKey(activeKeyVersion, secret);
    }

    /**
     * 校验 HMAC 密钥必须非空且 UTF-8 编码后至少 32 字节。
     *
     * @param secret HMAC 密钥
     * @return 是否有效
     */
    private boolean isValidSecret(String secret) {
        return hasText(secret)
                && secret.getBytes(StandardCharsets.UTF_8).length >= 32;
    }

    private boolean hasText(String value) {
        return value != null && !value.trim().isEmpty();
    }

    /**
     * V3 签名结果。
     */
    public static final class SignedRequest {

        private final Map<String, String> headers;

        private final byte[] canonicalRequest;

        private SignedRequest(Map<String, String> headers, byte[] canonicalRequest) {
            this.headers = headers;
            this.canonicalRequest = canonicalRequest;
        }

        /**
         * 获取签名 Header。
         *
         * @return 签名 Header
         */
        public Map<String, String> getHeaders() {
            return headers;
        }

        /**
         * 获取 canonical request bytes，主要用于测试。
         *
         * @return canonical request bytes
         */
        public byte[] getCanonicalRequest() {
            return canonicalRequest;
        }
    }

    /**
     * 参与本次签名的密钥版本和密钥。
     */
    private static final class SignatureKey {

        private final Integer keyVersion;

        private final String secret;

        /**
         * 创建签名密钥。
         *
         * @param keyVersion 密钥版本
         * @param secret HMAC 密钥
         */
        private SignatureKey(Integer keyVersion, String secret) {
            this.keyVersion = keyVersion;
            this.secret = secret;
        }

        /**
         * 获取密钥版本。
         *
         * @return 密钥版本
         */
        private Integer getKeyVersion() {
            return keyVersion;
        }

        /**
         * 获取 HMAC 密钥。
         *
         * @return HMAC 密钥
         */
        private String getSecret() {
            return secret;
        }
    }
}
