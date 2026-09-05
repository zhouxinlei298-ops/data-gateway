package org.apollo.open.docking.config;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * 数据网关已注册客户端配置。
 *
 * <p>SM4 配置用于 V3 按 API 策略自动加密请求参数；V3 签名配置由 {@link Signature} 提供。</p>
 */
public class RegisteredClient implements Serializable {

    private static final long serialVersionUID = -5936754992430736274L;

    private String appId;

    private String tenantId;

    private String sm4Key;

    private String sm4Iv;

    private String algorithm;

    private List<Api> apis = new ArrayList<>();

    private Signature signature;

    private Boolean verifySign;

    private Boolean addSign;

    /**
     * 获取应用标识。
     *
     * @return 应用标识
     */
    public String getAppId() {
        return appId;
    }

    /**
     * 设置应用标识。
     *
     * @param appId 应用标识
     */
    public void setAppId(String appId) {
        this.appId = appId;
    }

    /**
     * 获取租户标识。
     *
     * @return 租户标识
     */
    public String getTenantId() {
        return tenantId;
    }

    /**
     * 设置租户标识。
     *
     * @param tenantId 租户标识
     */
    public void setTenantId(String tenantId) {
        this.tenantId = tenantId;
    }

    /**
     * 获取 SM4 加密密钥。
     *
     * @return SM4 加密密钥
     */
    public String getSm4Key() {
        return sm4Key;
    }

    /**
     * 设置 SM4 加密密钥。
     *
     * @param sm4Key SM4 加密密钥
     */
    public void setSm4Key(String sm4Key) {
        this.sm4Key = sm4Key;
    }

    /**
     * 获取 SM4 加密初始向量。
     *
     * @return SM4 加密初始向量
     */
    public String getSm4Iv() {
        return sm4Iv;
    }

    /**
     * 设置 SM4 加密初始向量。
     *
     * @param sm4Iv SM4 加密初始向量
     */
    public void setSm4Iv(String sm4Iv) {
        this.sm4Iv = sm4Iv;
    }

    /**
     * 获取加密算法名称。
     *
     * @return 加密算法名称
     */
    public String getAlgorithm() {
        return algorithm;
    }

    /**
     * 设置加密算法名称。
     *
     * @param algorithm 加密算法名称
     */
    public void setAlgorithm(String algorithm) {
        this.algorithm = algorithm;
    }

    /**
     * 获取应用下的 API 安全策略。
     *
     * @return API 安全策略
     */
    public List<Api> getApis() {
        return apis;
    }

    /**
     * 设置应用下的 API 安全策略。
     *
     * @param apis API 安全策略
     */
    public void setApis(List<Api> apis) {
        this.apis = apis;
    }

    /**
     * 获取 V3 请求签名配置。
     *
     * @return V3 请求签名配置
     */
    public Signature getSignature() {
        return signature;
    }

    /**
     * 设置 V3 请求签名配置。
     *
     * @param signature V3 请求签名配置
     */
    public void setSignature(Signature signature) {
        this.signature = signature;
    }

    /**
     * 获取已废弃的入参验签开关。
     *
     * @return 已废弃的入参验签开关
     * @deprecated V3 由服务端签名配置决定是否验签，客户端开关不再参与协议
     */
    @Deprecated
    public Boolean getVerifySign() {
        return verifySign;
    }

    /**
     * 设置已废弃的入参验签开关。
     *
     * @param verifySign 已废弃的入参验签开关
     * @deprecated V3 由服务端签名配置决定是否验签，客户端开关不再参与协议
     */
    @Deprecated
    public void setVerifySign(Boolean verifySign) {
        this.verifySign = verifySign;
    }

    /**
     * 获取已废弃的出参加签开关。
     *
     * @return 已废弃的出参加签开关
     * @deprecated V3 请求签名由 SDK 根据签名配置自动完成
     */
    @Deprecated
    public Boolean getAddSign() {
        return addSign;
    }

    /**
     * 设置已废弃的出参加签开关。
     *
     * @param addSign 已废弃的出参加签开关
     * @deprecated V3 请求签名由 SDK 根据签名配置自动完成
     */
    @Deprecated
    public void setAddSign(Boolean addSign) {
        this.addSign = addSign;
    }

    /**
     * 应用下单个 API 的客户端安全策略。
     */
    public static class Api implements Serializable {

        private static final long serialVersionUID = 1L;

        private String code;

        private Encryption encryption;

        /**
         * 获取开放接口编码。
         *
         * @return 开放接口编码
         */
        public String getCode() {
            return code;
        }

        /**
         * 设置开放接口编码。
         *
         * @param code 开放接口编码
         */
        public void setCode(String code) {
            this.code = code;
        }

        /**
         * 获取加密策略。
         *
         * @return 加密策略
         */
        public Encryption getEncryption() {
            return encryption;
        }

        /**
         * 设置加密策略。
         *
         * @param encryption 加密策略
         */
        public void setEncryption(Encryption encryption) {
            this.encryption = encryption;
        }
    }

    /**
     * V3 请求参数加密策略。
     */
    public static class Encryption implements Serializable {

