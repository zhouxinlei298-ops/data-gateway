package org.apollo.data.gateway.infrastructure.framework.signature;

import java.time.Duration;

import org.apollo.gateway.common.exception.DataGatewaySignatureException;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Redis 防重放适配器测试，验证原子占位与有效期传递。
 *
 * @author zhouxinlei
 * @since 2026-10-20
 */
class RedisNonceStoreTest {

    @Test
    void writesSparkNonceKeyWithAtomicSetAndTtl() {
        RedisTemplate<String, Object> redisTemplate = mock(RedisTemplate.class);
        @SuppressWarnings("unchecked")
        ValueOperations<String, Object> valueOperations = mock(ValueOperations.class);
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.setIfAbsent("data-gateway:spark-signature:nonce:app:nonce", "1", Duration.ofMinutes(10)))
            .thenReturn(true);

        boolean claimed = new RedisNonceStore(redisTemplate).claim("app:nonce", 600);

        assertThat(claimed).isTrue();
        ArgumentCaptor<Duration> ttl = ArgumentCaptor.forClass(Duration.class);
        verify(valueOperations).setIfAbsent(eq("data-gateway:spark-signature:nonce:app:nonce"), eq("1"), ttl.capture());
        assertThat(ttl.getValue()).isEqualTo(Duration.ofMinutes(10));
    }

    @Test
    void redisFailureFailsClosed() {
        RedisTemplate<String, Object> redisTemplate = mock(RedisTemplate.class);
        @SuppressWarnings("unchecked")
        ValueOperations<String, Object> valueOperations = mock(ValueOperations.class);
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.setIfAbsent(anyString(), any(), any(Duration.class)))
            .thenThrow(new IllegalStateException("redis unavailable"));

        RedisNonceStore store = new RedisNonceStore(redisTemplate);

        assertThatThrownBy(() -> store.claim("app:nonce", 600)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void nullRedisResultIsDependencyFailureInsteadOfReplay() {
        RedisTemplate<String, Object> redisTemplate = mock(RedisTemplate.class);
        @SuppressWarnings("unchecked")
        ValueOperations<String, Object> valueOperations = mock(ValueOperations.class);
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.setIfAbsent(anyString(), any(), any(Duration.class))).thenReturn(null);

        RedisNonceStore store = new RedisNonceStore(redisTemplate);

        assertThatThrownBy(() -> store.claim("app:nonce", 600))
            .isInstanceOf(IllegalStateException.class)
            .hasMessageContaining("returned no result");
    }

}
