package org.apollo.open.docking.client.security;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/**
 * V3 第一版签名算法：HMAC-SHA256。
 */
public class HmacSha256SignatureAlgorithm {

    /**
     * 协议算法名。
     */
    public static final String ALGORITHM_NAME = "HMAC-SHA256";

    /**
     * 计算 canonical request 的 Base64 签名。
     *
     * @param canonicalRequest canonical request
     * @param secret HMAC 密钥
     * @return Base64 编码签名
     */
    public String sign(String canonicalRequest, String secret) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            byte[] secretBytes = secret.getBytes(StandardCharsets.UTF_8);
            mac.init(new SecretKeySpec(secretBytes, "HmacSHA256"));
            byte[] signature = mac.doFinal(canonicalRequest.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(signature);
        } catch (Exception e) {
            throw new IllegalStateException("HMAC-SHA256 signing failed", e);
        }
    }

    /**
     * 校验签名，主要用于测试向量比对。
     *
     * @param canonicalRequest canonical request
     * @param secret HMAC 密钥
     * @param signature 待校验签名
     * @return 是否匹配
     */
    public boolean verify(String canonicalRequest, String secret, String signature) {
        byte[] expected = sign(canonicalRequest, secret).getBytes(StandardCharsets.US_ASCII);
        byte[] actual = signature.getBytes(StandardCharsets.US_ASCII);
        return MessageDigest.isEqual(expected, actual);
    }
}
