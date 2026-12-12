package org.apollo.data.gateway.infrastructure.framework.cache;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * 性能优化批次二缓存组件装配（T4 读合并与热点 TTL）。
 *
 * @author zhouxinlei
 * @since 2026-12-12
 */
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(GatewayPerformanceProperties.class)
public class GatewayPerformanceCacheConfiguration {
}
