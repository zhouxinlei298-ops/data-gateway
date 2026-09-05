package org.apollo.data.gateway.infrastructure.framework.signature;

import org.apollo.gateway.common.exception.DataGatewaySignatureException;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RedisNonceStoreTest {

    @Test
    void writesNonceWithAtomicSetAndTtl() {
        RedisTemplate<String, Object> redisTemplate = mock(RedisTemplate.class);
        ValueOperations<String, Object> valueOperations = mock(ValueOperations.class);
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.setIfAbsent("data-gateway:signature:nonce:app:nonce", "1", Duration.ofMinutes(10)))
                .thenReturn(true);

        assertThat(new RedisNonceStore(redisTemplate).tryAcquire("app", "nonce", Duration.ofMinutes(10)))
                .isTrue();
        verify(valueOperations).setIfAbsent("data-gateway:signature:nonce:app:nonce", "1", Duration.ofMinutes(10));
    }

    @Test
    void redisFailureFailsClosed() {
        RedisTemplate<String, Object> redisTemplate = mock(RedisTemplate.class);
        ValueOperations<String, Object> valueOperations = mock(ValueOperations.class);
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.setIfAbsent(org.mockito.ArgumentMatchers.anyString(),
                org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any(Duration.class)))
                .thenThrow(new IllegalStateException("redis unavailable"));

        RedisNonceStore store = new RedisNonceStore(redisTemplate);
        assertThatThrownBy(() -> store.tryAcquire("app", "nonce", Duration.ofMinutes(10)))
                .isInstanceOf(DataGatewaySignatureException.class);
    }
}
