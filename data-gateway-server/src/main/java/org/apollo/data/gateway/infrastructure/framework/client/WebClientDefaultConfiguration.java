package org.apollo.data.gateway.infrastructure.framework.client;

import com.alibaba.fastjson.JSON;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import io.github.resilience4j.core.ConfigurationNotFoundException;
import io.github.resilience4j.retry.Retry;
import io.github.resilience4j.retry.RetryConfig;
import io.github.resilience4j.retry.RetryRegistry;
import io.netty.channel.ChannelOption;
import io.netty.handler.timeout.ReadTimeoutException;
import io.netty.handler.timeout.ReadTimeoutHandler;
import io.netty.handler.timeout.WriteTimeoutHandler;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.cloud.client.DefaultServiceInstance;
import org.springframework.cloud.client.ServiceInstance;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpMethod;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.web.reactive.function.client.*;
import reactor.netty.http.client.HttpClient;

import java.net.URI;

/**
 * description: WebClient配置类，提供带有重试和断路器功能的WebClient实例
 *
 * @author zhouxinlei
 * @since 2025-06-23 08:48:51
 */
@Slf4j
@Configuration(proxyBeanMethods = false)
public class WebClientDefaultConfiguration {

    @Bean
    public WebClient getWebClient(WebClientConfigurationProperties properties,
                                  Environment environment,
                                  RetryRegistry retryRegistry,
                                  CircuitBreakerRegistry circuitBreakerRegistry) {

        String serviceName = determineServiceName(properties, environment);
        HttpClient httpClient = configureHttpClient(properties);

        return WebClient.builder()
                .exchangeStrategies(createExchangeStrategies())
                .clientConnector(new ReactorClientHttpConnector(httpClient))
                .filter(createCircuitBreakerFilter(serviceName, circuitBreakerRegistry, properties))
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

    /**
     * 创建重试过滤器
     *
     * @param retry 重试
     * @return ExchangeFilterFunction
     */
    private ExchangeFilterFunction createRetryFilter(Retry retry) {
        return (clientRequest, exchangeFunction) -> exchangeFunction
                .exchange(clientRequest)
                .transform(ClientResponseRetryOperator.of(retry));
    }

    /**
     * 创建断路器过滤器
     *
     * @param serviceName            服务名称
     * @param circuitBreakerRegistry 断路器
     * @param properties             WebClient配置属性类
     * @return ExchangeFilterFunction
     */
    private ExchangeFilterFunction createCircuitBreakerFilter(String serviceName,
                                                              CircuitBreakerRegistry circuitBreakerRegistry,
                                                              WebClientConfigurationProperties properties) {
        return (clientRequest, exchangeFunction) -> {
            ServiceInstance serviceInstance = getServiceInstance(clientRequest);
            String instanceId = generateInstanceId(clientRequest);

            CircuitBreaker circuitBreaker = getCircuitBreaker(circuitBreakerRegistry, instanceId, serviceName);
            log.info("WebClient断路器 [{}-{}] 状态: {}, 指标: {}",
                    serviceName, instanceId, circuitBreaker.getState(),
                    JSON.toJSONString(circuitBreaker.getMetrics()));

            return exchangeFunction.exchange(clientRequest)
                    .transform(ClientResponseCircuitBreakerOperator.of(circuitBreaker, serviceInstance, properties));
        };
    }

    /**
     * 生成断路器实例ID
     *
     * @param clientRequest 请求
     * @return String
     */
    private String generateInstanceId(ClientRequest clientRequest) {
        URI uri = clientRequest.url();
        return uri.getHost() + ":" + uri.getPort() + uri.getPath();
    }

    /**
     * 获取或创建断路器实例
     *
     * @param circuitBreakerRegistry 断路器
     * @param instanceId             实例ID
     * @param configName             断路器配置名称
     * @return CircuitBreaker
     */
    private CircuitBreaker getCircuitBreaker(CircuitBreakerRegistry circuitBreakerRegistry, String instanceId, String configName) {
        try {
            return circuitBreakerRegistry.circuitBreaker(instanceId, configName);
        } catch (ConfigurationNotFoundException e) {
            log.warn("使用默认断路器配置，找不到配置: {}", configName);
            return circuitBreakerRegistry.circuitBreaker(instanceId);
        }
    }

    /**
     * 创建服务实例
     */
    private ServiceInstance getServiceInstance(ClientRequest clientRequest) {
        URI url = clientRequest.url();
        DefaultServiceInstance instance = new DefaultServiceInstance();
        instance.setUri(url);
        return instance;
    }
}
