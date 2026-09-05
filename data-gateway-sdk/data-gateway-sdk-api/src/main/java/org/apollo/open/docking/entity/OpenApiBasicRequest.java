package org.apollo.open.docking.entity;

import java.io.Serializable;

/**
 * 数据网关开放接口基础请求。
 */
public class OpenApiBasicRequest implements Serializable {

    private static final long serialVersionUID = -4838798431516615292L;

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
     * 获取加密后的业务参数。
     *
     * @return 加密后的业务参数
     */
    public String getParam() {
        return param;
    }

    /**
     * 设置加密后的业务参数。
     *
     * @param param 加密后的业务参数
     */
    public void setParam(String param) {
        this.param = param;
    }
}
