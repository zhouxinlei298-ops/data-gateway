package org.apollo.data.gateway.infrastructure.framework.client;

import org.springframework.cloud.context.named.NamedContextFactory;
import org.springframework.web.reactive.function.client.WebClient;

/**
 * WebClient 命名上下文工厂，用于为每个服务名称创建独立的 Spring 子上下文。
 * <p>
 * 继承自 Spring Cloud 的 {@link NamedContextFactory}，每个命名的 WebClient 实例
 * 拥有独立的 ApplicationContext，从而实现不同服务间的配置隔离。
 * 子上下文默认使用 {@link WebClientDefaultConfiguration} 作为基础配置类。
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-23 08:49:09
 */
public class WebClientNamedContextFactory extends NamedContextFactory<WebClientSpecification> {

    /**
     * 命名空间标识，用于 Spring Cloud 子上下文的命名前缀
     */
    public static final String NAMESPACE = "webclient";

    /**
     * 子上下文中用于传递服务名称的属性键
     */
    public static final String PROPERTY_NAME = NAMESPACE + ".name";

    /**
     * 构造函数，初始化命名上下文工厂。
     * <p>
     * 指定默认配置类为 {@link WebClientDefaultConfiguration}，
     * 命名空间为 "webclient"，属性名为 "webclient.name"。
     * </p>
     */
    public WebClientNamedContextFactory() {
        super(WebClientDefaultConfiguration.class, NAMESPACE, PROPERTY_NAME);
    }

    /**
     * 获取 WebClient
     *
     * @param name 名称
     * @return WebClient
     */
    public WebClient getWebClient(String name) {
        return getInstance(name, WebClient.class);
    }
}
