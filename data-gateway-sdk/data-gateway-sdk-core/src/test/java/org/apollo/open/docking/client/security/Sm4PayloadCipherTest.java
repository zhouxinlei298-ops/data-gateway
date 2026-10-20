package org.apollo.open.docking.client.security;

import org.apollo.open.docking.config.RegisteredClient;
import org.bouncycastle.jce.provider.BouncyCastleProvider;
import org.junit.jupiter.api.Test;

import javax.crypto.Cipher;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.Security;
import java.util.Base64;
import java.util.Collections;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * {@link Sm4PayloadCipher} 单元测试。
 */
class Sm4PayloadCipherTest {

    private static final String KEY = "0123456789abcdef";

    private static final String IV = "abcdef9876543210";

    private static final String PLAINTEXT = "{\"name\":\"中文数据\"}";

    /**
     * 验证开启 API 加密后输出可解密的 SM4 密文。
     */
    @Test
    void encryptsParamWhenApiEncryptionIsEnabled() throws Exception {
        String ciphertext = new Sm4PayloadCipher()
                .encrypt("api-code", registeredClient(true), PLAINTEXT);

        assertThat(ciphertext).isNotEqualTo(PLAINTEXT);
        assertThat(decrypt(ciphertext)).isEqualTo(PLAINTEXT);
    }

    /**
     * 验证未开启 API 加密或未匹配到 API 策略时保持明文。
     */
    @Test
    void keepsParamWhenApiEncryptionIsDisabled() {
        assertThat(new Sm4PayloadCipher()
                .encrypt("api-code", registeredClient(false), PLAINTEXT))
                .isEqualTo(PLAINTEXT);
        assertThat(new Sm4PayloadCipher()
                .encrypt("other-code", registeredClient(true), PLAINTEXT))
                .isEqualTo(PLAINTEXT);
    }

    /**
     * 验证开启加密但密钥配置缺失时立即失败。
     */
    @Test
    void rejectsEnabledEncryptionWithoutKeyConfiguration() {
        RegisteredClient registeredClient = registeredClient(true);
        registeredClient.setSm4Key(null);

        assertThatThrownBy(() -> new Sm4PayloadCipher()
                .encrypt("api-code", registeredClient, PLAINTEXT))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("SM4 encryption configuration is invalid");
    }

    /**
     * 使用与服务端一致的 SM4/CBC/PKCS5PADDING 方式解密测试密文。
     */
    private String decrypt(String ciphertext) throws Exception {
        if (Security.getProvider(BouncyCastleProvider.PROVIDER_NAME) == null) {
            Security.addProvider(new BouncyCastleProvider());
        }
        Cipher cipher = Cipher.getInstance("SM4/CBC/PKCS5PADDING", BouncyCastleProvider.PROVIDER_NAME);
        cipher.init(Cipher.DECRYPT_MODE,
                new SecretKeySpec(KEY.getBytes(StandardCharsets.UTF_8), "SM4"),
                new IvParameterSpec(IV.getBytes(StandardCharsets.UTF_8)));
        byte[] plaintext = cipher.doFinal(Base64.getDecoder().decode(ciphertext));
        return new String(plaintext, StandardCharsets.UTF_8);
    }

    /**
     * 创建带 API 加密策略的注册客户端。
     */
    private RegisteredClient registeredClient(boolean enabled) {
        RegisteredClient.Encryption encryption = new RegisteredClient.Encryption();
        encryption.setEnabled(enabled);
        encryption.setType("SM4");
        encryption.setAlgorithmName("SM4/CBC/PKCS5PADDING");

        RegisteredClient.Api api = new RegisteredClient.Api();
        api.setCode("api-code");
        api.setEncryption(encryption);

        RegisteredClient registeredClient = new RegisteredClient();
        registeredClient.setSm4Key(KEY);
        registeredClient.setSm4Iv(IV);
        registeredClient.setApis(Collections.singletonList(api));
        return registeredClient;
    }
}
