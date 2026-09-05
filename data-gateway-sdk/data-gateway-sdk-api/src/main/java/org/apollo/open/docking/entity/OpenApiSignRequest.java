package org.apollo.open.docking.entity;

/**
 * 数据网关带签名信息的开放接口请求。
 *
 * <p>当前版本中的 {@code timestamp}、{@code nonce}、{@code sign} 仅作为请求字段透传，
 * SDK 不会自动生成，服务端也未实现验签和防重放校验。
 */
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
     * 判断服务端是否校验签名。
     *
     * @return 需要校验签名时返回 {@code true}
     */
    public Boolean getVerifySign() {
        return verifySign;
    }

    /**
     * 设置服务端是否校验签名。
     *
     * @param verifySign 服务端是否校验签名
     */
    public void setVerifySign(Boolean verifySign) {
        this.verifySign = verifySign;
    }

    /**
     * 判断是否自动生成签名。
     *
     * @return 需要自动生成签名时返回 {@code true}
     */
    public Boolean getAddSign() {
        return addSign;
    }

    /**
     * 设置是否自动生成签名。
     *
     * @param addSign 是否自动生成签名
     */
    public void setAddSign(Boolean addSign) {
        this.addSign = addSign;
    }
}
