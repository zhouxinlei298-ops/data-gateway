package org.apollo.data.gateway.infrastructure.framework.client;

import org.springframework.cloud.context.named.NamedContextFactory;
import org.springframework.web.reactive.function.client.WebClient;

/**
 * description: WebClientNamedContextFactory
 *
 * @author zhouxinlei
 * @since 2025-06-23 08:49:09
 */
public class WebClientNamedContextFactory extends NamedContextFactory<WebClientSpecification> {
    public static final String NAMESPACE = "webclient";
    public static final String PROPERTY_NAME = NAMESPACE + ".name";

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
