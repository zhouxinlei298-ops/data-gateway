package org.apollo.data.gateway.infrastructure.framework.cache;

import com.github.sparkzxl.cache.service.CacheService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.Duration;
import java.util.function.Function;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 热点缓存 TTL 兜底组件测试（性能优化 T4）。
 * <p>
 * 验收项：TTL 写入落在 7d±2h 区间；开关关闭回退现状无 TTL 重载。
 *
 * @author zhouxinlei
 * @since 2026-12-12
 */
class HotspotCacheTtlTest {

    @Test
    void randomizedTtlStaysWithinSevenDaysPlusMinusTwoHours() {
        GatewayPerformanceProperties properties = new GatewayPerformanceProperties();
        HotspotCacheTtl hotspotCacheTtl = new HotspotCacheTtl(properties);

        Duration lower = Duration.ofDays(7).minusHours(2);
        Duration upper = Duration.ofDays(7).plusHours(2);
        for (int i = 0; i < 200; i++) {
            Duration ttl = hotspotCacheTtl.randomizedTtl();
            assertThat(ttl).isNotNull();
            assertThat(ttl.compareTo(lower) >= 0 && ttl.compareTo(upper) <= 0).isTrue();
        }
    }

    @Test
    void jitteredTtlsSpreadAcrossRangeInsteadOfConstant() {
        GatewayPerformanceProperties properties = new GatewayPerformanceProperties();
        HotspotCacheTtl hotspotCacheTtl = new HotspotCacheTtl(properties);

        long distinct = java.util.stream.IntStream.range(0, 200)
                .mapToObj(ignored -> hotspotCacheTtl.randomizedTtl())
                .distinct()
                .count();
        assertThat(distinct).isGreaterThan(20);
    }

    @Test
    void disabledSwitchFallsBackToNoTtlOverload() {
        GatewayPerformanceProperties properties = new GatewayPerformanceProperties();
        properties.getHotspotTtl().setEnabled(false);
        HotspotCacheTtl hotspotCacheTtl = new HotspotCacheTtl(properties);
        CacheService cacheService = mock(CacheService.class);
        when(cacheService.get(eq("k"), stringLoader())).thenReturn("v");

        Object result = hotspotCacheTtl.get(cacheService, "k", k -> "loaded");

        assertThat(result).isEqualTo("v");
        assertThat(hotspotCacheTtl.randomizedTtl()).isNull();
        // 开关关闭必须走现状无 TTL 重载，不得携带 Duration
        verify(cacheService).get(eq("k"), stringLoader());
        verify(cacheService, never()).get(anyString(), stringLoader(), any(Duration.class));
    }

    @Test
    void enabledSwitchFillsWithJitteredTtlOverload() {
        GatewayPerformanceProperties properties = new GatewayPerformanceProperties();
        HotspotCacheTtl hotspotCacheTtl = new HotspotCacheTtl(properties);
        CacheService cacheService = mock(CacheService.class);
        when(cacheService.get(eq("k"), stringLoader(), any(Duration.class))).thenReturn("v");

        Object result = hotspotCacheTtl.get(cacheService, "k", k -> "loaded");

        assertThat(result).isEqualTo("v");
        ArgumentCaptor<Duration> ttl = ArgumentCaptor.forClass(Duration.class);
        verify(cacheService, times(1)).get(eq("k"), stringLoader(), ttl.capture());
        Duration lower = Duration.ofDays(7).minusHours(2);
        Duration upper = Duration.ofDays(7).plusHours(2);
        assertThat(ttl.getValue().compareTo(lower) >= 0 && ttl.getValue().compareTo(upper) <= 0).isTrue();
    }

    /** 显式定型 Function 匹配器，避免与泛型 M 重载产生二义性。 */
    private static Function<String, Object> stringLoader() {
        return any(Function.class);
    }
}
