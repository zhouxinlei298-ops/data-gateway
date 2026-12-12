package org.apollo.data.gateway.infrastructure.framework.cache;

import com.github.sparkzxl.cache.service.CacheService;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.function.Function;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 热点缓存 TTL 兜底组件（性能优化 T4，方案 4.2.2 第 3 点）。
 * <p>
 * 既有热点缓存 key 均为永久键（仅靠管理面删除），管理面删失败即脏数据永久驻留；
 * 本组件统一为热点 key 的回填追加 {@code 7d ± 2h} 随机抖动 TTL（del 为主、TTL 保底）。
 * 抖动错开各 key 过期时刻，避免批量同时到期；回源均为索引级单行查询，
 * 过期/删键后的并发回填危害极低，回填单飞按压测结果按需补（评审结论）。
 * <p>
 * 开关 {@code data-gateway.performance.hotspot-ttl.enabled=false} 时回退无 TTL 重载，
 * 行为与现状完全一致。
 *
 * @author zhouxinlei
 * @since 2026-12-12
 */
@Component
public class HotspotCacheTtl {

    private final GatewayPerformanceProperties properties;

    public HotspotCacheTtl(GatewayPerformanceProperties properties) {
        this.properties = properties;
    }

    /**
     * 生成带随机抖动的回填 TTL：baseDays ± jitterHours。
     *
     * @return 抖动后的 TTL；开关关闭时返回 {@code null}（调用方回退无 TTL 重载）
     */
    public Duration randomizedTtl() {
        GatewayPerformanceProperties.HotspotTtl ttl = properties.getHotspotTtl();
        if (!ttl.isEnabled()) {
            return null;
        }
        long baseSeconds = Duration.ofDays(ttl.getBaseDays()).getSeconds();
        long jitterSeconds = Duration.ofHours(ttl.getJitterHours()).getSeconds();
        long offset = ThreadLocalRandom.current().nextLong(-jitterSeconds, jitterSeconds + 1);
        return Duration.ofSeconds(baseSeconds + offset);
    }

    /**
     * 按 TTL 开关选择缓存读取重载：开启时回填带抖动 TTL，关闭时保持现状无 TTL 回填。
     *
     * @param cacheService 缓存服务
     * @param key          缓存键
     * @param loader       回源函数
     * @param <T>          值类型
     * @return 缓存值（miss 时回源并按开关回填）
     */
    public <T> T get(CacheService cacheService, String key, Function<String, T> loader) {
        Duration ttl = randomizedTtl();
        return ttl == null
                ? cacheService.get(key, loader)
                : cacheService.get(key, loader, ttl);
    }
}
