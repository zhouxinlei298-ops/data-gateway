package org.apollo.data.gateway.infrastructure.framework.cache;

import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;

/**
 * 性能优化批次二缓存组件装配（T4 读合并与热点 TTL；T3 凭据缓存骨架）。
 * <p>
 * 监听容器（T3 失效广播）：sparkzxl-cache-starter 的
 * {@code RedisMessageListenerContainer} bean 带 {@code @ConditionalOnBean(RedisConnectionFactory)}
 * 且在本工程装配顺序下条件不成立（实证见 {@link CredentialCacheEvictListener} 类注释），
 * 故自建容器并在其中注册失效订阅；{@code @ConditionalOnMissingBean} 保证若上游容器
 * 将来可用则让位。容器仅在凭据缓存开关开启时装配（启动期评估,热启用需重启,与 T3
 * 灰度启用节奏一致）。
 *
 * @author zhouxinlei
 * @since 2026-12-12
 */
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(GatewayPerformanceProperties.class)
public class GatewayPerformanceCacheConfiguration {

    @Bean
    @ConditionalOnMissingBean(RedisMessageListenerContainer.class)
    @ConditionalOnProperty(prefix = "data-gateway.performance.credential-cache", name = "enabled", havingValue = "true")
    public RedisMessageListenerContainer credentialCacheEvictListenerContainer(
            RedisConnectionFactory connectionFactory, CredentialCacheEvictListener credentialCacheEvictListener) {
        RedisMessageListenerContainer container = new RedisMessageListenerContainer();
        container.setConnectionFactory(connectionFactory);
        container.addMessageListener(credentialCacheEvictListener,
                new org.springframework.data.redis.listener.ChannelTopic(CredentialCacheEvictService.CACHE_EVICT_CHANNEL));
        return container;
    }
}
