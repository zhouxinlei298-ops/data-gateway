package org.apollo.data.gateway.infrastructure.framework.signature;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.util.unit.DataSize;

import java.time.Duration;

/**
 * V3 请求签名配置。
 *
 * @author zhouxinlei
 * @since 2026-09-05
 */
@Data
@ConfigurationProperties(prefix = "apollo.data-gateway.signature")
public class SignatureProperties {

    /**
     * 允许的客户端与服务端时间偏差。
     */
    private Duration timestampSkew = Duration.ofMinutes(5);

    /**
     * nonce 在 Redis 中的保留时间，应大于时间窗口的两倍。
     */
    private Duration nonceTtl = Duration.ofMinutes(10);

    /**
     * V3 原始请求 body 最大缓存大小。
     */
    private DataSize maxBodySize = DataSize.ofMegabytes(1);
}
