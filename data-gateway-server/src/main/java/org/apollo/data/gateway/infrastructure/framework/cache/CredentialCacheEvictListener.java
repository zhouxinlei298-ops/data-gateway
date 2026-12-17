package org.apollo.data.gateway.infrastructure.framework.cache;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.connection.Message;
import org.springframework.data.redis.connection.MessageListener;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;

/**
 * 凭据缓存失效广播订阅方（性能优化 T3，方案 4.2.1 第 3 点）。
 * <p>
 * 纯 {@link MessageListener} 实现，注册与生命周期由
 * {@code GatewayPerformanceCacheConfiguration} 的监听容器 bean 管理。
 * <p>
 * 收到广播后逐出本实例对应条目（逐出触发 removalListener 清零）；本实例自身发布的
 * 广播也会回环收到：逐出幂等，无副作用。广播丢失由 10s TTL 兜底（正确性不依赖广播）。
 * <p>
 * **任务书前提修订（实证）**：任务书表述"复用 sparkzxl-cache-starter 已注册的空闲
 * RedisMessageListenerContainer"；经反编译核实该 bean 带
 * {@code @ConditionalOnBean(RedisConnectionFactory)}，在本工程装配顺序下条件不成立、
 * **bean 从未注册**（@SpringBootTest 上下文实证 NoSuchBeanDefinitionException）。
 * 故由本工程自建监听容器 bean（见 GatewayPerformanceCacheConfiguration），语义不变。
 *
 * @author zhouxinlei
 * @since 2026-12-12
 */
@Slf4j
@Component
public class CredentialCacheEvictListener implements MessageListener {

    private final SignatureCredentialCache credentialCache;
    private final ObjectMapper objectMapper;

    public CredentialCacheEvictListener(SignatureCredentialCache credentialCache, ObjectMapper objectMapper) {
        this.credentialCache = credentialCache;
        this.objectMapper = objectMapper;
    }

    /** 消息处理入口（容器回调与单测共用）。 */
    @Override
    public void onMessage(Message message, byte[] pattern) {
        try {
            String payload = new String(message.getBody(), StandardCharsets.UTF_8);
            JsonNode node = objectMapper.readTree(payload);
            if (node == null || !node.has("scope")) {
                return;
            }
            String scope = node.get("scope").asText();
            if ("key".equals(scope) && node.has("accessKeyId") && node.has("keyVersion")) {
                credentialCache.invalidate(node.get("accessKeyId").asText(), node.get("keyVersion").asText());
                log.debug("凭据缓存已按广播逐出: {}:{}", node.get("accessKeyId").asText(), node.get("keyVersion").asText());
            } else if ("appId".equals(scope) && node.has("appId")) {
                credentialCache.invalidateByAppId(node.get("appId").asText());
                log.debug("凭据缓存已按广播按应用逐出: {}", node.get("appId").asText());
            }
        } catch (Exception error) {
            // 单条广播解析失败仅影响即时失效，由 10s TTL 兜底
            log.warn("凭据失效广播处理失败（TTL 兜底）: {}", error.getMessage());
        }
    }
}
