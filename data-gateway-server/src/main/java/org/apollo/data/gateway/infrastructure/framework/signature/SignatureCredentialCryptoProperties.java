package org.apollo.data.gateway.infrastructure.framework.signature;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 管理端签名密钥加密配置；口令只来自受保护部署配置。
 *
 * @author zhouxinlei
 * @since 2026-11-13
 */
@Data
@ConfigurationProperties(prefix = "apollo.data-gateway.signature.credential-crypto")
public class SignatureCredentialCryptoProperties {
    /** Base64 口令，解码后至少 32 字节。 */
    private String secretEncryptionKey;
}
