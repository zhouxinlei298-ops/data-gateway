package org.apollo.open.docking.entity;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 短信发送记录。
 */
public class SmsRecordResponse implements Serializable {

    private static final long serialVersionUID = -3895218713956601549L;

    private Long id;

    private String title;

    private String type;

    private String typeName;

    private Integer status;

    private String context;

    private String templateParam;

    private String receiver;

    private String smsResult;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;

    private String requestId;

    /**
     * 获取短信记录标识。
     *
     * @return 短信记录标识
     */
    public Long getId() {
        return id;
    }

    /**
     * 设置短信记录标识。
     *
     * @param id 短信记录标识
     */
    public void setId(Long id) {
        this.id = id;
    }

    /**
     * 获取短信标题。
     *
     * @return 短信标题
     */
    public String getTitle() {
        return title;
    }

    /**
     * 设置短信标题。
     *
     * @param title 短信标题
     */
    public void setTitle(String title) {
        this.title = title;
    }

    /**
     * 获取短信类型编码。
     *
     * @return 短信类型编码
     */
    public String getType() {
        return type;
    }

    /**
     * 设置短信类型编码。
     *
     * @param type 短信类型编码
     */
    public void setType(String type) {
        this.type = type;
    }

    /**
     * 获取短信类型名称。
     *
     * @return 短信类型名称
     */
    public String getTypeName() {
        return typeName;
    }

    /**
     * 设置短信类型名称。
     *
     * @param typeName 短信类型名称
     */
    public void setTypeName(String typeName) {
        this.typeName = typeName;
    }

    /**
     * 获取发送状态。
     *
     * @return 发送状态
     */
    public Integer getStatus() {
        return status;
    }

    /**
     * 设置发送状态。
     *
     * @param status 发送状态
     */
    public void setStatus(Integer status) {
        this.status = status;
    }

    /**
     * 获取短信内容。
     *
     * @return 短信内容
     */
    public String getContext() {
        return context;
    }

    /**
     * 设置短信内容。
     *
     * @param context 短信内容
     */
    public void setContext(String context) {
        this.context = context;
    }

    /**
     * 获取短信模板参数。
     *
     * @return 短信模板参数
     */
    public String getTemplateParam() {
        return templateParam;
    }

    /**
     * 设置短信模板参数。
     *
     * @param templateParam 短信模板参数
     */
    public void setTemplateParam(String templateParam) {
        this.templateParam = templateParam;
    }

    /**
     * 获取接收人。
     *
     * @return 接收人
     */
    public String getReceiver() {
        return receiver;
    }

    /**
     * 设置接收人。
     *
     * @param receiver 接收人
     */
    public void setReceiver(String receiver) {
        this.receiver = receiver;
    }

    /**
     * 获取短信发送结果。
     *
     * @return 短信发送结果
     */
    public String getSmsResult() {
        return smsResult;
    }

    /**
     * 设置短信发送结果。
     *
     * @param smsResult 短信发送结果
     */
    public void setSmsResult(String smsResult) {
        this.smsResult = smsResult;
    }

    /**
     * 获取创建时间。
     *
     * @return 创建时间
     */
    public LocalDateTime getCreateTime() {
        return createTime;
    }

    /**
     * 设置创建时间。
     *
     * @param createTime 创建时间
     */
    public void setCreateTime(LocalDateTime createTime) {
        this.createTime = createTime;
    }

    /**
     * 获取更新时间。
     *
     * @return 更新时间
     */
    public LocalDateTime getUpdateTime() {
        return updateTime;
    }

    /**
     * 设置更新时间。
     *
     * @param updateTime 更新时间
     */
    public void setUpdateTime(LocalDateTime updateTime) {
        this.updateTime = updateTime;
    }

    /**
     * 获取请求标识。
     *
     * @return 请求标识
     */
    public String getRequestId() {
        return requestId;
    }

    /**
     * 设置请求标识。
     *
     * @param requestId 请求标识
     */
    public void setRequestId(String requestId) {
        this.requestId = requestId;
    }
}
