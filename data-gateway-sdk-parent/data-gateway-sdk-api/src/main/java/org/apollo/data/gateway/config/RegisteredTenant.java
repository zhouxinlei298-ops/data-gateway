package org.apollo.data.gateway.config;

import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

/**
 * 租户级请求签名配置。
 *
 * @author zhouxinlei
 * @since 2026-10-20
 */
@Setter
@Getter
public class RegisteredTenant implements Serializable {
    private static final long serialVersionUID = 4732224239154747546L;

    /**
     * 数据网关签名租户身份 Header。
     */
    public static final String TENANT_ID_HEADER = "X-Data-Gateway-Tenant-Id";

    /**
     * 租户ID
     */
    private String tenantId;

    /**
     * 签名配置
     */
    private Signature signature;

    /**
     * Spark Signature v1 凭据。
     */
    @Setter
    @Getter
    public static class Signature implements Serializable {

        private static final long serialVersionUID = -709679642345342573L;
        /**
         * 算法。
         */
        private String algorithm = "SPARK1-HMAC-SHA256";

        /**
         * 访问密钥ID
         */
        private String appKey;

        /**
         * 签名密钥
         */
        private String secret;

        /**
         * 当前签名密钥版本，默认 1。
         */
        private String keyVersion = "1";

    }

}
