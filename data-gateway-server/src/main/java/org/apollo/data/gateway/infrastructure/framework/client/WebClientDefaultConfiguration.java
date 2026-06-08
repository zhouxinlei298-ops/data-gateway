package org.apollo.data.gateway.infrastructure.framework.client;

import io.netty.channel.ChannelOption;
import io.netty.handler.timeout.ReadTimeoutHandler;
import io.netty.handler.timeout.WriteTimeoutHandler;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.web.reactive.function.client.ExchangeStrategies;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.netty.http.client.HttpClient;

/**
 * description: WebClient配置类，提供带有重试和断路器功能的WebClient实例
 *
 * @author zhouxinlei
 * @since 2025-06-23 08:48:51
 */
@Slf4j
@Configuration(proxyBeanMethods = false)
public class WebClientDefaultConfiguration {

    /**
     * 创建并配置默认的 WebClient Bean 实例
     * <p>
     * 基于配置属性构建 HttpClient（设置连接超时、读写超时），
     * 并配置 ExchangeStrategies（设置最大内存缓冲区为 16MB），
     * 最终组装为可复用的 WebClient 实例。
     * </p>
     *
     * @param properties WebClient 配置属性，包含连接超时、响应超时等参数
     * @return 配置完成的 WebClient 实例
     */
    @Bean
    public WebClient getWebClient(WebClientConfigurationProperties properties) {

        HttpClient httpClient = configureHttpClient(properties);
        return WebClient.builder()
                .exchangeStrategies(createExchangeStrategies())
                .clientConnector(new ReactorClientHttpConnector(httpClient))
                .build();
    }

    /**
     * 确定服务名称，优先使用环境属性中的名称，否则使用配置中的服务名
     *
     * @param properties  WebClient配置属性类
     * @param environment 上下文环境
     * @return String
     */
    private String determineServiceName(WebClientConfigurationProperties properties, Environment environment) {
        String name = environment.getProperty(WebClientNamedContextFactory.PROPERTY_NAME);
        return StringUtils.isNotEmpty(name) ? name : properties.getServiceName();
    }


    /**
     * 配置HTTP客户端，设置连接超时和读写超时
     *
     * @param properties WebClient配置属性类
     * @return HttpClient
     */
    private HttpClient configureHttpClient(WebClientConfigurationProperties properties) {
        return HttpClient.create()
                .option(ChannelOption.CONNECT_TIMEOUT_MILLIS, (int) properties.getConnectTimeout().toMillis())
                .doOnConnected(connection -> {
                    int timeoutSeconds = (int) properties.getResponseTimeout().getSeconds();
                    connection.addHandlerLast(new ReadTimeoutHandler(timeoutSeconds));
                    connection.addHandlerLast(new WriteTimeoutHandler(timeoutSeconds));
                });
    }

    /**
     * 创建ExchangeStrategies，设置最大内存大小
     *
     * @return ExchangeStrategies
     */
    private ExchangeStrategies createExchangeStrategies() {
        return ExchangeStrategies.builder()
                .codecs(configurer -> configurer
                        .defaultCodecs()
                        .maxInMemorySize(16 * 1024 * 1024))
                .build();
    }
}
