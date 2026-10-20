package org.apollo.data.gateway.infrastructure.framework.signature;

import java.time.Duration;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.util.unit.DataSize;

/**
 * V3 的 Spark Signature v1 验签配置。
 *
 * @author zhouxinlei
 * @since 2026-10-20
 * @see RequestSignatureVerifyExecutor
 */
@Data
@ConfigurationProperties(prefix = "apollo.data-gateway.signature")
public class SignatureProperties {

    /** 请求时间戳允许的最大偏差。 */
    private Duration timestampSkew = Duration.ofMinutes(5);

    /** nonce 防重放记录的存活时间。 */
    private Duration nonceTtl = Duration.ofMinutes(10);

    /** 参与验签的最大请求体大小。 */
    private DataSize maxBodySize = DataSize.ofMegabytes(1);

    /**
     * 签名凭据作用域的地域，客户端与服务端必须一致。
     */
    private String region = "spark";

    /**
     * 签名凭据作用域的服务名，客户端与服务端必须一致。
     */
    private String service = "data-gateway";

}
