package org.apollo.data.gateway.infrastructure.framework.config;

import org.springframework.cloud.circuitbreaker.resilience4j.ReactiveResilience4JCircuitBreakerFactory;
import org.springframework.cloud.client.circuitbreaker.Customizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * description: Resilience4J auto  Config
 *
 * @author zhouxinlei
 * @since 2022-04-03 11:47:47
 */
@Configuration
public class Resilience4JAutoConfig {

    /**
     * 配置响应式 Resilience4J 断路器工厂的自定义器。
     * <p>
     * 为名为 "backendB" 的断路器实例配置时间限制器和断路器规则。
     * 优先使用 "backendB" 的专属配置，若不存在则回退到默认配置。
     * </p>
     *
     * @return 断路器工厂自定义器，用于注册 "backendB" 实例的配置
     */
    @Bean
    public Customizer<ReactiveResilience4JCircuitBreakerFactory> customizerReactiveCircuitBreakerFactory() {
        return reactiveCircuitBreakerFactory -> reactiveCircuitBreakerFactory.configure(
                builder -> builder
                        .timeLimiterConfig(reactiveCircuitBreakerFactory.getTimeLimiterRegistry().getConfiguration("backendB")
                                .orElse(reactiveCircuitBreakerFactory.getTimeLimiterRegistry().getDefaultConfig()))
                        .circuitBreakerConfig(reactiveCircuitBreakerFactory.getCircuitBreakerRegistry().getConfiguration("backendB")
                                .orElse(reactiveCircuitBreakerFactory.getCircuitBreakerRegistry().getDefaultConfig())),
                "backendB");
    }

}
