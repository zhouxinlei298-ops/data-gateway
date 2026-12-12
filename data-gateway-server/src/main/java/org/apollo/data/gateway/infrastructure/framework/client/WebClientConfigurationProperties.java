package org.apollo.data.gateway.infrastructure.framework.client;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.apache.commons.collections4.CollectionUtils;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.util.AntPathMatcher;

import java.time.Duration;
import java.util.List;

/**
 * description: WebClient配置属性类
 *
 * @author zhouxinlei
 * @since 2025-06-23 08:46:42
 */
@Data
@NoArgsConstructor
@ConfigurationProperties(prefix = "webclient")
public class WebClientConfigurationProperties {
    private static AntPathMatcher antPathMatcher = new AntPathMatcher();
    private Cache<String, Boolean> retryablePathsMatchResult = Caffeine.newBuilder().build();
    /**
     * 服务地址，不填写则为 http://serviceName
     */
    private String baseUrl = "http://localhost:8080";
    /**
     * 微服务名称，不填写就是 configs 这个 map 的 key
     */
    private String serviceName = "data-gateway";
    /**
     * 可以重试的路径，默认只对 GET 方法重试，通过这个配置增加针对某些非 GET 方法的路径的重试
     */
    private List<String> retryablePaths;

    /**
     * 连接超时
     */
    private Duration connectTimeout = Duration.ofMillis(500);
    /**
     * 响应超时
     */
    private Duration responseTimeout = Duration.ofSeconds(30);
    /**
     * 全局共享连接池（性能优化 T5，方案 4.2.3）：所有 WebClient 共用同一 ConnectionProvider，
     * per-host 命名子上下文仅保留超时隔离，禁止按目标地址建独立池。
     */
    private Pool pool = new Pool();

    @Data
    public static class Pool {
        /**
         * 是否启用显式全局连接池；false 时回退 Reactor Netty 默认全局池（现状行为）。
         */
        private boolean enabled = true;
        /**
         * 全局连接上限（评审拍板初始 300，压测逐档调）。
         */
        private int maxConnections = 300;
        /**
         * 等待队列上限。
         */
        private int pendingAcquireMaxCount = 500;
        /**
         * 连接最大空闲时间。
         */
        private Duration maxIdleTime = Duration.ofSeconds(60);
        /**
         * 空闲连接回收策略：true=lifo（默认），false=fifo。
         */
        private boolean lifo = true;
        /**
         * 目标地址（WebClient 命名子上下文）数量告警阈值，超限打 WARN（指标始终暴露）。
         */
        private int targetContextsAlertThreshold = 50;
    }

    /**
     * 是否匹配
     *
     * @param path 路径
     * @return boolean
     */
    public boolean retryablePathsMatch(String path) {
        if (CollectionUtils.isEmpty(retryablePaths)) {
            return false;
        }
        return Boolean.TRUE.equals(retryablePathsMatchResult.get(path, k -> retryablePaths.stream().anyMatch(pattern -> antPathMatcher.match(pattern, path))));
    }
}
