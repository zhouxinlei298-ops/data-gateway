package org.apollo.open.docking.entity;

import java.io.Serializable;
import java.util.Set;
import java.util.TreeMap;

/**
 * 短信发送请求。
 */
public class SmsSendRequest implements Serializable {

    private static final long serialVersionUID = -1674936269602976475L;

    private String requestId;

    private Set<String> phones;

    private TreeMap<String, Object> templateParams;

    private String smsTemplate;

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

    /**
     * 获取接收短信的手机号集合。
     *
     * @return 接收短信的手机号集合
     */
    public Set<String> getPhones() {
        return phones;
    }

    /**
     * 设置接收短信的手机号集合。
     *
     * @param phones 接收短信的手机号集合
     */
    public void setPhones(Set<String> phones) {
        this.phones = phones;
    }

    /**
     * 获取短信模板参数。
     *
     * @return 短信模板参数
     */
    public TreeMap<String, Object> getTemplateParams() {
        return templateParams;
    }

    /**
     * 设置短信模板参数。
     *
     * @param templateParams 短信模板参数
     */
    public void setTemplateParams(TreeMap<String, Object> templateParams) {
        this.templateParams = templateParams;
    }

    /**
     * 获取短信模板标识。
     *
     * @return 短信模板标识
     */
    public String getSmsTemplate() {
        return smsTemplate;
    }

    /**
     * 设置短信模板标识。
     *
     * @param smsTemplate 短信模板标识
     */
    public void setSmsTemplate(String smsTemplate) {
        this.smsTemplate = smsTemplate;
    }
}
