package org.apollo.data.gateway.infrastructure.framework.cache;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.github.benmanes.caffeine.cache.RemovalCause;
import com.github.benmanes.caffeine.cache.Ticker;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.function.Function;

/**
 * 验签凭据本地缓存（性能优化 T3，方案 4.2.1）。
 * <p>
 * Caffeine loading 语义（{@code get(key, loader)} 原子加载，同键并发 miss 天然单飞，
 * 禁止 {@code getIfPresent}+手动回填的击穿写法）；条目为 {@link CachedCredential}
 * （私有 secret 副本），removalListener 对全部移除路径执行清零。
 * <p>
 * key = {@code accessKeyId:keyVersion}（两侧均经协议参数校验，非用户可控任意串）；
 * loader 返回 null（凭据不存在/禁用/吊销）时 Caffeine 不缓存该键，防填充滥用。
 * <p>
 * 开关 {@code data-gateway.performance.credential-cache.enabled} 骨架态默认 false：
 * {@link #isEnabled()} 为 false 时调用方直查库，本组件不被触达（现状行为）。
 *
 * @author zhouxinlei
 * @since 2026-12-12
 */
@Slf4j
@Component
public class SignatureCredentialCache {

    private final GatewayPerformanceProperties properties;
    private final Cache<String, CachedCredential> cache;

    /** 生产装配入口；类内另有一个包私有测试工厂构造,故显式标注唯一自动装配构造器。 */
    @Autowired
    public SignatureCredentialCache(GatewayPerformanceProperties properties) {
        this(properties, Ticker.systemTicker());
    }

    /** 测试工厂：注入可控 Ticker 以验证 TTL 过期清零，不出生产路径。 */
    static SignatureCredentialCache create(GatewayPerformanceProperties properties, Ticker ticker) {
        return new SignatureCredentialCache(properties, ticker);
    }

    private SignatureCredentialCache(GatewayPerformanceProperties properties, Ticker ticker) {
        this.properties = properties;
        GatewayPerformanceProperties.CredentialCache config = properties.getCredentialCache();
        this.cache = build(properties, ticker);
        log.info("验签凭据本地缓存初始化: enabled={}, ttlSeconds={}, maximumSize={}",
                config.isEnabled(), config.getTtlSeconds(), config.getMaximumSize());
    }

    private static Cache<String, CachedCredential> build(GatewayPerformanceProperties properties, Ticker ticker) {
        GatewayPerformanceProperties.CredentialCache config = properties.getCredentialCache();
        return Caffeine.newBuilder()
                .expireAfterWrite(Duration.ofSeconds(config.getTtlSeconds()))
                .maximumSize(config.getMaximumSize())
                .recordStats()
                .ticker(ticker)
                // 全部移除路径（过期/显式逐出/容量淘汰/替换）统一清零私有副本
                .removalListener((String key, CachedCredential value, RemovalCause cause) -> {
                    if (value != null) {
                        value.wipe();
                    }
                })
                .build();
    }

    /** 缓存键：accessKeyId:keyVersion。 */
    public String keyOf(String accessKeyId, String keyVersion) {
        return accessKeyId + ":" + keyVersion;
    }

    /** 开关状态（读配置属性，支持 Nacos rebind 热切换）。 */
    public boolean isEnabled() {
        return properties.getCredentialCache().isEnabled();
    }

    /**
     * loading 单飞读取：同键并发 miss 仅一个请求执行 loader，其余共享结果。
     *
     * @param key    缓存键（{@link #keyOf}）
     * @param loader 回源函数（返回 null 表示凭据不存在，不缓存）
     * @return 条目或 null
     */
    public CachedCredential get(String key, Function<String, CachedCredential> loader) {
        return cache.get(key, loader);
    }

    /** 非加载读取（失败回源重验的命中判断）。 */
    public CachedCredential peek(String key) {
        return cache.getIfPresent(key);
    }

    /** 显式逐出（失败重验/失效广播），触发 removalListener 清零。 */
    public void invalidate(String accessKeyId, String keyVersion) {
        cache.invalidate(keyOf(accessKeyId, keyVersion));
    }

    /** 按 appId 维度逐出全部匹配条目（管理面 appId 粒度变更；条目上限 10000，遍历开销微秒级）。 */
    public void invalidateByAppId(String appId) {
        cache.asMap().values().removeIf(entry -> entry != null && appId != null && appId.equals(entry.getAppId()));
    }
}
