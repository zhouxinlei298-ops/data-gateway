package org.apollo.data.gateway.infrastructure.framework.signature;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

/**
 * 管理端签名密钥的 AES-GCM 加密保护。
 *
 * @author zhouxinlei
 * @since 2026-11-13
 */
public final class SignatureSecretCipher implements SignatureSecretProtector, AutoCloseable {
    /** 加密存储格式前缀，未带前缀的值兼容存量明文但新写入必须加密。 */
    public static final String PREFIX = "spark-gateway-secret-v1:";
    private static final int IV_LENGTH = 12;
    private static final int TAG_BITS = 128;

    private final SecretKeySpec key;
    private final SecureRandom random = new SecureRandom();

    /**
     * 使用受保护部署口令派生 AES 密钥。
     *
     * @param configuredKeyBase64 Base64 口令，解码后至少 32 字节
     */
    public SignatureSecretCipher(String configuredKeyBase64) {
        if (configuredKeyBase64 == null || configuredKeyBase64.isBlank()) {
            throw new IllegalStateException("signature credential encryption key is required");
        }
        byte[] configured = Base64.getDecoder().decode(configuredKeyBase64);
        try {
            if (configured.length < 32) {
                throw new IllegalStateException(
                        "signature credential encryption key must contain at least 32 bytes");
            }
            byte[] derived = sha256("data-gateway.signature-credential.v1"
                    .getBytes(StandardCharsets.UTF_8), configured);
            this.key = new SecretKeySpec(derived, "AES");
            Arrays.fill(derived, (byte) 0);
        } finally {
            Arrays.fill(configured, (byte) 0);
        }
    }

    /**
     * 使用随机 IV 加密 secret，输出带格式前缀的存储文本。
     *
     * @param secret 至少 32 字节密钥材料
     * @return spark-gateway-secret-v1 前缀的 Base64 密文
     */
    public String encrypt(byte[] secret) {
        if (secret == null || secret.length < 32) {
            throw new IllegalArgumentException("secret must contain at least 32 bytes");
        }
        try {
            byte[] iv = new byte[IV_LENGTH];
            random.nextBytes(iv);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(TAG_BITS, iv));
            byte[] encrypted = cipher.doFinal(secret);
            byte[] payload = new byte[iv.length + encrypted.length];
            System.arraycopy(iv, 0, payload, 0, iv.length);
            System.arraycopy(encrypted, 0, payload, iv.length, encrypted.length);
            return PREFIX + Base64.getEncoder().encodeToString(payload);
        } catch (Exception error) {
            throw new IllegalStateException("unable to protect signature secret", error);
        }
    }

    /**
     * 解密服务端保存的加密 secret。
     *
     * @param stored 带格式前缀的存储文本
     * @return 已解码 secret，调用方用完必须清零
     */
    public byte[] decrypt(String stored) {
        if (stored == null || !stored.startsWith(PREFIX)) {
            throw new IllegalArgumentException("unsupported protected signature secret");
        }
        try {
            byte[] payload = Base64.getDecoder().decode(stored.substring(PREFIX.length()));
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, key,
                    new GCMParameterSpec(TAG_BITS, payload, 0, IV_LENGTH));
            return cipher.doFinal(payload, IV_LENGTH, payload.length - IV_LENGTH);
        } catch (Exception error) {
            throw new IllegalStateException("unable to read protected signature secret", error);
        }
    }

    /** 从部署口令派生 AES-256 密钥。 */
    private static byte[] sha256(byte[] domain, byte[] material) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            digest.update(domain);
            return digest.digest(material);
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException("SHA-256 is unavailable", impossible);
        }
    }

    /** 清零派生密钥内存副本。 */
    @Override
    public void close() {
        Arrays.fill(key.getEncoded(), (byte) 0);
    }
}
