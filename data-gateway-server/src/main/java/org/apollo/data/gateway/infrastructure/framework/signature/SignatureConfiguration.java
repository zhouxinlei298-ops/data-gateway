package org.apollo.data.gateway.infrastructure.framework.signature;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

/**
 * 请求签名组件配置。
 *
 * @author zhouxinlei
 * @since 2026-09-05
 */
@Configuration
@EnableConfigurationProperties(SignatureProperties.class)
public class SignatureConfiguration {

    /**
     * 统一时钟来源，便于时间窗口测试与服务端时钟替换。
     *
     * @return UTC系统时钟
     */
    @Bean
    public Clock signatureClock() {
        return Clock.systemUTC();
    }
}
