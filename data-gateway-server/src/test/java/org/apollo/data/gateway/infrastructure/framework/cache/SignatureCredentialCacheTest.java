package org.apollo.data.gateway.infrastructure.framework.cache;

import com.github.benmanes.caffeine.cache.Ticker;
import com.github.sparkzxl.signature.core.CredentialVersionState;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 验签凭据本地缓存组件测试（性能优化 T3）。
 * <p>
 * 覆盖：命中免回源、miss 回源且 null 不缓存、并发 miss 单飞（只查库一次）、
 * 显式逐出清零（removalListener 异步生效）、TTL 过期清零并重载（fake Ticker）、
 * appId 维度逐出。
 *
 * @author zhouxinlei
 * @since 2026-12-12
 */
class SignatureCredentialCacheTest {

    private static final byte[] SECRET_32 = "01234567890123456789012345678901".getBytes();

    private static CachedCredential credential(String appId, String ak, String kv) {
        return new CachedCredential(appId, ak, kv,
                Instant.EPOCH, Instant.EPOCH.plusSeconds(3600), CredentialVersionState.ACTIVE, SECRET_32);
    }

    private static GatewayPerformanceProperties properties(boolean enabled) {
        GatewayPerformanceProperties properties = new GatewayPerformanceProperties();
        properties.getCredentialCache().setEnabled(enabled);
        return properties;
    }

    @Test
    void hitSkipsLoaderOnSecondGet() {
        SignatureCredentialCache cache = SignatureCredentialCache.create(properties(true), Ticker.systemTicker());
        AtomicInteger loaderCalls = new AtomicInteger();

        cache.get("ak-1:1", k -> {
            loaderCalls.incrementAndGet();
            return credential("app-1", "ak-1", "1");
        });
        cache.get("ak-1:1", k -> {
            loaderCalls.incrementAndGet();
            return credential("app-1", "ak-1", "1");
        });

        assertThat(loaderCalls.get()).isEqualTo(1);
    }

    @Test
    void nullLoaderResultIsNotCached() {
        SignatureCredentialCache cache = SignatureCredentialCache.create(properties(true), Ticker.systemTicker());
        AtomicInteger loaderCalls = new AtomicInteger();

        for (int i = 0; i < 2; i++) {
            cache.get("unknown-ak:1", k -> {
                loaderCalls.incrementAndGet();
                return null;
            });
        }

        assertThat(loaderCalls.get()).isEqualTo(2);
        assertThat(cache.peek("unknown-ak:1")).isNull();
    }

    @Test
    void concurrentMissSingleFlightLoadsOnce() throws Exception {
        SignatureCredentialCache cache = SignatureCredentialCache.create(properties(true), Ticker.systemTicker());
        AtomicInteger loaderCalls = new AtomicInteger();
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(4);
        try {
            Runnable[] tasks = new Runnable[4];
            CountDownLatch[] latches = { new CountDownLatch(4) };
            for (int i = 0; i < 4; i++) {
                tasks[i] = () -> {
                    try {
                        start.await();
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                    cache.get("ak-flight:1", k -> {
                        loaderCalls.incrementAndGet();
                        try {
                            Thread.sleep(50);
                        } catch (InterruptedException e) {
                            Thread.currentThread().interrupt();
                        }
                        return credential("app-flight", "ak-flight", "1");
                    });
                    latches[0].countDown();
                };
            }
            for (Runnable task : tasks) {
                pool.execute(task);
            }
            start.countDown();
            assertThat(latches[0].await(10, TimeUnit.SECONDS)).isTrue();
            // loading 单飞：4 个并发 miss 仅一个请求执行 loader
            assertThat(loaderCalls.get()).isEqualTo(1);
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void invalidateTriggersRemovalListenerWipe() throws Exception {
        SignatureCredentialCache cache = SignatureCredentialCache.create(properties(true), Ticker.systemTicker());
        CachedCredential inserted = credential("app-1", "ak-wipe", "1");
        cache.get("ak-wipe:1", k -> inserted);
        assertThat(inserted.isWiped()).isFalse();

        cache.invalidate("ak-wipe", "1");

        // removalListener 异步执行：轮询等待清零（上限 2 秒）
        long deadline = System.currentTimeMillis() + 2000;
        while (!inserted.isWiped() && System.currentTimeMillis() < deadline) {
            Thread.sleep(10);
        }
        assertThat(inserted.isWiped()).isTrue();
        assertThat(cache.peek("ak-wipe:1")).isNull();
    }

    @Test
    void ttlExpiryWipesEntryAndReloadsFromLoader() {
        MutableTicker ticker = new MutableTicker();
        SignatureCredentialCache cache = SignatureCredentialCache.create(properties(true), ticker);
        AtomicInteger loaderCalls = new AtomicInteger();
        CachedCredential inserted = credential("app-ttl", "ak-ttl", "1");
        cache.get("ak-ttl:1", k -> {
            loaderCalls.incrementAndGet();
            return inserted;
        });

        ticker.advanceSeconds(10);

        CachedCredential reloaded = cache.get("ak-ttl:1", k -> {
            loaderCalls.incrementAndGet();
            return credential("app-ttl", "ak-ttl", "1");
        });
        assertThat(loaderCalls.get()).isEqualTo(2);
        assertThat(reloaded).isNotNull();
        long deadline = System.currentTimeMillis() + 2000;
        while (!inserted.isWiped() && System.currentTimeMillis() < deadline) {
            try {
                Thread.sleep(10);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        assertThat(inserted.isWiped()).isTrue();
    }

    @Test
    void appIdScopeEvictsAllMatchingEntries() {
        SignatureCredentialCache cache = SignatureCredentialCache.create(properties(true), Ticker.systemTicker());
        CachedCredential target = credential("app-target", "ak-a", "1");
        CachedCredential other = credential("app-other", "ak-b", "1");
        cache.get("ak-a:1", k -> target);
        cache.get("ak-b:1", k -> other);

        cache.invalidateByAppId("app-target");

        assertThat(cache.peek("ak-a:1")).isNull();
        assertThat(cache.peek("ak-b:1")).isNotNull();
    }

    /** 可推进的假时钟（纳秒），用于 TTL 过期验证。 */
    static final class MutableTicker implements Ticker {
        private long nanos = System.nanoTime();

        void advanceSeconds(long seconds) {
            nanos += TimeUnit.SECONDS.toNanos(seconds);
        }

        @Override
        public long read() {
            return nanos;
        }
    }
}
