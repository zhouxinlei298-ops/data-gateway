package org.apollo.data.gateway.infrastructure.framework.signature;

/**
 * 管理端签名密钥保护契约。
 *
 * @author zhouxinlei
 * @since 2026-11-13
 */
public interface SignatureSecretProtector {
    /**
     * 加密签名 secret。
     *
     * @param secret 至少 32 字节密钥材料
     * @return 可持久化密文
     */
    String encrypt(byte[] secret);

    /**
     * 解密服务端保存的签名 secret。
     *
     * @param stored 可持久化密文
     * @return 已解码 secret，调用方用完必须清零
     */
    byte[] decrypt(String stored);
}
