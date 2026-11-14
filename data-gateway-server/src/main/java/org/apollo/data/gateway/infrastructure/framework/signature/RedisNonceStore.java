package org.apollo.data.gateway.infrastructure.framework.signature;

import java.time.Duration;

import com.github.sparkzxl.signature.core.NonceStore;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;

/**
 * Spark Signature nonce 原子占位的 Redis 适配器。
 *
 * <p>
 * Redis 依赖故障直接向上传播，由验签器映射为服务不可用；禁止回退到内存存储。
 *
 * @author zhouxinlei
 * @since 2026-10-20
 * @see NonceStore
 */
@Component
public class RedisNonceStore implements NonceStore {

    private static final String NONCE_KEY_PATTERN = "data-gateway:spark-signature:nonce:%s";

    private final RedisTemplate<String, Object> redisTemplate;

    /**
     * 创建 RedisNonceStore 实例。
     *
     * @param redisTemplate 执行 Redis 原子占位的字符串操作模板
     */
    public RedisNonceStore(RedisTemplate<String, Object> redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean claim(String key, long ttlSeconds) {
        if (key == null || key.isEmpty() || ttlSeconds <= 0) {
            throw new IllegalArgumentException("nonce key and positive ttl are required");
        }
        try {
            Boolean claimed = redisTemplate.opsForValue()
                .setIfAbsent(String.format(NONCE_KEY_PATTERN, key), "1", Duration.ofSeconds(ttlSeconds));
            if (claimed == null) {
                throw new IllegalStateException("Redis nonce registration returned no result");
            }
            return claimed;
        }
        catch (RuntimeException e) {
            throw e;
        }
    }

}
