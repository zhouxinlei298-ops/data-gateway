package org.apollo.data.gateway.infrastructure.framework.cache;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 凭据缓存失效双通道发布（性能优化 T3，方案 4.2.1 第 3 点）。
 * <p>
 * 管理面凭据变更（save/updateById/deleteById/issue/rotate/revoke/retireExpired）事务提交后：
 * 本机立即逐出（Spring 事务 afterCommit 保证提交前不逐出——否则订阅方回源读到未提交旧值），
 * 并经 Redis pub/sub {@code data-gateway:cache-evict} 广播给其余实例；广播不保证送达，
 * 由缓存 10s TTL 兜底（正确性不依赖广播，广播仅加速失效）。
 * <p>
 * 失效粒度：revoke/retireExpired 具备精确 (accessKeyId, keyVersion)，按 key 逐出；
 * 其余 appId 维度变更为本实例缓存内 appId 匹配逐出（条目上限 10000，遍历开销微秒级）。
 * <p>
 * 开关关闭（骨架态）时本服务完全 no-op：不逐出、不发广播（关闭态零网络行为）。
 *
 * @author zhouxinlei
 * @since 2026-12-12
 */
@Slf4j
@Component
public class CredentialCacheEvictService {

    /** 失效广播频道（任务书 T3 指定）。 */
    public static final String CACHE_EVICT_CHANNEL = "data-gateway:cache-evict";

    private static final String SCOPE_KEY = "key";
    private static final String SCOPE_APP_ID = "appId";

    private final SignatureCredentialCache credentialCache;
    private final StringRedisTemplate stringRedisTemplate;
    private final ObjectMapper objectMapper;

    public CredentialCacheEvictService(SignatureCredentialCache credentialCache,
            StringRedisTemplate stringRedisTemplate, ObjectMapper objectMapper) {
        this.credentialCache = credentialCache;
        this.stringRedisTemplate = stringRedisTemplate;
        this.objectMapper = objectMapper;
    }

    /** 精确 (accessKeyId, keyVersion) 逐出并广播（revoke/retireExpired）。 */
    public void evictByKey(String accessKeyId, String keyVersion) {
        if (!credentialCache.isEnabled()) {
            return;
        }
        Map<String, Object> message = baseMessage(SCOPE_KEY);
        message.put("accessKeyId", accessKeyId);
        message.put("keyVersion", String.valueOf(keyVersion));
        evictAndPublishAfterCommit(() -> credentialCache.invalidate(accessKeyId, keyVersion), message);
    }

    /** appId 维度逐出并广播（save/updateById/deleteById/issue/rotate）。 */
    public void evictByAppId(String appId) {
        if (!credentialCache.isEnabled()) {
            return;
        }
        Map<String, Object> message = baseMessage(SCOPE_APP_ID);
        message.put("appId", appId);
        evictAndPublishAfterCommit(() -> credentialCache.invalidateByAppId(appId), message);
    }

    private Map<String, Object> baseMessage(String scope) {
        Map<String, Object> message = new LinkedHashMap<>();
        message.put("type", "credential");
        message.put("scope", scope);
        return message;
    }

    private void evictAndPublishAfterCommit(Runnable localEvict, Map<String, Object> broadcastMessage) {
        String payload;
        try {
            payload = objectMapper.writeValueAsString(broadcastMessage);
        } catch (Exception error) {
            // 序列化失败时退化为逐出但跳过广播：正确性由 TTL 兜底
            log.warn("凭据失效广播消息序列化失败，仅本机逐出", error);
            payload = null;
        }
        String finalPayload = payload;
        Runnable action = () -> {
            localEvict.run();
            if (finalPayload != null) {
                try {
                    stringRedisTemplate.convertAndSend(CACHE_EVICT_CHANNEL, finalPayload);
                } catch (Exception error) {
                    // 广播失败不阻断管理面事务：订阅方由 10s TTL 兜底
                    log.warn("凭据失效广播发送失败（TTL 兜底）: {}", error.getMessage());
                }
            }
        };
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    action.run();
                }
            });
        } else {
            action.run();
        }
    }
}
