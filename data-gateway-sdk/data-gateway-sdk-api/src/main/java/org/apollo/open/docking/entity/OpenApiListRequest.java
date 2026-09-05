package org.apollo.open.docking.entity;

import java.io.Serializable;
import java.util.List;

/**
 * 数据网关列表数据推送请求。
 *
 * @param <T> 列表元素类型
 */
public class OpenApiListRequest<T> implements Serializable {

    private static final long serialVersionUID = -8999511137764336775L;

    private List<T> dataList;

    /**
     * 获取业务数据列表。
     *
     * @return 业务数据列表
     */
    public List<T> getDataList() {
        return dataList;
    }

    /**
     * 设置业务数据列表。
     *
     * @param dataList 业务数据列表
     */
    public void setDataList(List<T> dataList) {
        this.dataList = dataList;
    }
}
