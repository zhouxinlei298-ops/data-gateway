package org.apollo.open.docking.security;

/**
 * 数据网关 V3 请求签名协议常量。
 */
public final class GatewaySignatureConstant {

    /**
     * Content-Digest Header。
     */
    public static final String CONTENT_DIGEST = "Content-Digest";

    /**
     * 请求签名 Header。
     */
    public static final String SIGNATURE = "X-Gateway-Signature";

    /**
     * 签名算法 Header。
     */
    public static final String SIGNATURE_ALGORITHM = "X-Gateway-Signature-Algorithm";

    /**
     * 十进制毫秒时间戳 Header。
     */
    public static final String TIMESTAMP = "X-Gateway-Timestamp";

    /**
     * 防重放随机数 Header。
     */
    public static final String NONCE = "X-Gateway-Nonce";

    /**
     * 签名密钥版本 Header。
     */
    public static final String KEY_VERSION = "X-Gateway-Key-Version";

    private GatewaySignatureConstant() {
    }
}
