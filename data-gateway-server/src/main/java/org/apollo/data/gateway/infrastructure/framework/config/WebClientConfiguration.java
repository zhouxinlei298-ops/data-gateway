package org.apollo.data.gateway.infrastructure.framework.config;

import org.apollo.data.gateway.infrastructure.framework.client.WebClientConfigurationProperties;
import org.apollo.data.gateway.infrastructure.framework.client.WebClientNamedContextFactory;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * description: WebClient 全局配置类，启用 WebClient 配置属性并注册命名上下文工厂
 *
 * @author zhouxinlei
 * @since 2025-06-23 08:49:47
 */
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(WebClientConfigurationProperties.class)
public class WebClientConfiguration {

    /**
     * 创建 WebClient 命名上下文工厂 Bean。
     * <p>
     * 通过该工厂可以为不同的目标服务创建独立的 WebClient 实例，
     * 每个实例拥有独立的 Spring 子上下文和配置。
     * </p>
     *
     * @return WebClient 命名上下文工厂实例
     */
    @Bean
    public WebClientNamedContextFactory getWebClientNamedContextFactory() {
        return new WebClientNamedContextFactory();
    }

}
