package org.apollo.gateway.common.constant;

/**
 * 数据网关签名集成常量；线协议及签名算法由 Spark Signature 定义。
 *
 * @author zhouxinlei
 * @since 2026-10-20
 * @see com.github.sparkzxl.signature.core.SignatureHeaderNames
 */
public interface GatewaySignatureConstant {

    /**
     * 已签名的业务应用标识请求头，用于绑定签名凭据与网关应用。
     */
    String APP_ID_HEADER = "appId";

    /**
     * 数据网关签名租户身份请求头。
     */
    String SIGNATURE_TENANT_ID_HEADER = "X-Data-Gateway-Tenant-Id";

    /**
     * Spark Signature v1 算法标识。
     */
    String SPARK1_HMAC_SHA256_ALGORITHM = "SPARK1-HMAC-SHA256";

    /**
     * 保存实际接收请求体字节的 Servlet 请求属性名。
     */
    String GATEWAY_RAW_REQUEST_BODY = "gateway_raw_request_body";

}
