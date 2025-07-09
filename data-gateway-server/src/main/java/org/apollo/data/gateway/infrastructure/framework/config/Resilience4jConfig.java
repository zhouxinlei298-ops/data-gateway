package org.apollo.data.gateway.infrastructure.framework.config;

import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import io.github.resilience4j.retry.RetryConfig;
import io.github.resilience4j.retry.RetryRegistry;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

/**
 * description: Resilience4jConfig 配置类
 *
 * @author zhouxinlei
 * @since 2025-07-09 12:38:45
 */
@Configuration
@ConfigurationProperties(prefix = "resilience4j")
public class Resilience4jConfig {

    @Bean
    public CircuitBreakerRegistry circuitBreakerRegistry() {
        CircuitBreakerConfig config = CircuitBreakerConfig.custom()
                // 失败率阈值
                .failureRateThreshold(50)
                // 熔断开启时间
                .waitDurationInOpenState(Duration.ofSeconds(30))
                // 半开状态下的环形缓冲区大小
                .permittedNumberOfCallsInHalfOpenState(5)
                // 关闭状态下的环形缓冲区大小
                .slidingWindow(100, 100,
                        CircuitBreakerConfig.SlidingWindowType.COUNT_BASED)
                // 记录所有异常
                .recordExceptions(Exception.class)
                .build();

        return CircuitBreakerRegistry.of(config);
    }

    @Bean
    public RetryRegistry retryRegistry() {
        RetryConfig config = RetryConfig.custom()
                // 最大重试次数
                .maxAttempts(3)
                // 初始等待时间
                .waitDuration(Duration.ofMillis(100))
                // 重试所有异常
                .retryExceptions(Exception.class)
                .build();
        return RetryRegistry.of(config);
    }
}
