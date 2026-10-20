package org.apollo.open.docking.entity;

/**
 * 数据网关带废弃签名字段的开放接口请求。
 *
 * @deprecated V3 签名材料只放在 Header，请使用 {@link OpenApiBasicRequest} 调用 V2，
 * 或使用 {@link OpenApiV3DataRequest} 调用 V3。
 */
@Deprecated
public class OpenApiSignRequest extends OpenApiBasicRequest {

    private static final long serialVersionUID = 6070859667205120868L;
    private String timestamp;

    private String nonce;

    private String sign;

    private Boolean verifySign = Boolean.TRUE;

    private Boolean addSign = Boolean.FALSE;

    /**
     * 获取预留的签名时间戳。
     *
     * @return 预留的签名时间戳，当前 SDK 不自动生成
     */
    public String getTimestamp() {
        return timestamp;
    }

    /**
     * 设置预留的签名时间戳。
     *
     * @param timestamp 预留的签名时间戳
     */
    public void setTimestamp(String timestamp) {
        this.timestamp = timestamp;
    }

    /**
     * 获取预留的随机数。
     *
     * @return 预留的随机数，当前 SDK 不自动生成
     */
    public String getNonce() {
        return nonce;
    }

    /**
     * 设置预留的随机数。
     *
     * @param nonce 预留的随机数
     */
    public void setNonce(String nonce) {
        this.nonce = nonce;
    }

    /**
     * 获取预留的请求签名。
     *
     * @return 预留的请求签名，当前 SDK 不自动生成
     */
    public String getSign() {
        return sign;
    }

    /**
     * 设置预留的请求签名。
     *
     * @param sign 预留的请求签名
     */
    public void setSign(String sign) {
        this.sign = sign;
    }

    /**
     * 获取预留的服务端验签开关。
     *
     * @return 预留的服务端验签开关
     */
    public Boolean getVerifySign() {
        return verifySign;
    }

    /**
     * 设置预留的服务端验签开关。
     *
     * @param verifySign 预留的服务端验签开关
     */
    public void setVerifySign(Boolean verifySign) {
        this.verifySign = verifySign;
    }

    /**
     * 获取预留的自动生成签名开关。
     *
     * @return 预留的自动生成签名开关
     */
    public Boolean getAddSign() {
        return addSign;
    }

    /**
     * 设置预留的自动生成签名开关。
     *
     * @param addSign 预留的自动生成签名开关
     */
    public void setAddSign(Boolean addSign) {
        this.addSign = addSign;
    }
}
