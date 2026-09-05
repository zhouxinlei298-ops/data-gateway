package org.apollo.open.docking.config;

import java.io.Serializable;

/**
 * 数据网关已注册客户端配置。
 *
 * <p>当前版本仅承载配置数据，SDK 尚未基于这些配置实现自动加密、签名或验签。
 */
public class RegisteredClient implements Serializable {

    private static final long serialVersionUID = -5936754992430736274L;

    private String appId;

    private String tenantId;

    private String sm4Key;

    private String sm4Iv;

    private String algorithm;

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
     * 获取预留的入参验签开关。
     *
     * @return 预留的入参验签开关
     */
    public Boolean getVerifySign() {
        return verifySign;
    }

    /**
     * 设置预留的入参验签开关。
     *
     * @param verifySign 预留的入参验签开关
     */
    public void setVerifySign(Boolean verifySign) {
        this.verifySign = verifySign;
    }

    /**
     * 获取预留的出参加签开关。
     *
     * @return 预留的出参加签开关
     */
    public Boolean getAddSign() {
        return addSign;
    }

    /**
     * 设置预留的出参加签开关。
     *
     * @param addSign 预留的出参加签开关
     */
    public void setAddSign(Boolean addSign) {
        this.addSign = addSign;
    }
}
