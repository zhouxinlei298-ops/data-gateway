package org.apollo.data.gateway.domain.service.system;

/**
 * 租户签名密钥脱敏工具。
 *
 * @author zhouxinlei
 * @since 2026-10-20
 */
public final class TenantSignatureSecretMasker {

    /**
     * 管理端展示使用的固定掩码，避免泄露密钥长度。
     */
    public static final String MASKED_SECRET = "******";

    private TenantSignatureSecretMasker() {
    }

    /**
     * 判断提交值是否为固定掩码。
     *
     * @param secret 密钥值
     * @return 是否为掩码
     */
    public static boolean isMasked(String secret) {
        return MASKED_SECRET.equals(secret);
    }
}
