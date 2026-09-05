package org.apollo.open.docking.entity;

import java.io.Serializable;

/**
 * 历史遗留的单对象推送请求。
 *
 * @param <T> 业务数据类型
 */
@Deprecated
public class OpenApiDataRequest<T> implements Serializable {

    private static final long serialVersionUID = 1L;

    private T dataInfo;

    /**
     * 获取业务数据。
     *
     * @return 业务数据
     */
    public T getDataInfo() {
        return dataInfo;
    }

    /**
     * 设置业务数据。
     *
     * @param dataInfo 业务数据
     */
    public void setDataInfo(T dataInfo) {
        this.dataInfo = dataInfo;
    }
}
