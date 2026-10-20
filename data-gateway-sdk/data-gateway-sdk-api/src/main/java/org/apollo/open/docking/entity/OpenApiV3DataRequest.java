package org.apollo.open.docking.entity;

import java.io.Serializable;

/**
 * 数据网关 V3 数据推送请求。
 *
 * <p>V3 的签名材料全部放在 Header，请求 body 只保留业务路由字段。</p>
 */
public class OpenApiV3DataRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    private String code;

    private String param;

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
     * 获取业务参数。API 开启加密时传入明文，由 SDK 加密后发送；关闭加密时直接传输。
     *
     * @return 业务参数
     */
    public String getParam() {
        return param;
    }

    /**
     * 设置业务参数。
     *
     * @param param 业务参数
     */
    public void setParam(String param) {
        this.param = param;
    }
}
