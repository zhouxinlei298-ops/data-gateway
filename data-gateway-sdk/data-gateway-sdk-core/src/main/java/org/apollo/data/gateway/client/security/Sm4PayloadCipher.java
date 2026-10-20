package org.apollo.data.gateway.client.security;

import org.apollo.data.gateway.config.RegisteredClient;
import org.bouncycastle.jce.provider.BouncyCastleProvider;

import javax.crypto.Cipher;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.Security;
import java.util.Base64;

/**
 * V3 请求参数 SM4 加密组件。
 */
public class Sm4PayloadCipher {

    /**
     * 按 appId 配置中的 API 加密策略处理业务参数。
     *
     * @param code 开放接口编码
     * @param registeredClient 应用安全配置
     * @param plaintext 业务参数明文
     * @return 加密后的业务参数；未启用加密时返回原值
     */
    public String encrypt(String code, RegisteredClient registeredClient, String plaintext) {
        RegisteredClient.Encryption encryption = findEncryption(code, registeredClient);
        if (encryption == null || !Boolean.TRUE.equals(encryption.getEnabled())) {
            return plaintext;
        }
        if (!"SM4".equals(encryption.getType())) {
            throw new IllegalArgumentException("Only SM4 payload encryption is supported");
        }
        if (plaintext == null || plaintext.trim().isEmpty()
                || !hasText(encryption.getAlgorithmName())
                || !hasText(registeredClient.getSm4Key())
                || !hasText(registeredClient.getSm4Iv())) {
            throw new IllegalArgumentException("SM4 encryption configuration is invalid");
        }
        try {
            ensureBouncyCastleProvider();
            Cipher cipher = Cipher.getInstance(
                    encryption.getAlgorithmName(),
                    BouncyCastleProvider.PROVIDER_NAME);
            SecretKeySpec key = new SecretKeySpec(
                    registeredClient.getSm4Key().getBytes(StandardCharsets.UTF_8),
                    "SM4");
            if (encryption.getAlgorithmName().contains("/ECB/")) {
                cipher.init(Cipher.ENCRYPT_MODE, key);
            } else {
                cipher.init(Cipher.ENCRYPT_MODE, key, new IvParameterSpec(
                        registeredClient.getSm4Iv().getBytes(StandardCharsets.UTF_8)));
            }
            byte[] encrypted = cipher.doFinal(plaintext.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(encrypted);
        } catch (Exception e) {
            throw new IllegalStateException("SM4 payload encryption failed", e);
        }
    }

    private RegisteredClient.Encryption findEncryption(String code, RegisteredClient registeredClient) {
        if (registeredClient == null || registeredClient.getApis() == null || code == null) {
            return null;
        }
        for (RegisteredClient.Api api : registeredClient.getApis()) {
            if (api != null && code.equals(api.getCode())) {
                return api.getEncryption();
            }
        }
        return null;
    }

    private void ensureBouncyCastleProvider() {
        if (Security.getProvider(BouncyCastleProvider.PROVIDER_NAME) == null) {
            Security.addProvider(new BouncyCastleProvider());
        }
    }

    private boolean hasText(String value) {
        return value != null && !value.trim().isEmpty();
    }
}
