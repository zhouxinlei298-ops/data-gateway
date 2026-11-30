package org.apollo.data.gateway.config;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * V3 客户端注册配置。
 *
 * <p>
 * 继承旧版配置以保留 appId、tenantId 及 SM4 参数名称，新增签名与按 API 加密策略。
 *
 * @author zhouxinlei
 * @since 2026-10-20
 * @see PlatformConfig.Config
 */
public class RegisteredClient extends PlatformConfig.Config implements Serializable {

    private static final long serialVersionUID = -5936754992430736274L;

    private List<Api> apis = new ArrayList<>();

    private Signature signature;

    private Boolean verifySign;

    private Boolean addSign;

    /**
     * 获取按 API 编码配置的请求加密策略列表。
     *
     * @return 按 API 编码配置的请求加密策略列表
     */
    public List<Api> getApis() {
        return apis;
    }

    /**
     * 设置按 API 编码配置的请求加密策略列表。
     *
     * @param apis 按 API 编码配置的请求加密策略列表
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
     * 获取旧版请求验签开关，仅为配置兼容保留，V3 不读取该值。
     *
     * @return 旧版请求验签开关
     * @deprecated 验签策略由服务端应用登记配置决定
     */
    @Deprecated
    public Boolean getVerifySign() {
        return verifySign;
    }

    /**
     * 保存旧版请求验签开关，仅为配置兼容保留。
     *
     * @param verifySign 旧版开关值，V3 不读取该值
     * @deprecated 验签策略由服务端应用登记配置决定
     */
    @Deprecated
    public void setVerifySign(Boolean verifySign) {
        this.verifySign = verifySign;
    }

    /**
     * 获取旧版响应签名开关；Spark Signature v1 仅对请求签名。
     *
     * @return 旧版响应签名开关
     * @deprecated Spark Signature v1 不提供响应签名
     */
    @Deprecated
    public Boolean getAddSign() {
        return addSign;
    }

    /**
     * 保存旧版响应签名开关，仅为配置兼容保留。
     *
     * @param addSign 旧版开关值，V3 不读取该值
     * @deprecated Spark Signature v1 不提供响应签名
     */
    @Deprecated
    public void setAddSign(Boolean addSign) {
        this.addSign = addSign;
    }

    /**
     * 按 API 编码维护的请求参数加密策略。
     *
     * @author zhouxinlei
     * @since 2026-10-20
     * @see Serializable
     */
    public static class Api implements Serializable {

        private static final long serialVersionUID = 1L;

        private String code;

        private Encryption encryption;

        /**
         * 获取API 编码。
         *
         * @return API 编码
         */
        public String getCode() {
            return code;
        }

        /**
         * 设置API 编码。
         *
         * @param code API 编码
         */
        public void setCode(String code) {
            this.code = code;
        }

        /**
         * 获取请求参数加密策略。
         *
         * @return 请求参数加密策略
         */
        public Encryption getEncryption() {
            return encryption;
        }

        /**
         * 设置请求参数加密策略。
         *
         * @param encryption 请求参数加密策略
         */
        public void setEncryption(Encryption encryption) {
            this.encryption = encryption;
        }

    }

    /**
     * SM4 请求参数加密配置。
     *
     * @author zhouxinlei
     * @since 2026-10-20
     * @see Serializable
     */
    public static class Encryption implements Serializable {

        private static final long serialVersionUID = 1L;

        private Boolean enabled = Boolean.FALSE;

        private String type = "SM4";

        private String algorithmName = "SM4/CBC/PKCS5PADDING";

        /**
         * 获取是否启用请求参数加密。
         *
         * @return 是否启用请求参数加密
         */
        public Boolean getEnabled() {
            return enabled;
        }

        /**
         * 设置是否启用请求参数加密。
         *
         * @param enabled 是否启用请求参数加密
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
         * 获取加密算法及模式名称。
         *
         * @return 加密算法及模式名称
         */
        public String getAlgorithmName() {
            return algorithmName;
        }

        /**
         * 设置加密算法及模式名称。
         *
         * @param algorithmName 加密算法及模式名称
         */
        public void setAlgorithmName(String algorithmName) {
            this.algorithmName = algorithmName;
        }

    }

    /**
     * SDK 请求签名所需的 Spark Signature v1 登记配置。
     *
     * @author zhouxinlei
     * @since 2026-10-20
     * @see Serializable
     */
    public static class Signature implements Serializable {

        private static final long serialVersionUID = 1L;

        private String algorithm = "SPARK1-HMAC-SHA256";

        private String appKey;

        private String secret;

        private String keyVersion = "1";

        /**
         * 获取请求签名算法名称。
         *
         * @return 请求签名算法名称
         */
        public String getAlgorithm() {
            return algorithm;
        }

        /**
         * 设置请求签名算法名称。
         *
         * @param algorithm 请求签名算法名称
         */
        public void setAlgorithm(String algorithm) {
            this.algorithm = algorithm;
        }

        /**
         * 获取已登记的应用签名凭据标识。
         *
         * @return 已登记的应用签名凭据标识
         */
        public String getAppKey() {
            return appKey;
        }

        /**
         * 设置已登记的应用签名凭据标识。
         *
         * @param appKey 已登记的应用签名凭据标识
         */
        public void setAppKey(String appKey) {
            this.appKey = appKey;
        }

        /**
         * 获取应用签名密钥，仅用于请求签名，不应记录到日志。
         *
         * @return 应用签名密钥，仅用于请求签名，不应记录到日志
         */
        public String getSecret() {
            return secret;
        }

        /**
         * 设置应用签名密钥，仅用于请求签名，不应记录到日志。
         *
         * @param secret 应用签名密钥，仅用于请求签名，不应记录到日志
         */
        public void setSecret(String secret) {
            this.secret = secret;
        }

        /**
         * 获取当前签名密钥版本，必须与服务端登记版本一致。
         *
         * @return 无前导零的正十进制密钥版本，默认 1
         */
        public String getKeyVersion() {
            return keyVersion;
        }

        /**
         * 设置当前签名密钥版本。
         *
         * @param keyVersion 无前导零的正十进制密钥版本
         */
        public void setKeyVersion(String keyVersion) {
            this.keyVersion = keyVersion;
        }

    }

}
