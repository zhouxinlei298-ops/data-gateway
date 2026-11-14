package org.apollo.data.gateway.client.security;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import com.github.sparkzxl.signature.core.ByteArraySigningKeyProvider;
import com.github.sparkzxl.signature.core.HeaderField;
import com.github.sparkzxl.signature.core.NonceGenerator;
import com.github.sparkzxl.signature.core.SecureNonceGenerator;
import com.github.sparkzxl.signature.core.SignRequest;
import com.github.sparkzxl.signature.core.SignatureHeaderNames;
import com.github.sparkzxl.signature.core.SignatureProfile;
import com.github.sparkzxl.signature.core.SignatureResult;
import org.apollo.data.gateway.config.RegisteredClient;
import org.apollo.data.gateway.config.RegisteredTenant;

/**
 * 将数据网关 V3 请求适配到 Spark Signature v1。
 *
 * <p>
 * 规范请求构造、密钥派生及 HMAC 算法由 spark-signature-core 负责，避免在 SDK 内重复实现协议。 协议参见相邻 spark-signature
 * 仓库的 PROTOCOL.md 第 2 至 6 节。
 *
 * @author zhouxinlei
 * @since 2026-10-20
 * @see org.apollo.data.gateway.config.RegisteredClient
 */
public class RequestSigner {

    private final Clock clock;

    private final NonceGenerator nonceGenerator;

    /** 使用 UTC 系统时钟和框架安全 nonce 生成器创建请求签名器。 */
    public RequestSigner() {
        this(Clock.systemUTC(), new SecureNonceGenerator());
    }

    /**
     * 使用指定时钟和 nonce 生成器创建签名器，支持可重复的协议测试。
     *
     * @param clock 请求签名时钟
     * @param nonceGenerator 每次调用生成 16 字节随机值的 nonce 生成器
     */
    public RequestSigner(Clock clock, NonceGenerator nonceGenerator) {
        if (clock == null || nonceGenerator == null) {
            throw new IllegalArgumentException("clock and nonceGenerator are required");
        }
        this.clock = clock;
        this.nonceGenerator = nonceGenerator;
    }

    /**
     * 获取数据网关固定的 Spark Signature 部署作用域。
     *
     * @return 网关固定的签名请求头、地域和服务作用域
     */
    public static SignatureProfile profile() {
        return new SignatureProfile(new SignatureHeaderNames("X-Spark-Authorization", "X-Spark-"), "spark",
                "data-gateway");
    }

    /**
     * 对 V3 POST 请求的最终 URI、业务请求头及实际发送的请求体字节签名。
     *
     * @param appId 已登记的业务应用标识，将作为已签名请求头发送
     * @param uri 最终发送的请求 URI
     * @param contentType 最终发送的请求体媒体类型
     * @param bodyBytes 最终发送的请求体字节，签名后不得重新序列化
     * @param signatureConfig Spark 签名凭据登记配置
     * @return 待附加到最终 HTTP 请求的不可变签名请求头
     */
    public SignedRequest sign(String appId, URI uri, String contentType, byte[] bodyBytes,
            RegisteredClient.Signature signatureConfig) {
        if (contentType == null || contentType.trim().isEmpty() || bodyBytes == null) {
            throw new IllegalArgumentException("V3 signature request is incomplete");
        }
        return sign("POST", appId, uri, contentType, bodyBytes, signatureConfig);
    }

    /**
     * 对最终 URI、业务请求头及实际发送的请求字节签名。
     *
     * <p>GET 等无请求体接口可传入空 body；未发送 Content-Type 时可传入 {@code null}。</p>
     *
     * @param method 最终发送的 HTTP 方法
     * @param appId 已登记的业务应用标识，将作为已签名请求头发送
     * @param uri 最终发送的请求 URI
     * @param contentType 最终发送的请求体媒体类型，无请求体时可为空
     * @param bodyBytes 最终发送的请求体字节，签名后不得重新序列化；可为 {@code null}
     * @param signatureConfig Spark 签名凭据登记配置
     * @return 待附加到最终 HTTP 请求的不可变签名请求头
     */
    public SignedRequest sign(String method, String appId, URI uri, String contentType, byte[] bodyBytes,
            RegisteredClient.Signature signatureConfig) {
        if (method == null || method.trim().isEmpty() || appId == null || appId.trim().isEmpty() || uri == null) {
            throw new IllegalArgumentException("V3 signature request is incomplete");
        }
        validateConfiguration(signatureConfig);
        byte[] secret = signatureConfig.getSecret().getBytes(StandardCharsets.UTF_8);
        try (ByteArraySigningKeyProvider keys = new ByteArraySigningKeyProvider(
                signatureConfig.getAppKey(), signatureConfig.getKeyVersion(), secret)) {
            com.github.sparkzxl.signature.core.RequestSigner signer = new com.github.sparkzxl.signature.core.RequestSigner(
                    profile(), keys, clock, nonceGenerator);
            List<HeaderField> headerFields = new ArrayList<>();
            headerFields.add(new HeaderField("Host", uri.getRawAuthority()));
            if (contentType != null && !contentType.trim().isEmpty()) {
                headerFields.add(new HeaderField("Content-Type", contentType));
            }
            headerFields.add(new HeaderField("appId", appId));
            byte[] payload = bodyBytes == null ? new byte[0] : bodyBytes;
            SignatureResult result = signer
                .sign(new SignRequest(method.trim().toUpperCase(Locale.ROOT), uri, headerFields, payload));
            Map<String, String> headers = new LinkedHashMap<>();
            for (HeaderField field : result.getHeadersToApply()) {
                headers.put(field.getName(), field.getValue());
            }
            return new SignedRequest(headers);
        }
        finally {
            Arrays.fill(secret, (byte) 0);
        }
    }

