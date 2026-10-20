package org.apollo.data.gateway.infrastructure.framework.signature;

import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;
import java.util.regex.Pattern;

/**
 * RFC 9530 风格 Content-Digest 计算器。
 *
 * @author zhouxinlei
 * @since 2026-09-05
 */
@Component
public class ContentDigestCalculator {

    public static final String DIGEST_ALGORITHM = "sha-256";

    private static final Pattern CONTENT_DIGEST_PATTERN =
            Pattern.compile("^sha-256=:[A-Za-z0-9+/]+={0,2}:$");

    /**
     * 计算原始 body bytes 的 Content-Digest 值。
     *
     * @param bodyBytes 原始请求 body
     * @return sha-256=:Base64摘要:=
     */
    public String calculate(byte[] bodyBytes) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(bodyBytes);
            return DIGEST_ALGORITHM + "=:" + Base64.getEncoder().encodeToString(digest) + ":";
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("JDK缺少SHA-256实现", e);
        }
    }

    /**
     * 校验客户端 Content-Digest 是否覆盖当前 body bytes。
     *
     * @param expectedDigest 客户端 Header
     * @param bodyBytes 原始请求 body
     * @return 是否匹配
     */
    public boolean matches(String expectedDigest, byte[] bodyBytes) {
        if (expectedDigest == null || !CONTENT_DIGEST_PATTERN.matcher(expectedDigest).matches()) {
            return false;
        }
        return MessageDigest.isEqual(
                expectedDigest.getBytes(StandardCharsets.US_ASCII),
                calculate(bodyBytes).getBytes(StandardCharsets.US_ASCII));
    }
}
