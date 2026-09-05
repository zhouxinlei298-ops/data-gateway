package org.apollo.data.gateway.infrastructure.framework.signature;

/**
 * 请求签名算法契约。
 *
 * @author zhouxinlei
 * @since 2026-09-05
 */
public interface SignatureAlgorithm {

    /**
     * 获取协议中的算法名称。
     *
     * @return 算法名称
     */
    String algorithm();

    /**
     * 校验 canonical request 签名。
     *
     * @param canonicalRequest canonical request 字节
     * @param secretKey 密钥字节
     * @param signature 签名字节
     * @return 是否匹配
     */
    boolean verify(byte[] canonicalRequest, byte[] secretKey, byte[] signature);
}
