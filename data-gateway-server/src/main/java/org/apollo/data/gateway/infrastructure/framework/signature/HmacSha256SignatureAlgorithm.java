package org.apollo.data.gateway.infrastructure.framework.signature;

import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.security.MessageDigest;

/**
 * 第一阶段默认签名算法：HMAC-SHA256。
 *
 * @author zhouxinlei
 * @since 2026-09-05
 */
@Component
public class HmacSha256SignatureAlgorithm implements SignatureAlgorithm {

    public static final String ALGORITHM_NAME = "HMAC-SHA256";

    private static final String JAVA_ALGORITHM = "HmacSHA256";

    @Override
    public String algorithm() {
        return ALGORITHM_NAME;
    }

    @Override
    public boolean verify(byte[] canonicalRequest, byte[] secretKey, byte[] signature) {
        try {
            Mac mac = Mac.getInstance(JAVA_ALGORITHM);
            mac.init(new SecretKeySpec(secretKey, JAVA_ALGORITHM));
            return MessageDigest.isEqual(mac.doFinal(canonicalRequest), signature);
        } catch (Exception e) {
            return false;
        }
    }
}