    /**
     * 对最终 URI、租户身份头及实际发送的请求字节签名。
     *
     * @param method 最终发送的 HTTP 方法
     * @param tenantId 已登记租户ID，将作为已签名身份头发送
     * @param uri 最终发送的请求 URI
     * @param contentType 最终发送的请求体媒体类型，无请求体时可为空
     * @param bodyBytes 最终发送的请求体字节，签名后不得重新序列化；可为 {@code null}
     * @param signatureConfig 租户签名凭据登记配置
     * @return 待附加到最终 HTTP 请求的不可变签名请求头
     */
    public SignedRequest signTenant(String method, String tenantId, URI uri, String contentType, byte[] bodyBytes,
            RegisteredTenant.Signature signatureConfig) {
        if (method == null || method.trim().isEmpty() || tenantId == null || tenantId.trim().isEmpty()
                || uri == null) {
            throw new IllegalArgumentException("Tenant signature request is incomplete");
        }
        validateTenantConfiguration(signatureConfig);
        byte[] secret = signatureConfig.getSecret().getBytes(StandardCharsets.UTF_8);
        try (ByteArraySigningKeyProvider keys = new ByteArraySigningKeyProvider(
                signatureConfig.getAppKey(), signatureConfig.getKeyVersion(), secret)) {
            com.github.sparkzxl.signature.core.RequestSigner signer = new com.github.sparkzxl.signature.core.RequestSigner(
                    profile(), keys, clock, nonceGenerator);
            List<HeaderField> headerFields = new ArrayList<>();
            headerFields.add(new HeaderField("Host", uri.getRawAuthority()));
            if (contentType != null && !contentType.trim().isEmpty()) {
                headerFields.add(new HeaderField("Content-Type", contentType));
            }
            headerFields.add(new HeaderField(RegisteredTenant.TENANT_ID_HEADER, tenantId));
            byte[] payload = bodyBytes == null ? new byte[0] : bodyBytes;
            SignatureResult result = signer
                .sign(new SignRequest(method.trim().toUpperCase(Locale.ROOT), uri, headerFields, payload));
            Map<String, String> headers = new LinkedHashMap<>();
            for (HeaderField field : result.getHeadersToApply()) {
                headers.put(field.getName(), field.getValue());
            }
            return new SignedRequest(headers);
        }
        finally {
            Arrays.fill(secret, (byte) 0);
        }
    }

    /**
     * 校验应用签名配置；keyVersion 必须与服务端登记一致。
     */
    private void validateConfiguration(RegisteredClient.Signature signatureConfig) {
        if (signatureConfig == null) {
            throw new IllegalArgumentException("V3 signature configuration is required");
        }
        if (!SignatureProfile.SCHEME.equals(signatureConfig.getAlgorithm()) || signatureConfig.getAppKey() == null
                || signatureConfig.getAppKey().trim().isEmpty() || signatureConfig.getSecret() == null
                || signatureConfig.getSecret().getBytes(StandardCharsets.UTF_8).length < 32
                || signatureConfig.getKeyVersion() == null
                || !signatureConfig.getKeyVersion().matches("[1-9][0-9]{0,9}")) {
            throw new IllegalArgumentException("Invalid Spark Signature configuration");
        }
    }

    /**
     * 校验租户签名配置；keyVersion 必须与服务端登记一致。
     */
    private void validateTenantConfiguration(RegisteredTenant.Signature signatureConfig) {
        if (signatureConfig == null) {
            throw new IllegalArgumentException("Tenant signature configuration is required");
        }
        if (!SignatureProfile.SCHEME.equals(signatureConfig.getAlgorithm()) || signatureConfig.getAppKey() == null
                || signatureConfig.getAppKey().trim().isEmpty() || signatureConfig.getSecret() == null
                || signatureConfig.getSecret().getBytes(StandardCharsets.UTF_8).length < 32
                || signatureConfig.getKeyVersion() == null
                || !signatureConfig.getKeyVersion().matches("[1-9][0-9]{0,9}")) {
            throw new IllegalArgumentException("Invalid Spark Signature configuration");
        }
    }

    /**
     * 不可变的 Spark Signature 请求头结果。
     *
     * @author zhouxinlei
     * @since 2026-10-20
     * @see org.apollo.data.gateway.config.RegisteredClient
     */
    public static final class SignedRequest {

        private final Map<String, String> headers;

        private SignedRequest(Map<String, String> headers) {
            this.headers = Collections.unmodifiableMap(new LinkedHashMap<>(headers));
        }

        /**
         * 获取需随最终请求体一同发送的签名请求头。
         *
         * @return 完成签名后的请求头集合
         */
        public Map<String, String> getHeaders() {
            return headers;
        }

    }

}
