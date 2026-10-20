package org.apollo.open.docking.entity;

import java.io.Serializable;
import java.util.List;

/**
 * 批量短信发送请求。
 */
public class SmsSendBatchRequest implements Serializable {

    private static final long serialVersionUID = -5999042204872701286L;

    private List<SmsSendRequest> smsSendList;

    /**
     * 获取批量短信发送请求列表。
     *
     * @return 批量短信发送请求列表
     */
    public List<SmsSendRequest> getSmsSendList() {
        return smsSendList;
    }

    /**
     * 设置批量短信发送请求列表。
     *
     * @param smsSendList 批量短信发送请求列表
     */
    public void setSmsSendList(List<SmsSendRequest> smsSendList) {
        this.smsSendList = smsSendList;
    }
}
