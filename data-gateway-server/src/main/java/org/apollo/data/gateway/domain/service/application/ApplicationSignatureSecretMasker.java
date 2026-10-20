package org.apollo.data.gateway.domain.service.application;

/**
 * 应用签名密钥脱敏工具。
 *
 * @author zhouxinlei
 * @since 2026-09-05
 */
public final class ApplicationSignatureSecretMasker {

    /**
     * 管理端展示与导出使用的固定掩码，避免泄露密钥长度。
     */
    public static final String MASKED_SECRET = "******";

    private ApplicationSignatureSecretMasker() {
    }

    /**
     * 脱敏签名密钥。
     *
     * @param secret 原始密钥
     * @return 已配置密钥返回固定掩码，未配置时保持原值
     */
    public static String mask(String secret) {
        return hasText(secret) ? MASKED_SECRET : secret;
    }

    /**
     * 判断值是否为管理端脱敏密钥。
     *
     * @param secret 待检查值
     * @return 是否为脱敏密钥
     */
    public static boolean isMasked(String secret) {
        return MASKED_SECRET.equals(secret);
    }

    private static boolean hasText(String value) {
        return value != null && !value.trim().isEmpty();
    }
}