        private static final long serialVersionUID = 1L;

        private Boolean enabled = Boolean.FALSE;

        private String type = "SM4";

        private String algorithmName = "SM4/ECB/PKCS5PADDING";

        /**
         * 获取是否加密请求参数。
         *
         * @return 是否加密请求参数
         */
        public Boolean getEnabled() {
            return enabled;
        }

        /**
         * 设置是否加密请求参数。
         *
         * @param enabled 是否加密请求参数
         */
        public void setEnabled(Boolean enabled) {
            this.enabled = enabled;
        }

        /**
         * 获取加密类型。
         *
         * @return 加密类型
         */
        public String getType() {
            return type;
        }

        /**
         * 设置加密类型。
         *
         * @param type 加密类型
         */
        public void setType(String type) {
            this.type = type;
        }

        /**
         * 获取服务端配置的 SM4 算法全名。
         *
         * @return SM4 算法全名
         */
        public String getAlgorithmName() {
            return algorithmName;
        }

        /**
         * 设置服务端配置的 SM4 算法全名。
         *
         * @param algorithmName SM4 算法全名
         */
        public void setAlgorithmName(String algorithmName) {
            this.algorithmName = algorithmName;
        }
    }

    /**
     * V3 请求签名配置。
     */
    public static class Signature implements Serializable {

        private static final long serialVersionUID = 1L;

        /**
         * 默认使用第一版协议支持的签名算法。
         */
        private String algorithm = "HMAC-SHA256";

        /**
         * 兼容单密钥配置的密钥版本。
         */
        private Integer keyVersion = 1;

        /**
         * 多密钥配置下当前发送使用的密钥版本。
         */
        private Integer activeKeyVersion;

        /**
         * 多版本签名密钥配置。
         */
        private List<Key> keys = new ArrayList<>();

        /**
         * 服务端应用签名 key。
         */
        private String appKey;

        /**
         * 兼容单密钥配置的 HMAC 密钥。
         */
        private String secret;

        /**
         * 获取签名算法。
         *
         * @return 签名算法
         */
        public String getAlgorithm() {
            return algorithm;
        }

        /**
         * 设置签名算法。
         *
         * @param algorithm 签名算法
         */
        public void setAlgorithm(String algorithm) {
            this.algorithm = algorithm;
        }

        /**
         * 获取签名密钥版本。
         *
         * @return 签名密钥版本
         */
        public Integer getKeyVersion() {
            return keyVersion;
        }

        /**
         * 设置签名密钥版本。
         *
         * @param keyVersion 签名密钥版本
         */
        public void setKeyVersion(Integer keyVersion) {
            this.keyVersion = keyVersion;
        }

    /**
     * 获取当前发送请求使用的签名密钥版本。
     *
     * @return 当前签名密钥版本
     */
    public Integer getActiveKeyVersion() {
        return activeKeyVersion;
    }

    /**
     * 设置当前发送请求使用的签名密钥版本。
     *
     * @param activeKeyVersion 当前签名密钥版本
     */
    public void setActiveKeyVersion(Integer activeKeyVersion) {
        this.activeKeyVersion = activeKeyVersion;
    }

    /**
     * 获取多版本签名密钥配置。
     *
     * @return 多版本签名密钥配置
     */
    public List<Key> getKeys() {
        return keys;
    }

    /**
     * 设置多版本签名密钥配置。
     *
     * @param keys 多版本签名密钥配置
     */
    public void setKeys(List<Key> keys) {
        this.keys = keys;
    }

        /**
         * 获取服务端应用签名 key。
         *
         * @return 服务端应用签名 key
         */
        public String getAppKey() {
            return appKey;
        }

        /**
         * 设置服务端应用签名 key。
         *
         * @param appKey 服务端应用签名 key
         */
        public void setAppKey(String appKey) {
            this.appKey = appKey;
        }

        /**
         * 获取 HMAC 密钥。
         *
         * @return HMAC 密钥
         */
        public String getSecret() {
            return secret;
        }

        /**
         * 设置 HMAC 密钥。
         *
         * @param secret HMAC 密钥
         */
        public void setSecret(String secret) {
            this.secret = secret;
        }

        /**
         * 单个版本的签名密钥。
         */
        public static class Key implements Serializable {

            private static final long serialVersionUID = 1L;

            private Integer keyVersion;

            private String secret;

            /**
             * 获取签名密钥版本。
             *
             * @return 签名密钥版本
             */
            public Integer getKeyVersion() {
                return keyVersion;
            }

            /**
             * 设置签名密钥版本。
             *
             * @param keyVersion 签名密钥版本
             */
            public void setKeyVersion(Integer keyVersion) {
                this.keyVersion = keyVersion;
            }

            /**
             * 获取当前版本 HMAC 密钥。
             *
             * @return 当前版本 HMAC 密钥
             */
            public String getSecret() {
                return secret;
            }

            /**
             * 设置当前版本 HMAC 密钥。
             *
             * @param secret 当前版本 HMAC 密钥
             */
            public void setSecret(String secret) {
                this.secret = secret;
            }
        }
    }
}
