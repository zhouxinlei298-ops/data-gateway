package org.apollo.data.gateway.client.security;

import java.security.SecureRandom;

/**
 * V3 防重放 nonce 生成器。
 */
public class NonceGenerator {

    private final SecureRandom secureRandom;

    /**
     * 创建默认安全随机源生成器。
     */
    public NonceGenerator() {
        this(new SecureRandom());
    }

    /**
     * 创建指定安全随机源的生成器。
     *
     * @param secureRandom 安全随机源
     */
    public NonceGenerator(SecureRandom secureRandom) {
        this.secureRandom = secureRandom;
    }

    /**
     * 生成 16 字节随机数的 32 位十六进制表示。
     *
     * @return nonce
     */
    public String generate() {
        byte[] bytes = new byte[16];
        secureRandom.nextBytes(bytes);
        StringBuilder nonce = new StringBuilder(32);
        for (byte item : bytes) {
            nonce.append(String.format("%02x", new Object[]{Integer.valueOf(item & 0xff)}));
        }
        return nonce.toString();
    }
}
