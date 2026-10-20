package org.apollo.data.gateway.infrastructure.framework.signature;

import org.apollo.gateway.common.exception.DataGatewaySignatureException;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;

/**
 * 基于 Redis SET NX PX 的跨进程防重放存储。
 *
 * @author zhouxinlei
 * @since 2026-09-05
 */
@Component
public class RedisNonceStore implements NonceStore {

    private static final String NONCE_KEY_PATTERN = "data-gateway:signature:nonce:%s:%s";

    private final RedisTemplate<String, Object> redisTemplate;

    public RedisNonceStore(RedisTemplate<String, Object> redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    @Override
    public boolean tryAcquire(String appId, String nonce, Duration ttl) {
        String key = String.format(NONCE_KEY_PATTERN, appId, nonce);
        try {
            Boolean acquired = redisTemplate.opsForValue().setIfAbsent(key, "1", ttl);
            return Boolean.TRUE.equals(acquired);
        } catch (Exception e) {
            throw new DataGatewaySignatureException(DataGatewaySignatureException.ErrorCode.SIGNATURE_INVALID);
        }
    }
}
