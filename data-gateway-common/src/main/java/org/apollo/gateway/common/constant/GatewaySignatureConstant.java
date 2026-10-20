package org.apollo.gateway.common.constant;

/**
 * V3 请求签名协议常量。
 * <p>签名认证材料只允许通过 Header 传输，避免请求 body 混入协议字段。</p>
 *
 * @author zhouxinlei
 * @since 2026-09-05
 */
public interface GatewaySignatureConstant {

    /**
     * 第一版 V3 请求签名算法。
     */
    String HMAC_SHA256_ALGORITHM = "HMAC-SHA256";

    /**
     * Content-Digest Header，格式为 sha-256=:Base64(SHA256(bodyBytes)):。
     */
    String CONTENT_DIGEST = "Content-Digest";

    /**
     * 请求签名 Header，值为 Base64 编码后的签名结果。
     */
    String SIGNATURE = "X-Gateway-Signature";

    /**
     * 签名算法 Header，第一阶段固定支持 HMAC-SHA256。
     */
    String SIGNATURE_ALGORITHM = "X-Gateway-Signature-Algorithm";

    /**
     * 十进制毫秒时间戳 Header。
     */
    String TIMESTAMP = "X-Gateway-Timestamp";

    /**
     * 防重放随机数 Header。
     */
    String NONCE = "X-Gateway-Nonce";

    /**
     * 签名密钥版本 Header。
     */
    String KEY_VERSION = "X-Gateway-Key-Version";

    /**
     * Servlet request 与 ServerApiDataExchange 之间传递原始 body bytes 的属性名。
     */
    String GATEWAY_RAW_REQUEST_BODY = "gateway_raw_request_body";
}
