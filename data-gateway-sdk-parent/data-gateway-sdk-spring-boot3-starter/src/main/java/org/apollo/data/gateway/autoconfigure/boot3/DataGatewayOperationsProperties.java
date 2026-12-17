package org.apollo.data.gateway.autoconfigure.boot3;

import org.apollo.data.gateway.config.RegisteredClient;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.ArrayList;
import java.util.List;

/**
 * Spring Boot 3 数据网关操作配置属性。
 */
@ConfigurationProperties(prefix = "apollo.data-gateway")
public class DataGatewayOperationsProperties {

    private String url;

    private int connectTimeout = 15_000;

    private int readTimeout = 15_000;

    private List<RegisteredClient> registeredClients = new ArrayList<>();

    /**
     * 获取数据网关基础地址。
     *
     * @return 数据网关基础地址
     */
    public String getUrl() {
        return url;
    }

    /**
     * 设置数据网关基础地址。
     *
     * @param url 数据网关基础地址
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

    /**
     * 获取已注册客户端配置列表。
     *
     * @return 已注册客户端配置列表
     */
    public List<RegisteredClient> getRegisteredClients() {
        return registeredClients;
    }

    /**
     * 设置已注册客户端配置列表。
     *
     * @param registeredClients 已注册客户端配置列表
     */
    public void setRegisteredClients(List<RegisteredClient> registeredClients) {
        this.registeredClients = registeredClients;
    }
}
