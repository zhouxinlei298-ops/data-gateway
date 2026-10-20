package org.apollo.open.docking.security;

/**
 * 数据网关 V3 请求签名协议常量。
 *
 * @deprecated V3 已改用 spark-signature-core 定义的 Spark Signature v1 请求头。
 * @author zhouxinlei
 * @since 2026-10-20
 * @see com.github.sparkzxl.signature.core.SignatureHeaderNames
 */
@Deprecated
public final class GatewaySignatureConstant {

    /**
     * 请求内容摘要头。
     */
    @Deprecated
    public static final String CONTENT_DIGEST = "Content-Digest";

    /**
     * 请求签名 Header。
     */
    @Deprecated
    public static final String SIGNATURE = "X-Gateway-Signature";

    /**
     * 签名算法 Header。
     */
    @Deprecated
    public static final String SIGNATURE_ALGORITHM = "X-Gateway-Signature-Algorithm";

    /**
     * 十进制毫秒时间戳 Header。
     */
    @Deprecated
    public static final String TIMESTAMP = "X-Gateway-Timestamp";

    /**
     * 防重放随机数 Header。
     */
    @Deprecated
    public static final String NONCE = "X-Gateway-Nonce";

    /**
     * 签名密钥版本 Header。
     */
    @Deprecated
    public static final String KEY_VERSION = "X-Gateway-Key-Version";

    private GatewaySignatureConstant() {
    }

}
