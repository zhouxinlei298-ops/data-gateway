package org.apollo.open.docking.client.security;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;

/**
 * V3 请求 body 的 SHA-256 摘要计算器。
 */
public class ContentDigestCalculator {

    /**
     * 计算最终发送 body bytes 的 RFC 9530 风格摘要。
     *
     * @param bodyBytes 最终发送的 body bytes
     * @return Content-Digest Header 值
     */
    public String calculate(byte[] bodyBytes) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(bodyBytes);
            return "sha-256=:" + Base64.getEncoder().encodeToString(digest) + ":";
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("JDK does not provide SHA-256", e);
        }
    }

    /**
     * 计算摘要并转换成 US-ASCII bytes。
     *
     * @param bodyBytes 最终发送的 body bytes
     * @return Header 值 bytes
     */
    public byte[] calculateBytes(byte[] bodyBytes) {
        return calculate(bodyBytes).getBytes(StandardCharsets.US_ASCII);
    }
}
