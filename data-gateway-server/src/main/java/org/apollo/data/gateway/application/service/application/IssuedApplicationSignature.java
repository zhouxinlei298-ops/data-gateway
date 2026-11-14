package org.apollo.data.gateway.application.service.application;

import com.github.sparkzxl.signature.core.SignatureSecretMaterial;

/**
 * 管理端一次性签发结果；展示后必须 close 清零。
 *
 * @author zhouxinlei
 * @since 2026-11-13
 */
public final class IssuedApplicationSignature implements AutoCloseable {
    private final String accessKeyId;
    private final Integer keyVersion;
    private final SignatureSecretMaterial secret;

    /**
     * 创建一次性签发结果。
     *
     * @param accessKeyId 服务端分配的访问密钥
     * @param keyVersion 正整数密钥版本
     * @param secret 一次性密钥材料
     */
    public IssuedApplicationSignature(
            String accessKeyId, Integer keyVersion, SignatureSecretMaterial secret) {
        if (accessKeyId == null || accessKeyId.isBlank() || keyVersion == null
                || keyVersion < 1 || secret == null) {
            throw new IllegalArgumentException("issued application signature is required");
        }
        this.accessKeyId = accessKeyId;
        this.keyVersion = keyVersion;
        this.secret = secret;
    }

    /** @return 访问密钥。 */
    public String getAccessKeyId() {
        return accessKeyId;
    }

    /** @return 密钥版本。 */
    public Integer getKeyVersion() {
        return keyVersion;
    }

    /** @return 一次性密钥材料，读取后必须 close 清零。 */
    public SignatureSecretMaterial getSecret() {
        return secret;
    }

    /** 清零内部持有的 secret。 */
    @Override
    public void close() {
        secret.close();
    }
}
