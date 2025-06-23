package org.apollo.data.gateway.infrastructure.framework.config;

import org.apollo.data.gateway.infrastructure.framework.client.WebClientConfigurationProperties;
import org.apollo.data.gateway.infrastructure.framework.client.WebClientNamedContextFactory;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * description: WebClientConfiguration
 *
 * @author zhouxinlei
 * @since 2025-06-23 08:49:47
 */
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(WebClientConfigurationProperties.class)
public class WebClientConfiguration {

    @Bean
    public WebClientNamedContextFactory getWebClientNamedContextFactory() {
        return new WebClientNamedContextFactory();
    }

}
