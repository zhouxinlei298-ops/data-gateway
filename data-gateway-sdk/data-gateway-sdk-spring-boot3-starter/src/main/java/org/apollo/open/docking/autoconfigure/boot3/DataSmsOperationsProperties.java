package org.apollo.open.docking.autoconfigure.boot3;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Spring Boot 3 短信操作配置属性。
 *
 * @author zhouxinlei
 * @since 2026-10-20
 * @see DataSmsOperationsAutoConfiguration
 */
@ConfigurationProperties(prefix = "apollo.data-sms")
public class DataSmsOperationsProperties {

    private String url;

    private int connectTimeout = 15_000;

    private int readTimeout = 15_000;

    /**
     * 获取短信服务基础地址。
     *
     * @return 短信服务基础地址
     */
    public String getUrl() {
        return url;
    }

    /**
     * 设置短信服务基础地址。
     *
     * @param url 短信服务基础地址
     */
    public void setUrl(String url) {
        this.url = url;
    }

    /**
     * 获取连接超时时间。
     *
     * @return 连接超时时间，单位毫秒
     */
    public int getConnectTimeout() {
        return connectTimeout;
    }

    /**
     * 设置连接超时时间。
     *
     * @param connectTimeout 连接超时时间，单位毫秒
     */
    public void setConnectTimeout(int connectTimeout) {
        this.connectTimeout = connectTimeout;
    }

    /**
     * 获取读取超时时间。
     *
     * @return 读取超时时间，单位毫秒
     */
    public int getReadTimeout() {
        return readTimeout;
    }

    /**
     * 设置读取超时时间。
     *
     * @param readTimeout 读取超时时间，单位毫秒
     */
    public void setReadTimeout(int readTimeout) {
        this.readTimeout = readTimeout;
    }

}
