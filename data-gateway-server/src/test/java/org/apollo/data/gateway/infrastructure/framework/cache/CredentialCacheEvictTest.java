package org.apollo.data.gateway.infrastructure.framework.cache;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.sparkzxl.signature.core.CredentialVersionState;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.redis.connection.DefaultMessage;
import org.springframework.data.redis.core.StringRedisTemplate;

import java.nio.charset.StandardCharsets;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

/**
 * 凭据缓存失效双通道测试（性能优化 T3）。
 * <p>
 * 验收项：吊销/过期广播按 key 精确逐出（订阅后亚秒级生效）；appId 变更广播逐出全部匹配
 * 条目；开关关闭（骨架态）时发布服务完全 no-op（不逐出、不发广播）。
 *
 * @author zhouxinlei
 * @since 2026-12-12
 */
class CredentialCacheEvictTest {

    private static final byte[] SECRET_32 = "01234567890123456789012345678901".getBytes();

    private static void fill(SignatureCredentialCache cache, String appId, String ak, String kv) {
        cache.get(ak + ":" + kv, k -> new CachedCredential(appId, ak, kv,
                Instant.EPOCH, Instant.EPOCH.plusSeconds(3600), CredentialVersionState.ACTIVE, SECRET_32));
    }

    @Test
    void disabledPublisherIsCompleteNoOp() {
        GatewayPerformanceProperties properties = new GatewayPerformanceProperties();
        properties.getCredentialCache().setEnabled(false);
        SignatureCredentialCache cache = new SignatureCredentialCache(properties);
        StringRedisTemplate redisTemplate = mock(StringRedisTemplate.class);
        CredentialCacheEvictService service = new CredentialCacheEvictService(cache, redisTemplate, new ObjectMapper());
        fill(cache, "app-1", "ak-1", "1");

        service.evictByKey("ak-1", "1");
        service.evictByAppId("app-1");

        // 骨架态：不逐出、不发广播（现状行为，零网络行为）
        verify(redisTemplate, never()).convertAndSend(anyString(), any(Object.class));
        assertThat(cache.peek("ak-1:1")).isNotNull();
    }

    @Test
    void keyScopeEvictInvalidatesAndBroadcasts() {
        GatewayPerformanceProperties properties = new GatewayPerformanceProperties();
        properties.getCredentialCache().setEnabled(true);
        SignatureCredentialCache cache = new SignatureCredentialCache(properties);
        fill(cache, "app-1", "ak-1", "1");
        StringRedisTemplate redisTemplate = mock(StringRedisTemplate.class);
        CredentialCacheEvictService service = new CredentialCacheEvictService(cache, redisTemplate, new ObjectMapper());

        service.evictByKey("ak-1", "1");

        assertThat(cache.peek("ak-1:1")).isNull();
        ArgumentCaptor<Object> payload = ArgumentCaptor.forClass(Object.class);
        verify(redisTemplate).convertAndSend(eq(CredentialCacheEvictService.CACHE_EVICT_CHANNEL), payload.capture());
        assertThat(String.valueOf(payload.getValue())).contains('"' + "scope" + '"' + ":" + '"' + "key" + '"').contains("ak-1");
    }

    @Test
    void appIdScopeEvictInvalidatesMatchingAndBroadcasts() {
        GatewayPerformanceProperties properties = new GatewayPerformanceProperties();
        properties.getCredentialCache().setEnabled(true);
        SignatureCredentialCache cache = new SignatureCredentialCache(properties);
        fill(cache, "app-1", "ak-a", "1");
        fill(cache, "app-other", "ak-b", "1");
        StringRedisTemplate redisTemplate = mock(StringRedisTemplate.class);
        CredentialCacheEvictService service = new CredentialCacheEvictService(cache, redisTemplate, new ObjectMapper());

        service.evictByAppId("app-1");

        assertThat(cache.peek("ak-a:1")).isNull();
        assertThat(cache.peek("ak-b:1")).isNotNull();
        verify(redisTemplate).convertAndSend(eq(CredentialCacheEvictService.CACHE_EVICT_CHANNEL), any(Object.class));
    }

    @Test
    void listenerOnMessageEvictsByKeySubSecond() throws Exception {
        GatewayPerformanceProperties properties = new GatewayPerformanceProperties();
        properties.getCredentialCache().setEnabled(true);
        SignatureCredentialCache cache = new SignatureCredentialCache(properties);
        fill(cache, "app-1", "ak-1", "1");
        ObjectMapper objectMapper = new ObjectMapper();
        CredentialCacheEvictListener listener = new CredentialCacheEvictListener(cache, objectMapper);

        String payload = objectMapper.writeValueAsString(java.util.Map.of(
                "type", "credential", "scope", "key", "accessKeyId", "ak-1", "keyVersion", "1"));
        listener.onMessage(new DefaultMessage(
                CredentialCacheEvictService.CACHE_EVICT_CHANNEL.getBytes(StandardCharsets.UTF_8),
                payload.getBytes(StandardCharsets.UTF_8)), new byte[0]);

        // 广播订阅生效：精确条目被逐出（后续 resolve 回源读到 REVOKED → 拒绝）
        assertThat(cache.peek("ak-1:1")).isNull();
    }

    @Test
    void listenerOnMessageEvictsByAppIdScope() throws Exception {
        GatewayPerformanceProperties properties = new GatewayPerformanceProperties();
        properties.getCredentialCache().setEnabled(true);
        SignatureCredentialCache cache = new SignatureCredentialCache(properties);
        fill(cache, "app-1", "ak-a", "1");
        fill(cache, "app-other", "ak-b", "1");
        ObjectMapper objectMapper = new ObjectMapper();
        CredentialCacheEvictListener listener = new CredentialCacheEvictListener(cache, objectMapper);

        String payload = objectMapper.writeValueAsString(java.util.Map.of(
                "type", "credential", "scope", "appId", "appId", "app-1"));
        listener.onMessage(new DefaultMessage(
                CredentialCacheEvictService.CACHE_EVICT_CHANNEL.getBytes(StandardCharsets.UTF_8),
                payload.getBytes(StandardCharsets.UTF_8)), new byte[0]);

        assertThat(cache.peek("ak-a:1")).isNull();
        assertThat(cache.peek("ak-b:1")).isNotNull();
    }
}
